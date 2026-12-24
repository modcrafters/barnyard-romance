package net.modcrafters.minecraft.barnyardromance.eggs;

import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.modcrafters.minecraft.barnyardromance.api.AgeStage;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.api.SizeClass;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.age.AgeController;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.SizeClasses;
import net.modcrafters.minecraft.barnyardromance.core.animal.SizeRanges;
import net.modcrafters.minecraft.barnyardromance.core.animal.Species;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.config.EggSettings;
import net.modcrafters.minecraft.barnyardromance.core.config.Tuning;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.eggs.api.RoosterNear;
import net.modcrafters.minecraft.barnyardromance.familiarity.Familiarity;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityCare;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityState;
import net.modcrafters.minecraft.barnyardromance.pregnancy.LitterRoll;
import net.modcrafters.minecraft.barnyardromance.seasons.SeasonFactors;
import net.modcrafters.minecraft.barnyardromance.vigour.VigourActions;
import net.modcrafters.minecraft.hearthlib.path.Reach;
import net.modcrafters.minecraft.hearthlib.util.GameDay;
import net.modcrafters.minecraft.hearthlib.world.WorldClock;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;

// Hens lay a few eggs a day instead of breeding (EggRules says how many), as on the newer versions. The day is planned
// on the hen's first tick after midnight, after her hunger is settled, and when her time comes round she lays all of
// them at once. A rooster pays Vigour (and, hungry, health) for each egg he fathers that goes to a box.
public final class EggLaying {
    // Vanilla's egg timer is held here while the mod's rules lay instead.
    private static final int HELD_OFF = 6000;

    private EggLaying() {
    }

    public static boolean laysEggs(EntityAnimal animal) {
        return settings(animal).enabled();
    }

    public static EggSettings settings(EntityAnimal animal) {
        return BarnyardConfig.current().eggsFor(Species.id(animal));
    }

    // Adult and old females lay; chicks, young hens and roosters don't.
    public static boolean isLayingHen(EntityAnimal animal) {
        Optional<AnimalTraits> traits = AnimalStore.get(animal);
        if (!traits.isPresent() || traits.get().sex() != Sex.FEMALE || animal.isChild() || !laysEggs(animal)) {
            return false;
        }
        AgeStage stage = AgeController.stage(animal, traits.get());
        return stage == AgeStage.ADULT || stage == AgeStage.OLD;
    }

    // Each server tick, after the day's hunger is settled (FamiliarityCare runs first).
    public static void serverTick(EntityAnimal animal) {
        try {
            if (!laysEggs(animal)) {
                return;
            }
            if (animal instanceof EntityChicken) {
                ((EntityChicken) animal).timeUntilNextEgg = HELD_OFF;
            }
            if (!isLayingHen(animal)) {
                return;
            }
            if (finishTrip(animal)) {
                return;
            }
            long clock = WorldClock.overworld(animal.world);
            int sinceMidnight = GameDay.ticksSinceMidnight(clock);
            AnimalTraits traits = AnimalStore.get(animal).get();
            Laying laying = traits.get(EggSlices.LAYING);
            if (laying.day() != GameDay.of(clock)) {
                laying = plan(animal, traits, GameDay.of(clock), sinceMidnight);
                AnimalStore.set(animal, traits.with(EggSlices.LAYING, laying));
            }
            // While she's on her way to a box, the next egg waits for her.
            if (LayInNestTask.target(animal).isPresent()) {
                return;
            }
            EggSchedule.Due due = EggSchedule.due(laying.times(), laying.next(), sinceMidnight);
            if (due.skip() == 0 && !due.layNow()) {
                return;
            }
            int eggs = due.layNow() ? laying.planned() - laying.next() - due.skip() : 0;
            setLaying(animal, laying.advance(due.skip(), eggs));
            if (eggs > 0) {
                layDue(animal, eggs);
            }
        } catch (RuntimeException exception) {
            Constants.LOG.error("Failed to lay a {}'s egg", Species.id(animal), exception);
        }
    }

    // A hen who unloaded on her way to a box still has her eggs: she sets off with them again, or lays them where she is
    // if she can't. Their fathers paid when she first set off.
    private static boolean finishTrip(EntityAnimal hen) {
        List<ItemStack> eggs = AnimalStore.get(hen).get().get(EggSlices.CARRIED);
        if (eggs.isEmpty() || LayInNestTask.target(hen).isPresent()) {
            return false;
        }
        if (!LayInNestTask.walks(hen) || !headForBox(hen, eggs, Collections.emptySet(), false)) {
            setCarried(hen, Collections.emptyList());
            resume(hen);
            layOnGround(hen, eggs.size());
        }
        return true;
    }

    static void setCarried(EntityAnimal hen, List<ItemStack> eggs) {
        AnimalStore.get(hen).ifPresent(traits -> AnimalStore.set(hen, traits.with(EggSlices.CARRIED, eggs)));
    }

    private static Laying plan(EntityAnimal hen, AnimalTraits traits, long today, int sinceMidnight) {
        String species = Species.id(hen);
        SizeClass size = SizeClasses.of(traits.sex(), traits.scale(), SizeRanges.rangeOf(traits, species));
        FamiliarityState care = traits.get(CARE);
        int count = EggRules.perDay(size, care.hunger().hungryYesterday(today), Familiarity.ready(care.familiarity()), settings(hen));
        List<BlockPos> boxes = new ArrayList<>();
        NestingBoxes.nearby(hen.world, new BlockPos(hen), settings(hen).boxRange()).forEach(box -> boxes.add(box.getPos()));
        if (SeasonFactors.skipsLayingDay(hen, today, boxes)) {
            count = 0;
        }
        return new Laying(today, EggSchedule.plan(sinceMidnight, count, hen.getRNG().nextDouble()), 0, 0);
    }

    private static void setLaying(EntityAnimal hen, Laying laying) {
        AnimalStore.get(hen).ifPresent(traits -> AnimalStore.set(hen, traits.with(EggSlices.LAYING, laying)));
    }

    // The eggs are fertilized if a rooster is near. A hen that can walk to a box with room goes and lays them all there
    // in one sitting; otherwise they're laid on the ground, where they're always plain: they've been out in the weather.
    // Each rooster pays for the eggs he fathers only once she's on her way to a box; eggs left on the ground are plain
    // and cost him nothing.
    public static void layDue(EntityAnimal hen, int count) {
        List<ItemStack> eggs = new ArrayList<>(count);
        Map<UUID, Integer> fathered = new HashMap<>();
        for (int i = 0; i < count; i++) {
            eggs.add(fertilizedEgg(hen, fathered).orElseGet(() -> plainEgg(hen)));
        }
        if (LayInNestTask.walks(hen) && headForBox(hen, eggs, Collections.emptySet(), false)) {
            Tuning tuning = BarnyardConfig.current().tuning();
            for (Map.Entry<UUID, Integer> entry : fathered.entrySet()) {
                Entity rooster = ((WorldServer) hen.world).getEntityFromUuid(entry.getKey());
                if (rooster instanceof EntityAnimal) {
                    VigourActions.pay((EntityAnimal) rooster, tuning.vigourPerEgg() * entry.getValue(), tuning.hungryEggHealth() * entry.getValue());
                }
            }
            return;
        }
        layOnGround(hen, count);
    }

    // A box only needs room for her first egg; what doesn't fit is left in front of it when she comes out.
    public static boolean headForBox(EntityAnimal hen, List<ItemStack> eggs, Set<BlockPos> skip, boolean retried) {
        for (NestingBoxTile box : NestingBoxes.nearby(hen.world, new BlockPos(hen), settings(hen).boxRange())) {
            if (skip.contains(box.getPos()) || box.occupied() || box.canPlaceEgg(eggs.get(0)) < 0) {
                continue;
            }
            if (LayInNestTask.headFor(hen, eggs, box.getPos(), hen.world.getTotalWorldTime(), retried)) {
                return true;
            }
        }
        return false;
    }

    // Back from a box or a trip to one: eggs that came due while she was busy are laid now, not skipped.
    public static void resume(EntityAnimal hen) {
        long clock = WorldClock.overworld(hen.world);
        AnimalStore.get(hen).ifPresent(traits -> {
            Laying laying = traits.get(EggSlices.LAYING);
            if (laying.day() == GameDay.of(clock)) {
                AnimalStore.set(hen, traits.with(EggSlices.LAYING,
                        laying.withTimes(EggSchedule.resume(laying.times(), laying.next(), GameDay.ticksSinceMidnight(clock)))));
            }
        });
    }

    public static void layOnGround(EntityAnimal hen, int count) {
        ItemStack eggs = plainEgg(hen);
        eggs.setCount(count);
        drop(hen, eggs);
    }

    // An egg fathered by the closest adult rooster in range who can walk to her, or nothing. fathered counts the eggs
    // each rooster is already down for in this sitting, and gains this one.
    public static Optional<ItemStack> fertilizedEgg(EntityAnimal hen, Map<UUID, Integer> fathered) {
        Optional<AnimalTraits> mother = AnimalStore.get(hen);
        EggSettings settings = settings(hen);
        if (!mother.isPresent() || !settings.enabled()) {
            return Optional.empty();
        }
        String species = Species.id(hen);
        double rangeSqr = (double) settings.roosterRange() * settings.roosterRange();
        EntityAnimal father = null;
        AnimalTraits fatherTraits = null;
        for (EntityAnimal other : hen.world.getEntitiesWithinAABB(EntityAnimal.class, hen.getEntityBoundingBox().grow(settings.roosterRange()),
                other -> other != hen && other.isEntityAlive() && !other.isChild() && species.equals(Species.id(other)))) {
            double distance = other.getDistanceSq(hen);
            if (distance > rangeSqr || (father != null && distance >= father.getDistanceSq(hen))) {
                continue;
            }
            Optional<AnimalTraits> traits = FamiliarityCare.settle(other);
            if (!traits.isPresent() || traits.get().sex() != Sex.MALE) {
                continue;
            }
            AgeStage stage = AgeController.stage(other, traits.get());
            if ((stage == AgeStage.ADULT || stage == AgeStage.OLD) && canFather(other, hen, fathered.getOrDefault(other.getUniqueID(), 0) + 1, settings)) {
                father = other;
                fatherTraits = traits.get();
            }
        }
        if (father == null) {
            return Optional.empty();
        }
        fathered.merge(father.getUniqueID(), 1, Integer::sum);
        AnimalTraits motherTraits = mother.get();
        long hatchTicks = Math.max(1L, Math.round(SeasonFactors.hatchFactor(hen)
                * LitterRoll.pickTicks(settings.hatchTicks(), motherTraits.weight(), hen.getRNG().nextDouble())));
        return Optional.of(FertilizedEggItem.create(new EggData(
                species,
                hen.getUniqueID(),
                father.getUniqueID(),
                motherTraits.scale(),
                motherTraits.growthTicks(),
                motherTraits.weight(),
                motherTraits.get(CARE).familiarity(),
                fatherTraits.scale(),
                fatherTraits.growthTicks(),
                fatherTraits.weight(),
                "",
                hatchTicks,
                hatchTicks,
                SizeRanges.rangeOf(motherTraits, species))));
    }

    // For the herd book: the best adult rooster in range, by whether he ate today (so he's fertile tomorrow).
    public static RoosterNear roosterNear(EntityAnimal hen) {
        EggSettings settings = settings(hen);
        String species = Species.id(hen);
        long today = GameDay.of(WorldClock.overworld(hen.world));
        RoosterNear best = RoosterNear.NONE;
        double rangeSqr = (double) settings.roosterRange() * settings.roosterRange();
        for (EntityAnimal other : hen.world.getEntitiesWithinAABB(EntityAnimal.class, hen.getEntityBoundingBox().grow(settings.roosterRange()),
                other -> other != hen && other.isEntityAlive() && !other.isChild() && species.equals(Species.id(other)))) {
            if (other.getDistanceSq(hen) > rangeSqr) {
                continue;
            }
            Optional<AnimalTraits> traits = AnimalStore.get(other);
            if (!traits.isPresent() || traits.get().sex() != Sex.MALE) {
                continue;
            }
            AgeStage stage = AgeController.stage(other, traits.get());
            if (stage != AgeStage.ADULT && stage != AgeStage.OLD) {
                continue;
            }
            if (traits.get().get(CARE).hunger().lastAteDay() == today) {
                return RoosterNear.FED;
            }
            best = RoosterNear.HUNGRY;
        }
        return best;
    }

    private static boolean canFather(EntityAnimal rooster, EntityAnimal hen, int eggs, EggSettings settings) {
        Tuning tuning = BarnyardConfig.current().tuning();
        return VigourActions.canPay(rooster, tuning.vigourPerEgg() * eggs, tuning.hungryEggHealth() * eggs)
                && Reach.canWalk(rooster, hen, settings.roosterRange());
    }

    // For the herd book: a nesting box in range with room for a fertilized egg and no hen in it.
    public static boolean boxWithRoomNear(EntityAnimal hen) {
        ItemStack egg = new ItemStack(EggsContent.FERTILIZED_EGG);
        for (NestingBoxTile box : NestingBoxes.nearby(hen.world, new BlockPos(hen), settings(hen).boxRange())) {
            if (!box.occupied() && box.canPlaceEgg(egg) >= 0) {
                return true;
            }
        }
        return false;
    }

    // Laid where she stands, the way vanilla lays.
    static void drop(EntityAnimal hen, ItemStack egg) {
        hen.entityDropItem(egg, 0.0F);
        hen.playSound(SoundEvents.ENTITY_CHICKEN_EGG, 1.0F, (hen.getRNG().nextFloat() - hen.getRNG().nextFloat()) * 0.2F + 1.0F);
    }

    // The species' own egg item if the config names one, else vanilla's egg.
    public static ItemStack plainEgg(EntityAnimal hen) {
        String configured = settings(hen).plainEgg();
        if (configured != null) {
            Item item = Item.getByNameOrId(configured);
            if (item != null) {
                return new ItemStack(item);
            }
        }
        return new ItemStack(Items.EGG);
    }
}
