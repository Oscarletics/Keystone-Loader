package dev.keystone.compat.mixin;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.selector.EntitySelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * 26.4's {@code player()} returns {@link ArgumentType} instead of {@code EntityArgument}, and the class no longer
 * implements {@link ArgumentType}. The old factory is added in {@link McVersionMixinPlugin}. {@code parse(StringReader)}
 * is what Brigadier calls; selectors stay allowed, matching command use. Applied only on 26.4 and later.
 */
@Mixin(EntityArgument.class)
abstract class EntityArgumentCompatMixin implements ArgumentType<EntitySelector> {
    @Shadow
    private EntitySelector parse(StringReader reader, boolean allowSelectors) throws CommandSyntaxException { return null; }

    @Override
    public EntitySelector parse(StringReader reader) throws CommandSyntaxException {
        return parse(reader, true);
    }
}
