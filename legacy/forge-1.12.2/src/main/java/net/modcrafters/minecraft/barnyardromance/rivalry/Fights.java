package net.modcrafters.minecraft.barnyardromance.rivalry;

import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.modcrafters.minecraft.barnyardromance.advancement.BarnyardAdvancements;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Species;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.familiarity.Familiarity;
import net.modcrafters.minecraft.barnyardromance.food.FoodData;
import net.modcrafters.minecraft.hearthlib.util.ServerScoped;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;

// Males fighting each other, by UUID, as the newer versions' Fights. A fight lasts until one of them is dead, gone or
// far away, or until a player arrives with food while both know people; FightTask does the fighting. Fights and truces
// live only while their animals are loaded, so nothing is saved. A fight over a female holds her love until it's over
// (see Courtship). The rival damage's death message is death.attack.barnyard_romance.rival, "… was killed by a rival".
public final class Fights {
    public static final DamageSource RIVAL = new DamageSource("barnyard_romance.rival");
    private static final int STOP_CHECK_TICKS = 10;

    private static final class Fight {
        final UUID a;
        final UUID b;
        final @Nullable UUID female;
        // The players near with food at the last stop check; someone new among them stops the fight.
        Set<UUID> foodNear;

        Fight(UUID a, UUID b, @Nullable UUID female, Set<UUID> foodNear) {
            this.a = a;
            this.b = b;
            this.female = female;
            this.foodNear = foodNear;
        }

        UUID other(UUID self) {
            return self.equals(a) ? b : a;
        }
    }

    // Only the server thread uses these.
    private static final Map<UUID, Fight> FIGHTS = ServerScoped.track(new HashMap<UUID, Fight>());
    // A pair's truce, keyed by both UUIDs in order, and the game tick it ends.
    private static final Map<String, Long> TRUCES = ServerScoped.track(new HashMap<String, Long>());

    private Fights() {
    }

    public static void start(EntityAnimal a, EntityAnimal b, @Nullable UUID female) {
        Set<UUID> foodNear = a.world.isRemote ? Collections.<UUID>emptySet() : foodNear(a.world, a, b);
        Fight fight = new Fight(a.getUniqueID(), b.getUniqueID(), female, foodNear);
        FIGHTS.put(a.getUniqueID(), fight);
        FIGHTS.put(b.getUniqueID(), fight);
        BarnyardAdvancements.fightStarted(a);
    }

    // Two fighters unloaded together never see each other go, so the fight is still here when they're back. An animal that
    // joins the world has just been loaded or moved: its fight is over.
    public static void joined(EntityAnimal animal) {
        Fight fight = FIGHTS.get(animal.getUniqueID());
        if (fight != null && animal.world instanceof WorldServer) {
            end(fight, (WorldServer) animal.world, null);
        }
    }

    public static boolean fighting(EntityAnimal animal) {
        return FIGHTS.containsKey(animal.getUniqueID());
    }

    public static Optional<EntityAnimal> opponent(EntityAnimal animal) {
        Fight fight = FIGHTS.get(animal.getUniqueID());
        if (fight == null || !(animal.world instanceof WorldServer)) {
            return Optional.empty();
        }
        Entity other = ((WorldServer) animal.world).getEntityFromUuid(fight.other(animal.getUniqueID()));
        return other instanceof EntityAnimal && other.isEntityAlive() ? Optional.of((EntityAnimal) other) : Optional.<EntityAnimal>empty();
    }

    public static boolean inTruce(EntityAnimal a, EntityAnimal b, long now) {
        Long until = TRUCES.get(pair(a.getUniqueID(), b.getUniqueID()));
        return until != null && until > now;
    }

    public static boolean isRival(DamageSource source) {
        return source != null && RIVAL.getDamageType().equals(source.getDamageType());
    }

    // Ends the fight when the other male is dead, gone or far off, and lets a player with food in hand stop one between
    // two familiar males. Both fighters run this; only the first to see the end acts on it.
    public static void tick(EntityAnimal animal) {
        Fight fight = FIGHTS.get(animal.getUniqueID());
        if (fight == null || !(animal.world instanceof WorldServer)) {
            return;
        }
        WorldServer world = (WorldServer) animal.world;
        try {
            Entity found = world.getEntityFromUuid(fight.other(animal.getUniqueID()));
            EntityAnimal other = found instanceof EntityAnimal ? (EntityAnimal) found : null;
            int range = BarnyardConfig.current().tuning().matingRange();
            if (!animal.isEntityAlive()) {
                end(fight, world, other != null && other.isEntityAlive() ? other : null);
                return;
            }
            if (other == null || !other.isEntityAlive() || other.getDistanceSq(animal) > 4.0 * range * range) {
                end(fight, world, other != null && other.getHealth() <= 0.0F ? animal : null);
                return;
            }
            if (animal.getUniqueID().compareTo(other.getUniqueID()) < 0 && (animal.ticksExisted + animal.getEntityId()) % STOP_CHECK_TICKS == 0) {
                Set<UUID> foodNear = foodNear(world, animal, other);
                boolean stops = FightRules.stops(familiar(animal), familiar(other), fight.foodNear, foodNear);
                fight.foodNear = foodNear;
                if (stops) {
                    end(fight, world, null);
                    long now = world.getTotalWorldTime();
                    TRUCES.values().removeIf(until -> until <= now);
                    TRUCES.put(pair(animal.getUniqueID(), other.getUniqueID()), now + BarnyardConfig.current().tuning().fightTruceTicks());
                }
            }
        } catch (RuntimeException exception) {
            Constants.LOG.error("Failed to run a fight between two {}", Species.id(animal), exception);
            FIGHTS.remove(fight.a, fight);
            FIGHTS.remove(fight.b, fight);
        }
    }

    // winner is the male who killed the other, or null when the fight ended any other way.
    private static void end(Fight fight, WorldServer world, @Nullable EntityAnimal winner) {
        boolean removed = FIGHTS.remove(fight.a, fight);
        removed |= FIGHTS.remove(fight.b, fight);
        if (!removed || fight.female == null) {
            return;
        }
        // Even while she's unloaded: she may be back after the fight is forgotten.
        Courtship.releaseLove(fight.female);
        Entity female = world.getEntityFromUuid(fight.female);
        if (winner != null && female instanceof EntityAnimal) {
            Courtship.offerWinner((EntityAnimal) female, winner);
        }
    }

    private static boolean familiar(EntityAnimal animal) {
        Optional<AnimalTraits> traits = AnimalStore.get(animal);
        return traits.isPresent() && Familiarity.ready(traits.get().get(CARE).familiarity());
    }

    // The players close to either fighter holding food one of them eats.
    private static Set<UUID> foodNear(World world, EntityAnimal a, EntityAnimal b) {
        double range = BarnyardConfig.current().tuning().fightStopRange();
        Set<UUID> near = new HashSet<>();
        for (EntityPlayer player : world.playerEntities) {
            if (player.isSpectator() || (player.getDistanceSq(a) > range * range && player.getDistanceSq(b) > range * range)) {
                continue;
            }
            if (FoodData.eats(a, player.getHeldItemMainhand()) || FoodData.eats(a, player.getHeldItemOffhand())
                    || FoodData.eats(b, player.getHeldItemMainhand()) || FoodData.eats(b, player.getHeldItemOffhand())) {
                near.add(player.getUniqueID());
            }
        }
        return near;
    }

    private static String pair(UUID a, UUID b) {
        return a.compareTo(b) < 0 ? a + "/" + b : b + "/" + a;
    }
}
