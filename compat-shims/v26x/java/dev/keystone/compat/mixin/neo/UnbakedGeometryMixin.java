package dev.keystone.compat.mixin.neo;

import net.minecraft.client.resources.model.geometry.UnbakedGeometry;
import net.neoforged.neoforge.client.extensions.UnbakedGeometryExtension;
import org.spongepowered.asm.mixin.Mixin;

/** Official NeoForge: {@code UnbakedGeometry} extends {@link UnbakedGeometryExtension} (five-argument bake). */
@Mixin(UnbakedGeometry.class)
public interface UnbakedGeometryMixin extends UnbakedGeometryExtension {}
