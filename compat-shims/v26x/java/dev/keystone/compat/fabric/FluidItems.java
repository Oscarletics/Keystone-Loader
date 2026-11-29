package dev.keystone.compat.fabric;

import java.util.Collections;
import java.util.Iterator;
import net.fabricmc.fabric.api.lookup.v1.item.ItemApiLookup;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** Keystone's own fluid storage for vanilla-style buckets (any BucketItem): a full bucket holds one bucket of its fluid. */
public final class FluidItems {
    private FluidItems() {}

    public static void register(ItemApiLookup<Storage<FluidVariant>, ContainerItemContext> lookup) {
        lookup.registerFallback((stack, ctx) -> {
            if (stack.getItem() == Items.BUCKET) return new Bucket(ctx, Fluids.EMPTY);
            if (stack.getItem() instanceof BucketItem b && b.getContent() != Fluids.EMPTY && b.getContent().getBucket() == stack.getItem()) return new Bucket(ctx, b.getContent());
            return null;
        });
    }

    private static final class Bucket implements Storage<FluidVariant>, StorageView<FluidVariant> {
        private final ContainerItemContext ctx; private final Fluid fluid;
        Bucket(ContainerItemContext ctx, Fluid fluid) { this.ctx = ctx; this.fluid = fluid; }
        @Override public long insert(FluidVariant v, long max, TransactionContext tx) {
            if (fluid != Fluids.EMPTY || v.isBlank() || max < FluidConstants.BUCKET) return 0;
            net.minecraft.world.item.Item full = v.getFluid().getBucket();
            if (full == Items.AIR || !(full instanceof BucketItem)) return 0;
            return ctx.exchange(ItemVariant.of(full), 1, tx) == 1 ? FluidConstants.BUCKET : 0;
        }
        @Override public long extract(FluidVariant v, long max, TransactionContext tx) {
            if (fluid == Fluids.EMPTY || v.getFluid() != fluid || max < FluidConstants.BUCKET) return 0;
            return ctx.exchange(ItemVariant.of(Items.BUCKET), 1, tx) == 1 ? FluidConstants.BUCKET : 0;
        }
        @Override public Iterator<StorageView<FluidVariant>> iterator() { return Collections.<StorageView<FluidVariant>>singletonList(this).iterator(); }
        @Override public boolean isResourceBlank() { return fluid == Fluids.EMPTY; }
        @Override public FluidVariant getResource() { return FluidVariant.of(fluid); }
        @Override public long getAmount() { return fluid == Fluids.EMPTY ? 0 : FluidConstants.BUCKET; }
        @Override public long getCapacity() { return FluidConstants.BUCKET; }
    }
}
