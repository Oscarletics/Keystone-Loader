package net.fabricmc.loader.api;

import java.util.Collection;

/** Name lookups. Keystone runs Minecraft with Mojang's names and has already translated converted mods, so names map to themselves. */
public interface MappingResolver {
    Collection<String> getNamespaces();
    String getCurrentRuntimeNamespace();
    String mapClassName(String namespace, String className);
    String unmapClassName(String targetNamespace, String className);
    String mapFieldName(String namespace, String owner, String name, String descriptor);
    String mapMethodName(String namespace, String owner, String name, String descriptor);
}
