package net.neoforged.neoforge.client.model.block;

import com.mojang.serialization.MapCodec;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/** A custom whole blockstate definition, selected by {@code "neoforge:definition_type"} in a blockstate JSON. */
public interface CustomBlockModelDefinition {
    Map<BlockState, BlockStateModel.UnbakedRoot> instantiate(StateDefinition<Block, BlockState> definition, Supplier<String> name);
    MapCodec<? extends CustomBlockModelDefinition> codec();
}
