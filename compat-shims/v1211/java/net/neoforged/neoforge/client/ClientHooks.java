package net.neoforged.neoforge.client;

import com.mojang.datafixers.util.Either;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import dev.keystone.compat.neoforge.TooltipFactories;

/**
 * The ClientHooks members Keystone supports. Tooltip gathering converts text and mod components and wraps text lines
 * that do not fit beside the cursor, like NeoForge; it does not post RenderTooltipEvent.GatherComponents (so no
 * listener can set a maximum width).
 */
public final class ClientHooks {
    private ClientHooks() {}

    public static List<ClientTooltipComponent> gatherTooltipComponentsFromElements(ItemStack stack, List<Either<FormattedText, TooltipComponent>> elements, int mouseX, int screenWidth, int screenHeight, Font font) {
        // NeoForge's rule: wrap only when the widest text line fits neither right nor left of the cursor
        int width = 0;
        for (Either<FormattedText, TooltipComponent> e : elements) width = Math.max(width, e.map(font::width, c -> 0));
        boolean wrap = false;
        if (mouseX + 12 + width + 4 > screenWidth && mouseX - 16 - width < 4) {
            width = mouseX > screenWidth / 2 ? mouseX - 12 - 8 : screenWidth - 16 - mouseX;
            wrap = width > 0;
        }
        final int max = width;
        List<ClientTooltipComponent> out = new ArrayList<>(elements.size());
        for (Either<FormattedText, TooltipComponent> e : elements) {
            if (e.right().isPresent()) { out.add(TooltipFactories.create(e.right().get())); continue; }
            FormattedText t = e.left().get();
            if (!wrap || (t instanceof net.minecraft.network.chat.Component c && c.getString().isEmpty())) out.add(ClientTooltipComponent.create(Language.getInstance().getVisualOrder(t)));
            else for (net.minecraft.util.FormattedCharSequence line : font.split(t, max)) out.add(ClientTooltipComponent.create(line));
        }
        return out;
    }

    public static List<ClientTooltipComponent> gatherTooltipComponents(ItemStack stack, List<? extends FormattedText> lines, Optional<TooltipComponent> image, int mouseX, int screenWidth, int screenHeight, Font font) {
        List<Either<FormattedText, TooltipComponent>> elements = new ArrayList<>();
        for (FormattedText t : lines) elements.add(Either.left(t));
        image.ifPresent(i -> elements.add(Math.min(1, elements.size()), Either.right(i)));
        return gatherTooltipComponentsFromElements(stack, elements, mouseX, screenWidth, screenHeight, font);
    }

    public static List<ClientTooltipComponent> gatherTooltipComponents(ItemStack stack, List<? extends FormattedText> lines, int mouseX, int screenWidth, int screenHeight, Font font) {
        return gatherTooltipComponents(stack, lines, Optional.empty(), mouseX, screenWidth, screenHeight, font);
    }
}
