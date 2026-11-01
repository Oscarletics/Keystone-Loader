package dev.keystone.adapter.v1201;

/** Lets common code send to the server without loading client classes on a dedicated server. */
final class ClientNetBridge {
    private ClientNetBridge() {}
    static void send(KeystonePayload p) {
        if (Context1201.SIDE != dev.keystone.api.Side.CLIENT) throw new IllegalStateException("sendToServer is client-only");
        ClientNet1201.send(p);
    }
}
