package dev.keystone.compat.mixin;

import com.mojang.brigadier.builder.ArgumentBuilder;
import dev.keystone.compat.ArgumentTypes26;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.function.Predicate;

/**
 * Applied only on 26.4 and later. A {@code requires} predicate that is not a
 * {@code PermissionProviderCheck} makes the command snapshot throw.
 */
@Mixin(ArgumentBuilder.class)
public class ArgumentBuilderCompatMixin {
    @ModifyVariable(method = "requires", at = @At("HEAD"), argsOnly = true)
    private Predicate<?> keystone$wrapRequirement(Predicate<?> requirement) {
        return ArgumentTypes26.wrapRequirement(requirement);
    }
}
