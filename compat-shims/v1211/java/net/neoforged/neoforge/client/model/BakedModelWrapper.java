package net.neoforged.neoforge.client.model;

import java.util.List;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

/** A baked model that forwards everything to {@link #originalModel}; subclasses override what they change. */
public abstract class BakedModelWrapper<T extends BakedModel> implements BakedModel {
    protected final T originalModel;
    public BakedModelWrapper(T originalModel) { this.originalModel = originalModel; }

    @Override public List<BakedQuad> getQuads(BlockState s, Direction d, RandomSource r) { return originalModel.getQuads(s, d, r); }
    @Override public boolean useAmbientOcclusion() { return originalModel.useAmbientOcclusion(); }
    @Override public boolean isGui3d() { return originalModel.isGui3d(); }
    @Override public boolean usesBlockLight() { return originalModel.usesBlockLight(); }
    @Override public boolean isCustomRenderer() { return originalModel.isCustomRenderer(); }
    @Override public TextureAtlasSprite getParticleIcon() { return originalModel.getParticleIcon(); }
    @Override public ItemTransforms getTransforms() { return originalModel.getTransforms(); }
    @Override public ItemOverrides getOverrides() { return originalModel.getOverrides(); }

    // NeoForge IBakedModelExtension methods (forwarded through Keystone's adapters so wrapped NeoForge models keep theirs)
    public List<BakedQuad> getQuads(BlockState s, Direction d, RandomSource r, ModelData data, RenderType type) { return dev.keystone.compat.neoforge.ClientPatched.getQuads(originalModel, s, d, r, data, type); }
    public BakedModel applyTransform(ItemDisplayContext ctx, PoseStack pose, boolean leftHand) { return dev.keystone.compat.neoforge.ClientPatched.applyTransform(originalModel, ctx, pose, leftHand); }
    public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) { return dev.keystone.compat.neoforge.ClientPatched.getRenderPasses(originalModel, stack, fabulous); }
    public TextureAtlasSprite getParticleIcon(ModelData data) { return dev.keystone.compat.neoforge.ClientPatched.getParticleIcon(originalModel, data); }
    public ModelData getModelData(net.minecraft.world.level.BlockAndTintGetter level, net.minecraft.core.BlockPos pos, BlockState state, ModelData data) { return data; }
}
