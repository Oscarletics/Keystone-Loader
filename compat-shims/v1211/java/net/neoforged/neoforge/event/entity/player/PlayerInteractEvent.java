package net.neoforged.neoforge.event.entity.player;

import net.minecraft.core.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.ICancellableEvent;
public abstract class PlayerInteractEvent extends PlayerEvent {
    private final InteractionHand hand; private final BlockPos pos; private final Direction face;
    private InteractionResult cancellationResult = InteractionResult.PASS;
    protected PlayerInteractEvent(Player p, InteractionHand h, BlockPos pos, Direction face) { super(p); hand = h; this.pos = pos; this.face = face; }
    public InteractionHand getHand() { return hand; }
    public ItemStack getItemStack() { return getEntity().getItemInHand(hand); }
    public BlockPos getPos() { return pos; }
    public Direction getFace() { return face; }
    public Level getLevel() { return getEntity().level(); }
    public InteractionResult getCancellationResult() { return cancellationResult; }
    public void setCancellationResult(InteractionResult r) { cancellationResult = r; }
    public static class RightClickBlock extends PlayerInteractEvent implements ICancellableEvent {
        private final BlockHitResult hit;
        public RightClickBlock(Player p, InteractionHand h, BlockPos pos, BlockHitResult hit) { super(p, h, pos, hit.getDirection()); this.hit = hit; }
        public BlockHitResult getHitVec() { return hit; }
    }
    public static class RightClickItem extends PlayerInteractEvent implements ICancellableEvent {
        public RightClickItem(Player p, InteractionHand h) { super(p, h, p.blockPosition(), null); }
    }
    /** Not fired by Keystone yet. */
    public static class LeftClickBlock extends PlayerInteractEvent implements ICancellableEvent {
        public LeftClickBlock(Player p, BlockPos pos, Direction face) { super(p, InteractionHand.MAIN_HAND, pos, face); }
    }
    /** Posted when a player right-clicks an entity (Player.interactOn, both sides); cancel with a result to skip vanilla. */
    public static class EntityInteract extends PlayerInteractEvent implements ICancellableEvent {
        private final net.minecraft.world.entity.Entity target;
        public EntityInteract(Player p, InteractionHand h, net.minecraft.world.entity.Entity target) { super(p, h, target.blockPosition(), null); this.target = target; }
        public net.minecraft.world.entity.Entity getTarget() { return target; }
        @Override public InteractionResult getCancellationResult() { return super.getCancellationResult(); }
        @Override public void setCancellationResult(InteractionResult r) { super.setCancellationResult(r); }
    }
    /** Not fired by Keystone yet. */
    public static class EntityInteractSpecific extends PlayerInteractEvent implements ICancellableEvent {
        private final net.minecraft.world.entity.Entity target; private final net.minecraft.world.phys.Vec3 localPos;
        public EntityInteractSpecific(Player p, InteractionHand h, net.minecraft.world.entity.Entity target, net.minecraft.world.phys.Vec3 localPos) { super(p, h, target.blockPosition(), null); this.target = target; this.localPos = localPos; }
        public net.minecraft.world.phys.Vec3 getLocalPos() { return localPos; }
        public net.minecraft.world.entity.Entity getTarget() { return target; }
        @Override public InteractionResult getCancellationResult() { return super.getCancellationResult(); }
        @Override public void setCancellationResult(InteractionResult r) { super.setCancellationResult(r); }
    }
}
