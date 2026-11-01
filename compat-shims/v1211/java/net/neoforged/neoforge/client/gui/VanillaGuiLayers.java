package net.neoforged.neoforge.client.gui;

import net.minecraft.resources.ResourceLocation;
public final class VanillaGuiLayers {
    private static ResourceLocation id(String p) { return ResourceLocation.withDefaultNamespace(p); }
    public static final ResourceLocation CAMERA_OVERLAYS = id("camera_overlays"), CROSSHAIR = id("crosshair"), HOTBAR = id("hotbar"), JUMP_METER = id("jump_meter"),
        EXPERIENCE_BAR = id("experience_bar"), PLAYER_HEALTH = id("player_health"), ARMOR_LEVEL = id("armor_level"), FOOD_LEVEL = id("food_level"), VEHICLE_HEALTH = id("vehicle_health"),
        AIR_LEVEL = id("air_level"), SELECTED_ITEM_NAME = id("selected_item_name"), SPECTATOR_TOOLTIP = id("spectator_tooltip"), EXPERIENCE_LEVEL = id("experience_level"),
        EFFECTS = id("effects"), BOSS_OVERLAY = id("boss_overlay"), SLEEP_OVERLAY = id("sleep_overlay"), DEMO_OVERLAY = id("demo_overlay"), DEBUG_OVERLAY = id("debug_overlay"),
        SCOREBOARD_SIDEBAR = id("scoreboard_sidebar"), OVERLAY_MESSAGE = id("overlay_message"), TITLE = id("title"), CHAT = id("chat"), TAB_LIST = id("tab_list"), SUBTITLE_OVERLAY = id("subtitle_overlay"), SAVING_INDICATOR = id("saving_indicator");
    private VanillaGuiLayers() {}
}
