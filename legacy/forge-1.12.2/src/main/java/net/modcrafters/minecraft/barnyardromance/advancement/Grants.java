package net.modcrafters.minecraft.barnyardromance.advancement;

import net.minecraft.advancements.Advancement;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// Every Barnyard Romance advancement has one impossible criterion, done, granted from code when its moment happens. A
// player who is offline then gets it at the next login (see BarnyardAdvancements.loggedIn).
public final class Grants {
    private Grants() {
    }

    public static void grant(EntityPlayerMP player, ResourceLocation advancement) {
        award(player, advancement, AdvancementRules.CRITERION);
    }

    public static void grant(MinecraftServer server, UUID player, ResourceLocation advancement) {
        grant(server, player, advancement, AdvancementRules.CRITERION);
    }

    public static void grant(MinecraftServer server, UUID player, ResourceLocation advancement, String criterion) {
        EntityPlayerMP online = server.getPlayerList().getPlayerByUUID(player);
        if (online != null) {
            award(online, advancement, criterion);
            return;
        }
        CreditData data = CreditData.get(server);
        data.ledger().hold(player, new CreditLedger.Held(advancement.toString(), criterion));
        data.markDirty();
    }

    // A machine's fake player sees nothing.
    public static List<EntityPlayerMP> nearby(Entity at) {
        List<EntityPlayerMP> near = new ArrayList<>();
        if (!(at.world instanceof WorldServer)) {
            return near;
        }
        for (EntityPlayer player : at.world.playerEntities) {
            if (player instanceof EntityPlayerMP && !(player instanceof FakePlayer) && !player.isSpectator()
                    && player.getDistanceSq(at) <= AdvancementRules.NEARBY * AdvancementRules.NEARBY) {
                near.add((EntityPlayerMP) player);
            }
        }
        return near;
    }

    public static void grantNearby(Entity at, ResourceLocation advancement) {
        nearby(at).forEach(player -> grant(player, advancement));
    }

    // An advancement that didn't load (a ladder of an animal the config switched off), or a criterion a pack's own copy
    // of it doesn't have, is left alone.
    static void award(EntityPlayerMP player, ResourceLocation id, String criterion) {
        Advancement advancement = player.mcServer.getAdvancementManager().getAdvancement(id);
        if (advancement != null) {
            player.getAdvancements().grantCriterion(advancement, criterion);
        }
    }
}
