package dev.keystone.api.network;

/** Version-independent byte buffer for packet payloads. */
public interface PacketBuffer {
    /**
     * @param v value
     */ void writeInt(int v);
    /**
     * @param v value
     */ void writeString(String v);
    /**
     * @param v value
     */ void writeBoolean(boolean v);
    /**
     * @return value
     */ int readInt();
    /**
     * @return value
     */ String readString();
    /**
     * @return value
     */ boolean readBoolean();
}
