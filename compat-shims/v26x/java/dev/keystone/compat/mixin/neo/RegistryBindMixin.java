package dev.keystone.compat.mixin.neo;

import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Binds a holder's value as soon as it is registered, as NeoForge does (vanilla waits for the registry to freeze),
 * so NeoForge mods can read {@code Attributes.MAX_HEALTH.value()} or earlier entries while registering.
 */
@Mixin(MappedRegistry.class)
abstract class RegistryBindMixin<T> {
    @Inject(method = "register(Lnet/minecraft/resources/ResourceKey;Ljava/lang/Object;Lnet/minecraft/core/RegistrationInfo;)Lnet/minecraft/core/Holder$Reference;", at = @At("RETURN"))
    private void keystone$bind(ResourceKey<T> key, T value, RegistrationInfo info, CallbackInfoReturnable<Holder.Reference<T>> cir) {
        Holder.Reference<T> h = cir.getReturnValue();
        if (h != null && !h.isBound()) h.bindValue(value);
        dev.keystone.compat.GameHooks.registered(key, value);
        if (value instanceof net.minecraft.world.item.BlockItem bi) keystone$blockItem(bi);
    }

    /**
     * Vanilla only fills Item.BY_BLOCK from Items.registerItem, and Block.asItem() caches its first answer, so a
     * mod BlockItem registered straight into the registry (NeoForge DeferredRegister) could leave its block
     * reporting AIR forever. Map it and drop a stale AIR cache.
     */
    private static void keystone$blockItem(net.minecraft.world.item.BlockItem bi) {
        bi.registerBlocks(net.minecraft.world.item.Item.BY_BLOCK, bi);
        try {
            if (KS_BLOCK_ITEM == null) { java.lang.reflect.Field f = net.minecraft.world.level.block.Block.class.getDeclaredField("item"); f.setAccessible(true); KS_BLOCK_ITEM = f; }
            if (KS_BLOCK_ITEM.get(bi.getBlock()) == net.minecraft.world.item.Items.AIR) KS_BLOCK_ITEM.set(bi.getBlock(), null);
        } catch (ReflectiveOperationException | RuntimeException ignored) {}
    }
    private static java.lang.reflect.Field KS_BLOCK_ITEM;
}
