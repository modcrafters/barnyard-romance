package net.modcrafters.minecraft.barnyardromance.shear;

import net.minecraft.block.BlockDispenser;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemShears;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.IShearable;
import net.modcrafters.minecraft.barnyardromance.advancement.BarnyardAdvancements;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Species;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.core.data.Tracked;
import net.modcrafters.minecraft.barnyardromance.drops.Yield;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityActions;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityCare;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityState;
import net.modcrafters.minecraft.barnyardromance.familiarity.Refusal;
import net.modcrafters.minecraft.barnyardromance.familiarity.api.Refusable;
import net.modcrafters.minecraft.barnyardromance.seasons.SeasonChill;
import net.modcrafters.minecraft.barnyardromance.seasons.SeasonFactors;
import net.modcrafters.minecraft.barnyardromance.shear.api.ShearState;
import net.modcrafters.minecraft.hearthlib.text.Text;
import net.modcrafters.minecraft.hearthlib.text.TextComponents;
import net.modcrafters.minecraft.hearthlib.util.GameDay;
import net.modcrafters.minecraft.hearthlib.world.WorldClock;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;
import static net.modcrafters.minecraft.barnyardromance.shear.ShearSlices.LAST_SHEARED;

// Once-a-day shearing for sheep and any other tracked animal that can be sheared, as on the newer versions (ShearRules):
// shears by hand and from dispensers both ask here. A shearing costs familiarity; a refused one keeps the wool and costs
// nothing, but the animal can't be sheared again until midnight.
public final class ShearActions {
    public static final Text ENOUGH = Text.of("message.barnyard_romance.shear.enough");
    public static final Text REFUSED = Text.of("message.barnyard_romance.refused.shear");
    public static final Text REFUSED_TODAY = Text.of("message.barnyard_romance.refused.today");

    private ShearActions() {
    }

    // Shears in the hand on a tracked animal: refused when sheared or refused today, or when it refuses now; otherwise
    // the shears shear it as vanilla's do, and the shearing is counted. False leaves the click to vanilla.
    public static boolean shear(EntityAnimal animal, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (!(stack.getItem() instanceof ItemShears) || animal.isChild() || !tracksShearing(animal)) {
            return false;
        }
        boolean sheared = shearedToday(animal);
        if (sheared || refusedToday(animal)) {
            if (!animal.world.isRemote) {
                player.sendStatusMessage(TextComponents.of(sheared ? ENOUGH : REFUSED_TODAY), true);
            }
            return true;
        }
        // The client leaves shears to the server, as vanilla's do.
        if (animal.world.isRemote || !readyForShearing(animal, stack)) {
            return false;
        }
        if (rollsRefusal(animal)) {
            refuseShearing(animal, player);
            return true;
        }
        if (!(animal instanceof EntitySheep ? shearSheep((EntitySheep) animal, player, stack, hand) : stack.interactWithEntity(player, animal, hand))) {
            return false;
        }
        record(animal);
        BarnyardAdvancements.sheared(animal, player);
        return true;
    }

    // The shears shear a sheep as they always do, but the wool is caught on its way out, so it can be more or less of it
    // by the season and a chill. Nothing else the shears or another mod made it drop changes.
    private static boolean shearSheep(EntitySheep sheep, EntityPlayer player, ItemStack stack, EnumHand hand) {
        boolean capturing = sheep.captureDrops;
        List<EntityItem> before = new ArrayList<>(sheep.capturedDrops);
        sheep.capturedDrops.clear();
        sheep.captureDrops = true;
        List<EntityItem> drops;
        boolean shorn;
        try {
            shorn = stack.interactWithEntity(player, sheep, hand);
        } finally {
            drops = new ArrayList<>(sheep.capturedDrops);
            sheep.capturedDrops.clear();
            sheep.capturedDrops.addAll(before);
            sheep.captureDrops = capturing;
        }
        int wool = drops.stream().filter(ShearActions::isWool).mapToInt(drop -> drop.getItem().getCount()).sum();
        int wanted = shorn ? Yield.round(wool * SeasonFactors.shearWool(sheep), sheep.getRNG().nextDouble()) : wool;
        int extra = Math.max(0, wanted - wool);
        for (EntityItem drop : drops) {
            if (isWool(drop)) {
                int count = Math.min(drop.getItem().getCount(), wanted);
                wanted -= count;
                if (count + extra == 0) {
                    continue;
                }
                drop.getItem().setCount(count + extra);
                extra = 0;
            }
            sheep.world.spawnEntity(drop);
        }
        return shorn;
    }

    private static boolean isWool(EntityItem drop) {
        return drop.getItem().getItem() == Item.getItemFromBlock(Blocks.WOOL);
    }

    public static boolean shearedToday(EntityAnimal animal) {
        return tracked(animal).map(traits -> ShearRules.shearedToday(traits.get(LAST_SHEARED), WorldClock.overworld(animal.world)))
                .orElse(false);
    }

    public static boolean refusedToday(EntityAnimal animal) {
        long today = GameDay.of(WorldClock.overworld(animal.world));
        return tracked(animal).map(traits -> traits.get(CARE).refusals().refused(Refusable.SHEARING, today)).orElse(false);
    }

    // For dispensers: unfamiliar, sheared or refused today, or one with wool that rolls a refusal now.
    public static boolean withholds(EntityAnimal animal, ItemStack tool) {
        if (!tracksShearing(animal)) {
            return false;
        }
        if (FamiliarityActions.denies(animal) || shearedToday(animal) || refusedToday(animal)) {
            return true;
        }
        if (readyForShearing(animal, tool) && rollsRefusal(animal)) {
            refuseShearing(animal, null);
            return true;
        }
        return false;
    }

    public static void refuseShearing(EntityAnimal animal, @Nullable EntityPlayer player) {
        long today = GameDay.of(WorldClock.overworld(animal.world));
        tracked(animal).ifPresent(traits -> {
            FamiliarityState care = traits.get(CARE);
            AnimalStore.set(animal, traits.with(CARE, care.withRefusals(care.refusals().with(Refusable.SHEARING, today))));
        });
        if (player != null) {
            player.sendStatusMessage(TextComponents.of(REFUSED), true);
        }
        FamiliarityActions.refusalCue(animal);
    }

    // Counts the shearing for the once-a-day rule, and takes its familiarity cost. A mooshroom sheared into a cow is
    // gone, and 1.12.2's cow doesn't carry its record, so nothing is counted for it.
    static void record(EntityAnimal animal) {
        if (animal.isDead) {
            return;
        }
        tracked(animal).ifPresent(traits -> {
            AnimalStore.set(animal, traits.with(LAST_SHEARED, WorldClock.overworld(animal.world)));
            FamiliarityCare.spend(animal, BarnyardConfig.current().tuning().familiarityShearingCost());
            SeasonChill.afterShearing(animal);
        });
    }

    // What the herd book and the cards show of shearing.
    public static ShearState state(EntityAnimal animal, AnimalTraits traits, long clock) {
        boolean shearable = tracksShearing(animal);
        return ShearRules.state(shearable, shearable && readyForShearing(animal, new ItemStack(Items.SHEARS)), animal.isChild(),
                traits.get(LAST_SHEARED), clock);
    }

    public static boolean readyForShearing(EntityAnimal animal, ItemStack tool) {
        return animal instanceof IShearable && ((IShearable) animal).isShearable(tool, animal.world, animal.getPosition());
    }

    // Shearable, tracked, and its species not switched off for shearing.
    public static boolean tracksShearing(EntityAnimal animal) {
        return animal instanceof IShearable && BarnyardConfig.current().shearingFor(Species.id(animal)) && Tracked.traits(animal).isPresent();
    }

    private static boolean rollsRefusal(EntityAnimal animal) {
        return FamiliarityCare.settle(animal)
                .map(traits -> Refusal.refuses(traits.get(CARE).familiarity(), animal.getRNG().nextDouble(), BarnyardConfig.current().tuning()))
                .orElse(false);
    }

    private static Optional<AnimalTraits> tracked(EntityAnimal animal) {
        return tracksShearing(animal) ? Tracked.traits(animal) : Optional.empty();
    }

    // Replaces vanilla's shears behaviour in dispensers (DispenseShears).
    public static void registerDispenser() {
        BlockDispenser.DISPENSE_BEHAVIOR_REGISTRY.putObject(Items.SHEARS, new DispenseShears());
    }

    // Vanilla's dispenser shearing, sheep only as there, which passes over a sheep that won't be sheared now and counts
    // the shearing of one that is.
    static final class DispenseShears extends Bootstrap.BehaviorDispenseOptional {
        @Override
        protected ItemStack dispenseStack(IBlockSource source, ItemStack stack) {
            World world = source.getWorld();
            successful = false;
            if (world.isRemote) {
                return stack;
            }
            BlockPos pos = source.getBlockPos().offset(source.getBlockState().getValue(BlockDispenser.FACING));
            for (EntitySheep sheep : world.getEntitiesWithinAABB(EntitySheep.class, new AxisAlignedBB(pos))) {
                if (sheep.getSheared() || sheep.isChild() || withholds(sheep, stack)) {
                    continue;
                }
                sheep.setSheared(true);
                int count = Yield.round((1 + world.rand.nextInt(3)) * SeasonFactors.shearWool(sheep), world.rand.nextDouble());
                for (int i = 0; i < count; i++) {
                    EntityItem wool = sheep.entityDropItem(new ItemStack(Blocks.WOOL, 1, sheep.getFleeceColor().getMetadata()), 1.0F);
                    if (wool != null) {
                        wool.motionY += world.rand.nextFloat() * 0.05F;
                        wool.motionX += (world.rand.nextFloat() - world.rand.nextFloat()) * 0.1F;
                        wool.motionZ += (world.rand.nextFloat() - world.rand.nextFloat()) * 0.1F;
                    }
                }
                if (stack.attemptDamageItem(1, world.rand, null)) {
                    stack.setCount(0);
                }
                record(sheep);
                successful = true;
                break;
            }
            return stack;
        }
    }
}
