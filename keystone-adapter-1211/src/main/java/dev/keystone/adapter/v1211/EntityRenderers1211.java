package dev.keystone.adapter.v1211;

import dev.keystone.api.entity.EntityDefinition;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

import java.util.Map;

/** Client-only entity renderer and model-layer registration. */
public final class EntityRenderers1211 {
    private EntityRenderers1211() {}

    public static ModelLayerLocation layer(dev.keystone.api.Identifier id) {
        return new ModelLayerLocation(Wrappers.mc(id), "main");
    }

    public static final ModelLayerLocation MITE = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("keystone", "mite"), "main");

    public static void addTo(EntityRendererProvider.Context ctx, Map<EntityType<?>, EntityRenderer<?>> map) {
        for (var e : Entities1211.ENTITIES.bound.entrySet()) {
            Entities1211.TypeW tw = (Entities1211.TypeW) e.getValue();
            EntityDefinition d = Entities1211.DEFINITIONS.get(e.getKey());
            if (d == null) continue;
            if (d.kind() == EntityDefinition.Kind.PROJECTILE) {
                @SuppressWarnings("unchecked")
                var type = (EntityType<KeystoneProjectile>) tw.mc();
                map.put(type, new ThrownItemRenderer<>(ctx, 0.75f, true));
            } else {
                @SuppressWarnings("unchecked")
                var type = (EntityType<KeystoneMob>) tw.mc();
                ResourceLocation tex = ResourceLocation.fromNamespaceAndPath(e.getKey().namespace(), "textures/entity/" + e.getKey().path() + ".png");
                map.put(type, new KeystoneMobRenderer(ctx, tex, layer(e.getKey()), MobModels.resolve(d)));
            }
        }
    }
}
