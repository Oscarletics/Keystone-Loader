package net.minecraftforge.fml.loading.moddiscovery;

import net.minecraftforge.forgespi.language.*;
import org.apache.maven.artifact.versioning.*;
public class ModInfo implements IModInfo {
    private final String id, name, description; private final ArtifactVersion version; ModFileInfo owner;
    public ModInfo(String id, String name, String version, String description) { this.id = id; this.name = name; this.version = new DefaultArtifactVersion(version); this.description = description; }
    public String getModId() { return id; }
    public String getDisplayName() { return name; }
    public String getDescription() { return description; }
    public ArtifactVersion getVersion() { return version; }
    @Override public ModFileInfo getOwningFile() { return owner; }
}
