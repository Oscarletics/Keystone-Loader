package dev.keystone.loader.config;

import dev.keystone.api.config.ConfigSpec;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Every config registered through {@code ModContext.config}. Adapters use this to drive the
 * in-game config screen, file-reload checks and server-to-client sync.
 */
public final class ConfigRegistry {
    private ConfigRegistry() {}

    /** One registered config. */
    public static final class Entry {
        public final String modId;
        public final ConfigSpec spec;
        public final ConfigFile file;
        Entry(String modId, ConfigSpec spec, ConfigFile file) {
            this.modId = modId; this.spec = spec; this.file = file;
        }
    }

    private static final Map<String, Entry> ENTRIES = new LinkedHashMap<String, Entry>();
    private static Consumer<String> broadcaster;
    /** Set while applying a client overlay so an integrated server does not re-broadcast into a packet loop. */
    private static final ThreadLocal<Boolean> SUPPRESS_BROADCAST = ThreadLocal.withInitial(() -> Boolean.FALSE);

    /**
     * @param modId mod id
     * @param spec spec
     * @param file loaded file
     */
    public static synchronized void register(String modId, ConfigSpec spec, ConfigFile file) {
        Entry e = new Entry(modId, spec, file);
        ENTRIES.put(modId, e);
        if (spec.isSynced()) {
            file.onChange(() -> {
                if (Boolean.TRUE.equals(SUPPRESS_BROADCAST.get())) return;
                Consumer<String> b = broadcaster;
                if (b != null) b.accept(modId);
            });
        }
    }

    /** @param modId mod id @return the entry, or {@code null} */
    public static synchronized Entry get(String modId) { return ENTRIES.get(modId); }

    /** @return all registered configs, in registration order */
    public static synchronized Collection<Entry> all() { return Collections.unmodifiableList(new ArrayList<Entry>(ENTRIES.values())); }

    /**
     * Called by the server adapter to push synced configs to every player.
     * @param broadcaster receives the mod id that changed (or {@code *} for all)
     */
    public static void setBroadcaster(Consumer<String> broadcaster) { ConfigRegistry.broadcaster = broadcaster; }

    /** @return the current broadcaster, or {@code null} */
    public static Consumer<String> broadcaster() { return broadcaster; }

    /** Drops every remote overlay (client disconnect). */
    public static void clearRemotes() {
        suppressBroadcast(() -> {
            synchronized (ConfigRegistry.class) {
                for (Entry e : ENTRIES.values()) e.file.clearRemote();
            }
        });
    }

    private static void suppressBroadcast(Runnable action) {
        boolean prev = Boolean.TRUE.equals(SUPPRESS_BROADCAST.get());
        SUPPRESS_BROADCAST.set(Boolean.TRUE);
        try { action.run(); }
        finally { SUPPRESS_BROADCAST.set(prev); }
    }

    /**
     * Re-reads any config file whose mtime is newer than when it was last loaded or saved.
     */
    public static void tickReload() {
        List<Entry> snapshot;
        synchronized (ConfigRegistry.class) { snapshot = new ArrayList<Entry>(ENTRIES.values()); }
        for (Entry e : snapshot) {
            try {
                if (!Files.exists(e.file.file())) continue;
                long m = Files.getLastModifiedTime(e.file.file()).toMillis();
                if (m > e.file.loadedMtime()) e.file.reload();
            } catch (IOException ignored) {}
        }
    }

    /**
     * Encodes every synced config (or just {@code modId} if not {@code null}).
     * @param modId a single mod, or {@code null} for all synced configs
     * @return packet bytes
     */
    public static byte[] encodeSync(String modId) {
        List<Entry> list = new ArrayList<Entry>();
        synchronized (ConfigRegistry.class) {
            if (modId != null) {
                Entry e = ENTRIES.get(modId);
                if (e != null && e.spec.isSynced()) list.add(e);
            } else {
                for (Entry e : ENTRIES.values()) if (e.spec.isSynced()) list.add(e);
            }
        }
        try {
            ByteArrayOutputStream raw = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(raw);
            out.writeInt(list.size());
            for (Entry e : list) {
                out.writeUTF(e.modId);
                Map<String, String> snap = e.file.snapshotFormatted();
                out.writeInt(snap.size());
                for (Map.Entry<String, String> kv : snap.entrySet()) {
                    out.writeUTF(kv.getKey());
                    out.writeUTF(kv.getValue());
                }
            }
            out.flush();
            return raw.toByteArray();
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    /**
     * Applies a payload produced by {@link #encodeSync(String)} on the client.
     * Does not re-broadcast, which would loop on an integrated server where the client
     * and server share this registry.
     * @param data payload
     */
    public static void applySync(byte[] data) {
        suppressBroadcast(() -> {
            try {
                DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
                int n = in.readInt();
                for (int i = 0; i < n; i++) {
                    String id = in.readUTF();
                    int kn = in.readInt();
                    Map<String, String> formatted = new LinkedHashMap<String, String>();
                    for (int j = 0; j < kn; j++) formatted.put(in.readUTF(), in.readUTF());
                    Entry e = get(id);
                    if (e != null && e.spec.isSynced()) e.file.applyRemote(formatted);
                }
            } catch (IOException e) { throw new UncheckedIOException(e); }
        });
    }

    /**
     * Encodes a client-to-server change request.
     * @param modId mod id
     * @param formatted path to formatted values
     * @return packet bytes
     */
    public static byte[] encodeChange(String modId, Map<String, String> formatted) {
        try {
            ByteArrayOutputStream raw = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(raw);
            out.writeUTF(modId);
            out.writeInt(formatted.size());
            for (Map.Entry<String, String> kv : formatted.entrySet()) {
                out.writeUTF(kv.getKey());
                out.writeUTF(kv.getValue());
            }
            out.flush();
            return raw.toByteArray();
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    /**
     * Applies a change request on the server. Invalid keys or values are ignored (the rest apply).
     * @param data payload
     * @return the mod id, or {@code null} if the mod is unknown
     */
    public static String applyChange(byte[] data) {
        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
            String id = in.readUTF();
            Entry e = get(id);
            if (e == null) return null;
            int n = in.readInt();
            for (int i = 0; i < n; i++) {
                String path = in.readUTF();
                String raw = in.readUTF();
                ConfigSpec.Key<?> key = null;
                for (ConfigSpec.Key<?> k : e.spec.keys()) if (k.path().equals(path)) { key = k; break; }
                if (key == null) continue;
                Object parsed = ConfigFile.parse(key, raw);
                if (parsed == null) continue;
                setUnchecked(e.file, key, parsed);
            }
            return id;
        } catch (IOException ex) { throw new UncheckedIOException(ex); }
    }

    @SuppressWarnings("unchecked")
    private static <T> void setUnchecked(ConfigFile file, ConfigSpec.Key<T> key, Object value) {
        file.set(key, (T) value);
    }

    /**
     * Encodes a persistent-data store for a client sync packet.
     * @param data the store
     * @return bytes
     */
    public static byte[] encodeData(dev.keystone.api.block.PersistentData data) {
        try {
            ByteArrayOutputStream raw = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(raw);
            writeData(out, data);
            out.flush();
            return raw.toByteArray();
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    /**
     * @param data bytes from {@link #encodeData}
     * @return a new store
     */
    public static dev.keystone.api.block.PersistentData decodeData(byte[] data) {
        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
            dev.keystone.api.block.PersistentData d = new dev.keystone.api.block.PersistentData();
            readData(in, d);
            return d;
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    static void writeData(DataOutputStream out, dev.keystone.api.block.PersistentData data) throws IOException {
        out.writeInt(data.intKeys().size());
        for (String k : data.intKeys()) { out.writeUTF(k); out.writeInt(data.getInt(k, 0)); }
        out.writeInt(data.stringKeys().size());
        for (String k : data.stringKeys()) { out.writeUTF(k); out.writeUTF(data.getString(k, "")); }
        out.writeInt(data.booleanKeys().size());
        for (String k : data.booleanKeys()) { out.writeUTF(k); out.writeBoolean(data.getBoolean(k, false)); }
    }

    static void readData(DataInputStream in, dev.keystone.api.block.PersistentData data) throws IOException {
        int ni = in.readInt();
        for (int i = 0; i < ni; i++) data.putInt(in.readUTF(), in.readInt());
        int ns = in.readInt();
        for (int i = 0; i < ns; i++) data.putString(in.readUTF(), in.readUTF());
        int nb = in.readInt();
        for (int i = 0; i < nb; i++) data.putBoolean(in.readUTF(), in.readBoolean());
    }
}
