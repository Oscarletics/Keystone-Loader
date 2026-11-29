package net.fabricmc.fabric.api.client.screen.v1;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;

/** Screen helpers. getWidgets returns a copy (Keystone: changes to the list do not add or remove widgets). */
public final class Screens {
    private Screens() {}
    public static List<AbstractWidget> getWidgets(Screen screen) {
        List<AbstractWidget> r = new ArrayList<>();
        for (Object o : screen.children()) if (o instanceof AbstractWidget w) r.add(w);
        return r;
    }
    public static Font getFont(Screen screen) { return Minecraft.getInstance().font; }
    public static Minecraft getMinecraft(Screen screen) { return Minecraft.getInstance(); }
}
