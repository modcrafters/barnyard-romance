package net.modcrafters.minecraft.barnyardromance.eggs;

import net.modcrafters.minecraft.barnyardromance.core.GameLogger;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

import java.util.List;
import java.util.Optional;

// Saving a hen whole while she sits in a box, and bringing her back, UUID and all. versions/1.21.1 has the same
// class for 1.21.1's save calls.
final class NestCompat {
    private NestCompat() {
    }

    static CompoundTag save(Entity entity, ServerLevel level) {
        try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(GameLogger.LOG)) {
            TagValueOutput output = TagValueOutput.createWithContext(reporter, level.registryAccess());
            entity.saveWithoutId(output);
            CompoundTag tag = output.buildResult();
            tag.putString("id", EntityType.getKey(entity.getType()).toString());
            return tag;
        }
    }

    // A nesting box item with the hen in it: placed, the box has her sitting in it.
    static ItemStack boxWith(NestOccupant hen, ServerLevel level) {
        ItemStack box = new ItemStack(EggsBlocks.NESTING_BOX_ITEM);
        try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(GameLogger.LOG)) {
            TagValueOutput output = TagValueOutput.createWithContext(reporter, level.registryAccess());
            output.store("occupant", NestOccupant.CODEC, hen);
            BlockItem.setBlockEntityData(box, EggsBlocks.NESTING_BOX_ENTITY, output);
        }
        box.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.barnyard_romance.nesting_box.hen_inside"))));
        return box;
    }

    static Optional<Entity> load(Level level, CompoundTag tag) {
        Identifier id = Identifier.tryParse(tag.getStringOr("id", ""));
        Optional<EntityType<?>> type = id == null ? Optional.empty() : BuiltInRegistries.ENTITY_TYPE.getOptional(id);
        if (type.isEmpty()) {
            return Optional.empty();
        }
        Entity entity = type.get().create(level, EntitySpawnReason.LOAD);
        if (entity == null) {
            return Optional.empty();
        }
        try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(GameLogger.LOG)) {
            entity.load(TagValueInput.create(reporter, level.registryAccess(), tag));
        }
        return Optional.of(entity);
    }
}
