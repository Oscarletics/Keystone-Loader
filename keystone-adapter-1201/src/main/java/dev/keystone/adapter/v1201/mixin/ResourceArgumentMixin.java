package dev.keystone.adapter.v1201.mixin;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets commands such as {@code /enchant} take the 1.21+ enchantment name {@code minecraft:sweeping_edge} on 1.20.1, where the
 * enchantment is called {@code minecraft:sweeping}, so a mod or a player can use one name on every version.
 */
@Mixin(ResourceArgument.class)
public abstract class ResourceArgumentMixin {
    @Shadow @Final ResourceKey<? extends net.minecraft.core.Registry<?>> registryKey;
    @Shadow @Final private HolderLookup<net.minecraft.world.item.enchantment.Enchantment> registryLookup;

    @Inject(method = "parse", at = @At("HEAD"), cancellable = true)
    private void keystone$sweepingEdgeAlias(StringReader reader, CallbackInfoReturnable<Holder.Reference<?>> cir) throws CommandSyntaxException {
        if (!this.registryKey.equals(Registries.ENCHANTMENT)) return;
        int start = reader.getCursor();
        ResourceLocation id;
        try { id = ResourceLocation.read(reader); } catch (CommandSyntaxException e) { reader.setCursor(start); return; }
        if (!id.getNamespace().equals("minecraft") || !id.getPath().equals("sweeping_edge")) { reader.setCursor(start); return; }
        java.util.Optional<Holder.Reference<net.minecraft.world.item.enchantment.Enchantment>> holder = this.registryLookup.get(ResourceKey.create(Registries.ENCHANTMENT, new ResourceLocation("minecraft", "sweeping")));
        if (holder.isEmpty()) { reader.setCursor(start); return; }
        cir.setReturnValue(holder.get());
    }
}
