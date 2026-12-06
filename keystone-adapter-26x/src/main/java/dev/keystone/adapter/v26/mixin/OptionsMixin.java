package dev.keystone.adapter.v26.mixin;

import dev.keystone.adapter.v26.KeyBindings26;
import dev.keystone.adapter.v26.OptionsKeyAccess;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Options.class)
public abstract class OptionsMixin implements OptionsKeyAccess {
    @Shadow @Final @Mutable public KeyMapping[] keyMappings;

    @Override
    public void keystone$setKeyMappings(KeyMapping[] mappings) {
        this.keyMappings = mappings;
    }

    @Inject(method = "load", at = @At("HEAD"))
    private void keystone$mergeKeyMappings(CallbackInfo ci) {
        this.keyMappings = KeyBindings26.merge(this.keyMappings);
    }
}
