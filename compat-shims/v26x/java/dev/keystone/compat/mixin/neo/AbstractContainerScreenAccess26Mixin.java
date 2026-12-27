package dev.keystone.compat.mixin.neo;

import java.lang.reflect.Method;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * 26.4 replaced the {@code hoveredSlot} field with {@code getHoveredSlot()} returning a slot widget.
 * The widget type is not on the 26.3 compile classpath, so the slot is read by reflection.
 * {@code Slot getHoveredSlot()} is a different method from the widget one (different return type).
 * Applied only on 26.4 and later.
 */
@Mixin(AbstractContainerScreen.class)
abstract class AbstractContainerScreenAccess26Mixin {
    @Shadow protected int leftPos, topPos, imageWidth, imageHeight;
    private static Method keystone$widget;

    public int getLeftPos() { return leftPos; }
    public int getTopPos() { return topPos; }
    public int getImageWidth() { return imageWidth; }
    public int getImageHeight() { return imageHeight; }
    public int getXSize() { return imageWidth; }
    public int getYSize() { return imageHeight; }
    public Slot getSlotUnderMouse() { return keystone$hovered(); }
    public Slot getHoveredSlot() { return keystone$hovered(); }

    private Slot keystone$hovered() {
        try {
            Method method = keystone$widget;
            if (method == null) {
                for (Method candidate : AbstractContainerScreen.class.getDeclaredMethods()) {
                    if (candidate.getParameterCount() == 0 && candidate.getReturnType().getName().endsWith("SlotWidget")) {
                        candidate.setAccessible(true);
                        keystone$widget = method = candidate;
                        break;
                    }
                }
            }
            if (method == null) return null;
            Object widget = method.invoke(this);
            if (widget == null) return null;
            return (Slot) widget.getClass().getMethod("slot").invoke(widget);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }
}
