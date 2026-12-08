package dev.keystone.adapter.v1201.mixin;

import dev.keystone.loader.lang.ServerLanguage;
import net.minecraft.locale.Language;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A dedicated server has no resource packs, so modded names come out as translation keys on its console. When the game has no
 * translation for a key, fall back to the English language files of the Keystone mods (see {@link ServerLanguage}).
 */
@Mixin(targets = "net.minecraft.locale.Language$1")
public abstract class LanguageMixin {
    @Inject(method = "getOrDefault(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;", at = @At("RETURN"), cancellable = true)
    private void keystone$modTranslation(String key, String fallback, CallbackInfoReturnable<String> cir) {
        if (cir.getReturnValue() != null && !cir.getReturnValue().equals(fallback)) return;
        String mod = ServerLanguage.lookup(key);
        if (mod != null) cir.setReturnValue(mod);
    }
}
