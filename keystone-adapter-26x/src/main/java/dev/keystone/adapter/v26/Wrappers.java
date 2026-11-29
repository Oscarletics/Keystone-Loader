package dev.keystone.adapter.v26;

import dev.keystone.api.Identifier;
import dev.keystone.api.block.BlockDefinition;
import dev.keystone.api.entity.Player;
import dev.keystone.api.text.Text;
import dev.keystone.api.world.BlockPos;
import dev.keystone.api.world.World;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Thin views of Minecraft objects as Keystone API types. */
final class Wrappers {
    private Wrappers() {}
    static final Map<net.minecraft.world.level.block.Block, BlockDefinition> DEFS = new ConcurrentHashMap<>();

    static Identifier id(net.minecraft.resources.Identifier i) { return Identifier.of(i.getNamespace(), i.getPath()); }
    static net.minecraft.resources.Identifier mc(Identifier i) { return net.minecraft.resources.Identifier.fromNamespaceAndPath(i.namespace(), i.path()); }

    static Component text(Text t) {
        MutableComponent c = t.isTranslatable() ? Component.translatable(t.content()) : Component.literal(t.content());
        if (t.color() != null) c = c.withStyle(s -> s.withColor(t.color().rgb()));
        if (t.isBold()) c = c.withStyle(s -> s.withBold(true));
        for (Text s : t.siblings()) c.append(text(s));
        return c;
    }

    record ItemW(net.minecraft.world.item.Item mc) implements dev.keystone.api.item.Item {
        public Identifier id() { return Wrappers.id(BuiltInRegistries.ITEM.getKey(mc)); }
        public int maxStackSize() { return mc.getDefaultInstance().getMaxStackSize(); }
    }

    record StackW(net.minecraft.world.item.ItemStack mc) implements dev.keystone.api.item.ItemStack {
        public dev.keystone.api.item.Item item() { return new ItemW(mc.getItem()); }
        public int count() { return mc.getCount(); }
        public void setCount(int n) { mc.setCount(n); }
        @Override public String toString() { return count() + "x " + item().id(); }
    }

    record BlockW(net.minecraft.world.level.block.Block mc) implements dev.keystone.api.block.Block {
        public Identifier id() { return Wrappers.id(BuiltInRegistries.BLOCK.getKey(mc)); }
        public dev.keystone.api.block.BlockState defaultState() { return new StateW(mc.defaultBlockState()); }
        public BlockDefinition definition() { return DEFS.get(mc); }
    }

    record StateW(net.minecraft.world.level.block.state.BlockState mc) implements dev.keystone.api.block.BlockState {
        public dev.keystone.api.block.Block block() { return new BlockW(mc.getBlock()); }
        public boolean isAir() { return mc.isAir(); }
    }

    static net.minecraft.core.BlockPos pos(BlockPos p) { return new net.minecraft.core.BlockPos(p.x(), p.y(), p.z()); }

    record WorldW(ServerLevel mc) implements World {
        public Identifier dimension() { return Wrappers.id(mc.dimension().identifier()); }
        public boolean isClient() { return mc.isClientSide(); }
        public dev.keystone.api.block.BlockState getBlock(BlockPos p) { return new StateW(mc.getBlockState(pos(p))); }
        public boolean setBlock(BlockPos p, dev.keystone.api.block.BlockState s) { return mc.setBlock(pos(p), ((StateW) s).mc(), 3); }
        public boolean isLoaded(BlockPos p) { return mc.isLoaded(pos(p)); }
        public long time() { return mc.getGameTime(); }
        public int minY() { return mc.getMinY(); }
        public int maxY() { return mc.getMaxY(); }
    }

    record PlayerW(ServerPlayer mc) implements Player {
        public UUID uuid() { return mc.getUUID(); }
        public World world() { return new WorldW(mc.level()); }
        public double x() { return mc.getX(); }
        public double y() { return mc.getY(); }
        public double z() { return mc.getZ(); }
        public String name() { return mc.getGameProfile().name(); }
        public void sendMessage(Text m) {
            if (mc.connection == null) org.slf4j.LoggerFactory.getLogger("Keystone").info("[to {}] {}", name(), m.plain());
            else mc.sendSystemMessage(text(m));
        }
        public void give(dev.keystone.api.item.ItemStack s) {
            net.minecraft.world.item.ItemStack st = ((StackW) s).mc().copy();
            if (mc.connection == null) mc.getInventory().add(st); // offline/fake player: no packets
            else placeBack(mc.getInventory(), st);
        }
    }

    /**
     * 26.3 added {@code net.minecraft.util.Prediction} and changed
     * {@code placeItemBackInInventory} to take it. 26.1/26.2 still have
     * {@code (ItemStack, boolean)}. Resolve at runtime so this class loads on both.
     */
    private static void placeBack(net.minecraft.world.entity.player.Inventory inv, net.minecraft.world.item.ItemStack st) {
        Class<?> stack = net.minecraft.world.item.ItemStack.class;
        try {
            Class<?> pred = Class.forName("net.minecraft.util.Prediction");
            @SuppressWarnings({"unchecked", "rawtypes"})
            Object serverOnly = Enum.valueOf((Class) pred, "SERVER_ONLY");
            inv.getClass().getMethod("placeItemBackInInventory", stack, boolean.class, pred)
                    .invoke(inv, st, true, serverOnly);
            return;
        } catch (ClassNotFoundException | NoSuchMethodException ignored) {
            // 26.1 / 26.2
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
        try {
            inv.getClass().getMethod("placeItemBackInInventory", stack, boolean.class).invoke(inv, st, true);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }
}
