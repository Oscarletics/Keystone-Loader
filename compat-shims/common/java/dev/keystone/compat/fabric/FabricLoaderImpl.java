package dev.keystone.compat.fabric;

import dev.keystone.loader.KeystoneLoader;
import dev.keystone.loader.compat.CompatSupport;
import dev.keystone.loader.compat.ConvertedMod;
import dev.keystone.loader.compat.MiniJson;
import dev.keystone.loader.discovery.ModDiscovery;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.*;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.zip.ZipFile;

/** Keystone's answer to {@link FabricLoader}. */
public final class FabricLoaderImpl implements FabricLoader {
    /** The instance. */
    public static final FabricLoaderImpl INSTANCE = new FabricLoaderImpl();
    /** Fabric Loader / Fabric API versions Keystone reports (the APIs it implements are a subset; see COMPAT.md). */
    public static final String LOADER_VERSION = "0.16.14", FABRIC_API_VERSION = "0.92.0+keystone";
    /** Fabric API module ids reported as present. */
    static final String[] MODULES = {"fabric-api-base", "fabric-lifecycle-events-v1", "fabric-command-api-v2", "fabric-command-api-v1", "fabric-networking-api-v1",
            "fabric-events-interaction-v0", "fabric-item-group-api-v1", "fabric-resource-loader-v0", "fabric-rendering-v1", "fabric-key-binding-api-v1",
            "fabric-registry-sync-v0", "fabric-entity-events-v1", "fabric-message-api-v1", "fabric-api-lookup-api-v1"};

    private Map<String, Container> mods;
    private final Map<String, Object> instances = new ConcurrentHashMap<String, Object>();
    private Object game;

    private FabricLoaderImpl() {}

    synchronized Map<String, Container> mods() {
        if (mods != null) return mods;
        Map<String, Container> m = new LinkedHashMap<String, Container>();
        String mc = KeystoneLoader.gameVersion();
        m.put("minecraft", new Container(Meta.of("minecraft", mc, "Minecraft", ""), null, null));
        m.put("java", new Container(Meta.of("java", System.getProperty("java.specification.version"), "Java", ""), null, null));
        m.put("fabricloader", new Container(Meta.of("fabricloader", LOADER_VERSION, "Fabric Loader (Keystone compatibility)", ""), null, null));
        m.put("keystone", new Container(Meta.of("keystone", KeystoneLoader.VERSION, "Keystone", ""), null, null));
        Container api = new Container(Meta.of("fabric-api", FABRIC_API_VERSION, "Fabric API (Keystone compatibility)", ""), null, null);
        m.put("fabric-api", api); m.put("fabric", api);
        for (String id : MODULES) m.put(id, new Container(Meta.of(id, "1.0.0+keystone", id, ""), null, null));
        for (ConvertedMod c : CompatSupport.loaded()) {
            Map<String, Object> json = readFabricJson(c);
            Meta meta = json != null ? new Meta(json) : Meta.of(c.originalId, c.version, c.name, c.description);
            Container ct = new Container(meta, c.jar, c);
            m.put(meta.getId(), ct);
            for (String p : meta.getProvides()) m.putIfAbsent(p, ct);
        }
        for (ModDiscovery.Candidate k : KeystoneLoader.mods()) {
            if (k.manifest().origin() != null && !"keystone".equals(k.manifest().origin())) continue;
            m.putIfAbsent(k.manifest().id(), new Container(Meta.of(k.manifest().id(), k.manifest().version(), k.manifest().name(), k.manifest().description()), k.jar(), null));
        }
        return mods = m;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> readFabricJson(ConvertedMod c) {
        if (!"fabric".equals(c.loader)) return null;
        try (ZipFile z = new ZipFile(c.jar)) {
            if (z.getEntry("fabric.mod.json") == null) return null;
            try (InputStream in = z.getInputStream(z.getEntry("fabric.mod.json"))) {
                Object o = MiniJson.parse(new String(dev.keystone.loader.remap.JarRemapper.readAll(in), StandardCharsets.UTF_8));
                return o instanceof Map ? (Map<String, Object>) o : null;
            }
        } catch (Exception e) { return null; }
    }

    /** @param game the MinecraftServer or Minecraft client */
    public void setGameInstance(Object game) { if (this.game == null) this.game = game; }

    // ---- entrypoints ----

    @Override public <T> List<T> getEntrypoints(String key, Class<T> type) {
        List<T> r = new ArrayList<T>();
        for (EntrypointContainer<T> c : getEntrypointContainers(key, type)) r.add(c.getEntrypoint());
        return r;
    }

    @Override @SuppressWarnings("unchecked")
    public <T> List<EntrypointContainer<T>> getEntrypointContainers(String key, Class<T> type) {
        List<EntrypointContainer<T>> r = new ArrayList<EntrypointContainer<T>>();
        for (Container c : new LinkedHashSet<Container>(mods().values())) {
            Object eps = c.meta.json.get("entrypoints");
            if (!(eps instanceof Map)) continue;
            Object list = ((Map<String, Object>) eps).get(key);
            if (!(list instanceof List)) continue;
            for (Object e : (List<Object>) list) {
                final String value = e instanceof Map ? String.valueOf(((Map<String, Object>) e).get("value")) : String.valueOf(e);
                final T inst;
                try { inst = type.cast(create(value, type)); }
                catch (Throwable t) { throw new RuntimeException("Could not create entrypoint " + value + " (" + key + ") of " + c.meta.getId(), t); }
                final Container prov = c;
                r.add(new EntrypointContainer<T>() {
                    public T getEntrypoint() { return inst; }
                    public ModContainer getProvider() { return prov; }
                    public String getDefinition() { return value; }
                });
            }
        }
        return r;
    }

    /**
     * @param value "pkg.Class", "pkg.Class::staticField" or "pkg.Class::method" (static, or instance on a new object)
     * @param type the entrypoint interface (a method reference becomes an implementation of it)
     * @return the instance (one per class, shared between keys like Fabric)
     */
    Object create(String value, Class<?> type) throws Exception {
        String key = value.contains("::") ? value + "@" + type.getName() : value;
        Object o = instances.get(key);
        if (o != null) return o;
        ClassLoader l = FabricLoaderImpl.class.getClassLoader();
        int sep = value.indexOf("::");
        if (sep < 0) {
            Class<?> c = Class.forName(value, true, l);
            java.lang.reflect.Constructor<?> k = c.getDeclaredConstructor();
            k.setAccessible(true);
            o = k.newInstance();
        } else {
            Class<?> c = Class.forName(value.substring(0, sep), true, l);
            String member = value.substring(sep + 2);
            java.lang.reflect.Field f = null;
            try { f = c.getDeclaredField(member); } catch (NoSuchFieldException ignored) { }
            if (f != null) { f.setAccessible(true); o = f.get(null); }
            else o = methodProxy(c, member, type, l);
        }
        instances.put(key, o);
        return o;
    }

    /** Fabric's "Class::method" entrypoints: the interface's single abstract method calls that method. */
    private static Object methodProxy(Class<?> c, String name, Class<?> type, ClassLoader l) throws Exception {
        java.lang.reflect.Method target = null;
        for (java.lang.reflect.Method m : c.getDeclaredMethods()) if (m.getName().equals(name)) { if (target != null) throw new NoSuchMethodException("Ambiguous entrypoint method " + c.getName() + "::" + name); target = m; }
        if (target == null) throw new NoSuchFieldException(c.getName() + "::" + name + " is neither a field nor a method");
        target.setAccessible(true);
        Object owner = null;
        if (!java.lang.reflect.Modifier.isStatic(target.getModifiers())) {
            java.lang.reflect.Constructor<?> k = c.getDeclaredConstructor(); k.setAccessible(true); owner = k.newInstance();
        }
        final java.lang.reflect.Method m = target; final Object self = owner;
        return java.lang.reflect.Proxy.newProxyInstance(l, new Class<?>[]{type}, (proxy, method, args) -> {
            if (method.getDeclaringClass() == Object.class) {
                switch (method.getName()) {
                    case "hashCode": return System.identityHashCode(proxy);
                    case "equals": return proxy == args[0];
                    default: return c.getName() + "::" + name;
                }
            }
            if (method.isDefault()) return java.lang.reflect.InvocationHandler.invokeDefault(proxy, method, args);
            try { return m.invoke(self, args); } catch (java.lang.reflect.InvocationTargetException e) { throw e.getCause(); }
        });
    }

    // ---- the rest of the API ----

    private final ObjectShare share = new ObjectShare() {
        private final Map<String, Object> values = new ConcurrentHashMap<String, Object>();
        private final Map<String, List<BiConsumer<String, Object>>> waiting = new ConcurrentHashMap<String, List<BiConsumer<String, Object>>>();
        public Object get(String k) { return values.get(k); }
        public void whenAvailable(String k, BiConsumer<String, Object> c) {
            Object v = values.get(k);
            if (v != null) c.accept(k, v); else waiting.computeIfAbsent(k, x -> new ArrayList<BiConsumer<String, Object>>()).add(c);
        }
        public Object put(String k, Object v) { Object o = values.put(k, v); List<BiConsumer<String, Object>> w = waiting.remove(k); if (w != null) for (BiConsumer<String, Object> c : w) c.accept(k, v); return o; }
        public Object putIfAbsent(String k, Object v) { Object o = values.get(k); return o != null ? o : put(k, v); }
        public Object remove(String k) { return values.remove(k); }
    };

    private final MappingResolver resolver = new MappingResolver() {
        public Collection<String> getNamespaces() { return Arrays.asList("named", "intermediary", "official"); }
        public String getCurrentRuntimeNamespace() { return "intermediary"; }
        public String mapClassName(String ns, String name) { return name; }
        public String unmapClassName(String ns, String name) { return name; }
        public String mapFieldName(String ns, String owner, String name, String desc) { return name; }
        public String mapMethodName(String ns, String owner, String name, String desc) { return name; }
    };

    @Override public ObjectShare getObjectShare() { return share; }
    @Override public MappingResolver getMappingResolver() { return resolver; }
    @Override public Optional<ModContainer> getModContainer(String id) { return Optional.<ModContainer>ofNullable(mods().get(id)); }
    @Override public Collection<ModContainer> getAllMods() { return Collections.<ModContainer>unmodifiableCollection(new LinkedHashSet<ModContainer>(mods().values())); }
    @Override public boolean isModLoaded(String id) { return mods().containsKey(id); }
    @Override public boolean isDevelopmentEnvironment() { return false; }
    @Override public EnvType getEnvironmentType() { return "server".equals(System.getProperty("keystone.side")) ? EnvType.SERVER : EnvType.CLIENT; }
    @Override public Object getGameInstance() { return game; }
    @Override public Path getGameDir() { return Paths.get(".").toAbsolutePath().normalize(); }
    @Override public Path getConfigDir() { Path p = getGameDir().resolve("config"); p.toFile().mkdirs(); return p; }
    @Override public String[] getLaunchArguments(boolean sanitize) { return new String[0]; }
}
