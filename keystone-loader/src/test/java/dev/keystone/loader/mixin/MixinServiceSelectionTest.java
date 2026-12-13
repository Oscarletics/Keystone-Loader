package dev.keystone.loader.mixin;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Regression for the alpha.1 26.3 Prism crash: sponge-mixin came before keystone-loader on the classpath, so Mixin's
 * ServiceLoader tried its LaunchWrapper service first and Java 25 let the NoClassDefFoundError escape. Keystone now names
 * its own service through {@code mixin.service}, which Mixin checks before scanning META-INF/services.
 */
class MixinServiceSelectionTest {
    @Test
    void selectsKeystoneServiceEvenWhenAnotherIsConfigured() {
        String before = System.getProperty("mixin.service");
        try {
            System.setProperty("mixin.service", "org.spongepowered.asm.service.mojang.MixinServiceLaunchWrapper");
            MixinSupport.selectService();
            assertEquals(KeystoneMixinService.class.getName(), System.getProperty("mixin.service"));
            System.clearProperty("mixin.service");
            MixinSupport.selectService();
            assertEquals(KeystoneMixinService.class.getName(), System.getProperty("mixin.service"));
        } finally {
            if (before == null) System.clearProperty("mixin.service"); else System.setProperty("mixin.service", before);
        }
    }
}
