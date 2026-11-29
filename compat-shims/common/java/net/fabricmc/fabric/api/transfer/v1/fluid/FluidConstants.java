package net.fabricmc.fabric.api.transfer.v1.fluid;

/** Fluid amounts in droplets. */
public final class FluidConstants {
    private FluidConstants() {}
    public static final long BUCKET = 81000, BOTTLE = 27000, BLOCK = 81000, INGOT = 9000, NUGGET = 1000, DROPLET = 1;
    public static final int WATER_TEMPERATURE = 300, LAVA_TEMPERATURE = 1300, WATER_VISCOSITY = 5, LAVA_VISCOSITY = 30, LAVA_VISCOSITY_NETHER = 10;
    public static final int VISCOSITY_RATIO = 200;
}
