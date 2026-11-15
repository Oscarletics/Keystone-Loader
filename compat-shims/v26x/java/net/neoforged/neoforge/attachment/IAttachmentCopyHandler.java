package net.neoforged.neoforge.attachment;

import net.minecraft.core.HolderLookup;

/** Copies an attachment value onto another holder (respawn, entity conversion); null means "do not copy". */
@FunctionalInterface
public interface IAttachmentCopyHandler<T> {
    T copy(T attachment, IAttachmentHolder holder, HolderLookup.Provider provider);
}
