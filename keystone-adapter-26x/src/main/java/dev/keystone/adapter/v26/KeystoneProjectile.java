package dev.keystone.adapter.v26;

import dev.keystone.api.Identifier;
import dev.keystone.api.entity.EntityDefinition;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** A Keystone-registered thrown-item projectile. */
public class KeystoneProjectile extends ThrowableItemProjectile {
    final EntityDefinition definition;
    final Identifier keystoneId;

    public KeystoneProjectile(EntityType<? extends KeystoneProjectile> type, Level level, EntityDefinition definition, Identifier id) {
        super(type, level);
        this.definition = definition;
        this.keystoneId = id;
        applyDefaultItem();
    }

    public KeystoneProjectile(EntityType<? extends KeystoneProjectile> type, LivingEntity owner, Level level, EntityDefinition definition, Identifier id) {
        super(type, owner, level, defaultStack(definition));
        this.definition = definition;
        this.keystoneId = id;
    }

    public KeystoneProjectile(EntityType<? extends KeystoneProjectile> type, double x, double y, double z, Level level, EntityDefinition definition, Identifier id) {
        super(type, x, y, z, level, defaultStack(definition));
        this.definition = definition;
        this.keystoneId = id;
    }

    private void applyDefaultItem() {
        ItemStack stack = defaultStack(definition);
        if (!stack.isEmpty()) setItem(stack);
    }

    static ItemStack defaultStack(EntityDefinition definition) {
        if (definition == null || definition.projectileItem() == null) return new ItemStack(Items.SNOWBALL);
        var item = BuiltInRegistries.ITEM.getValue(Wrappers.mc(definition.projectileItem()));
        return item == Items.AIR ? new ItemStack(Items.SNOWBALL) : new ItemStack(item);
    }

    protected net.minecraft.world.item.Item getDefaultItem() {
        return defaultStack(definition).getItem();
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!level().isClientSide()) discard();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (level() instanceof net.minecraft.server.level.ServerLevel sl && result.getEntity() instanceof LivingEntity living) {
            living.hurtServer(sl, damageSources().thrown(this, getOwner()), 1.0f);
        }
    }
}
