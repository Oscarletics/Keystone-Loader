package net.neoforged.neoforge.data.loading;

/** Keystone never runs data generation; mods check this to skip datagen-only work at runtime. */
public class DatagenModLoader {
    private DatagenModLoader() {}
    public static boolean isRunningDataGen() { return false; }
}
