package dev.keystone.adapter.v26.mixin;

import dev.keystone.adapter.v26.KeystoneDataHolder;
import dev.keystone.adapter.v26.PersistentNbt;
import dev.keystone.api.block.PersistentData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Saves Keystone persistent data on every entity (including players). */
@Mixin(Entity.class)
public abstract class EntityDataMixin implements KeystoneDataHolder {
    @Unique private PersistentData keystone$data;

    @Override public PersistentData keystone$data() {
        if (keystone$data == null) keystone$data = new PersistentData();
        return keystone$data;
    }

    @Inject(method = "saveWithoutId", at = @At("RETURN"))
    private void keystone$saveData(ValueOutput out, CallbackInfo ci) {
        if (keystone$data == null || keystone$data.isEmpty()) return;
        out.store("KeystoneData", CompoundTag.CODEC, PersistentNbt.write(keystone$data));
    }

    @Inject(method = "load", at = @At("RETURN"))
    private void keystone$loadData(ValueInput in, CallbackInfo ci) {
        in.read("KeystoneData", CompoundTag.CODEC).ifPresent(t -> {
            keystone$data = new PersistentData();
            PersistentNbt.read(keystone$data, t);
        });
    }
}
