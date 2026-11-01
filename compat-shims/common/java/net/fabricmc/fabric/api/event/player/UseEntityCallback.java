package net.fabricmc.fabric.api.event.player;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;

/** Right-click on an entity (registered, not fired yet by Keystone). */
@FunctionalInterface
public interface UseEntityCallback {
    Event<UseEntityCallback> EVENT = EventFactory.createArrayBacked(UseEntityCallback.class, cs -> (p, w, h, e, hit) -> {
        for (UseEntityCallback c : cs) { InteractionResult r = c.interact(p, w, h, e, hit); if (r != InteractionResult.PASS) return r; }
        return InteractionResult.PASS;
    });
    InteractionResult interact(Player player, Level world, InteractionHand hand, Entity entity, EntityHitResult hitResult);
}
