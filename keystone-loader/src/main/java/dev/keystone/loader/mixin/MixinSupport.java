package dev.keystone.loader.mixin;

import dev.keystone.loader.KeystoneLoader;
import dev.keystone.loader.discovery.ModDiscovery;
import dev.keystone.loader.transform.ClassTransformer;
import dev.keystone.loader.transform.KeystoneClassLoader;
import dev.keystone.manifest.DirectModule;
import dev.keystone.manifest.ModManifest;
import org.spongepowered.asm.launch.MixinBootstrap;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.Mixins;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/** Boots Mixin and registers every loaded mod's Mixin configs. */
public final class MixinSupport {
    private MixinSupport() {}

    /**
     * @param loader game class loader
     * @param gameVersion running game version (selects {@code direct[].mixins})
     * @param client true on the game client
     * @param mods mods that will load
     * @return the configs registered
     */
    public static List<String> init(KeystoneClassLoader loader, String gameVersion, boolean client, List<ModDiscovery.Candidate> mods) {
        KeystoneMixinService.loader = loader;
        KeystoneMixinService.side = client ? "CLIENT" : "SERVER";
        List<String> configs = new ArrayList<String>();
        // The version adapter's own Mixins (networking, branding, screens), if it ships any.
        if (loader.getResource("keystone-adapter.mixins.json") != null) configs.add("keystone-adapter.mixins.json");
        // Optional: 26.3 Hud class. required=false so earlier 26.x (no Hud) still start.
        if (loader.getResource("keystone-adapter-hud.mixins.json") != null) configs.add("keystone-adapter-hud.mixins.json");
        if (loader.getResource("keystone-compat.mixins.json") != null) configs.add("keystone-compat.mixins.json");
        // version-specific hooks of one loader layer (1.21.1: NeoForge events), shipped only by the adapters that have them
        if (loader.getResource("keystone-compat-neoforge.mixins.json") != null) configs.add("keystone-compat-neoforge.mixins.json");
        for (ModDiscovery.Candidate c : mods) {
            ModManifest m = c.manifest();
            if (m.mixins() != null) configs.add(m.mixins());
            for (DirectModule d : m.direct()) if (d.mixins() != null && d.appliesTo(gameVersion)) configs.add(d.mixins());
        }
        for (dev.keystone.loader.compat.ConvertedMod c : dev.keystone.loader.compat.CompatSupport.loaded())
            configs.addAll(dev.keystone.loader.compat.CompatSupport.mixins(c, client));
        MixinBootstrap.init();
        com.llamalad7.mixinextras.MixinExtrasBootstrap.init();
        for (String cfg : configs) {
            if (loader.getResource(cfg) == null) throw new IllegalStateException("Mixin config '" + cfg + "' is missing from the mod jar");
            Mixins.addConfiguration(cfg);
        }
        try { // what launchers do once mods are known: move Mixin to the DEFAULT phase
            Method goTo = MixinEnvironment.class.getDeclaredMethod("gotoPhase", MixinEnvironment.Phase.class);
            goTo.setAccessible(true);
            goTo.invoke(null, MixinEnvironment.Phase.INIT);
            goTo.invoke(null, MixinEnvironment.Phase.DEFAULT);
        } catch (Exception e) {
            throw new IllegalStateException("Could not start Mixin", e);
        }
        loader.addTransformer(new ClassTransformer() {
            @Override public boolean handles(String n) { return KeystoneMixinService.transformer != null && !n.startsWith("org/spongepowered/") && !n.startsWith("dev/keystone/"); }
            @Override public byte[] transform(String n, byte[] b) {
                String dotted = n.replace('/', '.');
                return KeystoneMixinService.transformer.transformClassBytes(dotted, dotted, b);
            }
            @Override public boolean isFinal() { return true; }
        });
        // anonymous classes inside mixins become synthetic classes (Target$Anonymous$...) that only Mixin can produce
        loader.setClassGenerator(n -> KeystoneMixinService.transformer == null ? null
                : KeystoneMixinService.transformer.generateClass(MixinEnvironment.getCurrentEnvironment(), n.replace('/', '.')));
        KeystoneLoader.log("Mixin " + MixinBootstrap.VERSION + " ready" + (configs.isEmpty() ? "" : "; configs: " + configs));
        return configs;
    }
}
