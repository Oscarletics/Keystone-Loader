package net.neoforged.neoforge.common.conditions;
import com.mojang.serialization.MapCodec;
public final class FalseCondition implements ICondition {
    public static final FalseCondition INSTANCE = new FalseCondition();
    public static final MapCodec<FalseCondition> CODEC = MapCodec.unit(INSTANCE);
    private FalseCondition() {}
    @Override public boolean test(IContext c) { return false; }
    @Override public MapCodec<? extends ICondition> codec() { return CODEC; }
}
