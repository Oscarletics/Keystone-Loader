package dev.keystone.adapter.v1211;

import dev.keystone.api.Identifier;
import dev.keystone.api.data.TagType;
import dev.keystone.api.entity.Player;
import dev.keystone.api.world.BlockPos;
import dev.keystone.api.world.World;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Advancements, tags and worldgen placement on 26.x. */
final class Data1211 {
    private Data1211() {}

    static ServerPlayer player(Player p) {
        if (p instanceof Wrappers.PlayerW w) return w.mc();
        throw new IllegalArgumentException("advancements need a server-side player");
    }

    static net.minecraft.advancements.AdvancementHolder advancement(ServerPlayer p, Identifier id) {
        return p.level().getServer().getAdvancements().get(Wrappers.mc(id));
    }

    static boolean grant(Player player, Identifier id) {
        ServerPlayer p = player(player);
        var a = advancement(p, id);
        if (a == null) return false;
        var progress = p.getAdvancements().getOrStartProgress(a);
        List<String> left = new ArrayList<>();
        for (String c : progress.getRemainingCriteria()) left.add(c);
        for (String c : left) p.getAdvancements().award(a, c);
        return true;
    }

    static boolean revoke(Player player, Identifier id) {
        ServerPlayer p = player(player);
        var a = advancement(p, id);
        if (a == null) return false;
        var progress = p.getAdvancements().getOrStartProgress(a);
        List<String> done = new ArrayList<>();
        for (String c : progress.getCompletedCriteria()) done.add(c);
        for (String c : done) p.getAdvancements().revoke(a, c);
        return true;
    }

    static boolean has(Player player, Identifier id) {
        ServerPlayer p = player(player);
        var a = advancement(p, id);
        return a != null && p.getAdvancements().getOrStartProgress(a).isDone();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static boolean isInTag(TagType type, Identifier tag, Identifier entry) {
        net.minecraft.resources.ResourceLocation t = Wrappers.mc(tag), e = Wrappers.mc(entry);
        switch (type) {
            case BLOCK: return BuiltInRegistries.BLOCK.getHolder(ResourceKey.create(Registries.BLOCK, e)).map(h -> h.is(TagKey.create(Registries.BLOCK, t))).orElse(false);
            case ITEM: return BuiltInRegistries.ITEM.getHolder(ResourceKey.create(Registries.ITEM, e)).map(h -> h.is(TagKey.create(Registries.ITEM, t))).orElse(false);
            case ENTITY_TYPE: return BuiltInRegistries.ENTITY_TYPE.getHolder(ResourceKey.create(Registries.ENTITY_TYPE, e)).map(h -> h.is(TagKey.create(Registries.ENTITY_TYPE, t))).orElse(false);
            case BIOME: {
                var ra = Enchant1211.access();
                if (ra == null) return false;
                return ra.lookupOrThrow(Registries.BIOME).get(ResourceKey.create(Registries.BIOME, e)).map(h -> h.is(TagKey.create(Registries.BIOME, t))).orElse(false);
            }
            case ENCHANTMENT: {
                var ra = Enchant1211.access();
                if (ra == null) return false;
                return ra.lookupOrThrow(Registries.ENCHANTMENT).get(ResourceKey.create(Registries.ENCHANTMENT, e)).map(h -> h.is(TagKey.create(Registries.ENCHANTMENT, t))).orElse(false);
            }
            default: return false;
        }
    }

    static ServerLevel level(World w) {
        if (w instanceof Wrappers.WorldW ww) return ww.mc();
        throw new IllegalArgumentException("needs a server world");
    }

    /** Places a placed feature at a position, ignoring its biome filter. */
    static boolean placeFeature(World world, Identifier id, BlockPos pos) {
        ServerLevel level = level(world);
        Optional<Holder.Reference<PlacedFeature>> h = level.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE)
                .get(ResourceKey.create(Registries.PLACED_FEATURE, Wrappers.mc(id)));
        if (h.isEmpty()) return false;
        PlacedFeature pf = h.get().value();
        List<PlacementModifier> mods = new ArrayList<>();
        for (PlacementModifier m : pf.placement()) if (!(m instanceof net.minecraft.world.level.levelgen.placement.BiomeFilter)) mods.add(m);
        PlacedFeature copy = new PlacedFeature(pf.feature(), mods);
        loadChunksAround(level, Wrappers.pos(pos));
        return copy.place(level, level.getChunkSource().getGenerator(), level.getRandom(), Wrappers.pos(pos));
    }

    /**
     * Loads the chunk of {@code pos} and its neighbours, so a feature placed far from any player (an unloaded chunk on a
     * dedicated server) still finds the blocks it writes into. Chunks loaded this way are released again by the server as usual.
     */
    private static void loadChunksAround(ServerLevel level, net.minecraft.core.BlockPos pos) {
        int cx = pos.getX() >> 4, cz = pos.getZ() >> 4;
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                level.getChunk(cx + dx, cz + dz);
    }

    static Identifier biomeAt(World world, BlockPos pos) {
        return Entities1211.biomeId(level(world).getBiome(Wrappers.pos(pos)));
    }
}
