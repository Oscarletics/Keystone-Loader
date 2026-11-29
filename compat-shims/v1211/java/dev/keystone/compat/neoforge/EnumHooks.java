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
    private static final Map<Object, Supplier<?>> DISPLAY_CONTEXT_FALLBACK = Collections.synchronizedMap(new IdentityHashMap<>());
    private static final java.util.Set<Object> DISPLAY_CONTEXT_MODDED = Collections.synchronizedSet(java.util.Collections.newSetFromMap(new IdentityHashMap<>()));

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

    /** Official {@code @IndexedEnum}: {@code id == -1} is replaced by the generated ordinal. */
    public static int displayContextId(int id, int ordinal) {
        return id == -1 ? ordinal : id;
    }

    /** Called by ItemDisplayContext(String, int, int, String, String) after the reserved vanilla constructor ran. */
    public static void displayContext(Object context, String fallbackName) {
        DISPLAY_CONTEXT_MODDED.add(context);
        if (fallbackName == null) {
            DISPLAY_CONTEXT_FALLBACK.put(context, () -> null);
            return;
        }
        DISPLAY_CONTEXT_FALLBACK.put(context, new Supplier<Object>() {
            private Object value;
            private boolean resolved;
            @Override public synchronized Object get() {
                if (!resolved) {
                    value = Enum.valueOf(enumClass(), fallbackName);
                    resolved = true;
                }
                return value;
            }
            @SuppressWarnings({"unchecked", "rawtypes"})
            private Class<? extends Enum> enumClass() {
                return (Class<? extends Enum>) context.getClass();
            }
        });
    }

    public static boolean displayContextIsModded(Object context) {
        return DISPLAY_CONTEXT_MODDED.contains(context);
    }

    public static Object displayContextFallback(Object context) {
        Supplier<?> s = DISPLAY_CONTEXT_FALLBACK.get(context);
        return s == null ? null : s.get();
    }
}
