package dev.keystone.adapter.v26;

/** Lets common code send to the server without loading client classes on a dedicated server. */
final class ClientNetBridge {
    private ClientNetBridge() {}
    static void send(KeystonePayload p) {
        if (Context26.SIDE != dev.keystone.api.Side.CLIENT) throw new IllegalStateException("sendToServer is client-only");
        ClientNet26.send(p);
    }
}
