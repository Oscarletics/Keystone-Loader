package net.neoforged.neoforge.common.conditions;
import com.mojang.serialization.MapCodec;
public final class TrueCondition implements ICondition {
    public static final TrueCondition INSTANCE = new TrueCondition();
    public static final MapCodec<TrueCondition> CODEC = MapCodec.unit(INSTANCE);
    private TrueCondition() {}
    @Override public boolean test(IContext c) { return true; }
    @Override public MapCodec<? extends ICondition> codec() { return CODEC; }
}
