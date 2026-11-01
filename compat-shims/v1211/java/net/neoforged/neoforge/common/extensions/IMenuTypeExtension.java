package net.neoforged.neoforge.common.extensions;

import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.*;
import net.neoforged.neoforge.network.IContainerFactory;
public interface IMenuTypeExtension<T> {
    static <T extends AbstractContainerMenu> MenuType<T> create(IContainerFactory<T> factory) { return new MenuType<>(factory, FeatureFlags.VANILLA_SET); }
}
