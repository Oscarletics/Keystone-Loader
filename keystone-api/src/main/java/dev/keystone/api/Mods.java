package dev.keystone.api;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Cross-mod hooks: which mods are loaded, plus a small inter-mod API registry and message queue so mods can talk
 * without a compile-time dependency on each other. Works the same for Java and Python mods.
 * <pre>{@code
 * if (Mods.isLoaded("pythonberries")) { ... }
 * Mods.provide("glowberries:api", new GlowApi());                       // in glowberries
 * Mods.whenAvailable("glowberries:api", api -> ((GlowApi) api).hello());  // in another mod, any load order
 * ctx.interMod().send("pythonberries", "greet", "hi");                  // queued until pythonberries listens
 * ctx.interMod().onMessage(msg -> log(msg.sender() + " sent " + msg.method()));
 * }</pre>
 */
public final class Mods {
    private Mods() {}

    /** What the loader supplies (installed by the loader at startup). */
    public interface Provider {
        /** @return every loaded mod: Keystone (Java and Python) and converted Fabric/NeoForge mods */ List<ModInfo> all();
        /** @param version a version @param range a range such as {@code >=1.2 <2} @return whether it matches */ boolean matches(String version, String range);
    }

    /** One inter-mod message. */
    public static final class Message {
        private final String sender, target, method; private final Object payload;
        Message(String sender, String target, String method, Object payload) { this.sender = sender; this.target = target; this.method = method; this.payload = payload; }
        /** @return sending mod id */ public String sender() { return sender; }
        /** @return receiving mod id */ public String target() { return target; }
        /** @return what the message is about */ public String method() { return method; }
        /** @return the payload (any object; null allowed) */ public Object payload() { return payload; }
        @Override public String toString() { return sender + " -> " + target + ": " + method; }
    }

    /** Per-mod messaging, from {@link ModContext#interMod()}. */
    public static final class InterMod {
        private final String modId;
        InterMod(String modId) { this.modId = modId; }
        /**
         * Sends a message; it is delivered at once if the target listens, otherwise queued until it does.
         * @param targetMod receiving mod id
         * @param method what it is about
         * @param payload any object
         */
        public void send(String targetMod, String method, Object payload) { deliver(new Message(modId, targetMod, method, payload)); }
        /**
         * Listens for messages to this mod (queued ones are delivered now).
         * @param handler the handler
         */
        public void onMessage(Consumer<Message> handler) { listen(modId, handler); }
        /** @return this mod's id */ public String modId() { return modId; }
    }

    private static volatile Provider provider;
    private static final Map<String, Object> APIS = new LinkedHashMap<String, Object>();
    private static final Map<String, List<Consumer<Object>>> WAITING = new LinkedHashMap<String, List<Consumer<Object>>>();
    private static final Map<String, List<Consumer<Message>>> LISTENERS = new LinkedHashMap<String, List<Consumer<Message>>>();
    private static final Map<String, List<Message>> QUEUED = new LinkedHashMap<String, List<Message>>();

    /** @param p the loader's provider (called once by the loader) */
    public static void install(Provider p) { provider = p; }

    private static Provider p() {
        Provider x = provider;
        if (x == null) throw new IllegalStateException("Mods is not available yet: is this running inside the Keystone loader?");
        return x;
    }

    /** @return every loaded mod */ public static List<ModInfo> all() { return Collections.unmodifiableList(new ArrayList<ModInfo>(p().all())); }
    /** @param modId a mod id @return the mod, if loaded */
    public static Optional<ModInfo> get(String modId) {
        for (ModInfo m : p().all()) if (m.id().equals(modId)) return Optional.of(m);
        return Optional.empty();
    }
    /** @param modId a mod id @return whether it is loaded */ public static boolean isLoaded(String modId) { return get(modId).isPresent(); }
    /**
     * @param modId a mod id
     * @param versionRange e.g. {@code >=1.2 <2.0}
     * @return whether it is loaded in a matching version
     */
    public static boolean isLoaded(String modId, String versionRange) {
        Optional<ModInfo> m = get(modId);
        return m.isPresent() && p().matches(m.get().version(), versionRange);
    }

    /**
     * Publishes an API object under a key (by convention {@code <modid>:<name>}); callbacks waiting for it run now.
     * @param key the key
     * @param api the object (a Java object, or a Python object/function)
     */
    public static void provide(String key, Object api) {
        if (key == null || api == null) throw new IllegalArgumentException("key and api are required");
        List<Consumer<Object>> waiting;
        synchronized (APIS) {
            if (APIS.containsKey(key)) throw new IllegalStateException("API " + key + " is already provided");
            APIS.put(key, api);
            waiting = WAITING.remove(key);
        }
        if (waiting != null) for (Consumer<Object> c : waiting) c.accept(api);
    }
    /**
     * Publishes a function as an API, so Java callers get a {@link java.util.function.Function} even when it is
     * written in Python. Read it back with {@code api(key, Function.class)} or {@link #call}.
     * @param key the key
     * @param fn the function
     */
    public static void provideFunction(String key, java.util.function.Function<Object, Object> fn) { provide(key, fn); }
    /**
     * Calls a function API published with {@link #provideFunction}.
     * @param key the key
     * @param argument passed to the function
     * @return its result
     * @throws IllegalStateException if no function is provided under the key
     */
    @SuppressWarnings("unchecked")
    public static Object call(String key, Object argument) {
        Optional<Object> o = api(key);
        if (!o.isPresent() || !(o.get() instanceof java.util.function.Function)) throw new IllegalStateException("No function API " + key);
        return ((java.util.function.Function<Object, Object>) o.get()).apply(argument);
    }
    /** @param key the key @return the API, if provided yet */
    public static Optional<Object> api(String key) { synchronized (APIS) { return Optional.ofNullable(APIS.get(key)); } }
    /**
     * @param key the key
     * @param type the expected type
     * @param <T> the type
     * @return the API cast to the type, if provided and of that type
     */
    public static <T> Optional<T> api(String key, Class<T> type) {
        Optional<Object> o = api(key);
        return o.isPresent() && type.isInstance(o.get()) ? Optional.of(type.cast(o.get())) : Optional.<T>empty();
    }
    /**
     * Runs the callback when the API is provided (at once if it already is), so load order does not matter.
     * @param key the key
     * @param callback receives the API
     */
    public static void whenAvailable(String key, Consumer<Object> callback) {
        Object now;
        synchronized (APIS) {
            now = APIS.get(key);
            if (now == null) {
                List<Consumer<Object>> l = WAITING.get(key);
                if (l == null) { l = new ArrayList<Consumer<Object>>(); WAITING.put(key, l); }
                l.add(callback);
                return;
            }
        }
        callback.accept(now);
    }
    /** @return keys of every provided API */ public static List<String> apis() { synchronized (APIS) { return new ArrayList<String>(APIS.keySet()); } }

    /** @param modId the mod @return its messaging handle */ public static InterMod interMod(String modId) { return new InterMod(modId); }

    static void deliver(Message m) {
        List<Consumer<Message>> ls;
        synchronized (LISTENERS) {
            ls = LISTENERS.get(m.target());
            if (ls == null) {
                List<Message> q = QUEUED.get(m.target());
                if (q == null) { q = new ArrayList<Message>(); QUEUED.put(m.target(), q); }
                q.add(m);
                return;
            }
            ls = new ArrayList<Consumer<Message>>(ls);
        }
        for (Consumer<Message> c : ls) c.accept(m);
    }

    static void listen(String modId, Consumer<Message> handler) {
        List<Message> queued;
        synchronized (LISTENERS) {
            List<Consumer<Message>> l = LISTENERS.get(modId);
            if (l == null) { l = new ArrayList<Consumer<Message>>(); LISTENERS.put(modId, l); }
            l.add(handler);
            queued = QUEUED.remove(modId);
        }
        if (queued != null) for (Message m : queued) handler.accept(m);
    }

    /** @param modId a mod id @return messages queued for it (not yet delivered) */
    public static int queuedFor(String modId) { synchronized (LISTENERS) { List<Message> q = QUEUED.get(modId); return q == null ? 0 : q.size(); } }
}
