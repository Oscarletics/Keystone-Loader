package net.neoforged.neoforge.client.settings;

import net.minecraft.client.Minecraft;

/** The standard key conflict contexts. */
public enum KeyConflictContext implements IKeyConflictContext {
    UNIVERSAL { public boolean isActive() { return true; } public boolean conflicts(IKeyConflictContext o) { return true; } },
    GUI { public boolean isActive() { return Minecraft.getInstance().gui.screen() != null; } public boolean conflicts(IKeyConflictContext o) { return this == o; } },
    IN_GAME { public boolean isActive() { return !GUI.isActive(); } public boolean conflicts(IKeyConflictContext o) { return this == o; } };
}
