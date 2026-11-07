package net.neoforged.neoforge.common.util;

/** Three-valued answer: true, false, or "use the default behaviour". */
public enum TriState {
    TRUE, DEFAULT, FALSE;
    public boolean isTrue() { return this == TRUE; }
    public boolean isFalse() { return this == FALSE; }
    public boolean isDefault() { return this == DEFAULT; }
    public static TriState of(boolean b) { return b ? TRUE : FALSE; }
}
