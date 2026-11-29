package dev.keystone.compat.neoforge;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import com.google.common.collect.ImmutableMap;
import org.joml.Quaternionf;
import org.joml.Vector3fc;

/**
 * Side data for NeoForge's extra {@code ItemTransform} right-rotation (the official 26.x record adds a fourth
 * component; Keystone keeps vanilla's 3-component layout and stores the extra vector here).
 */
public final class ItemTransformHooks {
    private static final Map<Object, Vector3fc> RIGHT = Collections.synchronizedMap(new IdentityHashMap<>());
    private static final Map<Object, ImmutableMap<?, ?>> MODDED = Collections.synchronizedMap(new IdentityHashMap<>());

    private ItemTransformHooks() {}

    public static void rightRotation(Object transform, Vector3fc rightRotation) {
        if (transform != null && rightRotation != null) RIGHT.put(transform, rightRotation);
    }

    public static Vector3fc rightRotation(Object transform) {
        return RIGHT.get(transform);
    }

    /** Official {@code TransformationHelper.quatFromXYZ} (degrees when {@code degrees} is true). */
    public static void moddedTransforms(Object transforms, ImmutableMap<?, ?> map) {
        if (transforms != null && map != null && !map.isEmpty()) MODDED.put(transforms, map);
    }

    public static ImmutableMap<?, ?> moddedTransforms(Object transforms) {
        return MODDED.get(transforms);
    }

    public static Quaternionf quatFromXYZ(float x, float y, float z, boolean degrees) {
        float mul = degrees ? 0.017453292f : 1f;
        return new Quaternionf().rotationXYZ(x * mul, y * mul, z * mul);
    }
}
