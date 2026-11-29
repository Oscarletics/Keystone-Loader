package dev.keystone.compat.mixin.neo;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import dev.keystone.compat.neoforge.CustomIngredients;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.neoforged.neoforge.common.crafting.ICustomIngredient;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Ingredient members NeoForge patches in. Vanilla refuses a direct HolderSet that contains air
 * ({@code Ingredient can't contain air}). A dedicated-server recipe packet can decode such a set
 * (registry-id mismatch or a serializer writing a placeholder); drop the air so the payload is
 * usable instead of disconnecting the client.
 *
 * <p>NeoForge custom ingredients: an Ingredient made by {@link CustomIngredients#wrap} holds an
 * {@link ICustomIngredient} (and an empty HolderSet); test, items, display and equality go through it, as on NeoForge.
 */
@Mixin(Ingredient.class)
abstract class IngredientExtMixin implements CustomIngredients.Holder26 {
    @Shadow @Final @Mutable private HolderSet<Item> values;
    @Unique private ICustomIngredient keystone$custom;

    public HolderSet<Item> getValues() { return values; }
    public ICustomIngredient getCustomIngredient() { return keystone$custom; }
    public boolean isCustom() { return keystone$custom != null; }
    public boolean isSimple() { return keystone$custom == null || keystone$custom.isSimple(); }

    @Override public ICustomIngredient keystone$custom() { return keystone$custom; }
    @Override public void keystone$setCustom(ICustomIngredient custom) { keystone$custom = custom; }
    @Override public void keystone$setValues(HolderSet<Item> v) { values = v; }

    @Inject(method = "test(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private void keystone$customTest(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (keystone$custom != null) cir.setReturnValue(CustomIngredients.test(keystone$custom, stack));
    }

    @Inject(method = "items", at = @At("HEAD"), cancellable = true)
    private void keystone$customItems(CallbackInfoReturnable<Stream<Holder<Item>>> cir) {
        if (keystone$custom != null) cir.setReturnValue(keystone$custom.items());
    }

    @Inject(method = "isEmpty", at = @At("HEAD"), cancellable = true)
    private void keystone$customEmpty(CallbackInfoReturnable<Boolean> cir) {
        if (keystone$custom != null) cir.setReturnValue(false);
    }

    @Inject(method = "acceptsItem", at = @At("HEAD"), cancellable = true)
    private void keystone$customAccepts(Holder<Item> item, CallbackInfoReturnable<Boolean> cir) {
        if (keystone$custom != null) cir.setReturnValue(keystone$custom.items().anyMatch(h -> h.value() == item.value()));
    }

    @Inject(method = "display", at = @At("HEAD"), cancellable = true)
    private void keystone$customDisplay(CallbackInfoReturnable<SlotDisplay> cir) {
        if (keystone$custom != null) cir.setReturnValue(keystone$custom.display());
    }

    /** 26.3 only; require=0 so the rest of this mixin still applies on 26.1 / 26.2. */
    @Inject(method = "getSingleItem", at = @At("HEAD"), cancellable = true, require = 0)
    private void keystone$customSingle(CallbackInfoReturnable<Optional<Holder<Item>>> cir) {
        if (keystone$custom != null) {
            List<Holder<Item>> l = keystone$custom.items().toList();
            cir.setReturnValue(l.size() == 1 ? Optional.of(l.get(0)) : Optional.empty());
        }
    }

    @Inject(method = "equals", at = @At("HEAD"), cancellable = true)
    private void keystone$customEquals(Object o, CallbackInfoReturnable<Boolean> cir) {
        ICustomIngredient other = o instanceof Ingredient i ? CustomIngredients.custom(i) : null;
        if (keystone$custom != null || other != null) cir.setReturnValue(java.util.Objects.equals(keystone$custom, other));
    }

    /** hashCode() is declared on Ingredient from 26.2; require=0 so 26.1.x still loads this mixin. */
    @Inject(method = "hashCode", at = @At("HEAD"), cancellable = true, require = 0)
    private void keystone$customHash(CallbackInfoReturnable<Integer> cir) {
        if (keystone$custom != null) cir.setReturnValue(keystone$custom.hashCode());
    }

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
