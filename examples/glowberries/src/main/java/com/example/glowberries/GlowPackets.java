package com.example.glowberries;

import dev.keystone.api.network.PacketCodec;

/** The example's two packets: the client pings, the server answers with a status line. */
public final class GlowPackets {
    private GlowPackets() {}

    /** Client to server. */
    public static final class Ping {
        /** Message. */ public final String message;
        /** @param message message */ public Ping(String message) { this.message = message; }
        static final PacketCodec<Ping> CODEC = PacketCodec.of((p, buf) -> buf.writeString(p.message), buf -> new Ping(buf.readString()));
    }

    /** Server to client. */
    public static final class Status {
        /** Reply text. */ public final String reply;
        /** Pies the server gives per /glow. */ public final int piesPerGlow;
        /** @param reply text @param piesPerGlow pies per /glow */ public Status(String reply, int piesPerGlow) { this.reply = reply; this.piesPerGlow = piesPerGlow; }
        static final PacketCodec<Status> CODEC = PacketCodec.of((s, buf) -> { buf.writeString(s.reply); buf.writeInt(s.piesPerGlow); },
                buf -> new Status(buf.readString(), buf.readInt()));
    }
}
