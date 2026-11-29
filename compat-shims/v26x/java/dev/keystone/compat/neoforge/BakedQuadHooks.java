package dev.keystone.compat.neoforge;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;

/** Side data for official NeoForge extras on vanilla {@code BakedQuad.MaterialInfo} (ambient occlusion flag). */
public final class BakedQuadHooks {
    private static final Map<Object, Boolean> AO = Collections.synchronizedMap(new IdentityHashMap<>());

    private BakedQuadHooks() {}

    public static void ambientOcclusion(Object materialInfo, boolean ambientOcclusion) {
        if (materialInfo != null) AO.put(materialInfo, ambientOcclusion);
    }

    public static boolean ambientOcclusion(Object materialInfo) {
        Boolean v = AO.get(materialInfo);
        return v == null || v;
    }
}
