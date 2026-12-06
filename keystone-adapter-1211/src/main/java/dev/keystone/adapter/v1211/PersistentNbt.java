package dev.keystone.adapter.v1211;

import dev.keystone.api.block.PersistentData;
import net.minecraft.nbt.CompoundTag;

/** Serialises {@link PersistentData} to a compound tag. */
public final class PersistentNbt {
    private PersistentNbt() {}

    public static CompoundTag write(PersistentData d) {
        CompoundTag t = new CompoundTag();
        t.putString("ks_ints", String.join("", d.intKeys()));
        for (String k : d.intKeys()) t.putInt("ksi_" + k, d.getInt(k, 0));
        t.putString("ks_strs", String.join("", d.stringKeys()));
        for (String k : d.stringKeys()) t.putString("kss_" + k, d.getString(k, ""));
        t.putString("ks_bools", String.join("", d.booleanKeys()));
        for (String k : d.booleanKeys()) t.putBoolean("ksb_" + k, d.getBoolean(k, false));
        return t;
    }

    public static void read(PersistentData d, CompoundTag t) {
        d.clear();
        for (String k : str(t, "ks_ints").split("")) {
            if (k.isEmpty()) continue;
            d.putInt(k, t.getInt("ksi_" + k));
        }
        for (String k : str(t, "ks_strs").split("")) {
            if (k.isEmpty()) continue;
            d.putString(k, t.getString("kss_" + k));
        }
        for (String k : str(t, "ks_bools").split("")) {
            if (k.isEmpty()) continue;
            d.putBoolean(k, t.getBoolean("ksb_" + k));
        }
    }

    private static String str(CompoundTag t, String key) {
        return t.contains(key) ? t.getString(key) : "";
    }
}
