package dev.keystone.api.item;

/** A mutable stack of items. Custom data uses components on 1.20.5+ and NBT before. */
public interface ItemStack {
    /**
     * @return the item (air when empty)
     */ Item item();
    /**
     * @return count
     */ int count();
    /**
     * @param count new count
     */ void setCount(int count);
    /**
     * @return whether empty
     */ default boolean isEmpty() { return count() <= 0; }
}
