package net.neoforged.fml.util.thread;

import java.util.concurrent.ThreadFactory;
import net.neoforged.fml.LogicalSide;

/** A thread group tied to a logical side; Keystone starts the server thread in {@link SidedThreadGroups#SERVER}. */
public final class SidedThreadGroup extends ThreadGroup implements ThreadFactory {
    private final LogicalSide side;
    SidedThreadGroup(LogicalSide side) { super(side.name()); this.side = side; }
    public LogicalSide getSide() { return side; }
    @Override public Thread newThread(Runnable r) { return new Thread(this, r); }
}
