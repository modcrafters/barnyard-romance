package net.modcrafters.minecraft.barnyardromance.eggs;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.modcrafters.minecraft.barnyardromance.core.Constants;

import java.util.Optional;

// The 1.20.1 copy of src/.../eggs/NestCompat, the same as the 1.21.1 one but for how an item keeps its data.
final class NestCompat {
    private NestCompat() {
    }

    static CompoundTag save(Entity entity, ServerLevel level) {
        CompoundTag tag = entity.saveWithoutId(new CompoundTag());
        tag.putString("id", EntityType.getKey(entity.getType()).toString());
        return tag;
    }

    static ItemStack boxWith(NestOccupant hen, ServerLevel level) {
        ItemStack box = new ItemStack(EggsBlocks.NESTING_BOX_ITEM);
        CompoundTag tag = new CompoundTag();
        tag.put("occupant", NestOccupant.CODEC.encodeStart(NbtOps.INSTANCE, hen).getOrThrow(false, Constants.LOG::error));
        BlockItem.setBlockEntityData(box, EggsBlocks.NESTING_BOX_ENTITY, tag);
        ListTag lore = new ListTag();
        lore.add(StringTag.valueOf(Component.Serializer.toJson(Component.translatable("item.barnyard_romance.nesting_box.hen_inside"))));
        box.getOrCreateTagElement("display").put("Lore", lore);
        return box;
    }

    static Optional<Entity> load(Level level, CompoundTag tag) {
        Optional<EntityType<?>> type = EntityType.byString(tag.getString("id"));
        if (type.isEmpty()) {
            return Optional.empty();
        }
        Entity entity = type.get().create(level);
        if (entity == null) {
            return Optional.empty();
        }
        entity.load(tag);
        return Optional.of(entity);
    }
}
