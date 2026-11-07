package dev.keystone.compat.neoforge;

import net.neoforged.fml.common.asm.enumextension.EnumProxy;

/** Mirrors a mod's EnumParameters class. */
public final class ExtTestParams {
    public static final EnumProxy<ExtTestEnum> PROXY = new EnumProxy<>(ExtTestEnum.class, 9, "nine");

    public static Object byMethod(int idx, Class<?> type) {
        return idx == 0 ? (Object) 11 : (Object) ("eleven:" + type.getSimpleName());
    }
}
