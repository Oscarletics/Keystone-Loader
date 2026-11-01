package dev.keystone.python;

/** A Python packet: JSON text. Each channel gets its own generated subclass (Keystone keys channels by class). */
public class PyPacket {
    /** JSON payload. */ public final String json;
    /** @param json payload */ public PyPacket(String json) { this.json = json; }
}
