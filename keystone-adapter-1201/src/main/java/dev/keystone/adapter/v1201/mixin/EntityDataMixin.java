package dev.keystone.adapter.v1201.mixin;

import dev.keystone.adapter.v1201.KeystoneDataHolder;
import dev.keystone.adapter.v1201.PersistentNbt;
import dev.keystone.api.block.PersistentData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Saves Keystone persistent data on every entity (including players). */
@Mixin(Entity.class)
public abstract class EntityDataMixin implements KeystoneDataHolder {
    @Unique private PersistentData keystone$data;

    @Override public PersistentData keystone$data() {
        if (keystone$data == null) keystone$data = new PersistentData();
        return keystone$data;
    }

    @Inject(method = "saveWithoutId", at = @At("RETURN"))
    private void keystone$saveData(CompoundTag tag, CallbackInfoReturnable<CompoundTag> cir) {
        if (keystone$data == null || keystone$data.isEmpty()) return;
        tag.put("KeystoneData", PersistentNbt.write(keystone$data));
    }

    @Inject(method = "load", at = @At("RETURN"))
    private void keystone$loadData(CompoundTag tag, CallbackInfo ci) {
        if (!tag.contains("KeystoneData")) return;
        keystone$data = new PersistentData();
        PersistentNbt.read(keystone$data, tag.getCompound("KeystoneData"));
    }
}
