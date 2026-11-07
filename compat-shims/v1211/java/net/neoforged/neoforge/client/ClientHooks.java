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
 * The ClientHooks members Keystone supports. Tooltip gathering converts text and mod components like NeoForge but does
 * not post RenderTooltipEvent.GatherComponents and does not wrap long lines to the screen width.
 */
public final class ClientHooks {
    private ClientHooks() {}

    public static List<ClientTooltipComponent> gatherTooltipComponentsFromElements(ItemStack stack, List<Either<FormattedText, TooltipComponent>> elements, int mouseX, int screenWidth, int screenHeight, Font font) {
        List<ClientTooltipComponent> out = new ArrayList<>(elements.size());
        for (Either<FormattedText, TooltipComponent> e : elements)
            out.add(e.map(t -> ClientTooltipComponent.create(Language.getInstance().getVisualOrder(t)), TooltipFactories::create));
        return out;
    }

    public static List<ClientTooltipComponent> gatherTooltipComponents(ItemStack stack, List<? extends FormattedText> lines, Optional<TooltipComponent> image, int mouseX, int screenWidth, int screenHeight, Font font) {
        List<Either<FormattedText, TooltipComponent>> elements = new ArrayList<>();
        for (FormattedText t : lines) elements.add(Either.left(t));
        image.ifPresent(i -> elements.add(1, Either.right(i)));
        return gatherTooltipComponentsFromElements(stack, elements, mouseX, screenWidth, screenHeight, font);
    }

    public static List<ClientTooltipComponent> gatherTooltipComponents(ItemStack stack, List<? extends FormattedText> lines, int mouseX, int screenWidth, int screenHeight, Font font) {
        return gatherTooltipComponents(stack, lines, Optional.empty(), mouseX, screenWidth, screenHeight, font);
    }
}
