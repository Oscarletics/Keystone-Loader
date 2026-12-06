package dev.keystone.adapter.v26;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

/** Mob renderer for Keystone mites on 26.x. */
public class KeystoneMobRenderer extends MobRenderer<KeystoneMob, LivingEntityRenderState, KeystoneMiteModel> {
    private final Identifier texture;

    public KeystoneMobRenderer(EntityRendererProvider.Context ctx, Identifier texture) {
        super(ctx, new KeystoneMiteModel(ctx.bakeLayer(EntityRenderers26.MITE)), 0.25f);
        this.texture = texture;
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) { return texture; }

    @Override
    public LivingEntityRenderState createRenderState() { return new LivingEntityRenderState(); }
}
