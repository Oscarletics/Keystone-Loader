package net.neoforged.neoforge.client.extensions.common;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.effect.MobEffect;

public interface IClientMobEffectExtensions {
    IClientMobEffectExtensions DEFAULT = new IClientMobEffectExtensions() {};
    Map<MobEffect, IClientMobEffectExtensions> KEYSTONE$BY_EFFECT = new ConcurrentHashMap<>();
    static IClientMobEffectExtensions of(MobEffect effect) { return KEYSTONE$BY_EFFECT.getOrDefault(effect, DEFAULT); }
}
