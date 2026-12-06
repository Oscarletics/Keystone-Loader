package dev.keystone.adapter.v1201;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Mob renderer for Keystone mites on 1.20.1. */
public class KeystoneMobRenderer extends MobRenderer<KeystoneMob, KeystoneMiteModel> {
    private final ResourceLocation texture;

    public KeystoneMobRenderer(EntityRendererProvider.Context ctx, ResourceLocation texture) {
        super(ctx, new KeystoneMiteModel(ctx.bakeLayer(EntityRenderers1201.MITE)), 0.25f);
        this.texture = texture;
    }

    @Override
    public ResourceLocation getTextureLocation(KeystoneMob entity) { return texture; }
}
