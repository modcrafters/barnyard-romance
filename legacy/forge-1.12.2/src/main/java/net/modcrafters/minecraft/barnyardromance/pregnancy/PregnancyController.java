package net.modcrafters.minecraft.barnyardromance.pregnancy;

import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.stats.StatList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.modcrafters.minecraft.barnyardromance.advancement.BarnyardAdvancements;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.breeding.OffspringRules;
import net.modcrafters.minecraft.barnyardromance.breeding.SexRoll;
import net.modcrafters.minecraft.barnyardromance.breeding.api.Parent;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.age.Growth;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Lineage;
import net.modcrafters.minecraft.barnyardromance.core.animal.SizeRanges;
import net.modcrafters.minecraft.barnyardromance.core.animal.Species;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.config.SizeSettings;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.core.data.Tracked;
import net.modcrafters.minecraft.barnyardromance.familiarity.Familiarity;
import net.modcrafters.minecraft.barnyardromance.herd.HerdBooks;
import net.modcrafters.minecraft.barnyardromance.milk.MilkActions;
import net.modcrafters.minecraft.barnyardromance.pregnancy.api.PregnancyCare;
import net.modcrafters.minecraft.barnyardromance.pregnancy.api.SkippedTime;
import net.modcrafters.minecraft.barnyardromance.rivalry.Courtship;
import net.modcrafters.minecraft.barnyardromance.seasons.SeasonChill;
import net.modcrafters.minecraft.barnyardromance.seasons.SeasonFactors;
import net.modcrafters.minecraft.hearthlib.util.Jdk;
import net.modcrafters.minecraft.hearthlib.world.WorldClock;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;
import static net.modcrafters.minecraft.barnyardromance.pregnancy.PregnancySlices.BREEDING;

// Breeding by the mod's rules: a tracked pair conceives a litter that's born days later, by the newer versions' rules.
public final class PregnancyController {
    // Vanilla's breeding rest, which only the mother takes: a male's limit is his Vigour (Courtship.restAfterMating).
    public static final int REST_TICKS = 6000;
    // How far a stopped or set-back clock may fall behind before a pregnancy catches up with it.
    private static final long RESEEN_BEHIND = 1_200L;

    private PregnancyController() {
    }

    // A pair mates. Returns true when the mod took the mating over (a pregnancy, a worn-out mother or a same-sex pair),
    // false to breed the vanilla way. finish says whether the mod gives the usual rest, XP and stats itself, or the
    // caller does (a cancelled BabyEntitySpawnEvent rests them).
    public static boolean replaceBirth(EntityAnimal self, EntityAnimal partner, boolean finish) {
        try {
            return startOrRefuse(self, partner, finish);
        } catch (RuntimeException exception) {
            Constants.LOG.error("Failed to start a pregnancy, leaving vanilla breeding in place", exception);
            return false;
        }
    }

    // A pregnancy moves on by skipped time and gives birth once due. A mother whose species was switched off keeps her
    // pregnancy as it was saved, and it goes on once the species is switched back on.
    public static void catchUp(EntityAnimal animal) {
        if (!Tracked.traits(animal).isPresent() || !animal.isEntityAlive()) {
            return;
        }
        Optional<Pregnancy> pregnancy = AnimalStore.pregnancy(animal);
        if (!pregnancy.isPresent()) {
            return;
        }
        Pregnancy current = skipAhead(animal, pregnancy.get());
        if (!PregnancyTime.ready(animal.world.getTotalWorldTime(), current.conceivedAt(), current.durationTicks(), current.care())) {
            return;
        }
        try {
            giveBirth(animal, current);
        } catch (RuntimeException exception) {
            Constants.LOG.error("Failed to birth {}", Species.id(animal), exception);
        }
        AnimalStore.setPregnancy(animal, null);
    }

    // Time skipped by sleeping or /time add counts towards the pregnancy, including any skipped while she was unloaded.
    // A clock that falls behind (a stopped daylight cycle, or set back) takes nothing away; it's caught up with now
    // and then, so a later skip still counts in full. Otherwise she's only saved when something was skipped.
    private static Pregnancy skipAhead(EntityAnimal mother, Pregnancy pregnancy) {
        long game = mother.world.getTotalWorldTime();
        long clock = WorldClock.overworld(mother.world);
        long drift = pregnancy.seen().drift(game, clock);
        if (pregnancy.seen().seen() && drift <= 0L && drift > -RESEEN_BEHIND) {
            return pregnancy;
        }
        Pregnancy moved = pregnancy.skipped(Math.max(0L, drift), new SkippedTime(game, clock));
        AnimalStore.setPregnancy(mother, moved);
        return moved;
    }

    private static boolean startOrRefuse(EntityAnimal self, EntityAnimal partner, boolean finish) {
        BarnyardConfig config = BarnyardConfig.current();
        // Either one untracked (a donkey a pack switched off, bred to a horse) breeds the vanilla way.
        Optional<AnimalTraits> selfTraits = Tracked.traits(self);
        Optional<AnimalTraits> partnerTraits = Tracked.traits(partner);
        if (!selfTraits.isPresent() || !partnerTraits.isPresent()) {
            return false;
        }
        if (selfTraits.get().sex() == partnerTraits.get().sex()) {
            self.resetInLove();
            partner.resetInLove();
            return true;
        }
        if (!config.pregnancyEnabled()) {
            return false;
        }
        EntityAnimal mother = selfTraits.get().sex() == Sex.FEMALE ? self : partner;
        EntityAnimal father = mother == self ? partner : self;
        AnimalTraits motherTraits = mother == self ? selfTraits.get() : partnerTraits.get();
        AnimalTraits fatherTraits = mother == self ? partnerTraits.get() : selfTraits.get();
        World world = mother.world;
        long now = world.getTotalWorldTime();
        if (!AnimalStore.pregnancy(mother).isPresent()) {
            String speciesId = Species.id(mother);
            double fertility = FertilityRules.current(motherTraits.get(BREEDING), motherTraits.bornTick(), config.ageFor(speciesId), now,
                    SeasonFactors.fertilityRecoveryFactor(motherTraits), config.tuning());
            if (!FertilityRules.canConceive(fertility, config.tuning())) {
                // Worn out: they mate, show hearts and rest, but nothing is conceived.
                if (finish) {
                    rest(self, partner);
                }
                world.setEntityState(mother, (byte) 18);
                return true;
            }
            double weight = motherTraits.weight();
            int litterSize = (int) LitterRoll.pick(config.litterRange(speciesId), weight, world.rand.nextDouble());
            long durationTicks = LitterRoll.pickTicks(config.pregnancyRange(speciesId), weight, world.rand.nextDouble());
            UUID breeder = BarnyardAdvancements.breeder(mother, father);
            Optional<List<NBTTagCompound>> litter = Litter.conceive(mother, father, Math.max(1, litterSize));
            if (!litter.isPresent()) {
                if (finish) {
                    rest(self, partner);
                }
                return true;
            }
            AnimalStore.setPregnancy(mother, new Pregnancy(now, durationTicks, Species.id(father), fatherTraits.scale(), litterSize,
                    motherTraits.get(CARE).familiarity(),
                    fatherTraits.growthTicks(), fatherTraits.weight(), litter.get(), PregnancyCare.NONE, father.getUniqueID(),
                    SkippedTime.UNSEEN, breeder, SizeRanges.rangeOf(fatherTraits, Species.id(father))));
            BarnyardAdvancements.conceived(mother, breeder);
        }
        if (finish) {
            finishMating(self, partner);
        }
        return true;
    }

    // As vanilla's mating ends: the player who bred them is credited, both rest, and XP drops.
    private static void finishMating(EntityAnimal self, EntityAnimal partner) {
        EntityPlayerMP player = self.getLoveCause() != null ? self.getLoveCause() : partner.getLoveCause();
        if (player != null) {
            player.addStat(StatList.ANIMALS_BRED);
            CriteriaTriggers.BRED_ANIMALS.trigger(player, self, partner, null);
        }
        rest(self, partner);
        self.world.setEntityState(self, (byte) 18);
        if (self.world.getGameRules().getBoolean("doMobLoot")) {
            self.world.spawnEntity(new EntityXPOrb(self.world, self.posX, self.posY, self.posZ, self.getRNG().nextInt(7) + 1));
        }
    }

    // Vanilla's rest after breeding, mirrored into the synced traits.
    private static void rest(EntityAnimal self, EntityAnimal partner) {
        self.setGrowingAge(Courtship.restAfterMating(self, REST_TICKS));
        partner.setGrowingAge(Courtship.restAfterMating(partner, REST_TICKS));
        self.resetInLove();
        partner.resetInLove();
        BreedingStatus.resting(self);
        BreedingStatus.resting(partner);
    }

    private static void giveBirth(EntityAnimal mother, Pregnancy pregnancy) {
        int count = Math.max(1, pregnancy.litterSize());
        String bornSpecies = null;
        int youngestGrowth = 0;
        List<EntityAnimal> young = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            try {
                EntityAgeable baby = Litter.deliver(mother, pregnancy.litter(), i).orElse(null);
                if (baby == null) {
                    Constants.LOG.warn("Skipped a {} birth because no offspring was created", Species.id(mother));
                    continue;
                }
                baby.setGrowingAge(-24000);
                baby.setLocationAndAngles(mother.posX, mother.posY, mother.posZ, 0.0F, 0.0F);
                if (baby instanceof EntityAnimal) {
                    int growth = rememberParents(mother, (EntityAnimal) baby, pregnancy);
                    baby.setGrowingAge(-growth);
                    youngestGrowth = Math.max(youngestGrowth, growth);
                }
                if (mother.world.spawnEntity(baby) && baby instanceof EntityAnimal) {
                    young.add((EntityAnimal) baby);
                }
                if (bornSpecies == null) {
                    ResourceLocation key = EntityList.getKey(baby);
                    bornSpecies = key == null ? Species.id(mother) : key.toString();
                }
            } catch (RuntimeException exception) {
                Constants.LOG.warn("Failed to birth a {} offspring", Species.id(mother), exception);
            }
        }
        for (EntityAnimal baby : young) {
            SeasonChill.born(baby, new BlockPos(baby), true);
        }
        HerdBooks.born(mother.world, mother.getUniqueID(), young);
        BarnyardAdvancements.born(mother, young, pregnancy.breederId());
        for (EntityAnimal baby : young) {
            BarnyardAdvancements.twoByTwo(mother.world.getMinecraftServer(), pregnancy.breederId(), mother, baby);
        }
        if (bornSpecies != null) {
            String species = bornSpecies;
            long now = mother.world.getTotalWorldTime();
            BarnyardConfig config = BarnyardConfig.current();
            long youngUntil = now + youngestGrowth;
            // A birth starts the milk, and it keeps flowing while the young are babies.
            AnimalStore.get(mother).ifPresent(traits -> {
                double fertility = FertilityRules.current(traits.get(BREEDING), traits.bornTick(), config.ageFor(Species.id(mother)), now,
                        SeasonFactors.fertilityRecoveryFactor(traits), config.tuning());
                AnimalStore.set(mother, MilkActions.inMilkAfterBirth(traits.with(BREEDING, traits.get(BREEDING).gaveBirth(now, species)
                        .withFertility(FertilityRules.afterBirth(fertility, config.tuning()), now)), now, youngUntil));
            });
        }
        mother.world.setEntityState(mother, (byte) 18);
    }

    // The young one's traits from both parents, saved on it before it joins the world. Returns its growth time.
    private static int rememberParents(EntityAnimal mother, EntityAnimal child, Pregnancy pregnancy) {
        BarnyardConfig config = BarnyardConfig.current();
        SizeSettings size = config.sizeFor(Species.id(mother));
        AnimalTraits motherTraits = AnimalStore.get(mother).orElse(null);
        double motherScale = motherTraits == null ? size.smallest() : motherTraits.scale();
        int motherGrowth = motherTraits == null ? Growth.wild() : motherTraits.growthTicks();
        double motherWeight = motherTraits == null ? 0.5 : motherTraits.weight();
        double nutrition = Jdk.clamp(pregnancy.motherFamiliarity() + pregnancy.care().nutritionBonus(), 0.0, 1.0);
        // The father's scale is moved from the range it was set in at conception to his species' range now.
        double fatherScale = SizeRanges.rescale(Sex.MALE, pregnancy.fatherScale(),
                SizeRanges.orCurrent(pregnancy.fatherSizeRange(), pregnancy.fatherSpecies()), config.sizeFor(pregnancy.fatherSpecies()));
        Sex sex = SexRoll.roll(child.getRNG().nextDouble(), config.femaleRatio());
        AnimalTraits traits = OffspringRules.traits(
                sex,
                size,
                new Parent(motherScale, motherGrowth, motherWeight),
                new Parent(fatherScale, pregnancy.fatherGrowthTicks(), pregnancy.fatherWeight()),
                nutrition,
                child.getRNG()::nextDouble,
                mother.world.getTotalWorldTime(),
                new Lineage(mother.getUniqueID(), pregnancy.fatherId())
        ).with(CARE, Familiarity.newborn(nutrition));
        // Rolled in the mother's range; a young one of another kind (a mule) is saved in its own.
        traits = SizeRanges.settled(traits, config.sizeFor(Species.id(child)));
        AnimalStore.set(child, traits);
        return traits.growthTicks();
    }
}
