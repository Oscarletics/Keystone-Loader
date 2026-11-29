package net.neoforged.neoforge.common.extensions;

import java.util.OptionalInt;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** NeoForge's Player methods, mixed into Player by PlayerExtMixin. openMenu with extra data goes through MenuData. */
@dev.keystone.compat.StubRest
public interface IPlayerExtension {
    private Player self() { return (Player) (Object) this; }
    default boolean isCloseEnough(Entity entity, double distance) { return self().distanceToSqr(entity) < distance * distance; }
    default OptionalInt openMenu(MenuProvider provider, BlockPos pos) { return openMenu(provider, b -> b.writeBlockPos(pos)); }
    default OptionalInt openMenu(MenuProvider provider, Consumer<RegistryFriendlyByteBuf> extraData) {
        if (self() instanceof ServerPlayer sp) return dev.keystone.compat.neoforge.MenuData.open(sp, provider, extraData);
        return OptionalInt.empty(); // client side: NeoForge does nothing there either
    }
    default boolean mayFly() { return self().getAbilities().mayfly; }
    default boolean isFakePlayer() { return self() instanceof net.neoforged.neoforge.common.util.FakePlayer; }
}
