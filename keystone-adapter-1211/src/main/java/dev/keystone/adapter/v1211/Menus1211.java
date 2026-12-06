package dev.keystone.adapter.v1211;

import dev.keystone.api.Identifier;
import dev.keystone.api.Side;
import dev.keystone.api.entity.Player;
import dev.keystone.api.gui.HudOverlay;
import dev.keystone.api.gui.MenuDefinition;
import dev.keystone.api.gui.MenuType;
import dev.keystone.api.gui.SimpleScreen;
import dev.keystone.api.registry.Registry;
import dev.keystone.api.text.Text;
import dev.keystone.api.world.BlockPos;
import dev.keystone.loader.KeystoneLoader;
import io.netty.buffer.Unpooled;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

/** Menu registry, open-menu / open-screen helpers, and HUD overlay list for the 26.x adapter. */
public final class Menus1211 {
    private Menus1211() {}

    static final Runtime1211.Deferred<MenuDefinition, MenuType, net.minecraft.world.inventory.MenuType<?>> MENUS =
            new Runtime1211.Deferred<>(Identifier.of("minecraft", "menu"), BuiltInRegistries.MENU, Menus1211::wrapUnknown);

    static final Map<Identifier, Function<Text, SimpleScreen>> SCREENS = new ConcurrentHashMap<>();
    static final List<HudOverlay> HUD = new CopyOnWriteArrayList<>();

    @SuppressWarnings("unchecked")
    static MenuType wrapUnknown(net.minecraft.world.inventory.MenuType<?> mc) {
        net.minecraft.resources.ResourceLocation key = BuiltInRegistries.MENU.getKey(mc);
        Identifier id = key == null ? Identifier.parse("minecraft:unknown") : Identifier.parse(key.toString());
        return new MenuTypeW(id, MenuDefinition.builder().build(), (net.minecraft.world.inventory.MenuType<KeystoneContainerMenu>) mc);
    }

    public static Registry<MenuDefinition, MenuType> registry() { return MENUS; }

    /** Binds pending Keystone menu definitions into {@code BuiltInRegistries.MENU}. */
    public static void bindAll() {
        for (Map.Entry<Identifier, MenuDefinition> e : MENUS.pending.entrySet()) {
            Identifier id = e.getKey();
            MenuDefinition def = e.getValue();
            class Hold { net.minecraft.world.inventory.MenuType<KeystoneContainerMenu> type; }
            Hold hold = new Hold();
            hold.type = createMenuType((sync, inv) -> new KeystoneContainerMenu(hold.type, def, id, sync, inv, null, false));
            ResourceKey<net.minecraft.world.inventory.MenuType<?>> key = ResourceKey.create(Registries.MENU, Wrappers.mc(id));
            net.minecraft.core.Registry.register(BuiltInRegistries.MENU, key, hold.type);
            MENUS.bound.put(id, new MenuTypeW(id, def, hold.type));
        }
        if (Context1211.SIDE == Side.CLIENT) ClientMenus.registerScreens();
    }

    @SuppressWarnings("unchecked")
    static <T extends AbstractContainerMenu> net.minecraft.world.inventory.MenuType<T> createMenuType(
            java.util.function.BiFunction<Integer, Inventory, T> factory) {
        try {
            Class<?> supplier = Class.forName("net.minecraft.world.inventory.MenuType$MenuSupplier");
            Object proxy = java.lang.reflect.Proxy.newProxyInstance(supplier.getClassLoader(), new Class<?>[]{supplier}, (pxy, m, args) -> {
                if ("create".equals(m.getName()) && args != null && args.length == 2)
                    return factory.apply((Integer) args[0], (Inventory) args[1]);
                if ("equals".equals(m.getName())) return pxy == args[0];
                if ("hashCode".equals(m.getName())) return System.identityHashCode(pxy);
                if ("toString".equals(m.getName())) return "KeystoneMenuSupplier";
                throw new UnsupportedOperationException(m.toString());
            });
            var ctor = net.minecraft.world.inventory.MenuType.class.getDeclaredConstructor(supplier, FeatureFlagSet.class);
            ctor.setAccessible(true);
            return (net.minecraft.world.inventory.MenuType<T>) ctor.newInstance(proxy, FeatureFlags.VANILLA_SET);
        } catch (ReflectiveOperationException ex) {
            throw new RuntimeException("Could not create a MenuType", ex);
        }
    }

    public static void openMenu(Player player, MenuType type, Text title, BlockPos pos) {
        if (!(player instanceof Wrappers.PlayerW w)) {
            KeystoneLoader.log("WARN openMenu requires a server player");
            return;
        }
        MenuTypeW tw = (MenuTypeW) type;
        ServerPlayer sp = w.mc();
        net.minecraft.core.BlockPos mcPos = pos == null ? null : new net.minecraft.core.BlockPos(pos.x(), pos.y(), pos.z());
        MenuProvider provider = new MenuProvider() {
            @Override public net.minecraft.network.chat.Component getDisplayName() { return Wrappers.text(title); }
            @Override public AbstractContainerMenu createMenu(int id, Inventory inv, net.minecraft.world.entity.player.Player p) {
                return new KeystoneContainerMenu(tw.mc(), tw.definition(), tw.id(), id, inv, mcPos, true);
            }
        };
        if (sp.connection != null) {
            sp.openMenu(provider);
            return;
        }
        openOffline(sp, provider);
    }

    /** Fake / offline players have no connection, so skip the open-screen packet. */
    static void openOffline(ServerPlayer sp, MenuProvider provider) {
        try {
            var next = ServerPlayer.class.getDeclaredMethod("nextContainerCounter");
            next.setAccessible(true);
            next.invoke(sp);
            var field = ServerPlayer.class.getDeclaredField("containerCounter");
            field.setAccessible(true);
            int id = field.getInt(sp);
            AbstractContainerMenu menu = provider.createMenu(id, sp.getInventory(), sp);
            if (menu == null) return;
            var init = ServerPlayer.class.getDeclaredMethod("initMenu", AbstractContainerMenu.class);
            init.setAccessible(true);
            init.invoke(sp, menu);
        } catch (ReflectiveOperationException | RuntimeException ex) {
            AbstractContainerMenu menu = provider.createMenu(1, sp.getInventory(), sp);
            if (menu != null) sp.containerMenu = menu;
        }
    }

    public static void openSimpleScreen(Player player, Identifier id, Text title) {
        if (player instanceof Wrappers.PlayerW w) {
            ServerPlayer sp = w.mc();
            if (sp.connection != null) {
                FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
                buf.writeUtf(id.toString());
                buf.writeUtf(title.plain());
                byte[] data = new byte[buf.writerIndex()];
                buf.getBytes(0, data);
                sp.connection.send(new ClientboundCustomPayloadPacket(new KeystonePayload(Net1211.OPEN_SCREEN, data)));
            }
            return;
        }
        if (Context1211.SIDE == Side.CLIENT) ClientMenus.openRegistered(id, title);
    }

    public static void registerSimpleScreen(Identifier id, Function<Text, SimpleScreen> factory) {
        SCREENS.put(Objects.requireNonNull(id), Objects.requireNonNull(factory));
    }

    public static void registerHud(HudOverlay overlay) {
        HUD.add(Objects.requireNonNull(overlay));
    }

    public static void openClientScreen(SimpleScreen screen) {
        if (Context1211.SIDE != Side.CLIENT) return;
        ClientMenus.open(screen);
    }

    /** Closes a menu; fake players have no connection, so skip the close packet. */
    public static void closeOffline(net.minecraft.server.level.ServerPlayer sp) {
        if (sp.connection != null) { sp.closeContainer(); return; }
        if (sp.containerMenu != null && sp.containerMenu != sp.inventoryMenu) sp.containerMenu.removed(sp);
        sp.containerMenu = sp.inventoryMenu;
    }

    public static List<HudOverlay> overlays() { return Collections.unmodifiableList(new ArrayList<>(HUD)); }

    public static void eachBoundMenu(java.util.function.Consumer<MenuTypeW> consumer) {
        for (MenuType t : MENUS.bound.values()) consumer.accept((MenuTypeW) t);
    }

    public record MenuTypeW(Identifier id, MenuDefinition definition, net.minecraft.world.inventory.MenuType<KeystoneContainerMenu> mcType)
            implements MenuType {
        @SuppressWarnings("unchecked")
        net.minecraft.world.inventory.MenuType<KeystoneContainerMenu> mc() {
            return mcType;
        }
    }
}
