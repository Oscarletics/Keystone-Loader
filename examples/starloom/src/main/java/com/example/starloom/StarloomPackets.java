package com.example.starloom;

import dev.keystone.api.network.PacketCodec;

/** A small ping/status exchange so the loft can talk to the client. */
public final class StarloomPackets {
    private StarloomPackets() {}

    /** Client to server. */
    public static final class Ping {
        /** Message. */ public final String message;
        /** @param message message */ public Ping(String message) { this.message = message; }
        static final PacketCodec<Ping> CODEC = PacketCodec.of((p, buf) -> buf.writeString(p.message), buf -> new Ping(buf.readString()));
    }

    /** Server to client. */
    public static final class Status {
        /** Reply text. */ public final String reply;
        /** Shards the server gives per /starloom. */ public final int shards;
        /** @param reply text @param shards shards per command */ public Status(String reply, int shards) { this.reply = reply; this.shards = shards; }
        static final PacketCodec<Status> CODEC = PacketCodec.of((s, buf) -> { buf.writeString(s.reply); buf.writeInt(s.shards); },
                buf -> new Status(buf.readString(), buf.readInt()));
    }
}
