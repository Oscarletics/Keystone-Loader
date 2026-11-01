package dev.keystone.compat.fabric;

import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.metadata.*;

import java.util.*;

/** {@link ModMetadata} from a parsed fabric.mod.json (or a synthesised one). */
final class Meta implements ModMetadata {
    final Map<String, Object> json;
    Meta(Map<String, Object> json) { this.json = json; }

    static Meta of(String id, String version, String name, String description) {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("id", id); m.put("version", version); m.put("name", name); m.put("description", description == null ? "" : description);
        return new Meta(m);
    }

    private String str(String k, String def) { Object o = json.get(k); return o instanceof String ? (String) o : def; }

    @Override public String getType() { return "fabric"; }
    @Override public String getId() { return str("id", "unknown"); }
    @Override @SuppressWarnings("unchecked") public Collection<String> getProvides() {
        Object o = json.get("provides"); return o instanceof List ? (List<String>) o : Collections.<String>emptyList();
    }
    @Override public Version getVersion() { return SimpleVersion.of(str("version", "0")); }
    @Override public ModEnvironment getEnvironment() {
        String e = str("environment", "*");
        return e.equals("client") ? ModEnvironment.CLIENT : e.equals("server") ? ModEnvironment.SERVER : ModEnvironment.UNIVERSAL;
    }
    @Override @SuppressWarnings("unchecked") public Collection<ModDependency> getDependencies() {
        List<ModDependency> r = new ArrayList<ModDependency>();
        String[][] kinds = {{"depends", "DEPENDS"}, {"recommends", "RECOMMENDS"}, {"suggests", "SUGGESTS"}, {"conflicts", "CONFLICTS"}, {"breaks", "BREAKS"}};
        for (String[] k : kinds) {
            Object o = json.get(k[0]);
            if (!(o instanceof Map)) continue;
            for (final String id : ((Map<String, Object>) o).keySet()) {
                final ModDependency.Kind kind = ModDependency.Kind.valueOf(k[1]);
                r.add(new ModDependency() {
                    public Kind getKind() { return kind; }
                    public String getModId() { return id; }
                    public boolean matches(Version v) { return true; }
                });
            }
        }
        return r;
    }
    @Override public String getName() { return str("name", getId()); }
    @Override public String getDescription() { return str("description", ""); }
    @Override public Collection<Person> getAuthors() { return people("authors"); }
    @Override public Collection<Person> getContributors() { return people("contributors"); }
    @SuppressWarnings("unchecked") private Collection<Person> people(String k) {
        List<Person> r = new ArrayList<Person>();
        Object o = json.get(k);
        if (o instanceof List) for (Object p : (List<Object>) o) {
            final String n = p instanceof String ? (String) p : p instanceof Map ? String.valueOf(((Map<String, Object>) p).get("name")) : String.valueOf(p);
            r.add(new Person() { public String getName() { return n; } public ContactInformation getContact() { return ContactInformation.EMPTY; } });
        }
        return r;
    }
    @Override @SuppressWarnings("unchecked") public ContactInformation getContact() {
        Object o = json.get("contact");
        if (!(o instanceof Map)) return ContactInformation.EMPTY;
        final Map<String, String> m = new LinkedHashMap<String, String>();
        for (Map.Entry<String, Object> e : ((Map<String, Object>) o).entrySet()) m.put(e.getKey(), String.valueOf(e.getValue()));
        return new ContactInformation() {
            public Optional<String> get(String key) { return Optional.ofNullable(m.get(key)); }
            public Map<String, String> asMap() { return Collections.unmodifiableMap(m); }
        };
    }
    @Override @SuppressWarnings("unchecked") public Collection<String> getLicense() {
        Object o = json.get("license");
        if (o instanceof String) return Collections.singletonList((String) o);
        return o instanceof List ? (List<String>) o : Collections.<String>emptyList();
    }
    @Override @SuppressWarnings("unchecked") public Optional<String> getIconPath(int size) {
        Object o = json.get("icon");
        if (o instanceof String) return Optional.of((String) o);
        if (o instanceof Map && !((Map<String, Object>) o).isEmpty()) return Optional.of(String.valueOf(((Map<String, Object>) o).values().iterator().next()));
        return Optional.empty();
    }
    @SuppressWarnings("unchecked") private Map<String, Object> custom() { Object o = json.get("custom"); return o instanceof Map ? (Map<String, Object>) o : Collections.<String, Object>emptyMap(); }
    @Override public boolean containsCustomValue(String key) { return custom().containsKey(key); }
    @Override public CustomValue getCustomValue(String key) { return custom().containsKey(key) ? Cv.of(custom().get(key)) : null; }
    @Override public Map<String, CustomValue> getCustomValues() {
        Map<String, CustomValue> r = new LinkedHashMap<String, CustomValue>();
        for (Map.Entry<String, Object> e : custom().entrySet()) r.put(e.getKey(), Cv.of(e.getValue()));
        return r;
    }

    /** CustomValue over MiniJson values. */
    static class Cv implements CustomValue {
        final Object v;
        Cv(Object v) { this.v = v; }
        static Cv of(Object v) { return v instanceof Map ? new Obj(v) : v instanceof List ? new Arr(v) : new Cv(v); }
        @Override public CvType getType() {
            return v instanceof Map ? CvType.OBJECT : v instanceof List ? CvType.ARRAY : v instanceof String ? CvType.STRING
                    : v instanceof Number ? CvType.NUMBER : v instanceof Boolean ? CvType.BOOLEAN : CvType.NULL;
        }
        @Override public CvObject getAsObject() { if (!(this instanceof Obj)) throw new ClassCastException("not an object"); return (Obj) this; }
        @Override public CvArray getAsArray() { if (!(this instanceof Arr)) throw new ClassCastException("not an array"); return (Arr) this; }
        @Override public String getAsString() { if (!(v instanceof String)) throw new ClassCastException("not a string"); return (String) v; }
        @Override public Number getAsNumber() { return (Number) v; }
        @Override public boolean getAsBoolean() { return (Boolean) v; }
    }

    static final class Obj extends Cv implements CustomValue.CvObject {
        Obj(Object v) { super(v); }
        @SuppressWarnings("unchecked") private Map<String, Object> map() { return (Map<String, Object>) v; }
        @Override public int size() { return map().size(); }
        @Override public boolean containsKey(String key) { return map().containsKey(key); }
        @Override public CustomValue get(String key) { return map().containsKey(key) ? of(map().get(key)) : null; }
        @Override public Iterator<Map.Entry<String, CustomValue>> iterator() {
            Map<String, CustomValue> r = new LinkedHashMap<String, CustomValue>();
            for (Map.Entry<String, Object> e : map().entrySet()) r.put(e.getKey(), of(e.getValue()));
            return r.entrySet().iterator();
        }
    }

    static final class Arr extends Cv implements CustomValue.CvArray {
        Arr(Object v) { super(v); }
        @SuppressWarnings("unchecked") private List<Object> list() { return (List<Object>) v; }
        @Override public int size() { return list().size(); }
        @Override public CustomValue get(int index) { return of(list().get(index)); }
        @Override public Iterator<CustomValue> iterator() { List<CustomValue> r = new ArrayList<CustomValue>(); for (Object o : list()) r.add(of(o)); return r.iterator(); }
    }
}
