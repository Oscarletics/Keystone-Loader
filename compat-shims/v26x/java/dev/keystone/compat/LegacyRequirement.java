package dev.keystone.compat;

import java.util.WeakHashMap;
import java.util.function.Predicate;

/**
 * A 26.3-style {@code requires} predicate stored on a 26.4 command node.
 * 26.4's tree asks the predicate with a {@code ParseContext} (or a suggestion context), not the
 * {@code CommandSourceStack} the mod closed over. {@link #remember} records the source that
 * produced a parse context; {@link #test} fails closed when that source cannot be recovered.
 */
public final class LegacyRequirement implements Predicate<Object> {
    private static final WeakHashMap<Object, Object> SOURCES = new WeakHashMap<>();

    private final Predicate<Object> original;

    @SuppressWarnings({"unchecked", "rawtypes"})
    public LegacyRequirement(Predicate<?> original) {
        this.original = (Predicate) original;
    }

    /** Associates a parse context with the command source it was built from. */
    public static void remember(Object context, Object source) {
        if (context == null || source == null) return;
        synchronized (SOURCES) { SOURCES.put(context, source); }
    }

    @Override public boolean test(Object source) {
        try {
            Object stack = resolve(source);
            if (stack == null) return false;
            return original.test(stack);
        } catch (Throwable t) {
            // A converted predicate can fail to link (a type 26.4 removed). Deny rather than
            // abort parsing, which would turn a permission check into an error the caller might ignore.
            return false;
        }
    }

    /** The command source a 26.3 predicate or suggestion provider expects, or null. */
    static Object commandSource(Object source) {
        return resolve(source);
    }

    private static Object resolve(Object source) {
        if (source == null) return null;
        Class<?> stackClass = commandSourceStack();
        if (stackClass != null && stackClass.isInstance(source)) return source;
        synchronized (SOURCES) {
            Object remembered = SOURCES.get(source);
            if (remembered != null) return remembered;
        }
        try {
            Object entity = source.getClass().getMethod("entity").invoke(source);
            if (entity == null) return null;
            Object stack = entity.getClass().getMethod("createCommandSourceStack").invoke(entity);
            if (stackClass == null || stackClass.isInstance(stack)) return stack;
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
        return null;
    }

    private static volatile Class<?> stackClass;

    private static Class<?> commandSourceStack() {
        Class<?> loaded = stackClass;
        if (loaded != null) return loaded;
        try {
            loaded = Class.forName("net.minecraft.commands.CommandSourceStack");
            stackClass = loaded;
            return loaded;
        } catch (ClassNotFoundException e) {
            return null;
        }
    }
}
