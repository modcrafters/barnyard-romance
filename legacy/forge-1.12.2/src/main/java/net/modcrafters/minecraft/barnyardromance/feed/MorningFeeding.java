package net.modcrafters.minecraft.barnyardromance.feed;

import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.modcrafters.minecraft.barnyardromance.advancement.BarnyardAdvancements;
import net.modcrafters.minecraft.hearthlib.util.GameDay;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

// From sunrise to midnight a feeding block's herd walks over and eats, a few at a time and nearest first, as the newer
// versions' MorningFeeding, so a big herd never paths all at once. Each round sends the hungry ones on
// (EatAtFeederTask) while there's food, so food put in later in the day feeds whoever is still hungry at the next
// round. A pet told to sit isn't walked: it keeps its orders and eats where it sits if it's close enough, in a burst
// of crumbs.
public final class MorningFeeding {
    // A sitting pet's meal is over in a moment: one burst of crumbs.
    private static final int SITTING_CRUMBS = 12;

    private MorningFeeding() {
    }

    // One round at this clock (the block's, see FeederTile.clock): the block's today is settled by now.
    public static void tick(FeederTile feeder, long clock) {
        if (!GameDay.afterSunrise(clock) || feeder.food() == 0 || !(feeder.getWorld() instanceof WorldServer)) {
            return;
        }
        WorldServer world = (WorldServer) feeder.getWorld();
        BlockPos pos = feeder.getPos();
        long now = world.getTotalWorldTime();
        int walking = 0;
        List<EntityAnimal> hungry = new ArrayList<>();
        for (UUID id : feeder.herd()) {
            Entity entity = world.getEntityFromUuid(id);
            if (!(entity instanceof EntityAnimal) || !entity.isEntityAlive()) {
                continue;
            }
            EntityAnimal animal = (EntityAnimal) entity;
            // On its way already, here or to another block it eats at.
            if (EatAtFeederTask.walking(animal, now)) {
                if (EatAtFeederTask.headingTo(animal, pos)) {
                    walking++;
                }
                continue;
            }
            if (!FeederMeal.due(animal, clock)) {
                continue;
            }
            if (animal instanceof EntityTameable && ((EntityTameable) animal).isSitting()) {
                if (EatAtFeederTask.within(animal, pos, FeederRules.SITTING_REACH)) {
                    ItemStack food = FeederMeal.eat(animal, feeder, clock);
                    if (!food.isEmpty()) {
                        FeederMeal.crumbs(animal, food, SITTING_CRUMBS);
                        BarnyardAdvancements.feederMeal(animal);
                        if (feeder.food() == 0) {
                            return;
                        }
                    }
                }
                continue;
            }
            if (EatAtFeederTask.walks(animal) && !EatAtFeederTask.panicking(animal) && !EatAtFeederTask.resting(animal, now)) {
                hungry.add(animal);
            }
        }
        // No more walking than there is food for, either.
        int room = FeederRules.toSend(walking, feeder.food());
        if (room <= 0 || hungry.isEmpty()) {
            return;
        }
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 0.5;
        double z = pos.getZ() + 0.5;
        hungry.sort(Comparator.comparingDouble(animal -> animal.getDistanceSq(x, y, z)));
        for (int i = 0; i < Math.min(room, hungry.size()); i++) {
            EatAtFeederTask.send(hungry.get(i), pos, now);
        }
    }
}
