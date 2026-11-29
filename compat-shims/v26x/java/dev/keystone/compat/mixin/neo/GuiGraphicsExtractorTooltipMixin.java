package dev.keystone.compat.mixin.neo;

import com.mojang.datafixers.util.Either;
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
 */
@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsExtractorTooltipMixin {
    @Shadow public abstract int guiWidth();
    @Shadow public abstract int guiHeight();
    @Shadow protected abstract void setTooltipForNextFrameInternal(Font font, List<ClientTooltipComponent> components, int xo, int yo, ClientTooltipPositioner positioner, Identifier style, boolean replace, boolean extra);
    @Shadow public abstract void setTooltipForNextFrame(Font font, List<Component> texts, Optional<TooltipComponent> image, int xo, int yo, Identifier style, boolean extra);
    @Shadow public abstract void tooltip(Font font, List<ClientTooltipComponent> lines, int xo, int yo, ClientTooltipPositioner positioner, Identifier style, boolean extra);
    @Shadow private GuiRenderState guiRenderState;

    @Unique private ItemStack keystone$tooltipStack = ItemStack.EMPTY;
    @Unique private RenderTooltipEvent.Pre keystone$pre;

    @Inject(method = "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V", at = @At("HEAD"))
    private void keystone$captureStack(Font font, ItemStack stack, int xo, int yo, CallbackInfo ci) {
        keystone$tooltipStack = stack == null ? ItemStack.EMPTY : stack;
    }

    @Inject(method = "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V", at = @At("RETURN"))
    private void keystone$releaseStack(Font font, ItemStack stack, int xo, int yo, CallbackInfo ci) {
        keystone$tooltipStack = ItemStack.EMPTY;
    }

    @Inject(method = "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Ljava/util/List;Ljava/util/Optional;IILnet/minecraft/resources/Identifier;Z)V", at = @At("HEAD"), cancellable = true)
    private void keystone$gather(Font font, List<Component> texts, Optional<TooltipComponent> image, int xo, int yo, Identifier style, boolean extra, CallbackInfo ci) {
        List<ClientTooltipComponent> components = ClientHooks.gatherTooltipComponents(keystone$tooltipStack, texts, image, xo, guiWidth(), guiHeight(), font);
        setTooltipForNextFrameInternal(font, components, xo, yo, DefaultTooltipPositioner.INSTANCE, style, false, extra);
        ci.cancel();
    }

    @Inject(method = "setComponentTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/resources/Identifier;)V", at = @At("HEAD"), cancellable = true)
    private void keystone$gatherComponents(Font font, List<Component> texts, int xo, int yo, Identifier style, CallbackInfo ci) {
        List<ClientTooltipComponent> components = ClientHooks.gatherTooltipComponents(keystone$tooltipStack, texts, xo, guiWidth(), guiHeight(), font);
        setTooltipForNextFrameInternal(font, components, xo, yo, DefaultTooltipPositioner.INSTANCE, style, false, false);
        ci.cancel();
    }

    @Inject(method = "tooltip", at = @At("HEAD"), cancellable = true)
    private void keystone$pre(Font font, List<ClientTooltipComponent> lines, int xo, int yo, ClientTooltipPositioner positioner, Identifier style, boolean extra, CallbackInfo ci) {
        keystone$pre = ClientHooks.onRenderTooltipPre(keystone$tooltipStack, (GuiGraphicsExtractor) (Object) this, xo, yo, guiWidth(), guiHeight(), lines, font, positioner);
        if (keystone$pre.isCanceled()) ci.cancel();
    }

    @ModifyVariable(method = "tooltip", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private Font keystone$font(Font font) { return keystone$pre != null ? keystone$pre.getFont() : font; }

    @ModifyVariable(method = "tooltip", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int keystone$x(int xo) { return keystone$pre != null ? keystone$pre.getX() : xo; }

    @ModifyVariable(method = "tooltip", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private int keystone$y(int yo) { return keystone$pre != null ? keystone$pre.getY() : yo; }

    @ModifyVariable(method = "tooltip", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/tooltip/TooltipRenderUtil;extractTooltipBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIILnet/minecraft/resources/Identifier;)V"), argsOnly = true, ordinal = 0)
    private Identifier keystone$texture(Identifier style, Font font, List<ClientTooltipComponent> lines, int xo, int yo, ClientTooltipPositioner positioner, Identifier original, boolean extra) {
        int x = keystone$pre != null ? keystone$pre.getX() : xo;
        int y = keystone$pre != null ? keystone$pre.getY() : yo;
        return ClientHooks.onRenderTooltipTexture(keystone$tooltipStack, (GuiGraphicsExtractor) (Object) this, x, y, font, lines, style).getTexture();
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
        setTooltipForNextFrame(font, texts, image, xo, yo, style, extra);
        keystone$tooltipStack = previous;
    }

    public void setComponentTooltipForNextFrame(Font font, List<? extends FormattedText> texts, int xo, int yo, ItemStack stack) {
        setComponentTooltipForNextFrame(font, texts, xo, yo, stack, null);
    }

    public void setComponentTooltipForNextFrame(Font font, List<? extends FormattedText> texts, int xo, int yo, ItemStack stack, Identifier style) {
        ItemStack previous = keystone$tooltipStack;
        keystone$tooltipStack = stack == null ? ItemStack.EMPTY : stack;
        List<ClientTooltipComponent> components = ClientHooks.gatherTooltipComponents(keystone$tooltipStack, texts, xo, guiWidth(), guiHeight(), font);
        setTooltipForNextFrameInternal(font, components, xo, yo, DefaultTooltipPositioner.INSTANCE, style, false, false);
        keystone$tooltipStack = previous;
    }

    public void setComponentTooltipFromElementsForNextFrame(Font font, List<Either<FormattedText, TooltipComponent>> elements, int xo, int yo, ItemStack stack) {
        setComponentTooltipFromElementsForNextFrame(font, elements, xo, yo, stack, null);
    }

    public void setComponentTooltipFromElementsForNextFrame(Font font, List<Either<FormattedText, TooltipComponent>> elements, int xo, int yo, ItemStack stack, Identifier style) {
        ItemStack previous = keystone$tooltipStack;
        keystone$tooltipStack = stack == null ? ItemStack.EMPTY : stack;
        List<ClientTooltipComponent> components = ClientHooks.gatherTooltipComponentsFromElements(keystone$tooltipStack, elements, xo, guiWidth(), guiHeight(), font);
        setTooltipForNextFrameInternal(font, components, xo, yo, DefaultTooltipPositioner.INSTANCE, style, false, false);
        keystone$tooltipStack = previous;
    }

    public void tooltip(Font font, List<ClientTooltipComponent> lines, int xo, int yo, ClientTooltipPositioner positioner, Identifier style, boolean extra, ItemStack stack) {
        ItemStack previous = keystone$tooltipStack;
        keystone$tooltipStack = stack == null ? ItemStack.EMPTY : stack;
        tooltip(font, lines, xo, yo, positioner, style, extra);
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
}
