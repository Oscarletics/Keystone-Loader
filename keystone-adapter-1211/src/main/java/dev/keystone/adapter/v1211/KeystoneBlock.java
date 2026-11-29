package dev.keystone.adapter.v1211;

import dev.keystone.api.Identifier;
import dev.keystone.api.block.BlockDefinition;
import dev.keystone.api.block.BlockEntityDefinition;
import dev.keystone.api.block.BooleanProperty;
import dev.keystone.api.block.IntProperty;
import dev.keystone.api.block.StateProperty;
import dev.keystone.api.world.Hand;
import dev.keystone.api.world.Interaction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;

import java.util.LinkedHashMap;
import java.util.Map;

/** A Keystone-registered block: optional properties, use handler and block entity. */
final class KeystoneBlock extends Block implements EntityBlock {
    private static final ThreadLocal<BlockDefinition> CURRENT_DEF = new ThreadLocal<>();
    private static final ThreadLocal<Map<StateProperty<?>, Property<?>>> CURRENT_PROPS = new ThreadLocal<>();

    final BlockDefinition def;
    final Identifier id;
    final Map<StateProperty<?>, Property<?>> props;
    BlockEntityType<KeystoneBlockEntity> blockEntityType;

    static Map<StateProperty<?>, Property<?>> prepareProps(BlockDefinition d) {
        Map<StateProperty<?>, Property<?>> m = new LinkedHashMap<>();
        for (StateProperty<?> sp : d.properties()) {
            if (sp instanceof BooleanProperty) m.put(sp, net.minecraft.world.level.block.state.properties.BooleanProperty.create(sp.name()));
            else if (sp instanceof IntProperty ip) m.put(sp, IntegerProperty.create(ip.name(), ip.min(), ip.max()));
        }
        return m;
    }

    static void applyLight(BlockBehaviour.Properties p, BlockDefinition d, Map<StateProperty<?>, Property<?>> props) {
        int light = d.light();
        if (light <= 0) return;
        BooleanProperty lit = null;
        for (StateProperty<?> sp : d.properties())
            if (sp instanceof BooleanProperty bp && "lit".equals(bp.name())) { lit = bp; break; }
        if (lit == null) { p.lightLevel(s -> light); return; }
        net.minecraft.world.level.block.state.properties.BooleanProperty bp =
                (net.minecraft.world.level.block.state.properties.BooleanProperty) props.get(lit);
        p.lightLevel(s -> bp != null && s.hasProperty(bp) && s.getValue(bp) ? light : 0);
    }

    static KeystoneBlock create(BlockBehaviour.Properties properties, BlockDefinition def, Identifier id,
                                Map<StateProperty<?>, Property<?>> props) {
        CURRENT_DEF.set(def);
        CURRENT_PROPS.set(props);
        try {
            return new KeystoneBlock(properties, def, id, props);
        } finally {
            CURRENT_DEF.remove();
            CURRENT_PROPS.remove();
        }
    }

    private KeystoneBlock(BlockBehaviour.Properties properties, BlockDefinition def, Identifier id,
                          Map<StateProperty<?>, Property<?>> props) {
        super(properties);
        this.def = def;
        this.id = id;
        this.props = props;
        BlockState s = defaultBlockState();
        for (StateProperty<?> sp : def.properties()) {
            Property<?> vp = props.get(sp);
            if (vp instanceof net.minecraft.world.level.block.state.properties.BooleanProperty bp)
                s = s.setValue(bp, Boolean.FALSE);
            else if (vp instanceof IntegerProperty ip && sp instanceof IntProperty ip2)
                s = s.setValue(ip, ip2.min());
        }
        registerDefaultState(s);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        BlockDefinition d = def != null ? def : CURRENT_DEF.get();
        Map<StateProperty<?>, Property<?>> m = props != null ? props : CURRENT_PROPS.get();
        if (d == null || m == null) return;
        for (StateProperty<?> sp : d.properties()) {
            Property<?> vp = m.get(sp);
            if (vp != null) builder.add(vp);
        }
    }

    @SuppressWarnings("unchecked")
    static <T extends Comparable<T>> Property<T> vanilla(BlockState state, StateProperty<T> p) {
        Block b = state.getBlock();
        if (b instanceof KeystoneBlock kb) return (Property<T>) kb.props.get(p);
        return null;
    }


    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        InteractionResult r = handleUse(state, level, pos, player, InteractionHand.MAIN_HAND, ItemStack.EMPTY, hit);
        return r != null ? r : super.useWithoutItem(state, level, pos, player, hit);
    }

    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        InteractionResult r = handleUse(state, level, pos, player, hand, stack, hit);
        if (r == null) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (r == InteractionResult.FAIL) return net.minecraft.world.ItemInteractionResult.FAIL;
        if (r == InteractionResult.CONSUME) return net.minecraft.world.ItemInteractionResult.CONSUME;
        return net.minecraft.world.ItemInteractionResult.SUCCESS;
    }

    private InteractionResult handleUse(BlockState state, Level level, BlockPos pos, Player player,
                                        InteractionHand hand, ItemStack stack, BlockHitResult hit) {
        if (level.isClientSide() || def.onUse() == null || !(player instanceof net.minecraft.server.level.ServerPlayer sp)
                || !(level instanceof net.minecraft.server.level.ServerLevel sl)) return null;
        Interaction result = def.onUse().use(
                new Wrappers.WorldW(sl),
                new dev.keystone.api.world.BlockPos(pos.getX(), pos.getY(), pos.getZ()),
                new Wrappers.StateW(state),
                new Wrappers.PlayerW(sp),
                hand == InteractionHand.OFF_HAND ? Hand.OFF : Hand.MAIN,
                new Wrappers.StackW(stack));
        if (result == Interaction.PASS) return null;
        return result == Interaction.FAIL ? InteractionResult.FAIL
                : result == Interaction.CONSUME ? InteractionResult.CONSUME
                : InteractionResult.SUCCESS;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return blockEntityType == null ? null : new KeystoneBlockEntity(blockEntityType, pos, state, def.blockEntity(), id);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        BlockEntityDefinition bed = def.blockEntity();
        if (bed == null || !bed.ticking() || type != blockEntityType) return null;
        return (lvl, p, st, be) -> { if (be instanceof KeystoneBlockEntity k) k.tick(); };
    }
}
