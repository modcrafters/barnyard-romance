package net.modcrafters.minecraft.barnyardromance.familiarity;

import net.modcrafters.minecraft.barnyardromance.seasons.api.SeasonsApi;
import net.modcrafters.minecraft.barnyardromance.api.BarnyardEvents;
import net.modcrafters.minecraft.barnyardromance.api.event.FamiliarityChange;
import net.modcrafters.minecraft.barnyardromance.api.event.Taming;

import net.modcrafters.minecraft.barnyardromance.core.event.AnimalEvent;
import net.modcrafters.minecraft.barnyardromance.core.event.Events;
import net.modcrafters.minecraft.barnyardromance.vigour.api.VigourApi;
import net.modcrafters.minecraft.hearthlib.text.TextComponents;
import net.modcrafters.minecraft.hearthlib.text.Text;
import net.modcrafters.minecraft.barnyardromance.core.compat.VersionCompat;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.age.AgeController;
import net.modcrafters.minecraft.barnyardromance.core.FeaturesRepository;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.food.api.Feed;
import net.modcrafters.minecraft.barnyardromance.food.api.FoodApi;
import net.modcrafters.minecraft.barnyardromance.milk.api.MilkApi;
import net.modcrafters.minecraft.barnyardromance.mixin.OcelotAccessor;
import net.modcrafters.minecraft.barnyardromance.core.platform.Services;
import net.modcrafters.minecraft.barnyardromance.pregnancy.api.PregnancyApi;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalSex;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Tracked;
import net.modcrafters.minecraft.barnyardromance.eggs.api.EggsApi;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Shearable;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.animal.feline.Ocelot;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;

public final class FamiliarityActions {
    public static final Text TOO_SHY = Text.of("message.barnyard_romance.too_shy");
    public static final Text WONT_EAT = Text.of("message.barnyard_romance.wont_eat");
    public static final Text WANTS_MEAT = Text.of("message.barnyard_romance.wants_meat");
    public static final Text WANTS_DAILY_FEED = Text.of("message.barnyard_romance.wants_daily_feed");
    public static final Text NOT_FAMILIAR = Text.of("message.barnyard_romance.not_familiar");

    private FamiliarityActions() {
    }

    public static InteractionResult interact(Animal animal, Player player, InteractionHand hand) {
        try {
            return feed(animal, player, hand);
        } catch (RuntimeException exception) {
            Constants.LOG.error("Failed to feed a {}, leaving it to vanilla", AnimalSex.speciesId(animal), exception);
            return null;
        }
    }

    private static InteractionResult feed(Animal animal, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.isEmpty()) {
            return null;
        }
        Optional<AnimalTraits> traits = Tracked.traits(animal);
        if (traits.isEmpty()) {
            return null;
        }
        Feed feed = FeaturesRepository.get(FoodApi.class).offered(animal, stack);
        if (feed instanceof Feed.Refused) {
            if (!animal.level().isClientSide()) {
                player.sendSystemMessage(TextComponents.of(WONT_EAT));
            }
            return InteractionResult.CONSUME;
        }
        if (!(feed instanceof Feed.Eaten eaten)) {
            return null;
        }
        if (eaten.superfood()) {
            if (eaten.effects().warms()) {
                return FeaturesRepository.get(SeasonsApi.class).feedTonic(animal, player, stack);
            }
            if (eaten.effects().startsMilk()) {
                return FeaturesRepository.get(MilkApi.class).startMilk(animal, player, hand, eaten);
            }
            return eaten.effects().vigour() > 0.0
                    ? FeaturesRepository.get(VigourApi.class).feedMash(animal, player, stack, eaten)
                    : FeaturesRepository.get(PregnancyApi.class).feedMother(animal, player, stack, eaten);
        }
        // Hungry days are taken off first, so the animal is fed as it is today.
        AnimalTraits current = FamiliarityCare.settle(animal).orElse(traits.get());
        long now = animal.level().getOverworldClockTime();
        boolean familiar = Familiarity.ready(current.get(CARE).familiarity());
        boolean hurt = animal.getHealth() < animal.getMaxHealth();
        Familiarity.Response response = Familiarity.respond(true, current.get(CARE).lastFedTick(), now);
        Familiarity.Click click = Familiarity.click(player.isShiftKeyDown(), familiar, response, hurt);
        if (click == Familiarity.Click.SCARE) {
            if (!animal.level().isClientSide()) {
                player.sendSystemMessage(TextComponents.of(TOO_SHY));
                scare(animal, player);
            }
            return InteractionResult.CONSUME;
        }
        if (click == Familiarity.Click.WAIT) {
            if (!animal.level().isClientSide()) {
                long remaining = Familiarity.ticksUntilFeed(current.get(CARE).lastFedTick(), now);
                player.sendSystemMessage(TextComponents.of(Familiarity.nextFeed(remaining)));
            }
            return InteractionResult.CONSUME;
        }
        if (animal.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        float heal = FeaturesRepository.get(FoodApi.class).heals(animal, stack, eaten);
        if (!player.hasInfiniteMaterials()) {
            stack.consume(1, player);
        }
        // Wild cats and ocelots despawn until tamed or trusting, and familiarity takes days; vanilla keeps fed ones too.
        if (animal instanceof Cat || animal instanceof Ocelot) {
            animal.setPersistenceRequired();
        }
        if (hurt && heal > 0.0F) {
            animal.heal(heal);
        }
        VersionCompat.playEatingSound(animal, stack);
        if (click == Familiarity.Click.HEAL_ONLY) {
            FamiliarityCare.markEaten(animal);
            return VersionCompat.SUCCESS_SERVER;
        }
        FeaturesRepository.get(PregnancyApi.class).feedPregnancy(animal, eaten.effects(), eaten.factor());
        double amount = eaten.effects().familiarity().orElseGet(Familiarity::gain) * eaten.factor();
        AnimalTraits fed = FamiliarityCare.raise(animal, current, Familiarity.gain(current.get(CARE).familiarity(), amount), now,
                FamiliarityChange.Reason.CARE);
        double gained = fed.get(CARE).familiarity();
        Services.DATA.set(animal, fed);
        FamiliarityCare.markEaten(animal);
        if (eaten.effects().startsMilk()) {
            FeaturesRepository.get(MilkApi.class).startMilkWithMeal(animal);
        }
        if (!familiar && Familiarity.ready(gained)) {
            Events.post(new AnimalEvent.Befriended(animal, player));
        }
        tameIfFamiliar(animal, player, gained);
        if (!animal.isBaby() && Familiarity.allowsLove(gained, FeaturesRepository.get(PregnancyApi.class).isPregnant(animal))) {
            // In winter she may refuse for the day; the meal still counts.
            if (FeaturesRepository.get(SeasonsApi.class).refusesLove(animal)) {
                refusalCue(animal);
            } else {
                animal.setInLove(player);
            }
        }
        return VersionCompat.SUCCESS_SERVER;
    }

    // Any food the animal eats draws it after a player holding it, as its vanilla food does.
    public static boolean tempts(Animal animal, ItemStack stack) {
        try {
            // The food check is a cached lookup and most held items aren't food, so it goes first.
            return FeaturesRepository.get(FoodApi.class).eats(animal, stack) && !ignoresFood(animal);
        } catch (RuntimeException exception) {
            Constants.LOG.error("Failed to check a {}'s diet", AnimalSex.speciesId(animal), exception);
            return false;
        }
    }

    // Only matters for animals that shy away from players at all. A familiar one has no reason to, and a wild one holds
    // still for someone sneaking up with its food, or feeding it could never start.
    public static boolean runsFrom(Animal animal, Player player) {
        Optional<AnimalTraits> traits = Tracked.traits(animal);
        if (traits.isEmpty()) {
            return true;
        }
        return !Familiarity.ready(traits.get().get(CARE).familiarity()) && !sneakingWithFood(animal, player);
    }

    private static boolean sneakingWithFood(Animal animal, Player player) {
        try {
            FoodApi food = FeaturesRepository.get(FoodApi.class);
            return player.isShiftKeyDown() && (food.eats(animal, player.getMainHandItem()) || food.eats(animal, player.getOffhandItem()));
        } catch (RuntimeException exception) {
            Constants.LOG.error("Failed to check a {}'s diet", AnimalSex.speciesId(animal), exception);
            return false;
        }
    }

    // Horses, donkeys, mules, llamas, camels, wolves and cats only breed when tamed, so familiarity tames them.
    // Ocelots never become pets in vanilla; familiarity gives them the same trust their fish roll would.
    public static void tameIfFamiliar(Animal animal, Player player, double familiarity) {
        if (animal instanceof AbstractHorse horse && Familiarity.tames(horse.isTamed(), familiarity)) {
            if (allowsTaming(animal, player, Taming.Kind.TAME)) {
                horse.tameWithName(player);
            }
        } else if ((animal instanceof Wolf || animal instanceof Cat) && animal instanceof TamableAnimal pet
                && Familiarity.tames(pet.isTame(), familiarity)) {
            if (!allowsTaming(animal, player, Taming.Kind.TAME)) {
                return;
            }
            pet.tame(player);
            pet.getNavigation().stop();
            pet.setTarget(null);
            pet.setOrderedToSit(true);
            pet.level().broadcastEntityEvent(pet, (byte) 7);
        } else if (animal instanceof TamableAnimal pet && BarnyardConfig.current().tamesThroughFamiliarity(AnimalSex.speciesId(animal))
                && Familiarity.tames(pet.isTame(), familiarity)) {
            if (!allowsTaming(animal, player, Taming.Kind.TAME)) {
                return;
            }
            // Naturalist tames these while feeding them, which the mod's feeding runs ahead of.
            pet.tame(player);
            pet.level().broadcastEntityEvent(pet, (byte) 7);
        } else if (animal instanceof Ocelot ocelot && ocelot instanceof OcelotAccessor trust
                && Familiarity.tames(trust.barnyardromance$isTrusting(), familiarity)) {
            if (!allowsTaming(animal, player, Taming.Kind.TRUST)) {
                return;
            }
            trust.barnyardromance$setTrusting(true);
            ocelot.level().broadcastEntityEvent(ocelot, (byte) 41);
        }
    }

    // Bones would tame a wolf behind familiarity's back, so a tracked wild wolf turns them down.
    // Other mods may stop a familiarity taming; the animal then tries again at its next meal.
    private static boolean allowsTaming(Animal animal, Player player, Taming.Kind kind) {
        return animal.level().isClientSide() || !BarnyardEvents.TAMING.post(new Taming(animal, player, kind)).isCancelled();
    }

    // Their mod's taming food would tame these behind familiarity's back: bones for a wild wolf, and for the species
    // that SpeciesPresets gives a taming food tag (Untitled Duck Mod's birds) an item from it.
    public static InteractionResult blocksVanillaTaming(Animal animal, Player player, ItemStack stack) {
        if (!(animal instanceof TamableAnimal pet) || pet.isTame() || Tracked.traits(animal).isEmpty()) {
            return null;
        }
        Text message;
        if (animal instanceof Wolf && stack.is(Items.BONE)) {
            message = WANTS_MEAT;
        } else if (isTamingFood(animal, stack)) {
            message = WANTS_DAILY_FEED;
        } else {
            return null;
        }
        if (!animal.level().isClientSide()) {
            VersionCompat.sendOverlay(player, TextComponents.of(message));
        }
        return InteractionResult.CONSUME;
    }

    private static boolean isTamingFood(Animal animal, ItemStack stack) {
        return BarnyardConfig.current().tamingFoodTag(AnimalSex.speciesId(animal))
                .filter(tag -> stack.is(TagKey.create(Registries.ITEM, Identifier.parse(tag))))
                .isPresent();
    }

    private static void scare(Animal animal, Player player) {
        Vec3 away = animal.position().subtract(player.position());
        if (away.horizontalDistanceSqr() < 1.0E-4) {
            away = new Vec3(1.0, 0.0, 0.0);
        }
        away = new Vec3(away.x, 0.0, away.z).normalize().scale(6.0);
        animal.getNavigation().stop();
        animal.getNavigation().moveTo(animal.getX() + away.x, animal.getY(), animal.getZ() + away.z, 1.4);
        animal.playAmbientSound();
    }

    public static boolean ignoresFood(Animal animal) {
        Optional<AnimalTraits> traits = Tracked.traits(animal);
        if (traits.isEmpty()) {
            return false;
        }
        AnimalTraits current = traits.get();
        return !Familiarity.interested(
                true,
                current.get(CARE).lastFedTick(),
                animal.level().getOverworldClockTime(),
                Familiarity.ready(current.get(CARE).familiarity()),
                animal.getHealth() < animal.getMaxHealth()
        );
    }

    public static boolean allowsLove(Animal animal) {
        Optional<AnimalTraits> traits = Tracked.traits(animal);
        if (traits.isEmpty()) {
            return true;
        }
        // Egg layers never breed by love: hens lay, and a rooster nearby makes the eggs fertile.
        if (FeaturesRepository.get(EggsApi.class).laysEggs(animal)) {
            return false;
        }
        // Only females fall in love; Courtship chooses the male (see Courtship).
        if (traits.get().sex() == Sex.MALE) {
            return false;
        }
        return Familiarity.allowsLove(traits.get().get(CARE).familiarity(), FeaturesRepository.get(PregnancyApi.class).isPregnant(animal))
                && AgeController.allowsLove(animal);
    }

    // Milk, wool and stew wait for familiarity; the player is told why.
    public static InteractionResult refusesProduct(Animal animal, Player player, ItemStack stack) {
        if (!deniesProduct(animal, stack)) {
            return null;
        }
        if (!animal.level().isClientSide()) {
            VersionCompat.sendOverlay(player, TextComponents.of(NOT_FAMILIAR));
        }
        return InteractionResult.FAIL;
    }

    public static boolean deniesProduct(Animal animal, ItemStack stack) {
        if (!isProduct(animal, stack)) {
            return false;
        }
        // A species switched off for shearing has its shears left to vanilla.
        if (stack.getItem() instanceof ShearsItem && animal instanceof Shearable
                && !BarnyardConfig.current().shearingFor(AnimalSex.speciesId(animal))) {
            return false;
        }
        return denies(animal);
    }

    // An animal refusing to be milked or sheared makes its noise and looks cross, so the player sees why.
    public static void refusalCue(Animal animal) {
        if (!(animal.level() instanceof ServerLevel level)) {
            return;
        }
        animal.playAmbientSound();
        level.sendParticles(ParticleTypes.ANGRY_VILLAGER, animal.getX(), animal.getEyeY() + 0.3, animal.getZ(), 5, 0.3, 0.2, 0.3, 0.0);
    }

    public static boolean denies(Animal animal) {
        Optional<AnimalTraits> traits = Tracked.traits(animal);
        if (traits.isEmpty()) {
            return false;
        }
        return ProductGate.blocked(true, true, traits.get().get(CARE).familiarity());
    }

    private static boolean isProduct(Animal animal, ItemStack stack) {
        if (animal.isBaby()) {
            return false;
        }
        if (stack.getItem() instanceof ShearsItem && animal instanceof Shearable) {
            return true;
        }
        if (stack.is(Items.BOWL) && FeaturesRepository.get(MilkApi.class).givesStew(animal)) {
            return true;
        }
        return FeaturesRepository.get(MilkApi.class).milksWith(animal, stack);
    }
}
