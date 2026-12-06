package dev.keystone.adapter.v26;

import dev.keystone.api.entity.MobModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

/** Mob renderer for a Keystone mob, using that mob's {@link MobModel} and texture. */
public class KeystoneMobRenderer extends MobRenderer<KeystoneMob, LivingEntityRenderState, KeystoneCustomModel> {
    private final Identifier texture;

    public KeystoneMobRenderer(EntityRendererProvider.Context ctx, Identifier texture, ModelLayerLocation layer, MobModel model) {
        super(ctx, new KeystoneCustomModel(ctx.bakeLayer(layer), model), 0.25f);
        this.texture = texture;
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) { return texture; }

    @Override
    public LivingEntityRenderState createRenderState() { return new LivingEntityRenderState(); }
}
