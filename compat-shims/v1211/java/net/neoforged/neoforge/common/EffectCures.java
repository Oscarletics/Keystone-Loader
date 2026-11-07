package net.neoforged.neoforge.common;

/** NeoForge's built-in effect cures. Keystone does not attach cures to effects, so vanilla milk handling is unchanged. */
public final class EffectCures {
    private EffectCures() {}
    public static final EffectCure MILK = EffectCure.get("milk");
    public static final EffectCure PROTECTED_BY_TOTEM = EffectCure.get("protected_by_totem");
    public static final EffectCure HONEY = EffectCure.get("honey");
}
