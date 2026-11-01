package net.neoforged.neoforgespi.language;

public interface IModFileInfo {
    java.util.List<IModInfo> getMods();
    default String moduleName() { return getMods().isEmpty() ? "" : getMods().get(0).getModId(); }
}
