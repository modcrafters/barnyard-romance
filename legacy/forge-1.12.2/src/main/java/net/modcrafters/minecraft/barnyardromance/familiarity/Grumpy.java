package net.modcrafters.minecraft.barnyardromance.familiarity;

import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.WorldServer;

// How a grumpy pet shows it is refusing: an angry cloud over its head and a line on the player's action bar.
public final class Grumpy {
    public static final String WONT_RIDE = "message.barnyard_romance.grumpy.wont_ride";
    public static final String WONT_SIT = "message.barnyard_romance.grumpy.wont_sit";

    private Grumpy() {
    }

    public static void refuse(EntityAnimal animal, EntityPlayer player, String key) {
        if (!(animal.world instanceof WorldServer)) {
            return;
        }
        ((WorldServer) animal.world).spawnParticle(EnumParticleTypes.VILLAGER_ANGRY, animal.posX, animal.posY + animal.height, animal.posZ,
                5, 0.3, 0.2, 0.3, 0.0);
        player.sendStatusMessage(new TextComponentTranslation(key, animal.getDisplayName()), true);
    }
}
