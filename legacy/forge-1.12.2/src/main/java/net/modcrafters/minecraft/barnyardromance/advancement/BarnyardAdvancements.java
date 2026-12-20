package net.modcrafters.minecraft.barnyardromance.advancement;

import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.passive.AbstractHorse;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Lineage;
import net.modcrafters.minecraft.barnyardromance.core.animal.Species;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.core.data.Tracked;
import net.modcrafters.minecraft.barnyardromance.familiarity.Familiarity;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityCare;

import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;

// The moments the Barnyard Romance advancement tab grants, as on the newer versions, each called from where the mod
// already handles it. A failure here is logged and never gets in the way of what the player was doing.
public final class BarnyardAdvancements {
    public static final ResourceLocation ROOT = id("root");
    public static final ResourceLocation BUN_IN_THE_OVEN = id("bun_in_the_oven");
    public static final ResourceLocation SPECIAL_DELIVERY = id("special_delivery");
    public static final ResourceLocation FAMILY_TREE = id("family_tree");
    public static final ResourceLocation SELF_SERVICE = id("self_service");
    public static final ResourceLocation UDDER_TRUST = id("udder_trust");
    public static final ResourceLocation FLEECE_NAVIDAD = id("fleece_navidad");
    public static final ResourceLocation NOT_YOU_ITS_DINNER = id("not_you_its_dinner");
    public static final ResourceLocation PAPER_TRAIL = id("paper_trail");
    public static final ResourceLocation WHICH_CAME_FIRST = id("which_came_first");
    public static final ResourceLocation LOCKING_HORNS = id("locking_horns");
    public static final ResourceLocation SILENT_TREATMENT = id("silent_treatment");
    public static final ResourceLocation TWO_BY_TWO = new ResourceLocation("minecraft", "husbandry/bred_all_animals");

    private BarnyardAdvancements() {
    }

    private static ResourceLocation id(String name) {
        return new ResourceLocation(Constants.MOD_ID, AdvancementRules.path(name));
    }

    public static ResourceLocation ladder(String ladder, int step) {
        return new ResourceLocation(Constants.MOD_ID, AdvancementRules.ladderPath(ladder, step));
    }

    // A hand meal that makes a wild animal familiar.
    public static void befriended(EntityAnimal animal, EntityPlayer player) {
        attempt("befriending", animal, () -> grant(player, ROOT));
    }

    // The player who put either parent in love; the mother's first, as only she is fed into love. Read as a UUID, so a
    // breeder who logged off or left the dimension before the pair mated still counts.
    public static @Nullable UUID breeder(EntityAnimal mother, EntityAnimal father) {
        return mother.playerInLove != null ? mother.playerInLove : father.playerInLove;
    }

    public static void conceived(EntityAnimal mother, @Nullable UUID breeder) {
        attempt("the pregnancy of", mother, () -> {
            MinecraftServer server = mother.world.getMinecraftServer();
            if (breeder != null && server != null) {
                Grants.grant(server, breeder, BUN_IN_THE_OVEN);
            }
        });
    }

    // Young born to a mother, credited to whoever bred her.
    public static void born(EntityAnimal mother, List<EntityAnimal> young, @Nullable UUID breeder) {
        attempt("the birth of", mother, () -> {
            MinecraftServer server = mother.world.getMinecraftServer();
            if (breeder == null || young.isEmpty() || server == null) {
                return;
            }
            Grants.grant(server, breeder, SPECIAL_DELIVERY);
            Lineage lineage = AnimalStore.get(young.get(0)).map(AnimalTraits::lineage).orElse(Lineage.UNKNOWN);
            if (FamilyTree.third(mother.world, lineage)) {
                Grants.grant(server, breeder, FAMILY_TREE);
            }
            counted(server, breeder, Species.id(young.get(0)), young.size());
        });
    }

    // A chick out of a fertilized egg, credited to the players nearby: nobody feeds a hen into love. parents is null for
    // a wild egg, which forgot them; only an egg that remembers them is breeding, so only that one counts towards the
    // ladders, Two by Two and Family Tree.
    public static void hatched(World world, EntityAnimal chick, @Nullable Lineage parents) {
        attempt("the hatching of", chick, () -> {
            if (!(world instanceof WorldServer)) {
                return;
            }
            for (EntityPlayerMP player : Grants.nearby(chick)) {
                Grants.grant(player, WHICH_CAME_FIRST);
                if (parents == null) {
                    continue;
                }
                counted(player.mcServer, player.getUniqueID(), Species.id(chick), 1);
                Entity hen = parents.mother() == null ? null : ((WorldServer) world).getEntityFromUuid(parents.mother());
                twoByTwo(player.mcServer, player.getUniqueID(), hen instanceof EntityAnimal ? (EntityAnimal) hen : chick, chick);
                if (FamilyTree.third(world, parents)) {
                    Grants.grant(player, FAMILY_TREE);
                }
            }
        });
    }

    // Births towards a player's breeding ladder: counted even while they're offline, and each step reached is granted
    // (or held until they log in).
    private static void counted(MinecraftServer server, UUID player, String speciesId, int young) {
        Optional<String> ladder = AdvancementRules.vanillaLadder(speciesId);
        if (!ladder.isPresent() || young <= 0) {
            return;
        }
        CreditData data = CreditData.get(server);
        int before = data.ledger().births(player, ladder.get());
        int after = data.ledger().addBirths(player, ladder.get(), young);
        data.markDirty();
        for (int step : AdvancementRules.crossed(before, after)) {
            Grants.grant(server, player, ladder(ladder.get(), step));
        }
    }

    // Vanilla's Two by Two, for young the mod brings into the world later than vanilla's breeding would. 1.12.2's own
    // counts the parents, at mating, but nothing mates to lay an egg, and a breeder who was away at the mating missed
    // it. Online, the trigger fires, so a pack's own bred_animals advancements see the child too; offline, Two by Two's
    // criterion for the parent's kind is held.
    public static void twoByTwo(@Nullable MinecraftServer server, @Nullable UUID player, EntityAnimal parent, EntityAnimal child) {
        attempt("Two by Two for", child, () -> {
            if (player == null || server == null) {
                return;
            }
            EntityPlayerMP online = server.getPlayerList().getPlayerByUUID(player);
            if (online != null) {
                CriteriaTriggers.BRED_ANIMALS.trigger(online, parent, parent, child);
                return;
            }
            ResourceLocation kind = EntityList.getKey(parent);
            if (kind != null && kind.getResourceDomain().equals("minecraft")) {
                Grants.grant(server, player, TWO_BY_TWO, "bred_" + kind.getResourcePath());
            }
        });
    }

    // A familiar animal eating at a feeding block in the morning, seen by the players nearby.
    public static void feederMeal(EntityAnimal animal) {
        attempt("the feeder meal of", animal, () -> Grants.grantNearby(animal, SELF_SERVICE));
    }

    // Milk from an animal that was familiar when milked (the milking's cost may take it below).
    public static void milked(EntityAnimal animal, EntityPlayer player) {
        attempt("milking", animal, () -> grant(player, UDDER_TRUST));
    }

    // A familiar sheep shorn by hand; other shearable animals don't count.
    public static void sheared(EntityAnimal animal, EntityPlayer player) {
        attempt("shearing", animal, () -> {
            if (animal instanceof EntitySheep) {
                grant(player, FLEECE_NAVIDAD);
            }
        });
    }

    // A player killing a familiar livestock animal: a kind with a breeding ladder, and not a pet.
    public static void died(EntityAnimal animal, DamageSource source) {
        attempt("the death of", animal, () -> {
            // The kill credit covers a death the player only started, such as burning after Fire Aspect.
            Entity killer = source.getTrueSource() != null ? source.getTrueSource() : animal.getAttackingEntity();
            if (!(killer instanceof EntityPlayerMP) || FamiliarityCare.tamed(animal)
                    || !AdvancementRules.vanillaLadder(Species.id(animal)).isPresent()) {
                return;
            }
            if (Tracked.traits(animal).map(traits -> Familiarity.ready(traits.get(CARE).familiarity())).orElse(false)) {
                Grants.grant((EntityPlayerMP) killer, NOT_YOU_ITS_DINNER);
            }
        });
    }

    public static void registered(EntityAnimal animal, EntityPlayer player) {
        attempt("the herd book entry of", animal, () -> grant(player, PAPER_TRAIL));
    }

    public static void fightStarted(EntityAnimal animal) {
        attempt("the fight of", animal, () -> Grants.grantNearby(animal, LOCKING_HORNS));
    }

    // A pet's familiarity settled from before to after: dropping below the threshold turns it grumpy, which its owner
    // earns, online or not.
    public static void familiarityFell(EntityAnimal animal, double before, double after) {
        // This runs for every settled day of every animal, and few of them cross the threshold.
        if (!Familiarity.ready(before) || Familiarity.ready(after)) {
            return;
        }
        attempt("the sulking of", animal, () -> {
            MinecraftServer server = animal.world.getMinecraftServer();
            UUID owner = owner(animal);
            if (server != null && owner != null && FamiliarityCare.tamed(animal)) {
                Grants.grant(server, owner, SILENT_TREATMENT);
            }
        });
    }

    private static @Nullable UUID owner(EntityAnimal animal) {
        if (animal instanceof EntityTameable) {
            return ((EntityTameable) animal).getOwnerId();
        }
        return animal instanceof AbstractHorse ? ((AbstractHorse) animal).getOwnerUniqueId() : null;
    }

    // Whatever was earned while the player was away.
    public static void loggedIn(EntityPlayerMP player) {
        try {
            CreditData data = CreditData.get(player.mcServer);
            List<CreditLedger.Held> held = data.ledger().takeHeld(player.getUniqueID());
            if (held.isEmpty()) {
                return;
            }
            data.markDirty();
            // Login comes before the player's first tick, whose advancement update resets the client's list and shows no
            // toasts. Sending that reset now lets these go out in the next update, with their toasts.
            player.getAdvancements().flushDirty(player);
            for (CreditLedger.Held grant : held) {
                Grants.award(player, new ResourceLocation(grant.advancement()), grant.criterion());
            }
        } catch (RuntimeException exception) {
            Constants.LOG.warn("Failed to give {} their held advancements", player.getName(), exception);
        }
    }

    private static void grant(EntityPlayer player, ResourceLocation advancement) {
        if (player instanceof EntityPlayerMP) {
            Grants.grant((EntityPlayerMP) player, advancement);
        }
    }

    private static void attempt(String moment, EntityAnimal animal, Runnable grants) {
        try {
            grants.run();
        } catch (RuntimeException exception) {
            Constants.LOG.warn("Failed to grant {} a {}", moment, Species.id(animal), exception);
        }
    }
}
