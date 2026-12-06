package dev.keystone.adapter.v26;

import dev.keystone.api.block.PersistentData;
import net.minecraft.nbt.CompoundTag;

/** Serialises {@link PersistentData} to a compound tag. */
public final class PersistentNbt {
    private PersistentNbt() {}

    public static CompoundTag write(PersistentData d) {
        CompoundTag t = new CompoundTag();
        t.putString("ks_ints", String.join("\u0001", d.intKeys()));
        for (String k : d.intKeys()) t.putInt("ksi_" + k, d.getInt(k, 0));
        t.putString("ks_strs", String.join("\u0001", d.stringKeys()));
        for (String k : d.stringKeys()) t.putString("kss_" + k, d.getString(k, ""));
        t.putString("ks_bools", String.join("\u0001", d.booleanKeys()));
        for (String k : d.booleanKeys()) t.putBoolean("ksb_" + k, d.getBoolean(k, false));
        return t;
    }

    public static void read(PersistentData d, CompoundTag t) {
        d.clear();
        for (String k : t.getStringOr("ks_ints", "").split("\u0001")) {
            if (k.isEmpty()) continue;
            d.putInt(k, t.getIntOr("ksi_" + k, 0));
        }
        for (String k : t.getStringOr("ks_strs", "").split("\u0001")) {
            if (k.isEmpty()) continue;
            d.putString(k, t.getStringOr("kss_" + k, ""));
        }
        for (String k : t.getStringOr("ks_bools", "").split("\u0001")) {
            if (k.isEmpty()) continue;
            d.putBoolean(k, t.getBooleanOr("ksb_" + k, false));
        }
    }
}
