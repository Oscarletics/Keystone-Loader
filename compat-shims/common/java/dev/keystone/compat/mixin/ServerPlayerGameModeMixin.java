package dev.keystone.compat.mixin;

import dev.keystone.compat.GameHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerGameMode.class)
abstract class ServerPlayerGameModeMixin {
    @Shadow @Final protected ServerPlayer player;
    @Shadow protected ServerLevel level;

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void keystone$useBlock(ServerPlayer p, Level w, ItemStack stack, InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        InteractionResult r = GameHooks.useBlock(p, w, hand, hit);
        if (r != null) cir.setReturnValue(r);
    }

    @Inject(method = "useItem", at = @At("HEAD"), cancellable = true)
    private void keystone$useItem(ServerPlayer p, Level w, ItemStack stack, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        InteractionResult r = GameHooks.useItem(p, w, stack, hand);
        if (r != null) cir.setReturnValue(r);
    }

    @Inject(method = "handleBlockBreakAction", at = @At("HEAD"), cancellable = true)
    private void keystone$attackBlock(BlockPos pos, ServerboundPlayerActionPacket.Action action, Direction dir, int maxY, int seq, CallbackInfo ci) {
        if (action == ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK && GameHooks.attackBlock(player, level, pos, dir)) ci.cancel();
    }

    @Inject(method = "destroyBlock", at = @At("HEAD"), cancellable = true)
    private void keystone$beforeBreak(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (GameHooks.beforeBreak(player, level, pos)) cir.setReturnValue(false);
    }

    @Inject(method = "destroyBlock", at = @At("RETURN"))
    private void keystone$afterBreak(BlockPos pos, CallbackInfoReturnable<Boolean> cir) { GameHooks.afterBreak(player, level, pos, cir.getReturnValueZ()); }
}
