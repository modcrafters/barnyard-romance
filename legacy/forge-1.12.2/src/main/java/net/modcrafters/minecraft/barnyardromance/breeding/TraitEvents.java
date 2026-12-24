package net.modcrafters.minecraft.barnyardromance.breeding;

import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.modcrafters.minecraft.barnyardromance.core.age.AgeController;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.BodySize;
import net.modcrafters.minecraft.barnyardromance.core.animal.Species;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalData;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalDataCapability;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.eggs.EggLaying;
import net.modcrafters.minecraft.barnyardromance.familiarity.Escapes;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityCare;
import net.modcrafters.minecraft.barnyardromance.milk.MilkActions;
import net.modcrafters.minecraft.barnyardromance.pregnancy.PregnancyEvents;
import net.modcrafters.minecraft.barnyardromance.rivalry.Fights;
import net.modcrafters.minecraft.barnyardromance.rivalry.RivalRolls;
import net.modcrafters.minecraft.barnyardromance.seasons.SeasonChill;
import net.modcrafters.minecraft.barnyardromance.seasons.SeasonGrowUp;

// When the mod meets an animal: it gets its traits the first time it joins a world (spawned, bred or loaded from a
// save made before the mod), its body follows its applied scale every tick, and a player starting to track it gets its
// data.
public final class TraitEvents {
    private TraitEvents() {
    }

    @SubscribeEvent
    public static void joined(EntityJoinWorldEvent event) {
        if (!event.getWorld().isRemote && event.getEntity() instanceof EntityAnimal) {
            TraitSetup.rememberAndApply((EntityAnimal) event.getEntity(), true);
            // A wild female, or one from before milk was kept, gets her first milk window.
            MilkActions.onJoin((EntityAnimal) event.getEntity());
            Fights.joined((EntityAnimal) event.getEntity());
            AnimalDataCapability.get((EntityAnimal) event.getEntity()).setWasBaby(((EntityAnimal) event.getEntity()).isChild());
        }
    }

    @SubscribeEvent
    public static void tick(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntityLiving() instanceof EntityAnimal)) {
            return;
        }
        EntityAnimal animal = (EntityAnimal) event.getEntityLiving();
        AnimalData data = AnimalDataCapability.get(animal);
        if (!animal.world.isRemote && data.traits().isPresent()) {
            // Growing up can leave a season's mark, which changes its size and health.
            if (data.wasBaby() && !animal.isChild() && SeasonGrowUp.grownUp(animal)) {
                TraitSetup.rememberAndApply(animal, false);
            }
            data.setWasBaby(animal.isChild());
            // A baby that grew up, or a config that turned visible size on or off, changes the applied scale.
            BarnyardConfig config = BarnyardConfig.current();
            AnimalTraits traits = data.traits().get();
            double applied = config.speciesEnabled(Species.id(animal)) ? TraitSetup.appliedScale(config, traits, animal.isChild()) : 1.0;
            if (applied != data.appliedScale()) {
                TraitSetup.rememberAndApply(animal, false);
            }
            SeasonChill.serverTick(animal);
            FamiliarityCare.serverTick(animal);
            Escapes.tick(animal);
            PregnancyEvents.serverTick(animal);
            Fights.tick(animal);
            RivalRolls.tick(animal);
            EggLaying.serverTick(animal);
            AgeController.serverTick(animal, animal.world);
        }
        BodySize.keep(animal, data.appliedScale());
    }

    @SubscribeEvent
    public static void startTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof EntityAnimal && event.getEntityPlayer() instanceof EntityPlayerMP) {
            AnimalStore.syncTo((EntityAnimal) event.getTarget(), (EntityPlayerMP) event.getEntityPlayer());
        }
    }
}
