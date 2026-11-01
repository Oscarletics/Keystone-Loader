package dev.keystone.loader.mixin;

import dev.keystone.loader.transform.KeystoneClassLoader;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.launch.platform.container.ContainerHandleVirtual;
import org.spongepowered.asm.launch.platform.container.IContainerHandle;
import org.spongepowered.asm.logging.ILogger;
import org.spongepowered.asm.logging.LoggerAdapterDefault;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;
import org.spongepowered.asm.mixin.transformer.IMixinTransformerFactory;
import org.spongepowered.asm.service.*;
import org.spongepowered.asm.util.ReEntranceLock;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.*;

/** The Mixin service for Keystone's class loader (registered through META-INF/services). */
public final class KeystoneMixinService implements IMixinService, IClassProvider, IClassBytecodeProvider, ITransformerProvider, IClassTracker {
    static volatile KeystoneClassLoader loader;
    static volatile String side = "UNKNOWN";
    static volatile IMixinTransformer transformer;
    private final ReEntranceLock lock = new ReEntranceLock(1);

    /** Creates the service (Mixin instantiates it). */
    public KeystoneMixinService() {}

    private static KeystoneClassLoader cl() {
        if (loader == null) throw new IllegalStateException("Keystone class loader not set up yet");
        return loader;
    }

    @Override public String getName() { return "Keystone"; }
    @Override public boolean isValid() { return loader != null; }
    @Override public void prepare() {}
    @Override public MixinEnvironment.Phase getInitialPhase() { return MixinEnvironment.Phase.PREINIT; }
    @Override public void offer(IMixinInternal internal) {
        if (internal instanceof IMixinTransformerFactory) transformer = ((IMixinTransformerFactory) internal).createTransformer();
    }
    @Override public void init() {}
    @Override public void beginPhase() {}
    @Override public void checkEnv(Object bootSource) {}
    @Override public ReEntranceLock getReEntranceLock() { return lock; }
    @Override public IClassProvider getClassProvider() { return this; }
    @Override public IClassBytecodeProvider getBytecodeProvider() { return this; }
    @Override public ITransformerProvider getTransformerProvider() { return this; }
    @Override public IClassTracker getClassTracker() { return this; }
    @Override public IMixinAuditTrail getAuditTrail() { return null; }
    @Override public IFeatureValidator getFeatureValidator() { return IFeatureValidator.ALLOW_ALL; }
    @Override public IAdviceProvider getAdviceProvider() { return IAdviceProvider.GENERIC; }
    @Override public Collection<String> getPlatformAgents() { return Collections.singletonList("org.spongepowered.asm.launch.platform.MixinPlatformAgentDefault"); }
    @Override public IContainerHandle getPrimaryContainer() { return new ContainerHandleVirtual("keystone"); }
    @Override public Collection<IContainerHandle> getMixinContainers() { return Collections.emptyList(); }
    @Override public InputStream getResourceAsStream(String name) { return cl().getResourceAsStream(name); }
    @Override public String getSideName() { return side; }
    @Override public MixinEnvironment.CompatibilityLevel getMinCompatibilityLevel() { return MixinEnvironment.CompatibilityLevel.JAVA_8; }
    @Override public MixinEnvironment.CompatibilityLevel getMaxCompatibilityLevel() { return MixinEnvironment.CompatibilityLevel.JAVA_25; }
    @Override public ILogger getLogger(String name) { return new LoggerAdapterDefault(name); }

    // IClassProvider
    @Override @Deprecated public URL[] getClassPath() { return new URL[0]; }
    @Override public Class<?> findClass(String name) throws ClassNotFoundException { return cl().loadClass(name); }
    @Override public Class<?> findClass(String name, boolean initialize) throws ClassNotFoundException { return Class.forName(name, initialize, cl()); }
    @Override public Class<?> findAgentClass(String name, boolean initialize) throws ClassNotFoundException { return Class.forName(name, initialize, KeystoneMixinService.class.getClassLoader()); }

    // IClassBytecodeProvider
    @Override public ClassNode getClassNode(String name) throws ClassNotFoundException, IOException { return getClassNode(name, true); }
    @Override public ClassNode getClassNode(String name, boolean runTransformers) throws ClassNotFoundException, IOException { return getClassNode(name, runTransformers, 0); }
    @Override public ClassNode getClassNode(String name, boolean runTransformers, int readerFlags) throws ClassNotFoundException, IOException {
        byte[] b = cl().getClassBytes(name.replace('/', '.'), runTransformers);
        if (b == null) {
            // JDK and other parent-loaded classes
            InputStream in = ClassLoader.getSystemResourceAsStream(name.replace('.', '/') + ".class");
            if (in == null) throw new ClassNotFoundException(name);
            try { b = readAll(in); } finally { in.close(); }
        }
        ClassNode node = new ClassNode();
        new ClassReader(b).accept(node, readerFlags);
        return node;
    }

    // ITransformerProvider
    @Override public Collection<ITransformer> getTransformers() { return Collections.emptyList(); }
    @Override public Collection<ITransformer> getDelegatedTransformers() { return Collections.emptyList(); }
    @Override public void addTransformerExclusion(String name) {}

    // IClassTracker
    @Override public void registerInvalidClass(String className) {}
    @Override public boolean isClassLoaded(String className) { return cl().isLoaded(className); }
    @Override public String getClassRestrictions(String className) { return ""; }

    private static byte[] readAll(InputStream in) throws IOException {
        java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192]; int n;
        while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
        return o.toByteArray();
    }
}
