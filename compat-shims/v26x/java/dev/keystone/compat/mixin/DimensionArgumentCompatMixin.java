package dev.keystone.compat.mixin;

import com.mojang.brigadier.arguments.ArgumentType;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 26.4's {@code dimension()} returns {@link ArgumentType} instead of {@code DimensionArgument}, and the class
 * no longer implements {@link ArgumentType}. {@link McVersionMixinPlugin} adds the old factory and this interface
 * so mods compiled against 26.3 still verify. Applied only on 26.4 and later.
 */
@Mixin(DimensionArgument.class)
abstract class DimensionArgumentCompatMixin implements ArgumentType<ResourceKey<Level>> {}
