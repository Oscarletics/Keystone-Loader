package dev.keystone.adapter.v26;

import java.util.Set;

/**
 * Decides whether a convention-tag id is kept. A registry that is empty or still tiny is not
 * trusted: keep the entry rather than drop a real id. Fluids are the exception. Vanilla only
 * has a few, and 26.4 removed {@code flowing_water} and {@code flowing_lava}, so a non-empty
 * fluid registry below the floor is still authoritative. An empty registry fails open.
 */
final class TagIdFilter {
    static final int REGISTRY_FLOOR = 10;

    private TagIdFilter() {}

    static boolean keep(String kind, Set<String> ids, String id) {
        if (ids == null || ids.isEmpty()) return true;
        if (!"fluid".equals(kind) && ids.size() < REGISTRY_FLOOR) return true;
        return ids.contains(id);
    }
}
