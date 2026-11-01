package net.fabricmc.fabric.api.event.player;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Right-click with an item (server). */
@FunctionalInterface
public interface UseItemCallback {
    Event<UseItemCallback> EVENT = EventFactory.createArrayBacked(UseItemCallback.class, cs -> (p, w, h) -> {
        for (UseItemCallback c : cs) { InteractionResultHolder<ItemStack> r = c.interact(p, w, h); if (r.getResult() != InteractionResult.PASS) return r; }
        return InteractionResultHolder.pass(ItemStack.EMPTY);
    });
    InteractionResultHolder<ItemStack> interact(Player player, Level world, InteractionHand hand);
}
