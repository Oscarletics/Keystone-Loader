package dev.keystone.api.item;

import dev.keystone.api.Identifier;

/** Vanilla creative tab ids; adapters map them to each version's tabs. */
public final class CreativeTabs {
    private CreativeTabs() {}
    /** */ public static final Identifier BUILDING = Identifier.of("keystone", "building");
    /** */ public static final Identifier FOOD = Identifier.of("keystone", "food");
    /** */ public static final Identifier TOOLS = Identifier.of("keystone", "tools");
    /** */ public static final Identifier COMBAT = Identifier.of("keystone", "combat");
    /** */ public static final Identifier MISC = Identifier.of("keystone", "misc");
}
