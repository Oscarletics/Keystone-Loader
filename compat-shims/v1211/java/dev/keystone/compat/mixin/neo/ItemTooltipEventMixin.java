package dev.keystone.compat.mixin.neo;

import dev.keystone.compat.neoforge.NeoHooks;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** NeoForge's ItemTooltipEvent, posted when an item's tooltip lines are built. */
@Mixin(ItemStack.class)
abstract class ItemTooltipEventMixin {
    @Inject(method = "getTooltipLines", at = @At("RETURN"))
    private void keystone$tooltip(Item.TooltipContext ctx, Player player, TooltipFlag flag, CallbackInfoReturnable<List<Component>> cir) {
        NeoHooks.tooltip((ItemStack) (Object) this, ctx, player, flag, cir.getReturnValue());
    }
}
