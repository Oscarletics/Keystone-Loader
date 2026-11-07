package net.neoforged.neoforgespi.language;

public interface IModFileInfo {
    java.util.List<IModInfo> getMods();
    net.neoforged.neoforgespi.locating.IModFile getFile();
    default String moduleName() { return getMods().isEmpty() ? "" : getMods().get(0).getModId(); }
}
