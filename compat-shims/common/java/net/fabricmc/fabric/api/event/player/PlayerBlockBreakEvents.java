package net.fabricmc.fabric.api.event.player;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Block breaking by players (server). */
public final class PlayerBlockBreakEvents {
    private PlayerBlockBreakEvents() {}
    public static final Event<Before> BEFORE = EventFactory.createArrayBacked(Before.class, cs -> (w, p, pos, s, be) -> { for (Before c : cs) if (!c.beforeBlockBreak(w, p, pos, s, be)) return false; return true; });
    public static final Event<After> AFTER = EventFactory.createArrayBacked(After.class, cs -> (w, p, pos, s, be) -> { for (After c : cs) c.afterBlockBreak(w, p, pos, s, be); });
    public static final Event<Canceled> CANCELED = EventFactory.createArrayBacked(Canceled.class, cs -> (w, p, pos, s, be) -> { for (Canceled c : cs) c.onBlockBreakCanceled(w, p, pos, s, be); });
    @FunctionalInterface public interface Before { boolean beforeBlockBreak(Level world, Player player, BlockPos pos, BlockState state, BlockEntity blockEntity); }
    @FunctionalInterface public interface After { void afterBlockBreak(Level world, Player player, BlockPos pos, BlockState state, BlockEntity blockEntity); }
    @FunctionalInterface public interface Canceled { void onBlockBreakCanceled(Level world, Player player, BlockPos pos, BlockState state, BlockEntity blockEntity); }
}
