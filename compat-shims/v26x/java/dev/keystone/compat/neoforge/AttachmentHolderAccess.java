package dev.keystone.compat.neoforge;

/** Added to attachment holders by Keystone's mixins. */
public interface AttachmentHolderAccess {
    Attachments keystone$attachments();
    Attachments keystone$attachmentsOrNull();
}
