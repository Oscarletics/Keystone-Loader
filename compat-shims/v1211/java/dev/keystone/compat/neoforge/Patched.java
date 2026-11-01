package dev.keystone.compat.neoforge;

import com.mojang.serialization.Codec;
import java.util.List;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Members NeoForge patches into vanilla classes. The converter points a NeoForge mod's references to them here
 * (see {@code PatchedMembers} in the loader).
 */
public final class Patched {
    private Patched() {}
    public static final Codec<List<Ingredient>> INGREDIENT_LIST_CODEC = Ingredient.CODEC.listOf();
    public static final Codec<List<Ingredient>> INGREDIENT_LIST_CODEC_NONEMPTY = Ingredient.CODEC_NONEMPTY.listOf();
    /** NeoForge's {@code CreativeModeTab.builder()}: a tab placed by registration order. */
    public static net.minecraft.world.item.CreativeModeTab.Builder creativeTabBuilder() { return net.minecraft.world.item.CreativeModeTab.builder(net.minecraft.world.item.CreativeModeTab.Row.TOP, 0); }
    // CreativeModeTab.Builder ordering and look, added by NeoForge; Keystone keeps vanilla placement
    public static net.minecraft.world.item.CreativeModeTab.Builder withTabsBefore(net.minecraft.world.item.CreativeModeTab.Builder b, net.minecraft.resources.ResourceKey<?>[] k) { return b; }
    public static net.minecraft.world.item.CreativeModeTab.Builder withTabsAfter(net.minecraft.world.item.CreativeModeTab.Builder b, net.minecraft.resources.ResourceKey<?>[] k) { return b; }
    public static net.minecraft.world.item.CreativeModeTab.Builder withTabsBefore(net.minecraft.world.item.CreativeModeTab.Builder b, net.minecraft.resources.ResourceLocation[] k) { return b; }
    public static net.minecraft.world.item.CreativeModeTab.Builder withTabsAfter(net.minecraft.world.item.CreativeModeTab.Builder b, net.minecraft.resources.ResourceLocation[] k) { return b; }
    public static net.minecraft.world.item.CreativeModeTab.Builder withSearchBar(net.minecraft.world.item.CreativeModeTab.Builder b) { return b; }
    public static net.minecraft.world.item.CreativeModeTab.Builder withSearchBar(net.minecraft.world.item.CreativeModeTab.Builder b, int w) { return b; }
    public static net.minecraft.world.item.CreativeModeTab.Builder withBackgroundLocation(net.minecraft.world.item.CreativeModeTab.Builder b, net.minecraft.resources.ResourceLocation l) { return b; }
    public static java.util.Set<net.minecraft.world.level.block.Block> getValidBlocks(net.minecraft.world.level.block.entity.BlockEntityType<?> t) { return t.validBlocks; }
    // NeoForge's send(CustomPacketPayload) on server connections
    public static void send(net.minecraft.server.network.ServerGamePacketListenerImpl l, net.minecraft.network.protocol.common.custom.CustomPacketPayload p) { l.send(new net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket(p)); }
    public static void send(net.minecraft.server.network.ServerCommonPacketListenerImpl l, net.minecraft.network.protocol.common.custom.CustomPacketPayload p) { l.send(new net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket(p)); }
    // NeoForge's channel queries: Keystone negotiates no channels, so a payload is assumed to be understood
    public static boolean hasChannel(net.minecraft.server.network.ServerGamePacketListenerImpl l, Object payloadOrId) { return true; }
    public static boolean hasChannel(net.minecraft.server.network.ServerCommonPacketListenerImpl l, Object payloadOrId) { return true; }
    public static net.minecraft.nbt.CompoundTag getPersistentData(net.minecraft.world.entity.Entity e) { return ((PersistentDataHolder) e).keystone$persistentData(); }
    // NeoForge's getCapability on levels, entities and stacks
    public static Object getCapability(net.minecraft.world.level.Level l, net.neoforged.neoforge.capabilities.BlockCapability c, net.minecraft.core.BlockPos p, Object ctx) { return c.getCapability(l, p, null, null, ctx); }
    public static Object getCapability(net.minecraft.world.level.Level l, net.neoforged.neoforge.capabilities.BlockCapability c, net.minecraft.core.BlockPos p, net.minecraft.world.level.block.state.BlockState s, net.minecraft.world.level.block.entity.BlockEntity be, Object ctx) { return c.getCapability(l, p, s, be, ctx); }
    public static Object getCapability(net.minecraft.world.entity.Entity e, net.neoforged.neoforge.capabilities.EntityCapability c, Object ctx) { return c.getCapability(e, ctx); }
    public static Object getCapability(net.minecraft.world.entity.Entity e, net.neoforged.neoforge.capabilities.EntityCapability c) { return c.getCapability(e, null); }
    public static Object getCapability(net.minecraft.world.item.ItemStack s, net.neoforged.neoforge.capabilities.ItemCapability c, Object ctx) { return c.getCapability(s, ctx); }
    public static Object getCapability(net.minecraft.world.item.ItemStack s, net.neoforged.neoforge.capabilities.ItemCapability c) { return c.getCapability(s, null); }
    public static boolean isMultipartEntity(net.minecraft.world.entity.Entity e) { return e instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon; }
}
