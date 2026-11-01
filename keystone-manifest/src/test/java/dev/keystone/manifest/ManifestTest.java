package dev.keystone.manifest;

import org.junit.jupiter.api.Test;
import java.util.Map;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class ManifestTest {
    static final String GOOD = """
        { "schema": 1, "id": "glowberries", "version": "1.0.0", "name": "Glow Berries",
          "api": ">=1.0 <2.0", "modules": ["core","items","blocks","events","commands"],
          "entrypoints": { "main": "com.example.GlowBerries", "client": "py:glowberries.client:init" },
          "depends": { "otherlib": ">=2.0" },
          "direct": [ { "versions": "1.21.1", "entry": "com.example.direct.v1211.Hooks", "required": false } ] }
        """;
    static final Set<String> ALL = ManifestParser.KNOWN_MODULES;

    @Test void parsesValidManifest() {
        ManifestParser.Result r = ManifestParser.parse(GOOD);
        assertTrue(r.ok(), r.problems().toString());
        ModManifest m = r.manifest();
        assertEquals("glowberries", m.id());
        assertEquals("both", m.side());
        assertEquals("keystone", m.origin());
        assertEquals(1, m.direct().size());
        assertFalse(m.isPureApi());
    }

    @Test void reportsAllProblemsAtOnce() {
        ManifestParser.Result r = ManifestParser.parse("""
            { "schema": 2, "id": "Bad Id", "version": "1", "api": ">=x",
              "modules": ["telepathy"], "entrypoints": {}, "wat": true }""");
        assertFalse(r.ok());
        assertNull(r.manifest());
        String all = r.problems().toString();
        for (String s : new String[]{"schema", "Bad Id", "Bad version range", "telepathy", "At least one entrypoint", "Unknown field 'wat'"})
            assertTrue(all.contains(s), "missing: " + s + " in " + all);
    }

    @Test void invalidJson() {
        ManifestParser.Result r = ManifestParser.parse("{ nope");
        assertFalse(r.ok());
        assertTrue(r.problems().get(0).message().startsWith("Not valid JSON"));
    }

    @Test void convertedModsMustPinVersion() {
        ManifestParser.Result r = ManifestParser.parse("""
            {"schema":1,"id":"oldmod","version":"1.0","api":"*","origin":"forge","entrypoints":{"main":"a.B"}}""");
        assertTrue(r.problems().toString().contains("must pin mcVersion"));
    }

    @Test void versionsAndRanges() {
        assertTrue(Version.parse("1.21.1").compareTo(Version.parse("1.21")) > 0);
        assertEquals(Version.parse("1.21"), Version.parse("1.21.0"));
        assertTrue(Version.parse("26.1").compareTo(Version.parse("1.21.11")) > 0);
        assertTrue(Version.parse("2.0.0-beta.1").compareTo(Version.parse("2.0.0")) < 0);
        VersionRange r = VersionRange.parse(">=1.20.1 <1.21 || 1.12.2");
        assertTrue(r.contains("1.20.4"));
        assertTrue(r.contains("1.12.2"));
        assertFalse(r.contains("1.21.1"));
        assertTrue(VersionRange.parse("*").contains("26.2"));
        assertThrows(IllegalArgumentException.class, () -> VersionRange.parse(">=1.x"));
    }

    @Test void loadCheckRequiredDirectModule() {
        ModManifest m = ManifestParser.parse("""
            {"schema":1,"id":"fancy","version":"1.0","name":"Fancy","api":">=1.0","entrypoints":{"main":"a.B"},
             "direct":[{"versions":">=1.20.1 <=1.21.1","entry":"a.D","required":true}]}""").manifest();
        LoadCheck.Outcome ok = LoadCheck.check(m, "1.21.1", "1.0", ALL, Map.of());
        assertTrue(ok.canLoad());
        assertEquals(1, ok.activeDirect().size());
        LoadCheck.Outcome no = LoadCheck.check(m, "1.12.2", "1.0", ALL, Map.of());
        assertFalse(no.canLoad());
        assertEquals("Fancy (fancy) is not supported on Minecraft 1.12.2: its version-specific code only targets >=1.20.1 <=1.21.1.",
                no.problems().get(0).message());
    }

    @Test void loadCheckDependenciesAndModules() {
        ModManifest m = ManifestParser.parse(GOOD).manifest();
        LoadCheck.Outcome o = LoadCheck.check(m, "1.20.1", "1.0", Set.of("core", "items", "blocks", "events"), Map.of("otherlib", "1.5"));
        String s = o.problems().toString();
        assertTrue(s.contains("'commands' API module"), s);
        assertTrue(s.contains("needs otherlib >=2.0, but 1.5 is installed"), s);
        assertTrue(s.contains("no version-specific code"), s);
        assertTrue(LoadCheck.check(m, "1.21.1", "1.0", ALL, Map.of("otherlib", "2.1")).canLoad());
    }

    @Test void convertedModPinnedToVersion() {
        ModManifest m = ManifestParser.parse("""
            {"schema":1,"id":"oldmod","version":"1.0","api":"*","origin":"forge","mcVersion":"1.20.1","entrypoints":{"main":"a.B"}}""").manifest();
        assertTrue(LoadCheck.check(m, "1.20.1", "1.0", ALL, Map.of()).canLoad());
        assertFalse(LoadCheck.check(m, "1.21.1", "1.0", ALL, Map.of()).canLoad());
    }

    @Test void schemaResourceShipped() {
        assertNotNull(ManifestParser.class.getResource("/keystone.mod.schema.json"));
    }
}
