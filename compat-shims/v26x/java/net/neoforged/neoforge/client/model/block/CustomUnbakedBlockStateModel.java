package net.neoforged.neoforge.client.model.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;

/** A custom unbaked blockstate variant, selected by the {@code "type"} field in a blockstate JSON. */
public interface CustomUnbakedBlockStateModel extends BlockStateModel.Unbaked {
    MapCodec<? extends CustomUnbakedBlockStateModel> codec();
}
