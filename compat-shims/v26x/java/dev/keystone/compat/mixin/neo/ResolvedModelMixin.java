package dev.keystone.compat.mixin.neo;

import net.minecraft.client.resources.model.ResolvedModel;
import net.neoforged.neoforge.client.extensions.ResolvedModelExtension;
import org.spongepowered.asm.mixin.Mixin;

/** Official NeoForge: {@code ResolvedModel} extends {@link ResolvedModelExtension}. */
@Mixin(ResolvedModel.class)
public interface ResolvedModelMixin extends ResolvedModelExtension {}
