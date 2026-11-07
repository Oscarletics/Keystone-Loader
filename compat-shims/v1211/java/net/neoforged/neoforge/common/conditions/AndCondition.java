package net.neoforged.neoforge.common.conditions;
import com.mojang.serialization.MapCodec;
import java.util.List;
public record AndCondition(List<ICondition> children) implements ICondition {
    public static final MapCodec<AndCondition> CODEC = ICondition.LIST_CODEC.fieldOf("values").xmap(AndCondition::new, AndCondition::children);
    @Override public boolean test(IContext c) { for (ICondition i : children) if (!i.test(c)) return false; return true; }
    @Override public MapCodec<? extends ICondition> codec() { return CODEC; }
}
