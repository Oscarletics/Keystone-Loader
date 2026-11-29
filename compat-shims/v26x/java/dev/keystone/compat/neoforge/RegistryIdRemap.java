package dev.keystone.compat.neoforge;

import java.util.List;
import net.minecraft.resources.Identifier;

/** Applied to {@code MappedRegistry} so a dedicated server can realign raw registry ids on the client. */
public interface RegistryIdRemap {
    void keystone$applyServerIds(List<Identifier> serverOrder);
}
