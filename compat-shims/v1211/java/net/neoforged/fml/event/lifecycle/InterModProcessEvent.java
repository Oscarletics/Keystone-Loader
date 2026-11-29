package net.neoforged.fml.event.lifecycle;

import java.util.function.Predicate;
import java.util.stream.Stream;
import net.neoforged.fml.InterModComms;

public class InterModProcessEvent extends ParallelDispatchEvent {
    public InterModProcessEvent(net.neoforged.fml.ModContainer c) { super(c); }
    /** The messages other mods sent to this mod. */
    public Stream<InterModComms.IMCMessage> getIMCStream() { return InterModComms.getMessages(getContainer().getModId()); }
    public Stream<InterModComms.IMCMessage> getIMCStream(Predicate<String> method) { return InterModComms.getMessages(getContainer().getModId(), method); }
}
