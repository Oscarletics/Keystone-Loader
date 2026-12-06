package dev.keystone.api.item;

/** Vanilla-equivalent armour materials. {@link #COPPER} falls back to iron on 1.20.1 and 1.21.1. */
public final class ArmorMaterial {
    public static final ArmorMaterial LEATHER = new ArmorMaterial("leather");
    public static final ArmorMaterial CHAIN = new ArmorMaterial("chain");
    public static final ArmorMaterial IRON = new ArmorMaterial("iron");
    public static final ArmorMaterial GOLD = new ArmorMaterial("gold");
    public static final ArmorMaterial DIAMOND = new ArmorMaterial("diamond");
    public static final ArmorMaterial NETHERITE = new ArmorMaterial("netherite");
    public static final ArmorMaterial TURTLE = new ArmorMaterial("turtle");
    public static final ArmorMaterial COPPER = new ArmorMaterial("copper");
    private final String name;
    private ArmorMaterial(String name) { this.name = name; }
    /**
     * @return stable name, e.g. {@code iron}
     */
    public String name() { return name; }
    /**
     * @param name material name (case-insensitive)
     * @return the matching constant
     */
    public static ArmorMaterial of(String name) {
        if (name == null) throw new IllegalArgumentException("material name");
        switch (name.toLowerCase(java.util.Locale.ROOT)) {
            case "leather": return LEATHER;
            case "chain": case "chainmail": return CHAIN;
            case "iron": return IRON;
            case "gold": case "golden": return GOLD;
            case "diamond": return DIAMOND;
            case "netherite": return NETHERITE;
            case "turtle": case "turtle_scute": return TURTLE;
            case "copper": return COPPER;
            default: throw new IllegalArgumentException("Unknown armour material: " + name);
        }
    }
    @Override public String toString() { return "ArmorMaterial[" + name + "]"; }
}
