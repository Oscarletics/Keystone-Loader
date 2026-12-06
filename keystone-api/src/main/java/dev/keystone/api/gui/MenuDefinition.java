package dev.keystone.api.gui;

/** How a container menu is laid out. Experimental: slot layout helpers may change. */
public final class MenuDefinition {
    private final int containerSlots;
    private final boolean playerInventory;
    private final MenuHandler handler;

    MenuDefinition(int containerSlots, boolean playerInventory, MenuHandler handler) {
        this.containerSlots = containerSlots;
        this.playerInventory = playerInventory;
        this.handler = handler;
    }

    /**
     * @return number of container slots (not counting the player's inventory)
     */
    public int containerSlots() { return containerSlots; }
    /**
     * @return whether the player's inventory and hotbar are shown
     */
    public boolean playerInventory() { return playerInventory; }
    /**
     * @return open/close callbacks
     */
    public MenuHandler handler() { return handler; }

    /**
     * @return a new builder
     */
    public static Builder builder() { return new Builder(); }

    /** Builder for {@link MenuDefinition}. */
    public static final class Builder {
        private int containerSlots = 1;
        private boolean playerInventory = true;
        private MenuHandler handler = MenuHandler.NONE;

        /**
         * @param slots container slots, 1–54
         * @return this
         */
        public Builder slots(int slots) {
            if (slots < 1 || slots > 54) throw new IllegalArgumentException("container slots must be 1–54, got " + slots);
            this.containerSlots = slots;
            return this;
        }
        /**
         * Include the player's inventory and hotbar (the default).
         * @return this
         */
        public Builder playerInventory() { this.playerInventory = true; return this; }
        /**
         * @param include whether to show the player's inventory
         * @return this
         */
        public Builder playerInventory(boolean include) { this.playerInventory = include; return this; }
        /**
         * @param handler open/close callbacks
         * @return this
         */
        public Builder handler(MenuHandler handler) {
            this.handler = handler == null ? MenuHandler.NONE : handler;
            return this;
        }
        /**
         * @return an immutable definition
         */
        public MenuDefinition build() {
            return new MenuDefinition(containerSlots, playerInventory, handler);
        }
    }
}
