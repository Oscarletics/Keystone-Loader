package net.neoforged.fml;

import java.util.function.*;
import java.util.stream.Stream;
/** Inter-mod messages between converted NeoForge mods. */
public final class InterModComms {
    public record IMCMessage(String senderModId, String modId, String method, Supplier<?> messageSupplier) {
        @SuppressWarnings("unchecked") public <T> Supplier<T> getMessageSupplier() { return (Supplier<T>) messageSupplier; }
    }
    private static final java.util.List<IMCMessage> Q = new java.util.concurrent.CopyOnWriteArrayList<>();
    private InterModComms() {}
    public static boolean sendTo(String modId, String method, Supplier<?> s) { return sendTo(ModLoadingContext.get().getActiveNamespace(), modId, method, s); }
    public static boolean sendTo(String sender, String modId, String method, Supplier<?> s) { Q.add(new IMCMessage(sender, modId, method, s)); return true; }
    public static Stream<IMCMessage> getMessages(String modId, Predicate<String> method) { return Q.stream().filter(m -> m.modId().equals(modId) && method.test(m.method())); }
    public static Stream<IMCMessage> getMessages(String modId) { return getMessages(modId, m -> true); }
}
