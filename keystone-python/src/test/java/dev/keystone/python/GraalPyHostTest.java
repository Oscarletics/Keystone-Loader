package dev.keystone.python;

import dev.keystone.api.ModContext;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.lang.reflect.Proxy;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class GraalPyHostTest {
    @Test
    void runsEntrypointsAndReportsTracebacks() throws Exception {
        Path tmp = Files.createTempDirectory("kspy");
        System.setProperty("keystone.cacheDir", tmp.resolve("cache").toString());
        File jar = tmp.resolve("badmod.jar").toFile();
        Path src = Paths.get(getClass().getResource("/pytest").toURI());
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(jar.toPath())); var files = Files.walk(src)) {
            for (Path p : (Iterable<Path>) files.filter(Files::isRegularFile)::iterator) {
                z.putNextEntry(new ZipEntry(src.relativize(p).toString().replace('\\', '/')));
                z.write(Files.readAllBytes(p));
            }
        }
        List<String> logs = new ArrayList<>();
        dev.keystone.api.log.Logger log = (dev.keystone.api.log.Logger) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{dev.keystone.api.log.Logger.class}, (p, m, a) -> { logs.add(m.getName() + ": " + a[0]); return null; });
        ModContext ctx = (ModContext) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{ModContext.class},
                (p, m, a) -> m.getName().equals("logger") ? log : null);

        GraalPyHost host = new GraalPyHost();
        assertTrue(host.describe().startsWith("GraalPy"), host.describe());
        host.run("badmod", jar, "badmod.main:ok", ctx);
        assertEquals(List.of("info: hello from badmod"), logs);

        PythonError e = assertThrows(PythonError.class, () -> host.run("badmod", jar, "badmod.main:broken", ctx));
        assertEquals("NameError: name 'undefined_name' is not defined (at badmod/main.py:15)", e.getMessage());
        assertTrue(e.traceback().contains("badmod.jar!/python/badmod/main.py\", line 11, in broken"), e.traceback());
        assertThrows(PythonError.class, () -> host.run("badmod", jar, "badmod.nope:init", ctx));
    }
}
