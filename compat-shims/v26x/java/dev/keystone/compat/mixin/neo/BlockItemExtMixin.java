package dev.keystone.compat.mixin.neo;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** NeoForge's BlockItem.getPlaceSound(state, level, pos, player): placing a block asks it, so mod overrides choose the sound. */
@Mixin(BlockItem.class)
abstract class BlockItemExtMixin implements dev.keystone.compat.neoforge.Patched26.PlaceSound {
    public SoundEvent getPlaceSound(BlockState state, Level level, BlockPos pos, Player player) {
        return ((net.neoforged.neoforge.common.extensions.IBlockStateExtension) (Object) state).getSoundType(level, pos, player).getPlaceSound();
    }
    // 26.4 calls getPlaceSound(BlockSoundSet) and plays a Holder. require=0 keeps that release booting;
    // contextual NeoForge place sounds are not redirected there.
    @Redirect(method = "place", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/BlockItem;getPlaceSound(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/sounds/SoundEvent;"))
    private SoundEvent keystone$placeSound(BlockItem self, BlockState state, BlockPlaceContext ctx) {
        return ((dev.keystone.compat.neoforge.Patched26.PlaceSound) self).getPlaceSound(state, ctx.getLevel(), ctx.getClickedPos(), ctx.getPlayer());
    }
}
