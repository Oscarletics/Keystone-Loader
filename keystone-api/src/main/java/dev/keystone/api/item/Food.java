package dev.keystone.api.item;

/** Food properties. */
public final class Food {
    private final int nutrition; private final float saturation; private final boolean alwaysEdible;
    private Food(int n, float s, boolean a) { nutrition = n; saturation = s; alwaysEdible = a; }
    /**
     * @param nutrition half-shanks
     * @param saturation saturation modifier
     * @return food
     */
    public static Food of(int nutrition, float saturation) { return new Food(nutrition, saturation, false); }
    /**
     * @return copy that can be eaten when full
     */ public Food alwaysEdible() { return new Food(nutrition, saturation, true); }
    /**
     * @return nutrition
     */ public int nutrition() { return nutrition; }
    /**
     * @return saturation
     */ public float saturation() { return saturation; }
    /**
     * @return whether edible when full
     */ public boolean isAlwaysEdible() { return alwaysEdible; }
}
