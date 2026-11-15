package net.neoforged.neoforge.fluids;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/**
 * Modded fluid interactions (e.g. a fluid touching water turns into a block). Keystone checks these before vanilla's
 * own lava/water rules when a liquid block updates; vanilla's rules are untouched.
 */
public final class FluidInteractionRegistry {
    private static final Map<FluidType, List<InteractionInformation>> INTERACTIONS = new IdentityHashMap<>();
    public FluidInteractionRegistry() {}

    public static synchronized void addInteraction(FluidType source, InteractionInformation info) {
        INTERACTIONS.computeIfAbsent(source, k -> new ArrayList<>()).add(info);
    }

    /** @return true when an interaction happened at {@code pos} (the liquid must then not spread this update) */
    public static boolean canInteract(Level level, BlockPos pos) {
        List<InteractionInformation> list;
        FluidState state = level.getFluidState(pos);
        synchronized (FluidInteractionRegistry.class) { list = INTERACTIONS.get(dev.keystone.compat.neoforge.FluidTypes.ofState(state)); }
        if (list == null || list.isEmpty()) return false;
        for (Direction d : LiquidBlock.POSSIBLE_FLOW_DIRECTIONS) {
            BlockPos rel = pos.relative(d.getOpposite());
            for (InteractionInformation i : list)
                if (i.predicate().test(level, pos, rel, state)) { i.interaction().interact(level, pos, rel, state); return true; }
        }
        return false;
    }

    public record InteractionInformation(HasFluidInteraction predicate, FluidInteraction interaction) {
        public InteractionInformation(FluidType type, BlockState state) { this(type, fs -> state); }
        public InteractionInformation(HasFluidInteraction predicate, BlockState state) { this(predicate, fs -> state); }
        public InteractionInformation(FluidType type, Function<FluidState, BlockState> getState) {
            this((level, pos, rel, fs) -> dev.keystone.compat.neoforge.FluidTypes.ofState(level.getFluidState(rel)) == type, getState);
        }
        public InteractionInformation(HasFluidInteraction predicate, Function<FluidState, BlockState> getState) {
            this(predicate, (level, pos, rel, fs) -> {
                level.setBlockAndUpdate(pos, getState.apply(fs));
                level.levelEvent(1501, pos, 0); // lava fizz
            });
        }
    }

    @FunctionalInterface public interface HasFluidInteraction { boolean test(Level level, BlockPos pos, BlockPos relativePos, FluidState state); }
    @FunctionalInterface public interface FluidInteraction { void interact(Level level, BlockPos pos, BlockPos relativePos, FluidState state); }
}
