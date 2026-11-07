package dev.keystone.compat.neoforge;

import net.neoforged.fml.common.asm.enumextension.IExtensibleEnum;
import net.neoforged.fml.common.asm.enumextension.ReservedConstructor;

/** Test target: an extensible enum with a usable and a reserved constructor. */
public enum ExtTestEnum implements IExtensibleEnum {
    FIRST(1, "one"),
    SECOND(2, "two");

    public final int num;
    public final String label;

    ExtTestEnum(int num, String label) { this.num = num; this.label = label; }

    @ReservedConstructor
    ExtTestEnum(long reserved) { this((int) reserved, "reserved"); }

    /** javac compiles this to a $SwitchMap lookup sized by values() when the switch class initialises. */
    public static String kind(ExtTestEnum e) {
        switch (e) {
            case FIRST: return "first";
            case SECOND: return "second";
            default: return "default:" + e.name();
        }
    }
}
