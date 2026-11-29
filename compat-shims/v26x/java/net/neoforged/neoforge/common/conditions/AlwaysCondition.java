package net.neoforged.neoforge.common.conditions;
import com.mojang.serialization.MapCodec;
/** NeoForge 26.x "neoforge:always" (21.1's TrueCondition). */
public final class AlwaysCondition implements ICondition {
    public static final AlwaysCondition INSTANCE = new AlwaysCondition();
    public static MapCodec<AlwaysCondition> CODEC = MapCodec.unit(INSTANCE);
    private AlwaysCondition() {}
    @Override public boolean test(IContext c) { return true; }
    @Override public MapCodec<? extends ICondition> codec() { return CODEC; }
    @Override public String toString() { return "always"; }
}
