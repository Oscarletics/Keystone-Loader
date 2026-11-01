package net.neoforged.neoforge.attachment;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.Tag;
public interface IAttachmentSerializer<S extends Tag, T> {
    T read(IAttachmentHolder holder, S tag, HolderLookup.Provider provider);
    S write(T attachment, HolderLookup.Provider provider);
}
