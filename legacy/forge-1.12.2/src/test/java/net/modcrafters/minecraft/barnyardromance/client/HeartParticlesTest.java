package net.modcrafters.minecraft.barnyardromance.client;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

// A pregnancy or old-age heart builds (it used to throw "Invalid call to Particle.setMiscTex" in vanilla's ParticleHeart
// constructor, so no heart ever showed) and is drawn from the block atlas with its own sprite.
class HeartParticlesTest {
    @Test
    void aHeartBuildsAndDrawsFromTheBlockAtlas() {
        TextureAtlasSprite sprite = new TextureAtlasSprite("barnyard_romance:particle/pregnancy_heart") {
        };

        HeartParticles.Heart heart = new HeartParticles.Heart(null, 0.0, 0.0, 0.0, sprite);

        assertEquals(1, heart.getFXLayer());
    }
}
