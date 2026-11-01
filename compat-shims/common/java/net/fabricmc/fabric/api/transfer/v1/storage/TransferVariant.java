package net.fabricmc.fabric.api.transfer.v1.storage;

/** An immutable resource (item or fluid kind) that storages move around. */
public interface TransferVariant<O> {
    boolean isBlank();
    O getObject();
    default boolean isOf(O object) { return getObject() == object; }
}
