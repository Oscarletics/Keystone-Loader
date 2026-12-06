package dev.keystone.adapter.v1211;

import dev.keystone.api.entity.MobModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Mob renderer for a Keystone mob, using that mob's {@link MobModel} and texture. */
public class KeystoneMobRenderer extends MobRenderer<KeystoneMob, KeystoneCustomModel> {
    private final ResourceLocation texture;

    public KeystoneMobRenderer(EntityRendererProvider.Context ctx, ResourceLocation texture, ModelLayerLocation layer, MobModel model) {
        super(ctx, new KeystoneCustomModel(ctx.bakeLayer(layer), model), 0.25f);
        this.texture = texture;
    }

    @Override
    public ResourceLocation getTextureLocation(KeystoneMob entity) { return texture; }
}
