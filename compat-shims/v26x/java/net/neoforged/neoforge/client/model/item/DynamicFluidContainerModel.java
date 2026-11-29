package net.neoforged.neoforge.client.model.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.Fluid;
import org.joml.Matrix4fc;

/**
 * Keystone stand-in for NeoForge's fluid_container item model. Parses the official JSON and bakes the base
 * (or particle) texture as a cuboid so the item is visible; a full fluid-mask composite is not drawn yet.
 */
public final class DynamicFluidContainerModel {
    private DynamicFluidContainerModel() {}

    public record Textures(Optional<Material> particle, Optional<Material> base, Optional<Material> fluid, Optional<Material> cover) {
        public static final Codec<Textures> CODEC = RecordCodecBuilder.create(i -> i.group(
                Material.CODEC.optionalFieldOf("particle").forGetter(Textures::particle),
                Material.CODEC.optionalFieldOf("base").forGetter(Textures::base),
                Material.CODEC.optionalFieldOf("fluid").forGetter(Textures::fluid),
                Material.CODEC.optionalFieldOf("cover").forGetter(Textures::cover)
        ).apply(i, Textures::new));
    }

    public record Unbaked(Textures textures, Fluid fluid, boolean flipGas, boolean coverIsMask, boolean applyFluidLuminosity, boolean forceOpaqueFluid) implements ItemModel.Unbaked {
        public Unbaked(Textures textures, Fluid fluid, boolean flipGas, boolean coverIsMask, boolean applyFluidLuminosity) {
            this(textures, fluid, flipGas, coverIsMask, applyFluidLuminosity, false);
        }

        public static final MapCodec<Unbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Textures.CODEC.fieldOf("textures").forGetter(Unbaked::textures),
                BuiltInRegistries.FLUID.byNameCodec().fieldOf("fluid").forGetter(Unbaked::fluid),
                Codec.BOOL.optionalFieldOf("flip_gas", false).forGetter(Unbaked::flipGas),
                Codec.BOOL.optionalFieldOf("cover_is_mask", true).forGetter(Unbaked::coverIsMask),
                Codec.BOOL.optionalFieldOf("apply_fluid_luminosity", true).forGetter(Unbaked::applyFluidLuminosity),
                Codec.BOOL.optionalFieldOf("force_opaque_fluid", false).forGetter(Unbaked::forceOpaqueFluid)
        ).apply(i, Unbaked::new));

        @Override public MapCodec<? extends ItemModel.Unbaked> type() { return MAP_CODEC; }

        @Override
        public void resolveDependencies(ResolvableModel.Resolver resolver) {
            textures.base().map(Material::sprite).ifPresent(id -> resolver.markDependency(modelId(id)));
            textures.particle().map(Material::sprite).ifPresent(id -> resolver.markDependency(modelId(id)));
        }

        @Override
        public ItemModel bake(ItemModel.BakingContext ctx, Matrix4fc transform) {
            Identifier model = textures.base().or(textures::particle).map(Material::sprite).map(Unbaked::modelId).orElse(null);
            if (model != null) {
                return new CuboidItemModelWrapper.Unbaked(model, Optional.empty(), List.of()).bake(ctx, transform);
            }
            return ctx.missingItemModel(transform);
        }

        /** Item textures in 26.x cuboid models are model ids under the item path. */
        private static Identifier modelId(Identifier sprite) {
            return sprite;
        }
    }
}
