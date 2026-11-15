package dev.keystone.compat.mixin.neo;

import net.minecraft.server.MinecraftServer;
import net.neoforged.fml.util.thread.SidedThreadGroups;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Starts the server thread in FML's SERVER thread group, which mods check to tell the logical side (as NeoForge does). */
@Mixin(MinecraftServer.class)
public abstract class ServerThreadGroupMixin {
    @Redirect(method = "spin", at = @At(value = "NEW", target = "(Ljava/lang/Runnable;Ljava/lang/String;)Ljava/lang/Thread;"))
    private static Thread keystone$serverGroup(Runnable r, String name) { return new Thread(SidedThreadGroups.SERVER, r, name); }
}
