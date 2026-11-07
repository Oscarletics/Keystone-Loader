package net.neoforged.neoforge.common.conditions;
import com.mojang.serialization.MapCodec;
import java.util.List;
public record OrCondition(List<ICondition> values) implements ICondition {
    public static final MapCodec<OrCondition> CODEC = ICondition.LIST_CODEC.fieldOf("values").xmap(OrCondition::new, OrCondition::values);
    @Override public boolean test(IContext c) { for (ICondition i : values) if (i.test(c)) return true; return false; }
    @Override public MapCodec<? extends ICondition> codec() { return CODEC; }
}
