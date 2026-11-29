package net.neoforged.neoforge.client.model;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.minecraft.client.resources.model.UnbakedModel;

/** Reads an {@link UnbakedModel} from a block/item model JSON that declares a custom {@code loader}. */
@FunctionalInterface
public interface UnbakedModelLoader<T extends UnbakedModel> {
    T read(JsonObject json, JsonDeserializationContext context) throws JsonParseException;
}
