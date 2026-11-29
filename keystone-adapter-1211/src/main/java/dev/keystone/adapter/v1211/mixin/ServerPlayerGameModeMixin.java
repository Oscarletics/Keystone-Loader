package dev.keystone.adapter.v1211.mixin;

import dev.keystone.adapter.v1211.Hooks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin {
    @Inject(method = "useItem", at = @At("HEAD"), cancellable = true)
    private void keystone$useItem(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand,
                                  CallbackInfoReturnable<InteractionResult> cir) {
        if (Hooks.onUseItem(player, level, stack, hand)) cir.setReturnValue(InteractionResult.FAIL);
    }

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void keystone$useItemOn(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand,
                                    BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        if (Hooks.onBlockInteract(player, level, stack, hand, hit)) cir.setReturnValue(InteractionResult.FAIL);
    }
}
