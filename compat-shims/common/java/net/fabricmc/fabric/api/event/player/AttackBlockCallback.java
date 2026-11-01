package net.fabricmc.fabric.api.event.player;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Left-click on a block (server). */
@FunctionalInterface
public interface AttackBlockCallback {
    Event<AttackBlockCallback> EVENT = EventFactory.createArrayBacked(AttackBlockCallback.class, cs -> (p, w, h, pos, d) -> {
        for (AttackBlockCallback c : cs) { InteractionResult r = c.interact(p, w, h, pos, d); if (r != InteractionResult.PASS) return r; }
        return InteractionResult.PASS;
    });
    InteractionResult interact(Player player, Level world, InteractionHand hand, BlockPos pos, Direction direction);
}
