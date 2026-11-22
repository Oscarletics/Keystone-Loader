package net.neoforged.neoforge.client.event;

import com.google.common.collect.ImmutableList;
import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

public abstract class RegisterColorHandlersEvent extends Event implements IModBusEvent {
    public static class BlockTintSources extends RegisterColorHandlersEvent {
        private final BlockColors colors;
        public BlockTintSources(BlockColors colors) { this.colors = colors; }
        public BlockColors getBlockColors() { return colors; }
        public void register(List<BlockTintSource> sources, Block... blocks) { colors.register(sources, blocks); }
    }
    public static class ItemTintSources extends RegisterColorHandlersEvent {
        private final ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends ItemTintSource>> mapper;
        public ItemTintSources(ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends ItemTintSource>> mapper) { this.mapper = mapper; }
        public void register(Identifier id, MapCodec<? extends ItemTintSource> codec) { mapper.put(id, codec); }
    }
    public static class ColorResolvers extends RegisterColorHandlersEvent {
        private final ImmutableList.Builder<ColorResolver> builder;
        public ColorResolvers(ImmutableList.Builder<ColorResolver> builder) { this.builder = builder; }
        public void register(ColorResolver resolver) { builder.add(resolver); }
    }
}
