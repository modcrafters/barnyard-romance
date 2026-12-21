package net.modcrafters.minecraft.barnyardromance.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleHeart;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.age.AgeController;
import net.modcrafters.minecraft.barnyardromance.api.AgeStage;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.core.data.Tracked;
import net.modcrafters.minecraft.barnyardromance.seasons.SeasonFactors;
import net.modcrafters.minecraft.barnyardromance.seasons.SeasonRules;
import net.modcrafters.minecraft.hearthlib.season.Seasons;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Optional;

import static net.modcrafters.minecraft.barnyardromance.pregnancy.PregnancySlices.BREEDING;
import static net.modcrafters.minecraft.barnyardromance.seasons.SeasonSlices.SEASONS;

// The same hearts as the newer versions' AnimalHearts, stitched into the block atlas
// and moving as vanilla's love hearts do.
public final class HeartParticles {
    private static final int PREGNANCY_INTERVAL = 40;
    // About once every 12 seconds, far rarer than love (every 10 ticks) and pregnancy (two every 40).
    private static final int OLD_CHANCE = 240;
    private static final double RANGE = 48.0;
    private static final ResourceLocation PREGNANCY = new ResourceLocation(Constants.MOD_ID, "particle/pregnancy_heart");
    private static final ResourceLocation OLD = new ResourceLocation(Constants.MOD_ID, "particle/old_heart");
    private static final ResourceLocation FROZEN = new ResourceLocation(Constants.MOD_ID, "particle/frozen_heart");
    private static final ResourceLocation GOLDEN = new ResourceLocation(Constants.MOD_ID, "particle/golden_heart");
    private static @Nullable TextureAtlasSprite pregnancySprite;
    private static @Nullable TextureAtlasSprite oldSprite;
    private static @Nullable TextureAtlasSprite frozenSprite;
    private static @Nullable TextureAtlasSprite goldenSprite;

    private HeartParticles() {
    }

    @SubscribeEvent
    public static void stitch(TextureStitchEvent.Pre event) {
        pregnancySprite = event.getMap().registerSprite(PREGNANCY);
        oldSprite = event.getMap().registerSprite(OLD);
        frozenSprite = event.getMap().registerSprite(FROZEN);
        goldenSprite = event.getMap().registerSprite(GOLDEN);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (event.phase != TickEvent.Phase.END || minecraft.world == null || minecraft.player == null || minecraft.isGamePaused()) {
            return;
        }
        for (Entity entity : new ArrayList<>(minecraft.world.loadedEntityList)) {
            if (entity instanceof EntityAnimal && entity.getDistanceSq(minecraft.player) < RANGE * RANGE) {
                try {
                    hearts((EntityAnimal) entity);
                } catch (RuntimeException exception) {
                    Constants.LOG.debug("Skipped the hearts over an animal", exception);
                }
            }
        }
    }

    // A pregnancy left on an animal whose species was switched off shows nothing, as vanilla shows nothing.
    private static void hearts(EntityAnimal animal) {
        Optional<AnimalTraits> traits = Tracked.traits(animal);
        if (!traits.isPresent()) {
            return;
        }
        seasonHeart(animal, traits.get());
        World world = animal.world;
        if (!AnimalStore.pregnancy(animal).isPresent()) {
            if (animal.getRNG().nextInt(OLD_CHANCE) != 0
                    || traits.get().get(BREEDING).loveUntil() > world.getTotalWorldTime()
                    || AgeController.stage(animal, traits.get()) != AgeStage.OLD) {
                return;
            }
            spawn(animal, oldSprite, 0.6);
            return;
        }
        if (world.getTotalWorldTime() % PREGNANCY_INTERVAL != 0) {
            return;
        }
        spawn(animal, pregnancySprite, 1.0);
        spawn(animal, pregnancySprite, 1.0);
    }

    // Frozen over a Chilled animal and golden over a Summer-born baby, as rarely as an old animal's heart.
    private static void seasonHeart(EntityAnimal animal, AnimalTraits traits) {
        if (!Seasons.active() || animal.getRNG().nextInt(OLD_CHANCE) != 0) {
            return;
        }
        switch (SeasonRules.heart(traits.get(SEASONS), animal.isChild(), SeasonFactors.appliesTo(animal), BarnyardConfig.current().seasons())) {
            case FROZEN:
                spawn(animal, frozenSprite, 0.6);
                break;
            case GOLDEN:
                spawn(animal, goldenSprite, 0.6);
                break;
            case NONE:
                break;
        }
    }

    private static void spawn(EntityAnimal animal, @Nullable TextureAtlasSprite sprite, double spread) {
        if (sprite == null) {
            return;
        }
        double x = animal.posX + (animal.getRNG().nextDouble() * 2.0 - 1.0) * animal.width * spread;
        double y = animal.posY + animal.getRNG().nextDouble() * animal.height + 0.5;
        double z = animal.posZ + (animal.getRNG().nextDouble() * 2.0 - 1.0) * animal.width * spread;
        Minecraft.getMinecraft().effectRenderer.addEffect(new Heart(animal.world, x, y, z, sprite));
    }

    // Drawn from the block atlas (layer 1). Particle allows a texture index only on layer 0 and a sprite only on layer 1,
    // and ParticleHeart's constructor sets vanilla's heart by index while this override already answers: so layer 0
    // through that constructor (the field is still false then), and layer 1 from before the sprite is set. Layer 1 all
    // along made every heart throw "Invalid call to Particle.setMiscTex".
    static final class Heart extends ParticleHeart {
        private boolean onAtlas;

        Heart(World world, double x, double y, double z, TextureAtlasSprite sprite) {
            super(world, x, y, z, 0.0, 0.0, 0.0);
            onAtlas = true;
            setParticleTexture(sprite);
        }

        @Override
        public int getFXLayer() {
            return onAtlas ? 1 : 0;
        }
    }
}
