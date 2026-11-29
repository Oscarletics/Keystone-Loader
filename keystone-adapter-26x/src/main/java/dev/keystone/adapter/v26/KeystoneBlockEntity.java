package dev.keystone.adapter.v26;

import dev.keystone.api.Identifier;
import dev.keystone.api.block.BlockEntityDefinition;
import dev.keystone.api.block.PersistentData;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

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

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        for (String k : in.getStringOr("ks_ints", "").split("\u0001")) {
            if (k.isEmpty()) continue;
            data.putInt(k, in.getIntOr("ksi_" + k, 0));
        }
        for (String k : in.getStringOr("ks_strs", "").split("\u0001")) {
            if (k.isEmpty()) continue;
            data.putString(k, in.getStringOr("kss_" + k, ""));
        }
        for (String k : in.getStringOr("ks_bools", "").split("\u0001")) {
            if (k.isEmpty()) continue;
            data.putBoolean(k, in.getBooleanOr("ksb_" + k, false));
        }
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putString("ks_ints", String.join("\u0001", data.intKeys()));
        for (String k : data.intKeys()) out.putInt("ksi_" + k, data.getInt(k, 0));
        out.putString("ks_strs", String.join("\u0001", data.stringKeys()));
        for (String k : data.stringKeys()) out.putString("kss_" + k, data.getString(k, ""));
        out.putString("ks_bools", String.join("\u0001", data.booleanKeys()));
        for (String k : data.booleanKeys()) out.putBoolean("ksb_" + k, data.getBoolean(k, false));
    }
}
