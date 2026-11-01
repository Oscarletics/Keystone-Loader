package net.neoforged.neoforge.event;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.*;
import net.neoforged.bus.api.Event;
public class RegisterCommandsEvent extends Event {
    private final CommandDispatcher<CommandSourceStack> d; private final Commands.CommandSelection sel; private final CommandBuildContext ctx;
    public RegisterCommandsEvent(CommandDispatcher<CommandSourceStack> d, Commands.CommandSelection sel, CommandBuildContext ctx) { this.d = d; this.sel = sel; this.ctx = ctx; }
    public CommandDispatcher<CommandSourceStack> getDispatcher() { return d; }
    public Commands.CommandSelection getCommandSelection() { return sel; }
    public CommandBuildContext getBuildContext() { return ctx; }
}
