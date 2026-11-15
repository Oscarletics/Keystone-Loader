package net.fabricmc.fabric.api.client.command.v2;

import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.commands.CommandBuildContext;

/** Registers client-side commands; fired each time the server sends its command tree (join, permission changes). */
@FunctionalInterface
public interface ClientCommandRegistrationCallback {
    Event<ClientCommandRegistrationCallback> EVENT = EventFactory.createArrayBacked(ClientCommandRegistrationCallback.class,
        ls -> (d, ctx) -> { for (ClientCommandRegistrationCallback l : ls) l.register(d, ctx); });
    void register(CommandDispatcher<FabricClientCommandSource> dispatcher, CommandBuildContext context);
}
