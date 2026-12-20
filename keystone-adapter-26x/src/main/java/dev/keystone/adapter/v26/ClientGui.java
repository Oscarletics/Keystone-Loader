package dev.keystone.adapter.v26;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

import java.lang.reflect.Method;

/**
 * Version-tolerant GUI helpers for the 26.x adapter.
 *
 * <p>26.3 moved {@code RenderPipeline} to {@code com.mojang.renderpearl.api.pipeline};
 * 26.1 and 26.2 still use {@code com.mojang.blaze3d.pipeline}. A compile-time
 * {@code RenderPipelines.GUI_TEXTURED} getfield records the 26.3 descriptor and
 * throws {@code NoSuchFieldError} on earlier releases even though the field name
 * exists. Look the pipeline up by name and invoke {@code blit} reflectively.
 */
public final class ClientGui {
    private static final Object GUI_TEXTURED = pipeline("GUI_TEXTURED");
    private static final Method BLIT_10 = blit10();

    private static Object pipeline(String name) {
        // 26.4 moved GUI pipelines to GuiPipeline (e.g. GuiPipeline.TEXTURED).
        try {
            Class<?> gp = Class.forName("net.minecraft.client.gui.GuiPipeline");
            String field = name.startsWith("GUI_") ? name.substring(4) : name;
            return gp.getField(field).get(null);
        } catch (ReflectiveOperationException ignored) {}
        try {
            return RenderPipelines.class.getField(name).get(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("RenderPipelines." + name, e);
        }
    }

    /** {@code blit(pipeline, id, x, y, u, v, w, h, texW, texH)}. */
    private static Method blit10() {
        for (Method m : GuiGraphicsExtractor.class.getMethods()) {
            if (!m.getName().equals("blit")) continue;
            Class<?>[] p = m.getParameterTypes();
            if (p.length == 10
                    && p[1] == Identifier.class
                    && p[2] == int.class && p[3] == int.class
                    && p[4] == float.class && p[5] == float.class
                    && p[6] == int.class && p[7] == int.class
                    && p[8] == int.class && p[9] == int.class) {
                return m;
            }
        }
        throw new IllegalStateException("GuiGraphicsExtractor.blit(pipeline, id, x, y, u, v, w, h, tw, th) not found");
    }

    public static void blitGuiTextured(GuiGraphicsExtractor g, Identifier icon, int x, int y,
                                float u, float v, int w, int h, int tw, int th) {
        try {
            BLIT_10.invoke(g, GUI_TEXTURED, icon, x, y, u, v, w, h, tw, th);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("blit GUI_TEXTURED", e);
        }
    }

    /**
     * 26.3 changed {@code textWithWordWrap} to return {@code int}; 26.1/26.2 still return
     * {@code void}. The compiled invoke records the 26.3 descriptor and misses the older method.
     */
    private static final Method TEXT_WRAP = textWrap();

    private static Method textWrap() {
        Class<?> font = Font.class;
        Class<?> text = FormattedText.class;
        for (Method m : GuiGraphicsExtractor.class.getMethods()) {
            if (!m.getName().equals("textWithWordWrap")) continue;
            Class<?>[] p = m.getParameterTypes();
            if (p.length == 6 && p[0] == font && p[1] == text
                    && p[2] == int.class && p[3] == int.class
                    && p[4] == int.class && p[5] == int.class) {
                return m;
            }
        }
        throw new IllegalStateException("GuiGraphicsExtractor.textWithWordWrap(font, text, x, y, w, color) not found");
    }

    public static void textWithWordWrap(GuiGraphicsExtractor g, Font font, FormattedText text,
                                 int x, int y, int w, int color) {
        try {
            TEXT_WRAP.invoke(g, font, text, x, y, w, color);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("textWithWordWrap", e);
        }
    }

    /**
     * 26.2+ keeps the current screen on {@code Gui.screen()}/{@code setScreen()};
     * 26.1.x still uses {@code Minecraft.screen} and {@code Minecraft.setScreen}.
     */
    public static Screen screen(Minecraft mc) {
        try {
            return (Screen) mc.gui.getClass().getMethod("screen").invoke(mc.gui);
        } catch (NoSuchMethodException e) {
            try {
                return (Screen) Minecraft.class.getField("screen").get(mc);
            } catch (ReflectiveOperationException e2) {
                throw new RuntimeException(e2);
            }
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    public static void setScreen(Minecraft mc, Screen screen) {
        try {
            mc.gui.getClass().getMethod("setScreen", Screen.class).invoke(mc.gui, screen);
            return;
        } catch (NoSuchMethodException ignored) {
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
        try {
            Minecraft.class.getMethod("setScreen", Screen.class).invoke(mc, screen);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    /** 26.2+ {@code Screenshot.grab(Minecraft, boolean)}; 26.1.x {@code grab(File, RenderTarget, Consumer)}. */
    public static void grab(Minecraft mc) {
        try {
            Screenshot.class.getMethod("grab", Minecraft.class, boolean.class).invoke(null, mc, false);
            return;
        } catch (NoSuchMethodException ignored) {
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
        try {
            Object target = Minecraft.class.getMethod("getMainRenderTarget").invoke(mc);
            Class<?> rt = target.getClass();
            // Walk to the library type (RenderTarget) so getMethod matches the formal parameter.
            while (rt.getSuperclass() != null && rt.getSuperclass() != Object.class) rt = rt.getSuperclass();
            try {
                rt = Class.forName("com.mojang.blaze3d.pipeline.RenderTarget");
            } catch (ClassNotFoundException ignored) {}
            Screenshot.class.getMethod("grab", java.io.File.class, rt, java.util.function.Consumer.class)
                    .invoke(null, mc.gameDirectory, target, (java.util.function.Consumer<?>) msg -> {});
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Screenshot.grab", e);
        }
    }

    /** Calls {@code super.extractRenderState(g)} on 26.4+ screens (1-arg signature) from a subclass compiled against 26.3. */
    public static void superExtractRenderState(java.lang.invoke.MethodHandles.Lookup lookup, Screen self, GuiGraphicsExtractor g) {
        try {
            Class<?> sup = self.getClass().getSuperclass();
            java.lang.invoke.MethodHandle mh = lookup.findSpecial(
                    sup, "extractRenderState",
                    java.lang.invoke.MethodType.methodType(void.class, GuiGraphicsExtractor.class),
                    self.getClass());
            mh.invoke(self, g);
        } catch (Throwable t) {
            throw new RuntimeException("super.extractRenderState(GuiGraphicsExtractor)", t);
        }
    }

    public static int mouseX(GuiGraphicsExtractor g) {
        try { return (int) GuiGraphicsExtractor.class.getMethod("mouseX").invoke(g); }
        catch (ReflectiveOperationException e) { return 0; }
    }

    public static int mouseY(GuiGraphicsExtractor g) {
        try { return (int) GuiGraphicsExtractor.class.getMethod("mouseY").invoke(g); }
        catch (ReflectiveOperationException e) { return 0; }
    }

    public static float partialTicks(GuiGraphicsExtractor g) {
        try { return (float) GuiGraphicsExtractor.class.getMethod("partialTicks").invoke(g); }
        catch (ReflectiveOperationException e) { return 0f; }
    }

    private ClientGui() {}
}
