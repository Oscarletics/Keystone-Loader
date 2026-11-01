package net.neoforged.neoforge.client.event;

import java.util.function.Supplier;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.block.entity.*;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
public abstract class EntityRenderersEvent extends Event implements IModBusEvent {
    public static class RegisterLayerDefinitions extends EntityRenderersEvent {
        public void registerLayerDefinition(ModelLayerLocation loc, Supplier<LayerDefinition> sup) { dev.keystone.compat.ClientContentHooks.LAYERS.put(loc, sup); }
    }
    public static class RegisterRenderers extends EntityRenderersEvent {
        public <T extends Entity> void registerEntityRenderer(EntityType<? extends T> type, EntityRendererProvider<T> p) { EntityRenderers.register(type, p); }
        public <T extends BlockEntity> void registerBlockEntityRenderer(BlockEntityType<? extends T> type, BlockEntityRendererProvider<T> p) { BlockEntityRenderers.register(type, p); }
    }
}
