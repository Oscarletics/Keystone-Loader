package dev.keystone.gradle;

import org.gradle.api.provider.Property;

/** The {@code keystone { }} block. */
public abstract class KeystoneExtension {
    /** @return Minecraft version used by runClient/runServer (default 26.3) */
    public abstract Property<String> getMinecraft();
    /** @return Keystone version for the API, loader and checker (default: this plugin's version) */
    public abstract Property<String> getVersion();
    /** @return set to true (or pass -Pkeystone.acceptEula=true) to accept the Minecraft EULA for runServer */
    public abstract Property<Boolean> getAcceptEula();
}
