package net.neoforged.neoforge.attachment;

import java.util.Optional;
import java.util.function.Supplier;
public interface IAttachmentHolder {
    boolean hasAttachments();
    boolean hasData(AttachmentType<?> type);
    default <T> boolean hasData(Supplier<AttachmentType<T>> t) { return hasData(t.get()); }
    <T> T getData(AttachmentType<T> type);
    default <T> T getData(Supplier<AttachmentType<T>> t) { return getData(t.get()); }
    <T> Optional<T> getExistingData(AttachmentType<T> type);
    default <T> Optional<T> getExistingData(Supplier<AttachmentType<T>> t) { return getExistingData(t.get()); }
    <T> T setData(AttachmentType<T> type, T data);
    default <T> T setData(Supplier<AttachmentType<T>> t, T data) { return setData(t.get(), data); }
    <T> T removeData(AttachmentType<T> type);
    default <T> T removeData(Supplier<AttachmentType<T>> t) { return removeData(t.get()); }
}
