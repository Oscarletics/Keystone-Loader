package dev.keystone.api.sound;

import dev.keystone.api.Identifier;
import dev.keystone.api.entity.Player;
import dev.keystone.api.spi.KeystoneRuntime;
import dev.keystone.api.world.World;

/** Play a registered or vanilla sound. */
public final class Sound {
    private Sound() {}
    /**
     * Plays a sound at a world position so nearby players can hear it.
     * @param world world
     * @param x x
     * @param y y
     * @param z z
     * @param sound sound id (mod or {@code minecraft:...})
     * @param volume volume
     * @param pitch pitch
     */
    public static void play(World world, double x, double y, double z, Identifier sound, float volume, float pitch) {
        KeystoneRuntime.get().playSound(world, x, y, z, sound, volume, pitch);
    }
    /**
     * Plays a sound for one player only.
     * @param player player
     * @param sound sound id
     * @param volume volume
     * @param pitch pitch
     */
    public static void play(Player player, Identifier sound, float volume, float pitch) {
        KeystoneRuntime.get().playSound(player, sound, volume, pitch);
    }
}
