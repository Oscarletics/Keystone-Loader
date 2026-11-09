package net.neoforged.neoforge.event.entity.living;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.ICancellableEvent;

/** Item use events: Start (startUsingItem, cancellable), Tick (each use tick, cancellable), Stop (released early, cancellable) and Finish (completeUsingItem). */
public class LivingEntityUseItemEvent extends LivingEvent {
    private final ItemStack item; private int duration;
    private LivingEntityUseItemEvent(LivingEntity entity, ItemStack item, int duration) { super(entity); this.item = item; this.duration = duration; }
    public ItemStack getItem() { return item; }
    public int getDuration() { return duration; }
    public void setDuration(int d) { duration = d; }

    public static class Start extends LivingEntityUseItemEvent implements ICancellableEvent {
        public Start(LivingEntity entity, ItemStack item, int duration) { super(entity, item, duration); }
    }
    public static class Tick extends LivingEntityUseItemEvent implements ICancellableEvent {
        public Tick(LivingEntity entity, ItemStack item, int duration) { super(entity, item, duration); }
    }
    public static class Stop extends LivingEntityUseItemEvent implements ICancellableEvent {
        public Stop(LivingEntity entity, ItemStack item, int duration) { super(entity, item, duration); }
    }
    public static class Finish extends LivingEntityUseItemEvent {
        private ItemStack result;
        public Finish(LivingEntity entity, ItemStack item, int duration, ItemStack result) { super(entity, item, duration); this.result = result; }
        public ItemStack getResultStack() { return result; }
        public void setResultStack(ItemStack r) { result = r; }
    }
}
