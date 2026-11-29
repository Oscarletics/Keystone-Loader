package net.neoforged.neoforge.attachment;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Reads and writes one attachment value; {@code write} returns false to skip saving it. */
public interface IAttachmentSerializer<T> {
    T read(IAttachmentHolder holder, ValueInput input);
    boolean write(T attachment, ValueOutput output);
}
