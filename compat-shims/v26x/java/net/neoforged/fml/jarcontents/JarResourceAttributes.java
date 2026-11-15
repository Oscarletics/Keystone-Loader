package net.neoforged.fml.jarcontents;

import java.nio.file.attribute.FileTime;

public record JarResourceAttributes(FileTime lastModified, long size) {}
