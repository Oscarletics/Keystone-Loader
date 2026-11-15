package dev.keystone.compat.mixin.neo;

import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Slot members NeoForge patches in: slot index, same-inventory test and a settable empty-slot background icon. */
@Mixin(Slot.class)
abstract class SlotExtMixin {
    @Unique private Identifier keystone$background;
    public int getSlotIndex() { return ((Slot) (Object) this).getContainerSlot(); }
    public boolean isSameInventory(Slot other) { return ((Slot) (Object) this).container == other.container; }
    public Slot setBackground(Identifier sprite) { keystone$background = sprite; return (Slot) (Object) this; }
    @Inject(method = "getNoItemIcon", at = @At("HEAD"), cancellable = true)
    private void keystone$background(CallbackInfoReturnable<Identifier> cir) { if (keystone$background != null) cir.setReturnValue(keystone$background); }
}
