package net.fabricmc.fabric.api.event.player;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Right-click with an item (server); the 26.x form returns an InteractionResult. */
@FunctionalInterface
public interface UseItemCallback {
    Event<UseItemCallback> EVENT = EventFactory.createArrayBacked(UseItemCallback.class, cs -> (p, w, h) -> {
        for (UseItemCallback c : cs) { InteractionResult r = c.interact(p, w, h); if (r != InteractionResult.PASS) return r; }
        return InteractionResult.PASS;
    });
    InteractionResult interact(Player player, Level world, InteractionHand hand);
}
