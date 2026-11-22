package dev.keystone.compat.mixin.neo;

import dev.keystone.compat.neoforge.BakedQuadHooks;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import org.spongepowered.asm.mixin.Mixin;

/** Official NeoForge adds {@code ambientOcclusion} to {@link BakedQuad.MaterialInfo}. */
@Mixin(BakedQuad.MaterialInfo.class)
public abstract class BakedQuadMaterialInfoMixin {
    public boolean ambientOcclusion() {
        return BakedQuadHooks.ambientOcclusion(this);
    }
}
