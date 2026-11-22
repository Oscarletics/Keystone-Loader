package dev.keystone.compat.mixin.neo;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Diagnostics only: vanilla silently ignores a creative-inventory slot packet it rejects, which looks to the
 * player like an item vanishing from the hotbar. Log why, so a report names the cause. Does not change behaviour.
 */
@Mixin(ServerGamePacketListenerImpl.class)
abstract class CreativeSlotDiagMixin {
    @Unique private static final Logger KEYSTONE$LOG = LoggerFactory.getLogger("Keystone");
    @Shadow public ServerPlayer player;

    @Inject(method = "handleSetCreativeModeSlot", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
        target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V"))
    private void keystone$diag(ServerboundSetCreativeModeSlotPacket packet, CallbackInfo ci) {
        try {
            ItemStack s = packet.itemStack();
            int slot = packet.slotNum();
            String why = null;
            if (!player.hasInfiniteMaterials()) why = "player has no infinite materials (not creative)";
            else if (!s.isItemEnabled(player.level().enabledFeatures())) why = "item is not enabled by the world's feature flags";
            else if (!s.isEmpty() && s.getCount() > s.getMaxStackSize()) why = "count " + s.getCount() + " > max stack size " + s.getMaxStackSize();
            else if (slot >= 0 && (slot < 1 || slot > 45)) why = "slot out of range";
            if (why != null) KEYSTONE$LOG.warn("Compat: server ignored creative slot {} = {} x{} for {}: {}", slot,
                BuiltInRegistries.ITEM.getKey(s.getItem()), s.getCount(), player.getPlainTextName(), why);
        } catch (Throwable t) {
            KEYSTONE$LOG.warn("Compat: creative slot diagnostics failed: {}", t.toString());
        }
    }
}
