package net.fabricmc.fabric.api.event.player;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;

/** A player attacks an entity (server). */
@FunctionalInterface
public interface AttackEntityCallback {
    Event<AttackEntityCallback> EVENT = EventFactory.createArrayBacked(AttackEntityCallback.class, cs -> (p, w, h, e, hit) -> {
        for (AttackEntityCallback c : cs) { InteractionResult r = c.interact(p, w, h, e, hit); if (r != InteractionResult.PASS) return r; }
        return InteractionResult.PASS;
    });
    InteractionResult interact(Player player, Level world, InteractionHand hand, Entity entity, EntityHitResult hitResult);
}
