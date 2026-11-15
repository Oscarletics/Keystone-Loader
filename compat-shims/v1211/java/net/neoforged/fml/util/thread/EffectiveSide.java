package net.neoforged.fml.util.thread;

import net.neoforged.fml.LogicalSide;

/** SERVER on the server thread (and threads it started in its group), CLIENT elsewhere, as in FML. */
public class EffectiveSide {
    public static LogicalSide get() {
        return Thread.currentThread().getThreadGroup() instanceof SidedThreadGroup g ? g.getSide() : LogicalSide.CLIENT;
    }
}
