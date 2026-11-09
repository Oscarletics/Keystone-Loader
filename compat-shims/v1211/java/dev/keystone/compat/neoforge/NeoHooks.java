package dev.keystone.compat.neoforge;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Game-bus events posted from Keystone's 1.21.1 NeoForge mixins (keystone-compat-neoforge.mixins.json), at the points
 * NeoForge patches post them. Each hook returns at once when no listener is registered for its event.
 */
public final class NeoHooks {
    private NeoHooks() {}
    private static Bus bus() { return NeoForge.EVENT_BUS instanceof Bus b ? b : null; }
    private static boolean has(Class<?> c) { Bus b = bus(); return b != null && b.has(c); }

    /** End of ItemStack.getTooltipLines (client and server, as in NeoForge). */
    public static void tooltip(ItemStack stack, Item.TooltipContext ctx, Player player, TooltipFlag flag, List<Component> lines) {
        if (has(ItemTooltipEvent.class)) NeoForge.EVENT_BUS.post(new ItemTooltipEvent(stack, player, lines, flag, ctx));
    }

    /** @return the event, or null when nobody listens (vanilla knockback unchanged) */
    public static LivingKnockBackEvent knockback(LivingEntity e, double strength, double x, double z) {
        return has(LivingKnockBackEvent.class) ? NeoForge.EVENT_BUS.post(new LivingKnockBackEvent(e, (float) strength, x, z)) : null;
    }

    /** @return true to cancel starting to use the item */
    public static boolean useStart(LivingEntity e, ItemStack stack, int duration) {
        return has(LivingEntityUseItemEvent.Start.class) && NeoForge.EVENT_BUS.post(new LivingEntityUseItemEvent.Start(e, stack, duration)).isCanceled();
    }

    /** @param before a copy of the stack before finishUsingItem; @return the (possibly replaced) result */
    public static ItemStack useFinish(LivingEntity e, ItemStack before, int remaining, ItemStack result) {
        if (!has(LivingEntityUseItemEvent.Finish.class)) return result;
        return NeoForge.EVENT_BUS.post(new LivingEntityUseItemEvent.Finish(e, before, remaining, result)).getResultStack();
    }

    private static final ThreadLocal<Object[]> INCOMING = new ThreadLocal<>();
    /** Remembers a LivingIncomingDamageEvent whose listeners changed the amount, for {@link #incomingAmount}. */
    public static void incoming(LivingEntity e, float amount) { INCOMING.set(new Object[]{e, amount}); }
    public static float incomingAmount(LivingEntity e, float amount) {
        Object[] p = INCOMING.get(); INCOMING.remove();
        return p != null && p[0] == e ? (Float) p[1] : amount;
    }

    private static final ThreadLocal<DamageContainer> DAMAGE = new ThreadLocal<>();

    /** In actuallyHurt, after armor/enchantment/effect reductions: posts LivingDamageEvent.Pre; @return the new damage */
    public static float damagePre(LivingEntity e, DamageSource source, float original, float reduced) {
        DAMAGE.remove();
        if (!has(LivingDamageEvent.class)) return reduced;
        DamageContainer c = new DamageContainer(source, original);
        c.setReduction(DamageContainer.Reduction.ARMOR, Math.max(0, original - reduced));
        c.setNewDamage(reduced);
        NeoForge.EVENT_BUS.post(new LivingDamageEvent.Pre(e, c));
        DAMAGE.set(c);
        return Math.max(0, c.getNewDamage());
    }

    /** After actuallyHurt reduced the health. */
    public static void damagePost(LivingEntity e) {
        DamageContainer c = DAMAGE.get(); DAMAGE.remove();
        if (c != null) NeoForge.EVENT_BUS.post(new LivingDamageEvent.Post(e, c));
    }

    /** Player.interactOn: posts PlayerInteractEvent.EntityInteract; @return the result to return when canceled, else null */
    public static InteractionResult entityInteract(Player p, Entity target, InteractionHand hand) {
        if (!has(PlayerInteractEvent.EntityInteract.class)) return null;
        PlayerInteractEvent.EntityInteract ev = NeoForge.EVENT_BUS.post(new PlayerInteractEvent.EntityInteract(p, hand, target));
        return ev.isCanceled() ? ev.getCancellationResult() : null;
    }
}
