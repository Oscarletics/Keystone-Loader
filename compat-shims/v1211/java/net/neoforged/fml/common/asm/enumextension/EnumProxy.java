package net.neoforged.fml.common.asm.enumextension;

import java.util.List;
import java.util.Objects;

/**
 * Keystone shim mirroring FML 1.21.1 EnumProxy: holds constructor arguments for an enum entry added by
 * {@code enumextensions.json}; {@link dev.keystone.compat.neoforge.EnumExtender} reads the arguments in the
 * enum's static initializer and calls {@link #setValue} once the entry exists.
 */
public final class EnumProxy<T extends Enum<T> & IExtensibleEnum> {
    private final Class<T> enumClass;
    private final List<Object> parameters;
    private volatile T enumValue;

    public EnumProxy(Class<T> enumClass, Object... parameters) {
        this(enumClass, java.util.Arrays.asList(parameters));
    }

    public EnumProxy(Class<T> enumClass, List<Object> parameters) {
        this.enumClass = enumClass;
        this.parameters = parameters;
    }

    public Object getParameter(int idx) {
        return parameters.get(idx);
    }

    public T getValue() {
        if (enumValue == null) {
            try {
                Class.forName(enumClass.getName(), true, enumClass.getClassLoader());
            } catch (ClassNotFoundException e) {
                throw new RuntimeException(e);
            }
        }
        return Objects.requireNonNull(enumValue, () -> "Enum not initialized, did you forget to specify the field containing this proxy in your enum extender config? (" + enumClass.getName() + ")");
    }

    public void setValue(T value) {
        if (this.enumValue != null) throw new IllegalStateException("Enum proxy value already set");
        this.enumValue = value;
    }
}
