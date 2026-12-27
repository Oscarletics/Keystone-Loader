package dev.keystone.compat.mixin.neo;

import com.mojang.datafixers.util.Either;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Posts {@link RenderTooltipEvent} while a tooltip is gathered and drawn, as official NeoForge does, and adds the
 * NeoForge 26.x GuiGraphicsExtractor tooltip and render-state methods that mods (JEI, backpacks) call.
 *
 * <p>26.2's {@code tooltip} ends at the style id. 26.3 adds a boolean. 26.4 replaces that boolean with a max-line
 * count (0 means no truncation). The internal setter follows the same split. Shadows are only the members present
 * on 26.1 through 26.4; the rest are looked up so one missing overload does not fail the mixin.
 */
@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsExtractorTooltipMixin {
    private static final String TOOLTIP_AT = "Lnet/minecraft/client/gui/screens/inventory/tooltip/TooltipRenderUtil;extractTooltipBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIILnet/minecraft/resources/Identifier;)V";
    private static final String TIP = "Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/Identifier;";
    private static final String SET = "Lnet/minecraft/client/gui/Font;Ljava/util/List;Ljava/util/Optional;IILnet/minecraft/resources/Identifier;";

    @Shadow public abstract int guiWidth();
    @Shadow public abstract int guiHeight();
    @Shadow private GuiRenderState guiRenderState;

    @Unique private ItemStack keystone$tooltipStack = ItemStack.EMPTY;
    @Unique private RenderTooltipEvent.Pre keystone$pre;
    @Unique private static volatile int keystone$internalKind = -2;
    @Unique private static volatile MethodHandle keystone$internal;
    @Unique private static volatile MethodHandle keystone$setBool;
    @Unique private static volatile MethodHandle keystone$setId;
    @Unique private static volatile MethodHandle keystone$tipBool;
    @Unique private static volatile MethodHandle keystone$tipInt;
    @Unique private static volatile MethodHandle keystone$tipId;

    @Inject(method = "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V", at = @At("HEAD"))
    private void keystone$captureStack(Font font, ItemStack stack, int xo, int yo, CallbackInfo ci) {
        keystone$tooltipStack = stack == null ? ItemStack.EMPTY : stack;
    }

    @Inject(method = "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V", at = @At("RETURN"))
    private void keystone$releaseStack(Font font, ItemStack stack, int xo, int yo, CallbackInfo ci) {
        keystone$tooltipStack = ItemStack.EMPTY;
    }

    @Inject(method = "setTooltipForNextFrame(" + SET + "Z)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void keystone$gather(Font font, List<Component> texts, Optional<TooltipComponent> image, int xo, int yo, Identifier style, boolean extra, CallbackInfo ci) {
        List<ClientTooltipComponent> components = ClientHooks.gatherTooltipComponents(keystone$tooltipStack, texts, image, xo, guiWidth(), guiHeight(), font);
        keystone$callInternal(font, components, xo, yo, DefaultTooltipPositioner.INSTANCE, style, false, extra);
        ci.cancel();
    }

    /** 26.2 and 26.4 have this overload and not the boolean one. On 26.3 the boolean inject owns gathering. */
    @Inject(method = "setTooltipForNextFrame(" + SET + ")V", at = @At("HEAD"), cancellable = true, require = 0)
    private void keystone$gatherId(Font font, List<Component> texts, Optional<TooltipComponent> image, int xo, int yo, Identifier style, CallbackInfo ci) {
        keystone$init();
        if (keystone$setBool != null) return;
        List<ClientTooltipComponent> components = ClientHooks.gatherTooltipComponents(keystone$tooltipStack, texts, image, xo, guiWidth(), guiHeight(), font);
        keystone$callInternal(font, components, xo, yo, DefaultTooltipPositioner.INSTANCE, style, false, false);
        ci.cancel();
    }

    @Inject(method = "setComponentTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/resources/Identifier;)V", at = @At("HEAD"), cancellable = true)
    private void keystone$gatherComponents(Font font, List<Component> texts, int xo, int yo, Identifier style, CallbackInfo ci) {
        List<ClientTooltipComponent> components = ClientHooks.gatherTooltipComponents(keystone$tooltipStack, texts, xo, guiWidth(), guiHeight(), font);
        keystone$callInternal(font, components, xo, yo, DefaultTooltipPositioner.INSTANCE, style, false, false);
        ci.cancel();
    }

    @Inject(method = "tooltip(" + TIP + "Z)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void keystone$pre(Font font, List<ClientTooltipComponent> lines, int xo, int yo, ClientTooltipPositioner positioner, Identifier style, boolean extra, CallbackInfo ci) {
        keystone$preOf(font, lines, xo, yo, positioner, ci);
    }

    @Inject(method = "tooltip(" + TIP + ")V", at = @At("HEAD"), cancellable = true, require = 0)
    private void keystone$preId(Font font, List<ClientTooltipComponent> lines, int xo, int yo, ClientTooltipPositioner positioner, Identifier style, CallbackInfo ci) {
        keystone$preOf(font, lines, xo, yo, positioner, ci);
    }

    @Inject(method = "tooltip(" + TIP + "I)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void keystone$preInt(Font font, List<ClientTooltipComponent> lines, int xo, int yo, ClientTooltipPositioner positioner, Identifier style, int maxLines, CallbackInfo ci) {
        keystone$preOf(font, lines, xo, yo, positioner, ci);
    }

    @ModifyVariable(method = "tooltip", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private Font keystone$font(Font font) { return keystone$pre != null ? keystone$pre.getFont() : font; }

    @ModifyVariable(method = "tooltip", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int keystone$x(int xo) { return keystone$pre != null ? keystone$pre.getX() : xo; }

    @ModifyVariable(method = "tooltip", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private int keystone$y(int yo) { return keystone$pre != null ? keystone$pre.getY() : yo; }

    @ModifyVariable(method = "tooltip(" + TIP + "Z)V", at = @At(value = "INVOKE", target = TOOLTIP_AT), argsOnly = true, ordinal = 0, require = 0)
    private Identifier keystone$texture(Identifier style, Font font, List<ClientTooltipComponent> lines, int xo, int yo, ClientTooltipPositioner positioner, Identifier original, boolean extra) {
        return keystone$textureOf(style, font, lines, xo, yo);
    }

    @ModifyVariable(method = "tooltip(" + TIP + ")V", at = @At(value = "INVOKE", target = TOOLTIP_AT), argsOnly = true, ordinal = 0, require = 0)
    private Identifier keystone$textureId(Identifier style, Font font, List<ClientTooltipComponent> lines, int xo, int yo, ClientTooltipPositioner positioner, Identifier original) {
        return keystone$textureOf(style, font, lines, xo, yo);
    }

    @ModifyVariable(method = "tooltip(" + TIP + "I)V", at = @At(value = "INVOKE", target = TOOLTIP_AT), argsOnly = true, ordinal = 0, require = 0)
    private Identifier keystone$textureInt(Identifier style, Font font, List<ClientTooltipComponent> lines, int xo, int yo, ClientTooltipPositioner positioner, Identifier original, int maxLines) {
        return keystone$textureOf(style, font, lines, xo, yo);
    }

    // ---- NeoForge 26.x methods patched onto GuiGraphicsExtractor ----

    public void setTooltipForNextFrame(Font font, List<Component> texts, Optional<TooltipComponent> image, ItemStack stack, int xo, int yo) {
        setTooltipForNextFrame(font, texts, image, stack, xo, yo, null);
    }

    public void setTooltipForNextFrame(Font font, List<Component> texts, Optional<TooltipComponent> image, ItemStack stack, int xo, int yo, Identifier style) {
        setTooltipForNextFrame(font, texts, image, stack, xo, yo, style, false);
    }

    public void setTooltipForNextFrame(Font font, List<Component> texts, Optional<TooltipComponent> image, ItemStack stack, int xo, int yo, Identifier style, boolean extra) {
        ItemStack previous = keystone$tooltipStack;
        keystone$tooltipStack = stack == null ? ItemStack.EMPTY : stack;
        keystone$callSet(font, texts, image, xo, yo, style, extra);
        keystone$tooltipStack = previous;
    }

    public void setComponentTooltipForNextFrame(Font font, List<? extends FormattedText> texts, int xo, int yo, ItemStack stack) {
        setComponentTooltipForNextFrame(font, texts, xo, yo, stack, null);
    }

    public void setComponentTooltipForNextFrame(Font font, List<? extends FormattedText> texts, int xo, int yo, ItemStack stack, Identifier style) {
        ItemStack previous = keystone$tooltipStack;
        keystone$tooltipStack = stack == null ? ItemStack.EMPTY : stack;
        List<ClientTooltipComponent> components = ClientHooks.gatherTooltipComponents(keystone$tooltipStack, texts, xo, guiWidth(), guiHeight(), font);
        keystone$callInternal(font, components, xo, yo, DefaultTooltipPositioner.INSTANCE, style, false, false);
        keystone$tooltipStack = previous;
    }

    public void setComponentTooltipFromElementsForNextFrame(Font font, List<Either<FormattedText, TooltipComponent>> elements, int xo, int yo, ItemStack stack) {
        setComponentTooltipFromElementsForNextFrame(font, elements, xo, yo, stack, null);
    }

    public void setComponentTooltipFromElementsForNextFrame(Font font, List<Either<FormattedText, TooltipComponent>> elements, int xo, int yo, ItemStack stack, Identifier style) {
        ItemStack previous = keystone$tooltipStack;
        keystone$tooltipStack = stack == null ? ItemStack.EMPTY : stack;
        List<ClientTooltipComponent> components = ClientHooks.gatherTooltipComponentsFromElements(keystone$tooltipStack, elements, xo, guiWidth(), guiHeight(), font);
        keystone$callInternal(font, components, xo, yo, DefaultTooltipPositioner.INSTANCE, style, false, false);
        keystone$tooltipStack = previous;
    }

    public void tooltip(Font font, List<ClientTooltipComponent> lines, int xo, int yo, ClientTooltipPositioner positioner, Identifier style, boolean extra, ItemStack stack) {
        ItemStack previous = keystone$tooltipStack;
        keystone$tooltipStack = stack == null ? ItemStack.EMPTY : stack;
        keystone$callTip(font, lines, xo, yo, positioner, style, extra);
        keystone$tooltipStack = previous;
    }

    public void submitGuiElementRenderState(GuiElementRenderState state) {
        guiRenderState.addGuiElement(state);
    }

    public void submitPictureInPictureRenderState(PictureInPictureRenderState state) {
        guiRenderState.addPicturesInPictureState(state);
    }

    public ScreenRectangle peekScissorStack() {
        try {
            java.lang.reflect.Field field = GuiGraphicsExtractor.class.getDeclaredField("scissorStack");
            field.setAccessible(true);
            Object stack = field.get(this);
            return (ScreenRectangle) stack.getClass().getMethod("peek").invoke(stack);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    @Unique
    private void keystone$preOf(Font font, List<ClientTooltipComponent> lines, int xo, int yo, ClientTooltipPositioner positioner, CallbackInfo ci) {
        keystone$pre = ClientHooks.onRenderTooltipPre(keystone$tooltipStack, (GuiGraphicsExtractor) (Object) this, xo, yo, guiWidth(), guiHeight(), lines, font, positioner);
        if (keystone$pre.isCanceled()) ci.cancel();
    }

    @Unique
    private Identifier keystone$textureOf(Identifier style, Font font, List<ClientTooltipComponent> lines, int xo, int yo) {
        int x = keystone$pre != null ? keystone$pre.getX() : xo;
        int y = keystone$pre != null ? keystone$pre.getY() : yo;
        return ClientHooks.onRenderTooltipTexture(keystone$tooltipStack, (GuiGraphicsExtractor) (Object) this, x, y, font, lines, style).getTexture();
    }

    @Unique
    private void keystone$callSet(Font font, List<Component> texts, Optional<TooltipComponent> image, int xo, int yo, Identifier style, boolean extra) {
        keystone$init();
        try {
            if (keystone$setBool != null) keystone$setBool.invoke(this, font, texts, image, xo, yo, style, extra);
            else if (keystone$setId != null) keystone$setId.invoke(this, font, texts, image, xo, yo, style);
        } catch (Throwable t) {
            keystone$rethrow(t);
        }
    }

    @Unique
    private void keystone$callTip(Font font, List<ClientTooltipComponent> lines, int xo, int yo, ClientTooltipPositioner positioner, Identifier style, boolean extra) {
        keystone$init();
        try {
            if (keystone$tipBool != null) keystone$tipBool.invoke(this, font, lines, xo, yo, positioner, style, extra);
            else if (keystone$tipInt != null) keystone$tipInt.invoke(this, font, lines, xo, yo, positioner, style, 0);
            else if (keystone$tipId != null) keystone$tipId.invoke(this, font, lines, xo, yo, positioner, style);
        } catch (Throwable t) {
            keystone$rethrow(t);
        }
    }

    /** 2 = (boolean, boolean) on 26.3, 1 = (boolean, int) on 26.4 with max lines 0, 0 = the 7-arg form. */
    @Unique
    private void keystone$callInternal(Font font, List<ClientTooltipComponent> components, int xo, int yo, ClientTooltipPositioner positioner, Identifier style, boolean replace, boolean extra) {
        keystone$init();
        if (keystone$internal == null) return;
        try {
            if (keystone$internalKind == 2) keystone$internal.invoke(this, font, components, xo, yo, positioner, style, replace, extra);
            else if (keystone$internalKind == 1) keystone$internal.invoke(this, font, components, xo, yo, positioner, style, replace, 0);
            else keystone$internal.invoke(this, font, components, xo, yo, positioner, style, replace);
        } catch (Throwable t) {
            keystone$rethrow(t);
        }
    }

    @Unique
    private static void keystone$rethrow(Throwable t) {
        if (t instanceof RuntimeException re) throw re;
        if (t instanceof Error err) throw err;
        throw new RuntimeException(t);
    }

    @Unique
    private static void keystone$init() {
        if (keystone$internalKind != -2) return;
        synchronized (GuiGraphicsExtractorTooltipMixin.class) {
            if (keystone$internalKind != -2) return;
            MethodHandle internal = keystone$findInternal(boolean.class, boolean.class);
            int kind = 2;
            if (internal == null) {
                internal = keystone$findInternal(boolean.class, int.class);
                kind = 1;
            }
            if (internal == null) {
                internal = keystone$findInternal(boolean.class);
                kind = 0;
            }
            if (internal == null) kind = -1;
            keystone$internal = internal;
            keystone$setBool = keystone$findPublic("setTooltipForNextFrame", Font.class, List.class, Optional.class, int.class, int.class, Identifier.class, boolean.class);
            keystone$setId = keystone$findPublic("setTooltipForNextFrame", Font.class, List.class, Optional.class, int.class, int.class, Identifier.class);
            keystone$tipBool = keystone$findPublic("tooltip", Font.class, List.class, int.class, int.class, ClientTooltipPositioner.class, Identifier.class, boolean.class);
            keystone$tipInt = keystone$findPublic("tooltip", Font.class, List.class, int.class, int.class, ClientTooltipPositioner.class, Identifier.class, int.class);
            keystone$tipId = keystone$findPublic("tooltip", Font.class, List.class, int.class, int.class, ClientTooltipPositioner.class, Identifier.class);
            keystone$internalKind = kind;
        }
    }

    @Unique
    private static MethodHandle keystone$findInternal(Class<?>... tail) {
        Class<?>[] params = new Class<?>[6 + tail.length];
        params[0] = Font.class;
        params[1] = List.class;
        params[2] = int.class;
        params[3] = int.class;
        params[4] = ClientTooltipPositioner.class;
        params[5] = Identifier.class;
        System.arraycopy(tail, 0, params, 6, tail.length);
        try {
            Method method = GuiGraphicsExtractor.class.getDeclaredMethod("setTooltipForNextFrameInternal", params);
            method.setAccessible(true);
            return MethodHandles.lookup().unreflect(method);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    @Unique
    private static MethodHandle keystone$findPublic(String name, Class<?>... params) {
        try {
            Method method = GuiGraphicsExtractor.class.getMethod(name, params);
            return MethodHandles.lookup().unreflect(method);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }
}
