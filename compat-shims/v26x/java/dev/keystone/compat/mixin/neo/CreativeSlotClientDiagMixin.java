package dev.keystone.compat.mixin.neo;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Diagnostics only: log when the client silently skips sending a creative-inventory slot change. */
@Mixin(MultiPlayerGameMode.class)
abstract class CreativeSlotClientDiagMixin {
    @Unique private static final Logger KEYSTONE$LOG = LoggerFactory.getLogger("Keystone");
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final private ClientPacketListener connection;

    @Inject(method = "handleCreativeModeItemAdd", at = @At("HEAD"))
    private void keystone$diag(ItemStack clicked, int slot, CallbackInfo ci) {
        try {
            String why = null;
            if (minecraft.player == null || !minecraft.player.hasInfiniteMaterials()) why = "player has no infinite materials";
            else if (!connection.isFeatureEnabled(clicked.getItem().requiredFeatures())) why = "item's feature flags are not enabled";
            if (why != null) KEYSTONE$LOG.warn("Compat: client did not send creative slot {} = {} x{}: {}", slot,
                BuiltInRegistries.ITEM.getKey(clicked.getItem()), clicked.getCount(), why);
        } catch (Throwable t) {
            KEYSTONE$LOG.warn("Compat: creative slot diagnostics failed: {}", t.toString());
        }
    }
}
