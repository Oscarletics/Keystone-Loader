package net.fabricmc.fabric.api.event.player;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

/** Right-click on a block (Keystone fires it on the server). PASS continues; anything else cancels vanilla handling. */
@FunctionalInterface
public interface UseBlockCallback {
    Event<UseBlockCallback> EVENT = EventFactory.createArrayBacked(UseBlockCallback.class, cs -> (p, w, h, hit) -> {
        for (UseBlockCallback c : cs) { InteractionResult r = c.interact(p, w, h, hit); if (r != InteractionResult.PASS) return r; }
        return InteractionResult.PASS;
    });
    InteractionResult interact(Player player, Level world, InteractionHand hand, BlockHitResult hitResult);
}
