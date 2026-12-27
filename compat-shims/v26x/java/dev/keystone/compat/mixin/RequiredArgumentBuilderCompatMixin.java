package dev.keystone.compat.mixin;

import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import dev.keystone.compat.ArgumentTypes26;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Applied only on 26.4 and later. Suggestion providers that are not a
 * {@code CustomSuggestion.BrigadierWrapper} make the command snapshot throw.
 */
@Mixin(RequiredArgumentBuilder.class)
public class RequiredArgumentBuilderCompatMixin {
    @ModifyVariable(method = "suggests", at = @At("HEAD"), argsOnly = true)
    private SuggestionProvider<?> keystone$wrapSuggestion(SuggestionProvider<?> provider) {
        return ArgumentTypes26.wrapSuggestion(provider);
    }
}
