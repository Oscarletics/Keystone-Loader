package dev.keystone.compat.mixin;

import java.util.OptionalInt;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
/** Player.openMenu overloads NeoForge adds (menu extra data). */
@Mixin(Player.class)
abstract class PlayerMenuExtMixin {
    public OptionalInt openMenu(MenuProvider provider, Consumer<RegistryFriendlyByteBuf> writer) {
        Player self = (Player) (Object) this;
        if (self instanceof ServerPlayer sp) return dev.keystone.compat.neoforge.MenuData.open(sp, provider, writer);
        return OptionalInt.empty(); // client side: NeoForge does nothing there either
    }
    public OptionalInt openMenu(MenuProvider provider, BlockPos pos) { return openMenu(provider, b -> b.writeBlockPos(pos)); }
}
