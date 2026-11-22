
package dev.keystone.compat.mixin.neo;

import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.network.chat.Component;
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

/** Posts {@link RenderTooltipEvent} while a tooltip is gathered and drawn, as official NeoForge does. */
@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsExtractorTooltipMixin {
    @Shadow public abstract int guiWidth();
    @Shadow public abstract int guiHeight();
    @Shadow protected abstract void setTooltipForNextFrameInternal(Font font, List<ClientTooltipComponent> components, int xo, int yo, ClientTooltipPositioner positioner, Identifier style, boolean replace, boolean extra);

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
}
