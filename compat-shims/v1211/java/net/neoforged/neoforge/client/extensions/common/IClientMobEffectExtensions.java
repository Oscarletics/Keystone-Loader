package net.neoforged.neoforge.client.extensions.common;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

/** Client mob effect display hooks (Keystone: registration and visibility flags only). */
public interface IClientMobEffectExtensions {
    IClientMobEffectExtensions DEFAULT = new IClientMobEffectExtensions() {};
    Map<MobEffect, IClientMobEffectExtensions> KEYSTONE$BY_EFFECT = new ConcurrentHashMap<>();
    static IClientMobEffectExtensions of(MobEffectInstance i) { return of(i.getEffect().value()); }
    static IClientMobEffectExtensions of(MobEffect e) { return KEYSTONE$BY_EFFECT.getOrDefault(e, DEFAULT); }
    default boolean isVisibleInInventory(MobEffectInstance i) { return true; }
    default boolean isVisibleInGui(MobEffectInstance i) { return true; }
}
