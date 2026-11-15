package net.neoforged.fml;

/** The logical side: the server thread (dedicated or integrated) or the client thread. */
public enum LogicalSide {
    CLIENT, SERVER;
    public boolean isServer() { return this == SERVER; }
    public boolean isClient() { return this == CLIENT; }
}
