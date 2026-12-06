package dev.keystone.api.item;

/** Vanilla-equivalent tool tiers. {@link #COPPER} falls back to iron on 1.20.1 and 1.21.1. */
public final class ToolTier {
    public static final ToolTier WOOD = new ToolTier("wood");
    public static final ToolTier STONE = new ToolTier("stone");
    public static final ToolTier IRON = new ToolTier("iron");
    public static final ToolTier GOLD = new ToolTier("gold");
    public static final ToolTier DIAMOND = new ToolTier("diamond");
    public static final ToolTier NETHERITE = new ToolTier("netherite");
    public static final ToolTier COPPER = new ToolTier("copper");
    private final String name;
    private ToolTier(String name) { this.name = name; }
    /**
     * @return stable name, e.g. {@code iron}
     */
    public String name() { return name; }
    /**
     * @param name tier name (case-insensitive)
     * @return the matching constant
     */
    public static ToolTier of(String name) {
        if (name == null) throw new IllegalArgumentException("tier name");
        switch (name.toLowerCase(java.util.Locale.ROOT)) {
            case "wood": case "wooden": return WOOD;
            case "stone": return STONE;
            case "iron": return IRON;
            case "gold": case "golden": return GOLD;
            case "diamond": return DIAMOND;
            case "netherite": return NETHERITE;
            case "copper": return COPPER;
            default: throw new IllegalArgumentException("Unknown tool tier: " + name);
        }
    }
    @Override public String toString() { return "ToolTier[" + name + "]"; }
}
