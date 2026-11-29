package dev.keystone.adapter.v1211;

import dev.keystone.api.Identifier;
import dev.keystone.api.block.BlockEntityDefinition;
import dev.keystone.api.block.PersistentData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Keystone block entity with a small persistent data store. */
final class KeystoneBlockEntity extends BlockEntity implements dev.keystone.api.block.BlockEntity {
    final BlockEntityDefinition def;
    final Identifier typeId;
    final PersistentData data = new PersistentData();

    KeystoneBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, BlockEntityDefinition def, Identifier typeId) {
        super(type, pos, state);
        this.def = def;
        this.typeId = typeId;
    }

    @Override public Identifier typeId() { return typeId; }
    @Override public dev.keystone.api.world.BlockPos pos() {
        BlockPos p = getBlockPos();
        return new dev.keystone.api.world.BlockPos(p.getX(), p.getY(), p.getZ());
    }
    @Override public dev.keystone.api.world.World world() {
        return level instanceof net.minecraft.server.level.ServerLevel sl ? new Wrappers.WorldW(sl) : null;
    }
    @Override public PersistentData data() { return data; }
    @Override public void setChanged() { super.setChanged(); }

    void tick() {
        if (def != null && def.onTick() != null && level != null && !level.isClientSide()) def.onTick().tick(this);
    }

    private void loadData(CompoundTag tag) {
        for (String k : tag.getString("ks_ints").split("\u0001")) {
            if (k.isEmpty()) continue;
            data.putInt(k, tag.getInt("ksi_" + k));
        }
        for (String k : tag.getString("ks_strs").split("\u0001")) {
            if (k.isEmpty()) continue;
            data.putString(k, tag.getString("kss_" + k));
        }
        for (String k : tag.getString("ks_bools").split("\u0001")) {
            if (k.isEmpty()) continue;
            data.putBoolean(k, tag.getBoolean("ksb_" + k));
        }
    }

    private void saveData(CompoundTag tag) {
        tag.putString("ks_ints", String.join("\u0001", data.intKeys()));
        for (String k : data.intKeys()) tag.putInt("ksi_" + k, data.getInt(k, 0));
        tag.putString("ks_strs", String.join("\u0001", data.stringKeys()));
        for (String k : data.stringKeys()) tag.putString("kss_" + k, data.getString(k, ""));
        tag.putString("ks_bools", String.join("\u0001", data.booleanKeys()));
        for (String k : data.booleanKeys()) tag.putBoolean("ksb_" + k, data.getBoolean(k, false));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider regs) {
        super.loadAdditional(tag, regs);
        loadData(tag);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider regs) {
        super.saveAdditional(tag, regs);
        saveData(tag);
    }
}
