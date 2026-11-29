package net.neoforged.neoforge.client.model;

import com.google.common.collect.ImmutableMap;
import com.google.gson.Gson;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.io.Reader;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import net.neoforged.neoforge.client.event.ModelEvent;

/** Official 26.x entry for custom unbaked model loaders ({@code "loader": "mod:id"} in model JSON). */
public class UnbakedModelParser {
    private static volatile ImmutableMap<Identifier, UnbakedModelLoader<?>> LOADERS = ImmutableMap.of();
    private static volatile boolean initialized;
    /** CuboidModel.GSON after the mixin registers this parser's deserializer. Set from CuboidModelMixin. */
    public static volatile Gson GSON;

    public UnbakedModelParser() {}

    public static UnbakedModelLoader<?> get(Identifier name) {
        init();
        return LOADERS.get(name);
    }

    public static void init() {
        if (initialized) return;
        synchronized (UnbakedModelParser.class) {
            if (initialized) return;
            Map<Identifier, UnbakedModelLoader<?>> loaders = new HashMap<>();
            dev.keystone.compat.neoforge.NeoForgeRuntime.postAll(new ModelEvent.RegisterLoaders(loaders));
            LOADERS = ImmutableMap.copyOf(loaders);
            initialized = true;
            dev.keystone.loader.KeystoneLoader.log("Compat: registered " + LOADERS.size() + " unbaked model loader(s): " + LOADERS.keySet());
        }
    }

    public static UnbakedModel parse(Reader reader) {
        init();
        return GsonHelper.fromJson(gson(), reader, UnbakedModel.class);
    }

    private static Gson gson() {
        Gson gson = GSON;
        if (gson != null) return gson;
        try {
            Class.forName(CuboidModel.class.getName(), true, CuboidModel.class.getClassLoader());
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
        gson = GSON;
        if (gson == null) throw new IllegalStateException("CuboidModel.GSON is not ready for custom model loaders");
        return gson;
    }

    public static final class Deserializer implements JsonDeserializer<UnbakedModel> {
        public Deserializer() {}

        @Override
        public UnbakedModel deserialize(JsonElement json, Type type, JsonDeserializationContext ctx) throws JsonParseException {
            if (!json.isJsonObject()) throw new JsonParseException("Model JSON must be an object: " + json);
            JsonObject obj = json.getAsJsonObject();
            if (obj.has("loader")) {
                Identifier id;
                boolean optional = false;
                if (obj.get("loader").isJsonObject()) {
                    JsonObject loader = obj.getAsJsonObject("loader");
                    id = Identifier.parse(GsonHelper.getAsString(loader, "id"));
                    optional = GsonHelper.getAsBoolean(loader, "optional", false);
                } else {
                    id = Identifier.parse(GsonHelper.getAsString(obj, "loader"));
                }
                UnbakedModelLoader<?> custom = UnbakedModelParser.get(id);
                if (custom != null) return custom.read(obj, ctx);
                if (!optional) {
                    String known = LOADERS.keySet().stream().map(Identifier::toString).collect(Collectors.joining(", "));
                    throw new JsonParseException("Unknown model loader " + id + "; known: " + known);
                }
            }
            return ctx.deserialize(obj, CuboidModel.class);
        }
    }
}
