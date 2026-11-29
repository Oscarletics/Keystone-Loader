package net.neoforged.neoforge.network.registration;

import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.common.extensions.ICommonPacketListener;

/**
 * Keystone implementation of the hasChannel queries JEI and other mods make. The rest of the 26.3 API is filled in as stubs.
 */
@dev.keystone.compat.StubRest
public final class NetworkRegistry {
    private NetworkRegistry() {}
    public static boolean hasChannel(ICommonPacketListener listener, Identifier id) { return true; }
    public static boolean hasChannel(Connection connection, ConnectionProtocol protocol, Identifier id) { return true; }
}
