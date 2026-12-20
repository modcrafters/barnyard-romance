package net.modcrafters.minecraft.barnyardromance.milk;

import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.text.ITextComponent;
import net.minecraftforge.oredict.OreDictionary;
import net.modcrafters.minecraft.barnyardromance.advancement.BarnyardAdvancements;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.api.SizeClass;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.SizeClasses;
import net.modcrafters.minecraft.barnyardromance.core.animal.SizeRanges;
import net.modcrafters.minecraft.barnyardromance.core.animal.Species;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.config.MilkEntry;
import net.modcrafters.minecraft.barnyardromance.core.config.MilkSettings;
import net.modcrafters.minecraft.barnyardromance.core.config.Tuning;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.core.data.Tracked;
import net.modcrafters.minecraft.barnyardromance.familiarity.Familiarity;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityActions;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityCare;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityState;
import net.modcrafters.minecraft.barnyardromance.familiarity.Refusal;
import net.modcrafters.minecraft.barnyardromance.familiarity.api.Refusable;
import net.modcrafters.minecraft.barnyardromance.food.FoodData;
import net.modcrafters.minecraft.barnyardromance.food.ItemMatch;
import net.modcrafters.minecraft.barnyardromance.food.api.Feed;
import net.modcrafters.minecraft.barnyardromance.milk.api.MilkStatus;
import net.modcrafters.minecraft.barnyardromance.pail.PailMilking;
import net.modcrafters.minecraft.barnyardromance.seasons.SeasonFactors;
import net.modcrafters.minecraft.hearthlib.text.Text;
import net.modcrafters.minecraft.hearthlib.text.TextComponents;
import net.modcrafters.minecraft.hearthlib.util.GameDay;
import net.modcrafters.minecraft.hearthlib.world.WorldClock;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;
import static net.modcrafters.minecraft.barnyardromance.milk.MilkSlices.LACTATION;
import static net.modcrafters.minecraft.barnyardromance.pregnancy.PregnancySlices.BREEDING;

// Milking tracked animals the species' milk list names (built in on 1.12.2: cows, mooshrooms and sheep), as on the
// newer versions: only mothers in milk, a few times a day by size, by the rules in core (MilkRules, Lactation). The
// methods answer whether they took the click; one that didn't leaves it to vanilla.
public final class MilkActions {
    private MilkActions() {
    }

    // What milking gives, and the sound it makes.
    private static final String BUCKET = "minecraft:bucket";

    public static final class Milk {
        private final Item result;
        private final SoundEvent sound;

        Milk(Item result, SoundEvent sound) {
            this.result = result;
            this.sound = sound;
        }

        public Item result() {
            return result;
        }

        public SoundEvent sound() {
            return sound;
        }
    }

    // What the held item milks the animal into: the item has to be one of the species' milking items and the entry's
    // result has to exist. An entry naming the item beats one naming a tag it's in, wherever each is in the list, and
    // for a pail, last, comes the empty bucket's, so every species milked with a bucket fills a pail with the same milk.
    public static Optional<Milk> milkFor(EntityAnimal animal, ItemStack held) {
        MilkSettings settings = BarnyardConfig.current().milkFor(Species.id(animal));
        if (settings.entries().isEmpty() || held.isEmpty()) {
            return Optional.empty();
        }
        int ways = PailMilking.isPail(held) ? 3 : 2;
        for (int way = 0; way < ways; way++) {
            for (MilkEntry entry : settings.entries()) {
                if (names(way, entry, held)) {
                    Optional<Milk> milk = resolve(entry);
                    if (milk.isPresent()) {
                        return milk;
                    }
                }
            }
        }
        return Optional.empty();
    }

    // Whether the entry names the held item the way-th way: by its id, by a tag it's in, or as the empty bucket.
    private static boolean names(int way, MilkEntry entry, ItemStack held) {
        if (way == 0) {
            return entry.bucket().equals(id(held));
        }
        return way == 1 ? inTag(entry.bucket(), held) : entry.bucket().equals(BUCKET);
    }

    // Whether any of the species' milk entries resolves: the animal is a milk animal, whatever it's milked with.
    public static boolean givesMilk(EntityAnimal animal) {
        for (MilkEntry entry : BarnyardConfig.current().milkFor(Species.id(animal)).entries()) {
            if (resolve(entry).isPresent()) {
                return true;
            }
        }
        return false;
    }

    // A tracked animal with a milk list that doesn't have this item, though the item milks something somewhere: the
    // list replaced the built-in one, so the item does nothing, and vanilla's milking mustn't answer.
    public static boolean blocksMilkingItem(EntityAnimal animal, ItemStack held) {
        if (held.isEmpty() || !Tracked.traits(animal).isPresent()) {
            return false;
        }
        BarnyardConfig config = BarnyardConfig.current();
        // A bowl on a stew animal is the stew's, even when a pack milks some other species with a bowl.
        if (held.getItem() == Items.BOWL && givesStew(animal)) {
            return false;
        }
        MilkSettings settings = config.milkFor(Species.id(animal));
        // A list from the config counts even when empty: it says the species gives no milk, with anything.
        if (settings.entries().isEmpty() && !settings.fromConfig() || !isMilkingItem(config.milkingItems(), held)) {
            return false;
        }
        // A pail only ever fills from an entry that resolves: one that names it but gives this animal nothing leaves
        // it doing nothing too, rather than passing the click on to the pail's own use.
        if (PailMilking.isPail(held)) {
            return !milkFor(animal, held).isPresent();
        }
        for (MilkEntry entry : settings.entries()) {
            if (entry.bucket().equals(id(held)) || inTag(entry.bucket(), held)) {
                return false;
            }
        }
        return true;
    }

    // Whether the held item milks some species: milkingItems names its id, or a #tag it's in. A pail milks wherever the
    // empty bucket does.
    static boolean isMilkingItem(Set<String> items, ItemStack held) {
        if (items.contains(id(held)) || PailMilking.isPail(held) && items.contains(BUCKET)) {
            return true;
        }
        for (String item : items) {
            if (inTag(item, held)) {
                return true;
            }
        }
        return false;
    }

    // Whether a bowl held out to this animal gives stew: the species' stew setting (built in: the mooshroom).
    public static boolean givesStew(EntityAnimal animal) {
        return BarnyardConfig.current().stewFor(Species.id(animal));
    }

    // A milk list's #tag is one of the tag table's (tags.json).
    private static boolean inTag(String bucket, ItemStack held) {
        if (!bucket.startsWith(MilkEntry.TAG_PREFIX) || held.isEmpty()) {
            return false;
        }
        List<String> ores = new ArrayList<>();
        for (int ore : OreDictionary.getOreIDs(held)) {
            ores.add(OreDictionary.getOreName(ore));
        }
        return FoodData.sources().tags().matches(ItemMatch.id(bucket.substring(MilkEntry.TAG_PREFIX.length())), id(held), held.getMetadata(), ores);
    }

    private static String id(ItemStack stack) {
        ResourceLocation name = stack.getItem().getRegistryName();
        return name == null ? "" : name.toString();
    }

    private static Optional<Milk> resolve(MilkEntry entry) {
        Item item = Item.getByNameOrId(entry.result());
        if (item == null || item == Items.AIR) {
            return Optional.empty();
        }
        return Optional.of(new Milk(item, sound(entry)));
    }

    // The entry's own sound if it names one, else the cow's.
    private static SoundEvent sound(MilkEntry entry) {
        if (entry.sound() != null) {
            SoundEvent sound = SoundEvent.REGISTRY.getObject(new ResourceLocation(entry.sound()));
            if (sound != null) {
                return sound;
            }
        }
        return SoundEvents.ENTITY_COW_MILK;
    }

    // A bucket (or another of the species' milking items) on a grown animal. False leaves it to vanilla: not a milking
    // item, a baby, or an untracked animal. Unfamiliar animals were turned away before (FamiliarityActions).
    public static boolean milk(EntityAnimal animal, EntityPlayer player, EnumHand hand) {
        try {
            return tryMilk(animal, player, hand);
        } catch (RuntimeException exception) {
            Constants.LOG.error("Failed to milk a {}, leaving it to vanilla", Species.id(animal), exception);
            return false;
        }
    }

    private static boolean tryMilk(EntityAnimal animal, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (animal.isChild()) {
            return false;
        }
        Optional<Milk> milk = milkFor(animal, stack);
        if (!milk.isPresent()) {
            // The species' list has no use for this item, so nothing happens: no vanilla milking, no message.
            return blocksMilkingItem(animal, stack);
        }
        Optional<AnimalTraits> tracked = Tracked.traits(animal);
        if (!tracked.isPresent()) {
            return false;
        }
        boolean remote = animal.world.isRemote;
        boolean pail = PailMilking.isPail(stack);
        // A pail that can't take this milk, being full or holding another, is turned away before any rule runs, so the
        // animal keeps her milking, her familiarity and her chance to refuse.
        if (pail && !PailMilking.fits(stack, milk.get().result())) {
            if (!remote) {
                Optional<ITextComponent> refusal = PailMilking.refusal(stack, milk.get().result());
                if (refusal.isPresent()) {
                    player.sendStatusMessage(refusal.get(), true);
                }
            }
            return true;
        }
        AnimalTraits traits = remote ? tracked.get() : FamiliarityCare.settle(animal).orElse(tracked.get());
        Tuning tuning = BarnyardConfig.current().tuning();
        long now = animal.world.getTotalWorldTime();
        long clock = WorldClock.overworld(animal.world);
        long today = GameDay.of(clock);
        FamiliarityState care = traits.get(CARE);
        // Whether she went hungry yesterday isn't known until her days are settled, which for one in a feeding
        // block's herd may take a few ticks; until then the bucket does nothing.
        if (!remote && care.hunger().settledDay() < today) {
            return true;
        }
        int basePerDay = MilkRules.perDay(sizeClass(animal, traits), tuning);
        int perDay = perDay(animal, sizeClass(animal, traits), clock);
        MilkRules.Check check = MilkRules.check(traits.sex(), traits.get(LACTATION), now, clock, tuning,
                care.hunger().hungryYesterday(today), basePerDay, perDay);
        if (check != MilkRules.Check.OK) {
            tell(animal, player, MilkRules.text(check));
            return true;
        }
        if (care.refusals().refused(Refusable.MILKING, today)) {
            tell(animal, player, MilkRules.REFUSED_TODAY_TEXT);
            return true;
        }
        if (remote) {
            return true;
        }
        // Only once every other reason has passed, so a refusal never covers up a dry or already milked cow.
        if (Refusal.refuses(care.familiarity(), animal.getRNG().nextDouble(), tuning)) {
            refuseMilking(animal, player);
            return true;
        }
        // A pail fills where it is, in either hand and in creative mode too, where a bucket would stay as it is and a
        // new milk bucket be handed over.
        if (pail) {
            PailMilking.fill(stack, milk.get().result());
        } else {
            give(player, hand, stack, new ItemStack(milk.get().result()));
        }
        animal.world.playSound(null, animal.posX, animal.posY, animal.posZ, milk.get().sound(), SoundCategory.PLAYERS, 1.0F, 1.0F);
        AnimalStore.set(animal, traits.with(LACTATION, traits.get(LACTATION).milked(now, clock, tuning.milkKeepsFlowingTicks())));
        FamiliarityCare.spend(animal, tuning.familiarityMilkingCost());
        BarnyardAdvancements.milked(animal, player);
        return true;
    }

    // Swaps one of the held stack for the result, as filling a bucket does. In creative mode the hand keeps its item
    // and the result is handed over unless the player already has one.
    static void give(EntityPlayer player, EnumHand hand, ItemStack held, ItemStack result) {
        if (player.capabilities.isCreativeMode) {
            if (!player.inventory.hasItemStack(result)) {
                player.inventory.addItemStackToInventory(result);
            }
            return;
        }
        held.shrink(1);
        if (held.isEmpty()) {
            player.setHeldItem(hand, result);
        } else if (!player.inventory.addItemStackToInventory(result)) {
            player.dropItem(result, false);
        }
    }

    // Dairy Mash starts a dry, familiar female's milk. Like the other superfoods it skips the once-a-day feed, and it
    // counts as her meal for the day. The bowl comes back.
    public static boolean startMilk(EntityAnimal animal, EntityPlayer player, EnumHand hand, Feed.Eaten eaten) {
        if (animal.world.isRemote) {
            return true;
        }
        Optional<AnimalTraits> tracked = Tracked.traits(animal);
        if (!tracked.isPresent()) {
            return false;
        }
        ItemStack stack = player.getHeldItem(hand);
        AnimalTraits traits = tracked.get();
        Tuning tuning = BarnyardConfig.current().tuning();
        long now = animal.world.getTotalWorldTime();
        MilkRules.Start start = MilkRules.start(traits.sex(), animal.isChild(), givesMilk(animal),
                traits.get(LACTATION).hasMilk(now, tuning.milkKeepsFlowingTicks()), Familiarity.ready(traits.get(CARE).familiarity()));
        if (start != MilkRules.Start.OK) {
            tell(animal, player, MilkRules.text(start));
            return true;
        }
        float heal = FoodData.heals(animal, stack, eaten);
        give(player, hand, stack, new ItemStack(Items.BOWL));
        AnimalStore.set(animal, traits.with(LACTATION, traits.get(LACTATION).started(now, tuning.milkKeepsFlowingTicks())));
        if (animal.getHealth() < animal.getMaxHealth() && heal > 0.0F) {
            animal.heal(heal);
        }
        animal.playSound(SoundEvents.ENTITY_GENERIC_EAT, 1.0F, 1.0F);
        FamiliarityCare.markEaten(animal);
        return true;
    }

    // An ordinary food with startsMilk (a pack's) starts a dry, familiar female's milk when she eats it, and says
    // nothing when it can't: it was a meal either way.
    public static void startMilkWithMeal(EntityAnimal animal) {
        Optional<AnimalTraits> tracked = Tracked.traits(animal);
        if (!tracked.isPresent() || animal.world.isRemote) {
            return;
        }
        AnimalTraits traits = tracked.get();
        Tuning tuning = BarnyardConfig.current().tuning();
        long now = animal.world.getTotalWorldTime();
        MilkRules.Start start = MilkRules.start(traits.sex(), animal.isChild(), givesMilk(animal),
                traits.get(LACTATION).hasMilk(now, tuning.milkKeepsFlowingTicks()), Familiarity.ready(traits.get(CARE).familiarity()));
        if (start == MilkRules.Start.OK) {
            AnimalStore.set(animal, traits.with(LACTATION, traits.get(LACTATION).started(now, tuning.milkKeepsFlowingTicks())));
        }
    }

    // A birth starts the mother's milk, and it keeps flowing while her young are babies.
    public static AnimalTraits inMilkAfterBirth(AnimalTraits mother, long now, long youngUntil) {
        return mother.with(LACTATION, mother.get(LACTATION).afterBirth(now, youngUntil, BarnyardConfig.current().tuning().lactationTicks()));
    }

    // A wild female, or a mother whose birth came before milk was kept, gets her milk on her first join
    // (MilkRules.firstJoin).
    public static void onJoin(EntityAnimal animal) {
        Optional<AnimalTraits> tracked = Tracked.traits(animal);
        if (!tracked.isPresent() || tracked.get().get(LACTATION).graceGiven()) {
            return;
        }
        AnimalTraits traits = tracked.get();
        Lactation lactation = MilkRules.firstJoin(traits.sex(), animal.isChild(), traits.get(BREEDING).lastBirthTick(),
                traits.get(LACTATION), animal.world.getTotalWorldTime(), BarnyardConfig.current().tuning());
        AnimalStore.set(animal, traits.with(LACTATION, lactation));
    }

    // A loaded female's milk for her card and the herd book.
    public static Optional<MilkStatus> status(EntityAnimal animal, AnimalTraits traits, long now, long clock) {
        if (traits.sex() != Sex.FEMALE || !givesMilk(animal)) {
            return Optional.empty();
        }
        return status(traits, now, clock, perDay(animal, sizeClass(animal, traits), clock));
    }

    // Her milkings today: her size's, by the season and a chill.
    private static int perDay(EntityAnimal animal, SizeClass size, long clock) {
        return MilkRules.perDay(size, BarnyardConfig.current().tuning(), SeasonFactors.milkFactor(animal), SeasonFactors.dailyRoll(animal, GameDay.of(clock)));
    }

    // The same for a female whose species gives milk, from her traits alone (the herd book's records).
    public static Optional<MilkStatus> status(AnimalTraits traits, SizeClass size, long now, long clock) {
        return status(traits, now, clock, MilkRules.perDay(size, BarnyardConfig.current().tuning()));
    }

    private static Optional<MilkStatus> status(AnimalTraits traits, long now, long clock, int perDay) {
        Tuning tuning = BarnyardConfig.current().tuning();
        boolean hungry = traits.get(CARE).hunger().hungryYesterday(GameDay.of(clock));
        return MilkRules.status(traits.get(LACTATION), now, clock, tuning, hungry, perDay);
    }

    // A refused milking gives nothing and costs no familiarity, but the animal's milking is over until midnight. A
    // stew animal's stew counts as milking.
    public static void refuseMilking(EntityAnimal animal, @Nullable EntityPlayer player) {
        long today = GameDay.of(WorldClock.overworld(animal.world));
        Tracked.traits(animal).ifPresent(traits -> {
            FamiliarityState care = traits.get(CARE);
            AnimalStore.set(animal, traits.with(CARE, care.withRefusals(care.refusals().with(Refusable.MILKING, today))));
        });
        if (player != null) {
            tell(animal, player, MilkRules.REFUSED_TEXT);
        }
        FamiliarityActions.refusalCue(animal);
    }

    // A bowl held out to an animal that gives stew. False lets the stew come, which then costs as milking does;
    // unfamiliar animals were turned away before.
    public static boolean refusesStew(EntityAnimal animal, EntityPlayer player) {
        Optional<AnimalTraits> tracked = Tracked.traits(animal);
        if (!tracked.isPresent() || animal.isChild()) {
            return false;
        }
        AnimalTraits traits = animal.world.isRemote ? tracked.get() : FamiliarityCare.settle(animal).orElse(tracked.get());
        long today = GameDay.of(WorldClock.overworld(animal.world));
        FamiliarityState care = traits.get(CARE);
        if (care.refusals().refused(Refusable.MILKING, today)) {
            tell(animal, player, MilkRules.REFUSED_TODAY_TEXT);
            return true;
        }
        if (animal.world.isRemote) {
            return false;
        }
        Tuning tuning = BarnyardConfig.current().tuning();
        if (Familiarity.ready(care.familiarity()) && Refusal.refuses(care.familiarity(), animal.getRNG().nextDouble(), tuning)) {
            refuseMilking(animal, player);
            return true;
        }
        // Vanilla gives no stew in creative mode, so nothing is spent there.
        if (!player.capabilities.isCreativeMode) {
            FamiliarityCare.spend(animal, tuning.familiarityMilkingCost());
        }
        return false;
    }

    static SizeClass sizeClass(EntityAnimal animal, AnimalTraits traits) {
        return SizeClasses.of(traits.sex(), traits.scale(), SizeRanges.rangeOf(traits, Species.id(animal)));
    }

    private static void tell(EntityAnimal animal, EntityPlayer player, Text text) {
        if (!animal.world.isRemote) {
            player.sendStatusMessage(TextComponents.of(text), true);
        }
    }
}
