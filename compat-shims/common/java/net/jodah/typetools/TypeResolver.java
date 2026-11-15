package net.jodah.typetools;

import java.lang.invoke.SerializedLambda;
import java.lang.reflect.*;
import java.util.*;

/**
 * Resolves the class a generic type parameter is bound to, with the API of the typetools library that NeoForge and
 * Forge ship (mods such as GlitchCore call it to find a listener's event type). Keystone's own implementation:
 * <ul>
 * <li>for ordinary classes it walks the generic superclass/interface chain;</li>
 * <li>for lambdas it reads the lambda's instantiated method type. Keystone's converter makes {@code Consumer},
 * {@code BiConsumer}, {@code Function} and {@code Supplier} lambdas in converted mods serializable, so their
 * {@code writeReplace} describes them (a lambda's class file is not readable on modern Java).</li>
 * </ul>
 * Anything it cannot work out resolves to {@link Unknown}, like typetools.
 */
public final class TypeResolver {
    private TypeResolver() {}

    /** Stands for a type argument that could not be resolved. */
    public static final class Unknown { private Unknown() {} }

    public static <T, S extends T> Class<?> resolveRawArgument(Class<T> type, Class<S> subType) {
        Class<?>[] r = resolveRawArguments(type, subType);
        if (r == null) return Unknown.class;
        if (r.length != 1) throw new IllegalArgumentException("Expected 1 argument for generic type " + type + " but found " + r.length);
        return r[0];
    }

    public static Class<?> resolveRawArgument(Type genericType, Class<?> subType) {
        Class<?>[] r = resolveRawArguments(genericType, subType);
        if (r == null) return Unknown.class;
        if (r.length != 1) throw new IllegalArgumentException("Expected 1 argument for generic type " + genericType + " but found " + r.length);
        return r[0];
    }

    public static <T, S extends T> Class<?>[] resolveRawArguments(Class<T> type, Class<S> subType) {
        return resolveRawArguments((Type) type, subType);
    }

    public static Class<?>[] resolveRawArguments(Type genericType, Class<?> subType) {
        Class<?> raw = resolveRawClass(genericType, subType);
        TypeVariable<?>[] vars = raw.getTypeParameters();
        if (vars.length == 0) return null;
        if (isLambda(subType)) {
            Class<?>[] l = fromLambda(raw, subType);
            if (l != null) return l;
        }
        Map<TypeVariable<?>, Type> map = typeVariables(subType);
        if (genericType instanceof ParameterizedType) bind(map, (ParameterizedType) genericType);
        Class<?>[] out = new Class<?>[vars.length];
        for (int i = 0; i < vars.length; i++) out[i] = resolveRawClass(vars[i], subType, map);
        return out;
    }

    public static Type resolveGenericType(Class<?> type, Type subType) {
        Class<?> raw = subType instanceof Class ? (Class<?>) subType : subType instanceof ParameterizedType ? (Class<?>) ((ParameterizedType) subType).getRawType() : null;
        if (raw == null) return null;
        if (raw == type) return subType;
        for (Type t : raw.getGenericInterfaces()) { Type r = resolveGenericType(type, t); if (r != null) return r; }
        Type sup = raw.getGenericSuperclass();
        return sup == null ? null : resolveGenericType(type, sup);
    }

    public static Class<?> resolveRawClass(Type genericType, Class<?> subType) { return resolveRawClass(genericType, subType, typeVariables(subType)); }

    private static Class<?> resolveRawClass(Type t, Class<?> subType, Map<TypeVariable<?>, Type> map) {
        for (int guard = 0; guard < 32; guard++) {
            if (t instanceof Class) return (Class<?>) t;
            if (t instanceof ParameterizedType) return (Class<?>) ((ParameterizedType) t).getRawType();
            if (t instanceof GenericArrayType) {
                Class<?> c = resolveRawClass(((GenericArrayType) t).getGenericComponentType(), subType, map);
                return c == Unknown.class ? Unknown.class : Array.newInstance(c, 0).getClass();
            }
            if (t instanceof TypeVariable) {
                Type b = map.get(t);
                if (b == null) return Unknown.class;
                t = b; continue;
            }
            if (t instanceof WildcardType) { Type[] up = ((WildcardType) t).getUpperBounds(); t = up.length == 0 ? Object.class : up[0]; continue; }
            return Unknown.class;
        }
        return Unknown.class;
    }

    private static Map<TypeVariable<?>, Type> typeVariables(Class<?> c) {
        Map<TypeVariable<?>, Type> map = new HashMap<>();
        Deque<Type> todo = new ArrayDeque<>();
        Set<Class<?>> seen = new HashSet<>();
        todo.add(c);
        while (!todo.isEmpty()) {
            Type t = todo.poll();
            Class<?> raw = t instanceof Class ? (Class<?>) t : t instanceof ParameterizedType ? (Class<?>) ((ParameterizedType) t).getRawType() : null;
            if (raw == null) continue;
            if (t instanceof ParameterizedType) bind(map, (ParameterizedType) t);
            if (!seen.add(raw)) continue;
            todo.addAll(Arrays.asList(raw.getGenericInterfaces()));
            if (raw.getGenericSuperclass() != null) todo.add(raw.getGenericSuperclass());
            if (raw.getEnclosingClass() != null && !Modifier.isStatic(raw.getModifiers())) todo.add(raw.getEnclosingClass());
        }
        return map;
    }

    private static void bind(Map<TypeVariable<?>, Type> map, ParameterizedType p) {
        TypeVariable<?>[] vars = ((Class<?>) p.getRawType()).getTypeParameters();
        Type[] args = p.getActualTypeArguments();
        for (int i = 0; i < vars.length && i < args.length; i++) if (args[i] != vars[i]) map.putIfAbsent(vars[i], args[i]);
    }

    private static boolean isLambda(Class<?> c) { return c.isSynthetic() && c.getName().contains("$$Lambda"); }

    /** Reads a serializable lambda's instantiated method type and maps the functional interface's type variables. */
    private static Class<?>[] fromLambda(Class<?> iface, Class<?> lambda) {
        try {
            Method wr = lambda.getDeclaredMethod("writeReplace");
            wr.setAccessible(true);
            Object instance = allocate(lambda);
            if (instance == null) return null;
            Object sl = wr.invoke(instance);
            if (!(sl instanceof SerializedLambda)) return null;
            String desc = ((SerializedLambda) sl).getInstantiatedMethodType();
            ClassLoader cl = lambda.getClassLoader();
            Method sam = null;
            for (Method m : iface.getMethods()) if (Modifier.isAbstract(m.getModifiers()) && !m.isDefault()) { sam = m; break; }
            if (sam == null) return null;
            List<Class<?>> params = new ArrayList<>(); Class<?> ret = parseDesc(desc, params, cl);
            TypeVariable<?>[] vars = iface.getTypeParameters();
            Class<?>[] out = new Class<?>[vars.length];
            Arrays.fill(out, Unknown.class);
            Type[] gp = sam.getGenericParameterTypes();
            for (int v = 0; v < vars.length; v++) {
                for (int i = 0; i < gp.length && i < params.size(); i++) if (vars[v].equals(gp[i])) out[v] = params.get(i);
                if (vars[v].equals(sam.getGenericReturnType()) && ret != null && ret != void.class) out[v] = ret;
            }
            return out;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return null;
        }
    }

    private static Object allocate(Class<?> c) {
        try {
            Field f = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe");
            f.setAccessible(true);
            Object u = f.get(null);
            return u.getClass().getMethod("allocateInstance", Class.class).invoke(u, c);
        } catch (ReflectiveOperationException | RuntimeException e) { return null; }
    }

    private static Class<?> parseDesc(String desc, List<Class<?>> params, ClassLoader cl) throws ClassNotFoundException {
        int i = 1;
        while (desc.charAt(i) != ')') { int[] end = {i}; params.add(typeAt(desc, end, cl)); i = end[0]; }
        int[] end = {i + 1};
        return typeAt(desc, end, cl);
    }

    private static Class<?> typeAt(String d, int[] pos, ClassLoader cl) throws ClassNotFoundException {
        int start = pos[0]; int i = start;
        while (d.charAt(i) == '[') i++;
        if (d.charAt(i) == 'L') i = d.indexOf(';', i);
        pos[0] = i + 1;
        String t = d.substring(start, i + 1);
        switch (t) {
            case "V": return void.class; case "Z": return boolean.class; case "B": return byte.class; case "C": return char.class;
            case "S": return short.class; case "I": return int.class; case "J": return long.class; case "F": return float.class; case "D": return double.class;
            default: return Class.forName(t.startsWith("[") ? t.replace('/', '.') : t.substring(1, t.length() - 1).replace('/', '.'), false, cl);
        }
    }
}
