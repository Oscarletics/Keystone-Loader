package dev.keystone.compat.neoforge;

/** Entities carry NeoForge's {@code getPersistentData()} tag (saved as "NeoForgeData"); added by EntityAttachMixin. */
public interface PersistentDataHolder { net.minecraft.nbt.CompoundTag keystone$persistentData(); }
