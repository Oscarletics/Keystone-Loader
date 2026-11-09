package net.neoforged.neoforge.common.conditions;
import com.mojang.serialization.MapCodec;
/** NeoForge 26.x "neoforge:never" (21.1's FalseCondition). */
public final class NeverCondition implements ICondition {
    public static final NeverCondition INSTANCE = new NeverCondition();
    public static final MapCodec<NeverCondition> CODEC = MapCodec.unit(INSTANCE);
    private NeverCondition() {}
    @Override public boolean test(IContext c) { return false; }
    @Override public MapCodec<? extends ICondition> codec() { return CODEC; }
    @Override public String toString() { return "never"; }
}
