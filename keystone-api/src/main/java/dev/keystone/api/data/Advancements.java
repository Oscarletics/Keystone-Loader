package dev.keystone.api.data;

import dev.keystone.api.Identifier;
import dev.keystone.api.entity.Player;
import dev.keystone.api.spi.KeystoneRuntime;

/**
 * Registers advancements from code and grants, revokes or checks them for players (server side).
 * <pre>{@code
 * Advancements.register(ctx.id("glow_gourmet"), AdvancementDefinition.builder().parent("minecraft:story/root")
 *         .icon("glowberries:glow_pie").title("Glowing Gourmet").description("Get a glow pie")
 *         .hasItem("pie", "glowberries:glow_pie").build());
 * Advancements.grant(player, Identifier.parse("glowberries:glow_gourmet"));
 * }</pre>
 */
public final class Advancements {
    private Advancements() {}

    /**
     * Registers an advancement (call during mod init).
     * @param id the advancement id
     * @param definition what it looks like and needs
     */
    public static void register(Identifier id, AdvancementDefinition definition) { GeneratedData.addAdvancement(id, definition); }

    /**
     * Completes every remaining criterion of an advancement for a player.
     * @param player a server-side player
     * @param id the advancement id (any advancement, including vanilla's)
     * @return whether anything changed (false if already done or unknown)
     */
    public static boolean grant(Player player, Identifier id) { return KeystoneRuntime.get().grantAdvancement(player, id); }

    /**
     * Clears an advancement's progress for a player.
     * @param player a server-side player
     * @param id the advancement id
     * @return whether anything changed
     */
    public static boolean revoke(Player player, Identifier id) { return KeystoneRuntime.get().revokeAdvancement(player, id); }

    /**
     * @param player a server-side player
     * @param id the advancement id
     * @return whether the player has completed it
     */
    public static boolean has(Player player, Identifier id) { return KeystoneRuntime.get().hasAdvancement(player, id); }
}
