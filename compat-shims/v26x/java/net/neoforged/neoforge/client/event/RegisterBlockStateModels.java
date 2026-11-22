package net.neoforged.neoforge.client.event;

import com.mojang.serialization.MapCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.neoforge.client.model.block.CustomBlockModelDefinition;
import net.neoforged.neoforge.client.model.block.CustomUnbakedBlockStateModel;

/** Fired once before blockstate JSON is parsed so mods can register custom {@code "type"} / definition codecs. */
public class RegisterBlockStateModels extends Event implements IModBusEvent {
    private final ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends CustomUnbakedBlockStateModel>> modelIdMapper;
    private final ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends CustomBlockModelDefinition>> definitionIdMapper;

    public RegisterBlockStateModels(
            ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends CustomUnbakedBlockStateModel>> modelIdMapper,
            ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends CustomBlockModelDefinition>> definitionIdMapper) {
        this.modelIdMapper = modelIdMapper;
        this.definitionIdMapper = definitionIdMapper;
    }

    public void registerModel(Identifier id, MapCodec<? extends CustomUnbakedBlockStateModel> codec) {
        modelIdMapper.put(id, codec);
    }

    public void registerDefinition(Identifier id, MapCodec<? extends CustomBlockModelDefinition> codec) {
        definitionIdMapper.put(id, codec);
    }
}
