package dev.keystone.adapter.v1201;

import dev.keystone.api.block.PersistentData;

/** Client-side copies of synced world and local-player saved data. */
final class ClientData {
    private ClientData() {}
    static final PersistentData WORLD = new PersistentData();
    static final PersistentData PLAYER = new PersistentData();
    static String dimension = "";

    static void apply(String dim, PersistentData world, PersistentData player) {
        dimension = dim == null ? "" : dim;
        WORLD.replaceFrom(world);
        PLAYER.replaceFrom(player);
    }

    static void clear() {
        dimension = "";
        WORLD.clear();
        PLAYER.clear();
    }
}
