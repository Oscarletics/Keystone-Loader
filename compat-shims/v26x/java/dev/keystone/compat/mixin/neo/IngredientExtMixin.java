package dev.keystone.compat.mixin.neo;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Ingredient members NeoForge patches in. Vanilla refuses a direct HolderSet that contains air
 * ({@code Ingredient can't contain air}). A dedicated-server recipe packet can decode such a set
 * (registry-id mismatch or a serializer writing a placeholder); drop the air so the payload is
 * usable instead of disconnecting the client.
 */
@Mixin(Ingredient.class)
abstract class IngredientExtMixin {
    @Shadow @Final private HolderSet<Item> values;
    public HolderSet<Item> getValues() { return values; }
    public boolean isCustom() { return false; }
    public boolean isSimple() { return true; }

    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true)
    private static HolderSet<Item> keystone$stripAir(HolderSet<Item> holders) {
        if (holders == null || holders.unwrapKey().isPresent()) return holders;
        List<Holder<Item>> kept = null;
        for (Holder<Item> h : holders) {
            if (!isAir(h)) {
                if (kept != null) kept.add(h);
                continue;
            }
            if (kept == null) {
                kept = new ArrayList<>();
                for (Holder<Item> earlier : holders) {
                    if (earlier == h) break;
                    if (!isAir(earlier)) kept.add(earlier);
                }
            }
        }
        if (kept == null) return holders;
        StringBuilder names = new StringBuilder();
        for (Holder<Item> h : holders) {
            if (names.length() > 0) names.append(", ");
            try { names.append(h.getRegisteredName()); } catch (Throwable t) { names.append(h); }
        }
        dev.keystone.loader.KeystoneLoader.log("Dropped air from an Ingredient HolderSet, kept "
                + kept.size() + " of " + holders.size() + ": [" + names + "]");
        return kept.isEmpty() ? HolderSet.empty() : HolderSet.direct(kept);
    }

    private static boolean isAir(Holder<Item> h) {
        try {
            if ("minecraft:air".equals(h.getRegisteredName())) return true;
        } catch (Throwable ignored) {}
        return h.isBound() && h.value() == Items.AIR;
    }
}
