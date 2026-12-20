package dev.keystone.adapter.v26;

import dev.keystone.api.Identifier;
import dev.keystone.api.gui.SimpleScreen;
import dev.keystone.api.text.Text;
import dev.keystone.loader.KeystoneLoader;
import io.netty.buffer.Unpooled;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.network.FriendlyByteBuf;

/** Client-only menu and simple-screen helpers (not loaded on a dedicated server). */
public final class ClientMenus {
    private ClientMenus() {}

    public static void registerScreens() {
        try {
            Class<?> ctor = Class.forName("net.minecraft.client.gui.screens.MenuScreens$ScreenConstructor");
            java.lang.reflect.Method register2 = null, register3 = null;
            Object menuScreenRegistry = null;
            try {
                register2 = MenuScreens.class.getDeclaredMethod("register", net.minecraft.world.inventory.MenuType.class, ctor);
                register2.setAccessible(true);
            } catch (NoSuchMethodException e) {
                // 26.4 moved menu screens to BuiltInClientRegistries.MENU_SCREEN
                Class<?> bicr = Class.forName("net.minecraft.client.core.registries.BuiltInClientRegistries");
                menuScreenRegistry = bicr.getField("MENU_SCREEN").get(null);
                register3 = MenuScreens.class.getDeclaredMethod("register",
                        net.minecraft.core.WritableRegistry.class, net.minecraft.world.inventory.MenuType.class, ctor);
                register3.setAccessible(true);
            }
            final java.lang.reflect.Method fReg2 = register2, fReg3 = register3;
            final Object fRegObj = menuScreenRegistry;
            Menus26.eachBoundMenu(tw -> {
                Object factory = java.lang.reflect.Proxy.newProxyInstance(ctor.getClassLoader(), new Class<?>[]{ctor}, (pxy, m, args) -> {
                    if ("create".equals(m.getName()) && args != null && args.length == 3)
                        return new KeystoneContainerScreen((KeystoneContainerMenu) args[0],
                                (net.minecraft.world.entity.player.Inventory) args[1],
                                (net.minecraft.network.chat.Component) args[2]);
                    if ("equals".equals(m.getName())) return pxy == args[0];
                    if ("hashCode".equals(m.getName())) return System.identityHashCode(pxy);
                    if ("toString".equals(m.getName())) return "KeystoneScreenConstructor";
                    if ("fromPacket".equals(m.getName()) && args != null && args.length == 4) {
                        var title = (net.minecraft.network.chat.Component) args[0];
                        var type = (net.minecraft.world.inventory.MenuType<?>) args[1];
                        var mc = (Minecraft) args[2];
                        int id = (Integer) args[3];
                        var menu = type.create(id, mc.player.getInventory());
                        var screen = new KeystoneContainerScreen((KeystoneContainerMenu) menu, mc.player.getInventory(), title);
                        mc.player.containerMenu = screen.getMenu();
                        ClientGui.setScreen(mc, screen);
                        return null;
                    }
                    if (m.isDefault()) return java.lang.reflect.InvocationHandler.invokeDefault(pxy, m, args);
                    throw new UnsupportedOperationException(m.toString());
                });
                try {
                    if (fReg2 != null) fReg2.invoke(null, tw.mc(), factory);
                    else fReg3.invoke(null, fRegObj, tw.mc(), factory);
                }
                catch (ReflectiveOperationException e) { throw new RuntimeException("Could not register a menu screen", e); }
            });
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Could not register menu screens", e);
        }
    }

    public static void open(SimpleScreen screen) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> ClientGui.setScreen(mc, new KeystoneSimpleScreen(screen)));
    }

    public static void openRegistered(Identifier id, Text title) {
        var factory = Menus26.SCREENS.get(id);
        if (factory == null) {
            KeystoneLoader.log("WARN no simple screen registered for " + id);
            return;
        }
        open(factory.apply(title));
    }

    public static void handleOpen(byte[] data) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.wrappedBuffer(data));
        Identifier id = Identifier.parse(buf.readUtf());
        Text title = Text.literal(buf.readUtf());
        openRegistered(id, title);
    }
}
