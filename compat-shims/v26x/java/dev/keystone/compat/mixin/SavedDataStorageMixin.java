package dev.keystone.compat.mixin;

import com.mojang.datafixers.DataFixer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.storage.SavedDataStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Saved data without a data fixer type (NeoForge's 3-argument SavedDataType) is read as is, as on NeoForge. */
@Mixin(SavedDataStorage.class)
public abstract class SavedDataStorageMixin {
    @Redirect(method = "readTagFromDisk", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/datafix/DataFixTypes;update(Lcom/mojang/datafixers/DataFixer;Lnet/minecraft/nbt/CompoundTag;II)Lnet/minecraft/nbt/CompoundTag;"))
    private CompoundTag keystone$noFixer(DataFixTypes type, DataFixer fixer, CompoundTag tag, int from, int to) {
        return type == null ? tag : type.update(fixer, tag, from, to);
    }
}
