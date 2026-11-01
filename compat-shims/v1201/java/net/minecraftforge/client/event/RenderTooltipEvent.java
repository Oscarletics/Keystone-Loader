package net.minecraftforge.client.event;

import com.mojang.datafixers.util.Either;
import java.util.*;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.*;
/** Not fired by Keystone yet (listeners are accepted). */
public abstract class RenderTooltipEvent extends Event {
    protected ItemStack stack = ItemStack.EMPTY;
    public ItemStack getItemStack() { return stack; }
    @Cancelable public static class Pre extends RenderTooltipEvent {}
    public static class Color extends RenderTooltipEvent {}
    @Cancelable public static class GatherComponents extends RenderTooltipEvent {
        private final List<Either<FormattedText, TooltipComponent>> elements = new ArrayList<>();
        public List<Either<FormattedText, TooltipComponent>> getTooltipElements() { return elements; }
    }
}
