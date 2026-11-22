package net.neoforged.neoforge.attachment;

import java.util.Optional;
import java.util.function.Supplier;

/** Something data attachments can be stored on (entities, block entities, levels, chunks). */
public interface IAttachmentHolder {
    boolean hasAttachments();
    boolean hasData(AttachmentType<?> type);
    default <T> boolean hasData(Supplier<AttachmentType<T>> t) { return hasData(t.get()); }
    <T> T getData(AttachmentType<T> type);
    default <T> T getData(Supplier<AttachmentType<T>> t) { return getData(t.get()); }
    default <T> Optional<T> getExistingData(AttachmentType<T> type) { return Optional.ofNullable(getExistingDataOrNull(type)); }
    default <T> Optional<T> getExistingData(Supplier<AttachmentType<T>> t) { return getExistingData(t.get()); }
    <T> T getExistingDataOrNull(AttachmentType<T> type);
    default <T> T getExistingDataOrNull(Supplier<AttachmentType<T>> t) { return getExistingDataOrNull(t.get()); }
    <T> T setData(AttachmentType<T> type, T data);
    default <T> T setData(Supplier<AttachmentType<T>> t, T data) { return setData(t.get(), data); }
    <T> T removeData(AttachmentType<T> type);
    default <T> T removeData(Supplier<AttachmentType<T>> t) { return removeData(t.get()); }
    /** Sends this attachment to tracking clients when the type has a sync handler. */
    default void syncData(AttachmentType<?> type) { AttachmentSync.sync(this, type); }
    default void syncData(Supplier<? extends AttachmentType<?>> t) { syncData(t.get()); }
}
