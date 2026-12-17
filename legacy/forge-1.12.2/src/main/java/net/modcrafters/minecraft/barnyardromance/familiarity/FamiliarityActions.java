package net.modcrafters.minecraft.barnyardromance.familiarity;

import net.minecraft.entity.passive.AbstractHorse;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityMooshroom;
import net.minecraft.entity.passive.EntityOcelot;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemShears;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.IShearable;
import net.minecraftforge.event.ForgeEventFactory;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.age.AgeController;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Species;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.config.Tuning;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.core.data.Tracked;
import net.modcrafters.minecraft.barnyardromance.familiarity.api.Refusable;
import net.modcrafters.minecraft.barnyardromance.food.FoodData;
import net.modcrafters.minecraft.barnyardromance.food.api.Feed;
import net.modcrafters.minecraft.barnyardromance.pregnancy.PregnancyCareActions;
import net.modcrafters.minecraft.barnyardromance.rivalry.Courtship;
import net.modcrafters.minecraft.hearthlib.text.Text;
import net.modcrafters.minecraft.hearthlib.text.TextComponents;
import net.modcrafters.minecraft.hearthlib.util.GameDay;
import net.modcrafters.minecraft.hearthlib.world.WorldClock;

import java.util.Optional;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;

// A player's right click on an animal, as FamiliarityActions does on the newer versions: feeding builds familiarity
// and heals, unfamiliar animals keep their milk and wool, familiarity tames the pets, and a grumpy pet won't sit or be
// ridden. Each method answers whether it took the click (vanilla's handling is then skipped); null means it left it.
// Both sides ask, so the client doesn't act out what the server refuses; rolls and changes happen on the server only.
public final class FamiliarityActions {
    public static final Text TOO_SHY = Text.of("message.barnyard_romance.too_shy");
    public static final Text WONT_EAT = Text.of("message.barnyard_romance.wont_eat");
    public static final Text WANTS_MEAT = Text.of("message.barnyard_romance.wants_meat");
    public static final Text NOT_FAMILIAR = Text.of("message.barnyard_romance.not_familiar");
    public static final Text REFUSED_MILK = Text.of("message.barnyard_romance.refused.milk");
    public static final Text REFUSED_SHEAR = Text.of("message.barnyard_romance.refused.shear");
    public static final Text REFUSED_TODAY = Text.of("message.barnyard_romance.refused.today");

    private FamiliarityActions() {
    }

    // The whole click, in the newer versions' order: products, vanilla taming, feeding, then a grumpy pet's orders.
    public static boolean interact(EntityAnimal animal, EntityPlayer player, EnumHand hand) {
        try {
            ItemStack stack = player.getHeldItem(hand);
            return refusesProduct(animal, player, stack)
                    || blocksVanillaTaming(animal, player, stack)
                    || feed(animal, player, hand)
                    || refusesOrders(animal, player, stack);
        } catch (RuntimeException exception) {
            Constants.LOG.error("Failed to handle a click on a {}, leaving it to vanilla", Species.id(animal), exception);
            return false;
        }
    }

    static boolean feed(EntityAnimal animal, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (stack.isEmpty()) {
            return false;
        }
        Optional<AnimalTraits> traits = Tracked.traits(animal);
        if (!traits.isPresent()) {
            return false;
        }
        Feed feed = FoodData.resolve(animal, stack);
        if (feed instanceof Feed.Refused) {
            tell(animal, player, WONT_EAT, false);
            return true;
        }
        if (!(feed instanceof Feed.Eaten)) {
            return false;
        }
        Feed.Eaten eaten = (Feed.Eaten) feed;
        if (eaten.superfood()) {
            return PregnancyCareActions.feed(animal, player, stack, eaten);
        }
        // Hungry days are taken off first, so the animal is fed as it is today.
        AnimalTraits current = FamiliarityCare.settle(animal).orElse(traits.get());
        long now = WorldClock.overworld(animal.world);
        boolean familiar = Familiarity.ready(current.get(CARE).familiarity());
        boolean hurt = animal.getHealth() < animal.getMaxHealth();
        Familiarity.Response response = Familiarity.respond(true, current.get(CARE).lastFedTick(), now);
        Familiarity.Click click = Familiarity.click(player.isSneaking(), familiar, response, hurt);
        if (click == Familiarity.Click.SCARE) {
            if (!animal.world.isRemote) {
                tell(animal, player, TOO_SHY, false);
                scare(animal, player);
            }
            return true;
        }
        if (click == Familiarity.Click.WAIT) {
            tell(animal, player, Familiarity.nextFeed(Familiarity.ticksUntilFeed(current.get(CARE).lastFedTick(), now)), false);
            return true;
        }
        if (animal.world.isRemote) {
            return true;
        }
        float heal = FoodData.heals(animal, stack, eaten);
        if (!player.capabilities.isCreativeMode) {
            stack.shrink(1);
        }
        // Wild ocelots despawn until tamed, and familiarity takes days.
        if (animal instanceof EntityOcelot) {
            animal.enablePersistence();
        }
        if (hurt && heal > 0.0F) {
            animal.heal(heal);
        }
        animal.playSound(SoundEvents.ENTITY_GENERIC_EAT, 1.0F, 1.0F);
        if (click == Familiarity.Click.HEAL_ONLY) {
            FamiliarityCare.markEaten(animal);
            return true;
        }
        PregnancyCareActions.applyIfPregnant(animal, eaten.effects(), eaten.factor());
        double amount = eaten.effects().familiarity().orElseGet(Familiarity::gain) * eaten.factor();
        AnimalTraits fed = FamiliarityCare.raise(animal, current, Familiarity.gain(current.get(CARE).familiarity(), amount), now);
        double gained = fed.get(CARE).familiarity();
        AnimalStore.set(animal, fed);
        FamiliarityCare.markEaten(animal);
        tameIfFamiliar(animal, player, gained);
        if (!animal.isChild() && allowsLove(animal)) {
            animal.setInLove(player);
            Courtship.start(animal);
        }
        return true;
    }

    // Whether the mod's rules let an animal fall in love: an untracked one always may. Egg layers never breed by love
    // (hens lay, and a rooster nearby makes the eggs fertile), only females fall in love (Courtship chooses the male),
    // and she must be familiar, not pregnant, and not young.
    public static boolean allowsLove(EntityAnimal animal) {
        Optional<AnimalTraits> traits = Tracked.traits(animal);
        if (!traits.isPresent()) {
            return true;
        }
        if (BarnyardConfig.current().eggsFor(Species.id(animal)).enabled() || traits.get().sex() == Sex.MALE) {
            return false;
        }
        return Familiarity.allowsLove(traits.get().get(CARE).familiarity(), AnimalStore.pregnancy(animal).isPresent())
                && AgeController.allowsLove(animal);
    }

    // Horses, donkeys, mules, llamas, wolves and ocelots (1.12.2's cats) only breed when tamed, so familiarity tames
    // them. Other mods may stop it through Forge's AnimalTameEvent; the animal then tries again at its next meal.
    public static void tameIfFamiliar(EntityAnimal animal, EntityPlayer player, double familiarity) {
        if (animal instanceof AbstractHorse) {
            AbstractHorse horse = (AbstractHorse) animal;
            if (Familiarity.tames(horse.isTame(), familiarity) && !ForgeEventFactory.onAnimalTame(horse, player)) {
                horse.setTamedBy(player);
                horse.world.setEntityState(horse, (byte) 7);
            }
        } else if (animal instanceof EntityWolf || animal instanceof EntityOcelot) {
            EntityTameable pet = (EntityTameable) animal;
            if (!Familiarity.tames(pet.isTamed(), familiarity) || ForgeEventFactory.onAnimalTame(pet, player)) {
                return;
            }
            pet.setTamedBy(player);
            if (pet instanceof EntityOcelot) {
                ((EntityOcelot) pet).setTameSkin(1 + pet.world.rand.nextInt(3));
            }
            pet.getNavigator().clearPath();
            pet.setAttackTarget(null);
            pet.getAISit().setSitting(true);
            pet.world.setEntityState(pet, (byte) 7);
        }
    }

    // Bones would tame a wolf behind familiarity's back, so a tracked wild wolf turns them down.
    static boolean blocksVanillaTaming(EntityAnimal animal, EntityPlayer player, ItemStack stack) {
        if (!(animal instanceof EntityWolf) || ((EntityWolf) animal).isTamed() || stack.getItem() != Items.BONE
                || !Tracked.traits(animal).isPresent()) {
            return false;
        }
        tell(animal, player, WANTS_MEAT, true);
        return true;
    }

    // Milk, wool and stew wait for familiarity, and below refusalBelow an animal sometimes won't, for the rest of the
    // day. A click let through costs the animal a little familiarity.
    static boolean refusesProduct(EntityAnimal animal, EntityPlayer player, ItemStack stack) {
        Refusable what = product(animal, stack);
        if (what == null) {
            return false;
        }
        Optional<AnimalTraits> tracked = Tracked.traits(animal);
        if (!tracked.isPresent()) {
            return false;
        }
        if (ProductGate.blocked(true, true, tracked.get().get(CARE).familiarity())) {
            tell(animal, player, NOT_FAMILIAR, true);
            return true;
        }
        AnimalTraits traits = FamiliarityCare.settle(animal).orElse(tracked.get());
        long today = GameDay.of(WorldClock.overworld(animal.world));
        if (traits.get(CARE).refusals().refused(what, today)) {
            tell(animal, player, REFUSED_TODAY, true);
            return true;
        }
        if (animal.world.isRemote) {
            return false;
        }
        Tuning tuning = BarnyardConfig.current().tuning();
        if (Refusal.refuses(traits.get(CARE).familiarity(), animal.getRNG().nextDouble(), tuning)) {
            FamiliarityState care = traits.get(CARE);
            AnimalStore.set(animal, traits.with(CARE, care.withRefusals(care.refusals().with(what, today))));
            tell(animal, player, what == Refusable.MILKING ? REFUSED_MILK : REFUSED_SHEAR, true);
            refusalCue(animal);
            return true;
        }
        FamiliarityCare.spend(animal, what == Refusable.MILKING ? tuning.familiarityMilkingCost() : tuning.familiarityShearingCost());
        return false;
    }

    // What the click would take from the animal: milk (a bucket on a cow, a bowl on a mooshroom) or a shearing (shears
    // on something with wool or the like to give now). Null for anything else, a baby, or a species whose shearing the
    // config leaves to vanilla.
    static Refusable product(EntityAnimal animal, ItemStack stack) {
        if (animal.isChild() || stack.isEmpty()) {
            return null;
        }
        if (stack.getItem() instanceof ItemShears && animal instanceof IShearable) {
            boolean ready = ((IShearable) animal).isShearable(stack, animal.world, animal.getPosition());
            return ready && BarnyardConfig.current().shearingFor(Species.id(animal)) ? Refusable.SHEARING : null;
        }
        if (stack.getItem() == Items.BUCKET && animal instanceof EntityCow
                || stack.getItem() == Items.BOWL && animal instanceof EntityMooshroom) {
            return Refusable.MILKING;
        }
        return null;
    }

    // A grumpy wolf or ocelot won't sit or stand up when its owner says so, and a grumpy horse rears up instead of
    // letting anyone on. Anything else the click would do (dyeing a collar, saddling a horse) still happens.
    static boolean refusesOrders(EntityAnimal animal, EntityPlayer player, ItemStack stack) {
        if (!FamiliarityCare.grumpy(animal)) {
            return false;
        }
        if (animal instanceof EntityWolf || animal instanceof EntityOcelot) {
            EntityTameable pet = (EntityTameable) animal;
            boolean recolours = animal instanceof EntityWolf && stack.getItem() == Items.DYE;
            if (!pet.isOwner(player) || animal.isBreedingItem(stack) || recolours) {
                return false;
            }
            if (!animal.world.isRemote) {
                Grumpy.refuse(animal, player, Grumpy.WONT_SIT);
            }
            return true;
        }
        if (animal instanceof AbstractHorse && wouldMount((AbstractHorse) animal, player, stack)) {
            if (!animal.world.isRemote) {
                ((AbstractHorse) animal).makeMad();
                Grumpy.refuse(animal, player, Grumpy.WONT_RIDE);
            }
            return true;
        }
        return false;
    }

    // Vanilla mounts a tamed, grown horse on a click that isn't a sneak, a saddle, armour or a chest.
    private static boolean wouldMount(AbstractHorse horse, EntityPlayer player, ItemStack stack) {
        if (player.isSneaking() || horse.isChild() || horse.isBeingRidden()) {
            return false;
        }
        if (stack.isEmpty()) {
            return true;
        }
        return stack.getItem() != Items.SADDLE && !horse.isArmor(stack)
                && stack.getItem() != net.minecraft.item.Item.getItemFromBlock(net.minecraft.init.Blocks.CHEST)
                && stack.getItem() != Items.NAME_TAG && stack.getItem() != Items.LEAD;
    }

    // Any food the animal eats draws it after a player holding it, as its vanilla food does.
    public static boolean tempts(EntityAnimal animal, ItemStack stack) {
        try {
            return FoodData.eats(animal, stack) && !ignoresFood(animal);
        } catch (RuntimeException exception) {
            Constants.LOG.error("Failed to check a {}'s diet", Species.id(animal), exception);
            return false;
        }
    }

    // A fed, healthy animal has no interest in food until the next feed.
    public static boolean ignoresFood(EntityAnimal animal) {
        Optional<AnimalTraits> traits = Tracked.traits(animal);
        if (!traits.isPresent()) {
            return false;
        }
        FamiliarityState care = traits.get().get(CARE);
        return !Familiarity.interested(true, care.lastFedTick(), WorldClock.overworld(animal.world), Familiarity.ready(care.familiarity()),
                animal.getHealth() < animal.getMaxHealth());
    }

    // Only matters for animals that shy away from players at all. A familiar one has no reason to, and a wild one holds
    // still for someone sneaking up with its food, or feeding it could never start.
    public static boolean runsFrom(EntityAnimal animal, EntityPlayer player) {
        Optional<AnimalTraits> traits = Tracked.traits(animal);
        if (!traits.isPresent()) {
            return true;
        }
        return !Familiarity.ready(traits.get().get(CARE).familiarity()) && !sneakingWithFood(animal, player);
    }

    private static boolean sneakingWithFood(EntityAnimal animal, EntityPlayer player) {
        try {
            return player.isSneaking() && (FoodData.eats(animal, player.getHeldItemMainhand()) || FoodData.eats(animal, player.getHeldItemOffhand()));
        } catch (RuntimeException exception) {
            Constants.LOG.error("Failed to check a {}'s diet", Species.id(animal), exception);
            return false;
        }
    }

    // An animal refusing to be milked or sheared makes its noise and looks cross, so the player sees why.
    public static void refusalCue(EntityAnimal animal) {
        if (!(animal.world instanceof WorldServer)) {
            return;
        }
        animal.playLivingSound();
        ((WorldServer) animal.world).spawnParticle(EnumParticleTypes.VILLAGER_ANGRY, animal.posX, animal.posY + animal.getEyeHeight() + 0.3,
                animal.posZ, 5, 0.3, 0.2, 0.3, 0.0);
    }

    private static void scare(EntityAnimal animal, EntityPlayer player) {
        Vec3d away = new Vec3d(animal.posX - player.posX, 0.0, animal.posZ - player.posZ);
        if (away.lengthSquared() < 1.0E-4) {
            away = new Vec3d(1.0, 0.0, 0.0);
        }
        away = away.normalize().scale(6.0);
        animal.getNavigator().clearPath();
        animal.getNavigator().tryMoveToXYZ(animal.posX + away.x, animal.posY, animal.posZ + away.z, 1.4);
        animal.playLivingSound();
    }

    // Messages go to the server's player, so each is shown once. Overlay lines sit above the hotbar, as on the newer
    // versions; the rest go to chat.
    private static void tell(EntityAnimal animal, EntityPlayer player, Text text, boolean overlay) {
        if (!animal.world.isRemote) {
            player.sendStatusMessage(TextComponents.of(text), overlay);
        }
    }
}
