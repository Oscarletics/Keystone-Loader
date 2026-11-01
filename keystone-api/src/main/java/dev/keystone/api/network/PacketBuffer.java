package dev.keystone.api.network;

/** Read/write view of a packet's bytes. Read values in the order they were written. */
public interface PacketBuffer {
    /** @param v value */ void writeInt(int v);
    /** @param v value */ void writeLong(long v);
    /** @param v value */ void writeDouble(double v);
    /** @param v value (UTF-8, at most 32767 chars) */ void writeString(String v);
    /** @param v value */ void writeBoolean(boolean v);
    /** @return value */ int readInt();
    /** @return value */ long readLong();
    /** @return value */ double readDouble();
    /** @return value */ String readString();
    /** @return value */ boolean readBoolean();
}
