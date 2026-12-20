package net.modcrafters.minecraft.barnyardromance.herd;

import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.age.AgeController;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.SizeRanges;
import net.modcrafters.minecraft.barnyardromance.core.animal.Species;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalDataCapability;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.core.data.Tracked;
import net.modcrafters.minecraft.barnyardromance.core.registry.BarnyardTab;
import net.modcrafters.minecraft.barnyardromance.core.text.Names;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityActions;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityState;
import net.modcrafters.minecraft.barnyardromance.pregnancy.FertilityRules;
import net.modcrafters.minecraft.barnyardromance.pregnancy.Pregnancy;
import net.modcrafters.minecraft.barnyardromance.pregnancy.PregnancyTime;
import net.modcrafters.minecraft.barnyardromance.pregnancy.api.PregnancyLines;
import net.modcrafters.minecraft.barnyardromance.seasons.SeasonFactors;
import net.modcrafters.minecraft.barnyardromance.stats.Facts;
import net.modcrafters.minecraft.hearthlib.text.Text;
import net.modcrafters.minecraft.hearthlib.text.TextComponents;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;
import static net.modcrafters.minecraft.barnyardromance.pregnancy.PregnancySlices.BREEDING;

// The herd sticks: one item, the tool in its NBT, for inspecting an animal or nudging its familiarity or pregnancy
// (core's HerdTool, HerdToolRules and StickSteps), as on the newer versions. Off unless the config's herdSticks is on.
public class HerdStick extends Item {
    private static final String TAG = Constants.MOD_ID;

    public HerdStick() {
        setMaxStackSize(1);
        setCreativeTab(BarnyardTab.TAB);
        setRegistryName(Constants.MOD_ID, "herd_stick");
        setUnlocalizedName(Constants.MOD_ID + ".herd_stick");
    }

    public static ItemStack create(HerdTool tool) {
        ItemStack stack = new ItemStack(HerdContent.HERD_STICK);
        NBTTagCompound tag = new NBTTagCompound();
        NBTTagCompound saved = new NBTTagCompound();
        saved.setString("kind", tool.kind().name());
        saved.setString("change", tool.change().name());
        saved.setInteger("percent", tool.percent());
        tag.setTag(TAG, new NBTTagCompound());
        tag.getCompoundTag(TAG).setTag("tool", saved);
        stack.setTagCompound(tag);
        return stack;
    }

    public static @Nullable HerdTool tool(ItemStack stack) {
        if (!stack.hasTagCompound() || !(stack.getItem() instanceof HerdStick)) {
            return null;
        }
        NBTTagCompound saved = stack.getTagCompound().getCompoundTag(TAG).getCompoundTag("tool");
        try {
            return new HerdTool(HerdTool.Kind.valueOf(saved.getString("kind")), HerdTool.Change.valueOf(saved.getString("change")),
                    saved.getInteger("percent"));
        } catch (IllegalArgumentException missing) {
            return null;
        }
    }

    @Override
    public void getSubItems(CreativeTabs tab, NonNullList<ItemStack> items) {
        if (isInCreativeTab(tab) && BarnyardConfig.current().herdSticks()) {
            items.add(create(HerdTool.info()));
            items.add(create(HerdTool.familiarity(1)));
            items.add(create(HerdTool.familiarity(-1)));
            items.add(create(HerdTool.pregnancy(1)));
            items.add(create(HerdTool.pregnancy(-1)));
        }
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.EPIC;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean hasEffect(ItemStack stack) {
        return true;
    }

    @Override
    @SuppressWarnings("deprecation")
    public String getItemStackDisplayName(ItemStack stack) {
        HerdTool tool = tool(stack);
        return tool == null ? super.getItemStackDisplayName(stack) : TextComponents.of(tool.label()).getUnformattedText();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> lines, ITooltipFlag flag) {
        if (tool(stack) != null) {
            lines.add(TextFormatting.DARK_PURPLE + "" + TextFormatting.ITALIC
                    + net.minecraft.client.resources.I18n.format("item.barnyard_romance.lore.use_on_animal"));
        }
    }

    // A right click on an animal with a stick, on the server.
    public static void use(EntityPlayer player, EnumHand hand, EntityAnimal animal) {
        ItemStack stack = player.getHeldItem(hand);
        HerdTool tool = tool(stack);
        if (tool == null || player.world.isRemote) {
            return;
        }
        if (!BarnyardConfig.current().herdSticks()) {
            tell(player, Text.of("message.barnyard_romance.herd_stick.switched_off"));
            return;
        }
        apply(stack, tool, player, animal);
    }

    // The stick's work, below the config gate. Scenarios call this so they never depend on the config.
    public static void apply(ItemStack stack, HerdTool tool, EntityPlayer player, EntityAnimal animal) {
        if (!HerdToolRules.allowed(tool, player.isCreative())) {
            tell(player, HerdToolRules.CREATIVE_ONLY);
            return;
        }
        Text message;
        boolean applied;
        long now = animal.world.getTotalWorldTime();
        if (tool.kind() == HerdTool.Kind.INFO) {
            message = info(animal, now);
            applied = true;
        } else if (tool.kind() == HerdTool.Kind.FAMILIARITY) {
            Optional<AnimalTraits> traits = Tracked.traits(animal);
            if (!traits.isPresent()) {
                message = Text.of("message.barnyard_romance.herd_stick.no_familiarity");
                applied = false;
            } else {
                FamiliarityState care = traits.get().get(CARE);
                double before = care.familiarity();
                double next = tool.sets() ? StickSteps.familiarityAt(tool.percent()) : StickSteps.familiarity(before, tool.direction());
                AnimalStore.set(animal, traits.get().with(CARE, care.withFamiliarity(next)));
                FamiliarityActions.tameIfFamiliar(animal, player, next);
                message = Text.of("message.barnyard_romance.herd_stick.familiarity", Names.percent(before), Names.percent(next));
                applied = true;
            }
        } else {
            Pregnancy current = AnimalStore.pregnancy(animal).orElse(null);
            if (current == null) {
                message = Text.of("message.barnyard_romance.herd_stick.not_pregnant");
                applied = false;
            } else {
                long elapsed = now - current.conceivedAt() + current.care().extraTicks(now);
                long nextElapsed = tool.sets()
                        ? StickSteps.pregnancyElapsedAt(current.durationTicks(), tool.percent())
                        : StickSteps.pregnancyElapsed(current.durationTicks(), elapsed, tool.direction());
                Pregnancy next = current.withConceivedAt(now - nextElapsed);
                AnimalStore.setPregnancy(animal, next);
                message = Text.of("message.barnyard_romance.herd_stick.pregnancy", progress(current, now), progress(next, now));
                applied = true;
            }
        }
        tell(player, message);
        if (applied && HerdToolRules.consumed(tool, player.isCreative())) {
            stack.shrink(1);
        }
    }

    static Text info(EntityAnimal animal, long now) {
        String species = Species.id(animal);
        Optional<AnimalTraits> traits = AnimalStore.get(animal);
        Optional<Text> pregnancy = AnimalStore.pregnancy(animal).map(carried -> PregnancyLines.withFather(
                PregnancyLines.describe(Facts.progress(carried, now),
                        PregnancyTime.remainingTicks(now, carried.conceivedAt(), carried.durationTicks(), carried.care())),
                carried.fatherSpecies()));
        double familiarity = traits.map(value -> value.get(CARE).familiarity()).orElse(0.0);
        double fertility = traits.map(value -> FertilityRules.current(value.get(BREEDING), value.bornTick(),
                BarnyardConfig.current().ageFor(species), now, SeasonFactors.fertilityRecoveryFactor(value), BarnyardConfig.current().tuning())).orElse(-1.0);
        return InfoLine.format(animal.getName(), species, traits, AnimalDataCapability.get(animal).appliedScale(),
                AgeController.stage(animal), pregnancy,
                traits.map(value -> SizeRanges.rangeOf(value, species)).orElseGet(() -> BarnyardConfig.current().sizeFor(species)),
                familiarity, fertility, Text.EMPTY);
    }

    private static Text progress(Pregnancy pregnancy, long now) {
        int percent = (int) Math.round(Facts.progress(pregnancy, now) * 100.0);
        long remaining = PregnancyTime.remainingTicks(now, pregnancy.conceivedAt(), pregnancy.durationTicks(), pregnancy.care());
        if (remaining <= 0L) {
            return Text.of("message.barnyard_romance.herd_stick.progress_due", percent);
        }
        return Text.of("message.barnyard_romance.herd_stick.progress", percent, PregnancyLines.clock(remaining));
    }

    private static void tell(EntityPlayer player, Text text) {
        player.sendMessage(TextComponents.of(text));
    }
}
