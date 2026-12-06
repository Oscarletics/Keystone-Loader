package dev.keystone.api.particle;

import dev.keystone.api.Identifier;
import dev.keystone.api.spi.KeystoneRuntime;
import dev.keystone.api.world.World;

/**
 * Spawn particles in a world. {@code type} may be a vanilla id such as
 * {@code minecraft:happy_villager}, or a custom type registered with
 * {@code Registries.particles().register(path, ParticleDefinition.of())}.
 */
public final class Particles {
    private Particles() {}
    /**
     * @param world world
     * @param type particle type id
     * @param x x
     * @param y y
     * @param z z
     * @param count number of particles
     */
    public static void spawn(World world, Identifier type, double x, double y, double z, int count) {
        spawn(world, type, x, y, z, count, 0.2, 0.2, 0.2, 0.02);
    }
    /**
     * @param world world
     * @param type particle type id
     * @param x x
     * @param y y
     * @param z z
     * @param count number of particles
     * @param vx spread / velocity x
     * @param vy spread / velocity y
     * @param vz spread / velocity z
     * @param speed particle speed
     */
    public static void spawn(World world, Identifier type, double x, double y, double z, int count,
                             double vx, double vy, double vz, double speed) {
        KeystoneRuntime.get().spawnParticles(world, type, x, y, z, count, vx, vy, vz, speed);
    }
}
