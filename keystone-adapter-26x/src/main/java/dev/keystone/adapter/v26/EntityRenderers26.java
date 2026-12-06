package dev.keystone.adapter.v26;

import dev.keystone.api.entity.EntityDefinition;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;

import java.util.Map;

/** Client-only entity renderer and model-layer registration. */
public final class EntityRenderers26 {
    private EntityRenderers26() {}

    public static final ModelLayerLocation MITE = new ModelLayerLocation(Identifier.fromNamespaceAndPath("keystone", "mite"), "main");

    public static ModelLayerLocation layer(dev.keystone.api.Identifier id) {
        return new ModelLayerLocation(Wrappers.mc(id), "main");
    }

    /** 26.x builds an immutable provider map, so renderers are added when they are created. */
    public static void addTo(EntityRendererProvider.Context ctx, Map<EntityType<?>, EntityRenderer<?, ?>> map) {
        for (var e : ENTITIES_BOUND()) {
            Entities26.TypeW tw = (Entities26.TypeW) e.getValue();
            EntityDefinition d = Entities26.DEFINITIONS.get(e.getKey());
            if (d == null) continue;
            if (d.kind() == EntityDefinition.Kind.PROJECTILE) {
                @SuppressWarnings("unchecked")
                var type = (EntityType<KeystoneProjectile>) tw.mc();
                map.put(type, new ThrownItemRenderer<>(ctx, 0.75f, true));
            } else {
                @SuppressWarnings("unchecked")
                var type = (EntityType<KeystoneMob>) tw.mc();
                Identifier tex = Identifier.fromNamespaceAndPath(e.getKey().namespace(), "textures/entity/" + e.getKey().path() + ".png");
                map.put(type, new KeystoneMobRenderer(ctx, tex, layer(e.getKey()), MobModels.resolve(d)));
            }
        }
    }

    private static java.util.Set<java.util.Map.Entry<dev.keystone.api.Identifier, dev.keystone.api.entity.EntityType>> ENTITIES_BOUND() {
        return Entities26.ENTITIES.bound.entrySet();
    }
}
