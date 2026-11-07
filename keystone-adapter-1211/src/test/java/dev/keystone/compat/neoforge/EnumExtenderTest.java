package dev.keystone.compat.neoforge;

import static org.junit.jupiter.api.Assertions.*;

import java.io.InputStream;
import java.util.*;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;
import org.junit.jupiter.api.Test;

/** EnumExtender on real javac-compiled enums, loaded in a fresh class loader after transformation. */
class EnumExtenderTest {
    static { EnumExtender.REPORT_FAILURES = false; }
    private static final String ENUM = "dev/keystone/compat/neoforge/ExtTestEnum";
    private static final String PLAIN = "dev/keystone/compat/neoforge/ExtPlainEnum";
    private static final String PARAMS = "dev.keystone.compat.neoforge.ExtTestParams";

    static EnumExtender.Proto proto(String mod, String enumName, String field, String ctor, Object params) {
        return new EnumExtender.Proto(mod, enumName, field, ctor, params, "test");
    }

    static Map<String, Object> ref(String kind, String name) {
        return Map.of("class", PARAMS, kind, name);
    }

    /** Child-first loader for the test classes, running them through the transformer. */
    static final class Loader extends ClassLoader {
        final EnumExtender ext;
        Loader(EnumExtender ext) { super(EnumExtenderTest.class.getClassLoader()); this.ext = ext; }
        @Override protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            if (!name.startsWith("dev.keystone.compat.neoforge.Ext")) return super.loadClass(name, resolve);
            synchronized (getClassLoadingLock(name)) {
                Class<?> c = findLoadedClass(name);
                if (c == null) {
                    String internal = name.replace('.', '/');
                    byte[] b = bytes(internal);
                    if (ext.handles(internal)) b = ext.transform(internal, b);
                    c = defineClass(name, b, 0, b.length);
                }
                return c;
            }
        }
    }

    static byte[] bytes(String internal) {
        try (InputStream in = EnumExtenderTest.class.getClassLoader().getResourceAsStream(internal + ".class")) {
            return in.readAllBytes();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void addsEntriesAtClassLoadWithAllParameterKinds() throws Exception {
        List<EnumExtender.Proto> list = List.of(
                proto("testmod", ENUM, "TESTMOD_PROXY", "(ILjava/lang/String;)V", ref("field", "PROXY")),
                proto("testmod", ENUM, "TESTMOD_CONST", "(ILjava/lang/String;)V", List.of(7.0, "seven")),
                proto("amod", ENUM, "AMOD_METHOD", "(ILjava/lang/String;)V", ref("method", "byMethod")));
        Loader l = new Loader(new EnumExtender(EnumExtender.group(list)));
        Class<?> e = l.loadClass(ENUM.replace('/', '.'));
        Object[] values = e.getEnumConstants();
        List<String> names = new ArrayList<>();
        for (Object v : values) names.add(((Enum<?>) v).name());
        // vanilla entries first, then sorted by (mod id, field name), ordinals continuing
        assertEquals(List.of("FIRST", "SECOND", "AMOD_METHOD", "TESTMOD_CONST", "TESTMOD_PROXY"), names);
        for (int i = 0; i < values.length; i++) assertEquals(i, ((Enum<?>) values[i]).ordinal());
        Object cst = e.getMethod("valueOf", String.class).invoke(null, "TESTMOD_CONST");
        assertEquals(7, e.getField("num").get(cst));
        assertEquals("seven", e.getField("label").get(cst));
        Object meth = e.getField("AMOD_METHOD").get(null);
        assertEquals(11, e.getField("num").get(meth));
        assertEquals("eleven:String", e.getField("label").get(meth));
        Object prox = e.getField("TESTMOD_PROXY").get(null);
        assertEquals(9, e.getField("num").get(prox));
        EnumProxy<?> proxy = (EnumProxy<?>) l.loadClass(PARAMS).getField("PROXY").get(null);
        assertSame(prox, proxy.getValue());
        // switches over the enum send new entries to the default branch
        assertEquals("default:TESTMOD_CONST", e.getMethod("kind", e).invoke(null, cst));
        assertEquals("first", e.getMethod("kind", e).invoke(null, values[0]));
        assertThrows(Exception.class, () -> e.getMethod("valueOf", String.class).invoke(null, "TESTMOD_NOPE"));
    }

    @Test
    void sameInputGivesSameOrdinalsInEveryLoader() throws Exception {
        List<EnumExtender.Proto> a = List.of(proto("zmod", ENUM, "ZMOD_X", "(ILjava/lang/String;)V", List.of(1.0, "x")),
                proto("amod", ENUM, "AMOD_Y", "(ILjava/lang/String;)V", List.of(2.0, "y")));
        List<EnumExtender.Proto> b = new ArrayList<>(a);
        Collections.reverse(b);
        Object[] one = new Loader(new EnumExtender(EnumExtender.group(a))).loadClass(ENUM.replace('/', '.')).getEnumConstants();
        Object[] two = new Loader(new EnumExtender(EnumExtender.group(b))).loadClass(ENUM.replace('/', '.')).getEnumConstants();
        assertEquals(one.length, two.length);
        for (int i = 0; i < one.length; i++) assertEquals(((Enum<?>) one[i]).name(), ((Enum<?>) two[i]).name());
    }

    @Test
    void rejectsUnsupportedEntriesWithoutBreakingTheEnum() throws Exception {
        EnumExtender.REJECTED.clear();
        List<EnumExtender.Proto> list = List.of(
                proto("testmod", ENUM, "OTHER_PREFIX", "(ILjava/lang/String;)V", List.of(1.0, "a")),
                proto("testmod", ENUM, "TESTMOD_RESERVED", "(J)V", List.of(1.0)),
                proto("testmod", ENUM, "TESTMOD_NOCTOR", "(Z)V", List.of(true)),
                proto("testmod", ENUM, "TESTMOD_COUNT", "(ILjava/lang/String;)V", List.of(1.0)),
                proto("testmod", ENUM, "TESTMOD_TYPE", "(ILjava/lang/String;)V", List.of("x", "y")),
                proto("testmod", ENUM, "TESTMOD_OK", "(ILjava/lang/String;)V", List.of(4.0, "dup")),
                proto("testmod", ENUM, "TESTMOD_OK", "(ILjava/lang/String;)V", List.of(3.0, "ok")),
                proto("testmod", PLAIN, "TESTMOD_PLAIN", "()V", List.of()));
        Loader l = new Loader(new EnumExtender(EnumExtender.group(list)));
        Object[] values = l.loadClass(ENUM.replace('/', '.')).getEnumConstants();
        List<String> names = new ArrayList<>();
        for (Object v : values) names.add(((Enum<?>) v).name());
        assertEquals(List.of("FIRST", "SECOND", "TESTMOD_OK"), names);
        assertEquals(1, l.loadClass(PLAIN.replace('/', '.')).getEnumConstants().length);
        String all = String.join("\n", EnumExtender.REJECTED);
        assertEquals(7, EnumExtender.REJECTED.size(), all);
        assertTrue(all.contains("OTHER_PREFIX") && all.contains("prefixed with the mod id"), all);
        assertTrue(all.contains("TESTMOD_RESERVED") && all.contains("reserved"), all);
        assertTrue(all.contains("TESTMOD_NOCTOR") && all.contains("does not exist"), all);
        assertTrue(all.contains("TESTMOD_COUNT") && all.contains("parameter count"), all);
        assertTrue(all.contains("TESTMOD_TYPE") && all.contains("expected integer"), all);
        assertTrue(all.contains("TESTMOD_OK") && all.contains("duplicate"), all);
        assertTrue(all.contains("TESTMOD_PLAIN") && all.contains("not extensible"), all);
    }

    @Test
    void readsModIdAndConfigPathFromTheConvertedToml() {
        String toml = "modLoader=\"javafml\"\n[[mods]]\nmodId = \"farmersdelight\"\nenumExtensions=\"META-INF/enumextensions.json\"\n[[dependencies.farmersdelight]]\n    modId = \"neoforge\"\n";
        assertEquals("farmersdelight", EnumExtender.tomlString(toml, "modId"));
        assertEquals("META-INF/enumextensions.json", EnumExtender.tomlString(toml, "enumExtensions"));
        assertEquals("(Ljava/lang/String;ILjava/util/function/Supplier;)V", EnumExtender.fullDesc("(Ljava/util/function/Supplier;)V"));
    }
}
