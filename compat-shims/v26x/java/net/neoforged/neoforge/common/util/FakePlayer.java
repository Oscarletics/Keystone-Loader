package net.neoforged.neoforge.common.util;

import com.mojang.authlib.GameProfile;
import java.util.OptionalInt;
import java.util.function.Consumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stat;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Player;

/**
 * NeoForge's server player without a client (machines that break blocks or use items as a player). It has no network
 * connection: it never receives messages, stats, menus or damage from players, and does not tick.
 */
@dev.keystone.compat.StubRest
public class FakePlayer extends ServerPlayer {
    public FakePlayer(ServerLevel level, GameProfile name) { super(level.getServer(), level, name, ClientInformation.createDefault()); }
    @Override public void sendSystemMessage(Component message, boolean overlay) {}
    @Override public void awardStat(Stat<?> stat, int amount) {}
    @Override public boolean canHarmPlayer(Player player) { return false; }
    @Override public void die(DamageSource source) {}
    @Override public void tick() {}
    @Override public void updateOptions(ClientInformation options) {}
    public OptionalInt openMenu(MenuProvider provider, Consumer<RegistryFriendlyByteBuf> extraData) { return OptionalInt.empty(); }
    @Override public OptionalInt openMenu(MenuProvider provider) { return OptionalInt.empty(); }
    @Override public void openHorseInventory(AbstractHorse horse, Container container) {}
    @Override public boolean startRiding(Entity entity, boolean force, boolean sendEventAndTriggers) { return false; }
    public boolean isFakePlayer() { return true; }
}
