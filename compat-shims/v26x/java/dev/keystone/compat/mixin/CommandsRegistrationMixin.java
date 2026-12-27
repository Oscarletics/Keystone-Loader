package dev.keystone.compat.mixin;

import com.mojang.brigadier.CommandDispatcher;
import dev.keystone.compat.GameHooks;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 26.4 builds commands with {@code Commands.createVanilla}, which fills a dispatcher in
 * {@code registerVanillaCommands} and then snapshots it. The 26.3 {@code Commands.dispatcher}
 * field is gone, so {@link CommandsMixin} is skipped from 26.4 and this inject takes over.
 * {@code require = 0} because the method does not exist before 26.4.
 */
@Mixin(Commands.class)
abstract class CommandsRegistrationMixin {
    @Inject(method = "registerVanillaCommands", at = @At("RETURN"), require = 0)
    private static void keystone$register(CommandDispatcher<CommandSourceStack> dispatcher, Commands.CommandSelection sel,
            CommandBuildContext ctx, CallbackInfo ci) {
        GameHooks.commands(dispatcher, ctx, sel);
    }
}
