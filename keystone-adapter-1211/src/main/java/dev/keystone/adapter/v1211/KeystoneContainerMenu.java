package dev.keystone.adapter.v1211;

import dev.keystone.api.Identifier;
import dev.keystone.api.gui.Menu;
import dev.keystone.api.gui.MenuDefinition;
import dev.keystone.api.gui.MenuHandler;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Version-independent container: N slots plus optional player inventory, optionally backed by a block entity. */
public final class KeystoneContainerMenu extends AbstractContainerMenu {
    final Identifier typeId;
    final MenuDefinition def;
    final Container container;
    final net.minecraft.core.BlockPos mcPos;
    final Inventory inventory;
    private final boolean server;
    private boolean opened;

    KeystoneContainerMenu(net.minecraft.world.inventory.MenuType<KeystoneContainerMenu> type, MenuDefinition def,
                          Identifier typeId, int syncId, Inventory inv, net.minecraft.core.BlockPos pos, boolean server) {
        super(type, syncId);
        this.typeId = typeId;
        this.def = def;
        this.inventory = inv;
        this.mcPos = pos;
        this.server = server;
        this.container = createContainer(def, inv, pos, server);
        int slots = def.containerSlots();
        int rows = (slots + 8) / 9;
        for (int i = 0; i < slots; i++) {
            int col = i % 9, row = i / 9;
            addSlot(new Slot(container, i, 8 + col * 18, 18 + row * 18));
        }
        if (def.playerInventory()) {
            int invY = 18 + rows * 18 + 13;
            for (int row = 0; row < 3; row++)
                for (int col = 0; col < 9; col++)
                    addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, invY + row * 18));
            int hotbarY = invY + 58;
            for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col, 8 + col * 18, hotbarY));
        }
        if (server) {
            MenuHandler h = def.handler();
            if (h != null) {
                h.opened(apiMenu());
                opened = true;
            }
        }
    }

    private static Container createContainer(MenuDefinition def, Inventory inv, net.minecraft.core.BlockPos pos, boolean server) {
        if (server && pos != null && inv.player.level().getBlockEntity(pos) instanceof KeystoneBlockEntity kbe) {
            return new BackedContainer(def.containerSlots(), kbe);
        }
        return new SimpleContainer(def.containerSlots());
    }

    static int imageWidth() { return 176; }
    static int imageHeight(MenuDefinition def) {
        int rows = (def.containerSlots() + 8) / 9;
        int invY = 18 + rows * 18 + 13;
        if (!def.playerInventory()) return invY + 7;
        return invY + 58 + 18 + 7;
    }

    @Override public boolean stillValid(Player player) { return true; }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int containerSlots = def.containerSlots();
        if (index < containerSlots) {
            if (!moveItemStackTo(stack, containerSlots, this.slots.size(), true)) return ItemStack.EMPTY;
        } else {
            if (!moveItemStackTo(stack, 0, containerSlots, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (server && opened) {
            opened = false;
            def.handler().closed(apiMenu());
        }
    }

    Menu apiMenu() { return new ApiMenu(); }

    final class ApiMenu implements Menu {
        @Override public Identifier typeId() { return typeId; }
        @Override public int containerSlots() { return def.containerSlots(); }
        @Override public dev.keystone.api.item.ItemStack getContainerSlot(int index) {
            return new Wrappers.StackW(container.getItem(index));
        }
        @Override public void setContainerSlot(int index, dev.keystone.api.item.ItemStack stack) {
            container.setItem(index, ((Wrappers.StackW) stack).mc().copy());
            broadcastChanges();
        }
        @Override public dev.keystone.api.entity.Player player() {
            if (inventory.player instanceof ServerPlayer sp) return new Wrappers.PlayerW(sp);
            return new OfflinePlayer(inventory.player);
        }
        @Override public dev.keystone.api.world.BlockPos blockPos() {
            return mcPos == null ? null : new dev.keystone.api.world.BlockPos(mcPos.getX(), mcPos.getY(), mcPos.getZ());
        }
        @Override public void close() {
            if (inventory.player instanceof ServerPlayer sp) Menus1211.closeOffline(sp);
            else inventory.player.containerMenu = inventory.player.inventoryMenu;
        }
    }

    /** Fallback when the menu is used without a ServerPlayer wrapper. */
    private static final class OfflinePlayer implements dev.keystone.api.entity.Player {
        private final Player mc;
        OfflinePlayer(Player mc) { this.mc = mc; }
        public java.util.UUID uuid() { return mc.getUUID(); }
        public dev.keystone.api.world.World world() { return null; }
        public double x() { return mc.getX(); }
        public double y() { return mc.getY(); }
        public double z() { return mc.getZ(); }
        public String name() { return mc.getName().getString(); }
        public void sendMessage(dev.keystone.api.text.Text message) {}
        public void give(dev.keystone.api.item.ItemStack stack) {}
        public boolean sneaking() { return mc.isShiftKeyDown(); }
    }

    /** Container that writes each slot into the block entity's {@code PersistentData}. */
    static final class BackedContainer extends SimpleContainer {
        private final KeystoneBlockEntity be;
        BackedContainer(int size, KeystoneBlockEntity be) {
            super(size);
            this.be = be;
            for (int i = 0; i < size; i++) {
                String id = be.data().getString("ks_s" + i, "");
                int count = be.data().getInt("ks_c" + i, 0);
                if (id.isEmpty() || count <= 0) continue;
                var item = BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(id));
                if (item != null) setItem(i, new ItemStack(item, Math.min(count, item.getDefaultMaxStackSize())));
            }
        }
        @Override public void setChanged() {
            super.setChanged();
            for (int i = 0; i < getContainerSize(); i++) {
                ItemStack st = getItem(i);
                if (st.isEmpty()) {
                    be.data().putString("ks_s" + i, "");
                    be.data().putInt("ks_c" + i, 0);
                } else {
                    var key = BuiltInRegistries.ITEM.getKey(st.getItem());
                    be.data().putString("ks_s" + i, key == null ? "" : key.toString());
                    be.data().putInt("ks_c" + i, st.getCount());
                }
            }
            be.setChanged();
        }
    }
}
