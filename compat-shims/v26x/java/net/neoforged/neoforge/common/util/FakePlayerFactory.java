package net.neoforged.neoforge.common.util;

import com.mojang.authlib.GameProfile;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;

/** NeoForge's fake player cache: one fake player per level and profile, dropped when the level unloads. */
public class FakePlayerFactory {
    private static final GameProfile MINECRAFT = new GameProfile(UUID.fromString("41C82C87-7AfB-4024-BA57-13D2C99CAE77"), "[Minecraft]");
    private record Key(ServerLevel level, GameProfile profile) {}
    private static final Map<Key, FakePlayer> PLAYERS = new ConcurrentHashMap<>();
    public FakePlayerFactory() {}
    public static FakePlayer getMinecraft(ServerLevel level) { return get(level, MINECRAFT); }
    public static FakePlayer get(ServerLevel level, GameProfile profile) { return PLAYERS.computeIfAbsent(new Key(level, profile), k -> new FakePlayer(level, profile)); }
    public static void unloadLevel(ServerLevel level) { PLAYERS.keySet().removeIf(k -> k.level() == level); }
}
