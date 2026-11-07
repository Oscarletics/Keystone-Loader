package dev.keystone.compat.neoforge;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Side data for NeoForge-only constructors that {@link EnumExtender} adds to vanilla enums (NeoForge patches add
 * fields; Keystone keeps the values here, keyed by the enum constant, so no vanilla field layout changes).
 * Parameters are Object-typed so loading this class never pulls client-only types on a dedicated server.
 */
public final class EnumHooks {
    private static final Map<Object, Supplier<?>> RECIPE_BOOK_ICONS = Collections.synchronizedMap(new IdentityHashMap<>());
    private static final Map<Object, Object> ARM_POSE_TRANSFORMERS = Collections.synchronizedMap(new IdentityHashMap<>());

    private EnumHooks() {}

    /** Called by RecipeBookCategories(String, int, Supplier) after the reserved vanilla constructor ran. */
    public static void recipeBookIcons(Object category, Supplier<?> icons) {
        RECIPE_BOOK_ICONS.put(category, java.util.Objects.requireNonNull(icons, "itemIconsSupplier"));
    }

    public static Supplier<?> recipeBookIcons(Object category) {
        return RECIPE_BOOK_ICONS.get(category);
    }

    /** Called by HumanoidModel.ArmPose(String, int, boolean, IArmPoseTransformer). */
    public static void armPose(Object pose, Object transformer) {
        // NeoForge: Preconditions.checkNotNull(forgeArmPose, "Cannot create new ArmPose with null transformer!")
        ARM_POSE_TRANSFORMERS.put(pose, java.util.Objects.requireNonNull(transformer, "Cannot create new ArmPose with null transformer!"));
    }

    public static Object armPoseTransformer(Object pose) {
        return ARM_POSE_TRANSFORMERS.get(pose);
    }
}
