package net.neoforged.neoforge.server.permission.nodes;

import net.minecraft.network.chat.Component;

public final class PermissionTypes {
    public static final PermissionType<Boolean> BOOLEAN = new PermissionType<>(Boolean.class, "boolean");
    public static final PermissionType<Integer> INTEGER = new PermissionType<>(Integer.class, "integer");
    public static final PermissionType<String> STRING = new PermissionType<>(String.class, "string");
    public static final PermissionType<Component> COMPONENT = new PermissionType<>(Component.class, "component");
    private PermissionTypes() {}
    public static PermissionType<?> getTypeByName(String n) {
        return switch (n) { case "boolean" -> BOOLEAN; case "integer" -> INTEGER; case "string" -> STRING; case "component" -> COMPONENT;
            default -> throw new IllegalArgumentException("Unknown permission type " + n); };
    }
}
