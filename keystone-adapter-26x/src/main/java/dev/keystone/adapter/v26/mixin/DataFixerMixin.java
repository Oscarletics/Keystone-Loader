package dev.keystone.adapter.v26.mixin;

import net.minecraft.util.Util;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Custom entity types are not in the vanilla data-fixer schema. Returning null is already correct;
 * this just stops the ERROR log for that expected case.
 */
@Mixin(Util.class)
public class DataFixerMixin {
    @Redirect(method = "doFetchChoiceType", at = @At(value = "INVOKE", target = "Lorg/slf4j/Logger;error(Ljava/lang/String;Ljava/lang/Object;)V"))
    private static void keystone$quietMissingFixer(Logger logger, String message, Object type) {
        // Expected for Keystone (and other mod) entity types; do not log an error.
    }
}
