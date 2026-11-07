package dev.keystone.compat.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vanilla maps each physical key to ONE mapping, so a mod key on the same button (JEI binds GUI-only mappings to the
 * left/right mouse buttons) silently replaced vanilla's attack/use in the world. Like NeoForge's KeyMappingLookup,
 * a press now reaches every mapping bound to that key; each mod still checks its own context when it reads it.
 */
@Mixin(KeyMapping.class)
abstract class KeyMappingLookupMixin {
    @Shadow @Final private static Map<String, KeyMapping> ALL;
    @Shadow private InputConstants.Key key;
    @Shadow private int clickCount;

    @Inject(method = "click", at = @At("HEAD"), cancellable = true)
    private static void keystone$click(InputConstants.Key pressed, CallbackInfo ci) {
        for (KeyMapping k : ALL.values()) {
            KeyMappingLookupMixin m = (KeyMappingLookupMixin) (Object) k;
            if (m.key.equals(pressed)) m.clickCount++;
        }
        ci.cancel();
    }

    @Inject(method = "set", at = @At("HEAD"), cancellable = true)
    private static void keystone$set(InputConstants.Key pressed, boolean down, CallbackInfo ci) {
        for (KeyMapping k : ALL.values()) if (((KeyMappingLookupMixin) (Object) k).key.equals(pressed)) k.setDown(down);
        ci.cancel();
    }
}
