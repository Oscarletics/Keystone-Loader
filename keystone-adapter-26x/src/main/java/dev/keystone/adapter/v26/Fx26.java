package dev.keystone.adapter.v26;

import dev.keystone.api.Identifier;
import dev.keystone.api.effect.MobEffect;
import dev.keystone.api.effect.MobEffectDefinition;
import dev.keystone.api.entity.Player;
import dev.keystone.api.event.KeyEvents;
import dev.keystone.api.particle.ParticleDefinition;
import dev.keystone.api.particle.ParticleType;
import dev.keystone.api.registry.Registry;
import dev.keystone.api.sound.SoundDefinition;
import dev.keystone.api.sound.SoundEvent;
import dev.keystone.api.world.World;
import dev.keystone.loader.KeystoneLoader;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectCategory;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Sounds, particles, custom mob effects and key bindings on 26.x. */
public final class Fx26 {
    private Fx26() {}

    record SoundW(net.minecraft.sounds.SoundEvent mc, Identifier id) implements SoundEvent {}
    record EffectW(net.minecraft.world.effect.MobEffect mc, Identifier id) implements MobEffect {}

    static final Runtime26.Deferred<SoundDefinition, SoundEvent, net.minecraft.sounds.SoundEvent> SOUNDS =
            new Runtime26.Deferred<>(Identifier.of("minecraft", "sound_event"), BuiltInRegistries.SOUND_EVENT, s -> new SoundW(s, Wrappers.id(s.location())));
    static final Runtime26.Deferred<MobEffectDefinition, MobEffect, net.minecraft.world.effect.MobEffect> EFFECTS =
            new Runtime26.Deferred<>(Identifier.of("minecraft", "mob_effect"), BuiltInRegistries.MOB_EFFECT, e -> {
                // id is filled after bind; get() uses the pending key
                return new EffectW(e, Identifier.parse("minecraft:unknown"));
            });

    record ParticleW(net.minecraft.core.particles.SimpleParticleType mc, Identifier id) implements ParticleType {}

    static final Runtime26.Deferred<ParticleDefinition, ParticleType, net.minecraft.core.particles.ParticleType<?>> PARTICLES =
            new Runtime26.Deferred<>(Identifier.of("minecraft", "particle_type"), BuiltInRegistries.PARTICLE_TYPE, p ->
                    p instanceof SimpleParticleType s ? new ParticleW(s, Wrappers.id(BuiltInRegistries.PARTICLE_TYPE.getKey(p))) : null);

    static Registry<SoundDefinition, SoundEvent> sounds() { return SOUNDS; }
    static Registry<MobEffectDefinition, MobEffect> effects() { return EFFECTS; }
    static Registry<ParticleDefinition, ParticleType> particles() { return PARTICLES; }

    /** Custom simple types registered by Keystone mods; used to bind client sprite providers. */
    public static java.util.List<SimpleParticleType> customSimpleTypes() {
        java.util.List<SimpleParticleType> out = new ArrayList<>();
        for (ParticleType t : PARTICLES.bound.values()) {
            if (t instanceof ParticleW w) out.add(w.mc());
        }
        return out;
    }

    static void bindAll() {
        for (var e : SOUNDS.pending.entrySet()) {
            var id = Wrappers.mc(e.getKey());
            var ev = net.minecraft.sounds.SoundEvent.createVariableRangeEvent(id);
            var key = ResourceKey.create(Registries.SOUND_EVENT, id);
            net.minecraft.core.Registry.register(BuiltInRegistries.SOUND_EVENT, key, ev);
            SOUNDS.bound.put(e.getKey(), new SoundW(ev, e.getKey()));
        }
        for (var e : EFFECTS.pending.entrySet()) {
            MobEffectDefinition d = e.getValue();
            var mc = new KeystoneMobEffect(d);
            var key = ResourceKey.create(Registries.MOB_EFFECT, Wrappers.mc(e.getKey()));
            net.minecraft.core.Registry.register(BuiltInRegistries.MOB_EFFECT, key, mc);
            EFFECTS.bound.put(e.getKey(), new EffectW(mc, e.getKey()));
        }
        for (var e : PARTICLES.pending.entrySet()) {
            var type = new KeystoneSimpleParticleType(false);
            var key = ResourceKey.create(Registries.PARTICLE_TYPE, Wrappers.mc(e.getKey()));
            net.minecraft.core.Registry.register(BuiltInRegistries.PARTICLE_TYPE, key, type);
            PARTICLES.bound.put(e.getKey(), new ParticleW(type, e.getKey()));
        }
    }

    static void playSound(World world, double x, double y, double z, Identifier sound, float volume, float pitch) {
        net.minecraft.world.level.Level level = ((Wrappers.WorldW) world).mc();
        var ev = soundEvent(sound);
        if (ev == null) { KeystoneLoader.log("WARN unknown sound " + sound); return; }
        level.playSound(null, x, y, z, ev, SoundSource.PLAYERS, volume, pitch);
    }

    static void playSound(Player player, Identifier sound, float volume, float pitch) {
        // 26.x dropped Player.playNotifySound; send a sound packet only to this player.
        if (!(player instanceof Wrappers.PlayerW w)) {
            if (player.world() != null) playSound(player.world(), player.x(), player.y(), player.z(), sound, volume, pitch);
            return;
        }
        var ev = soundEvent(sound);
        if (ev == null) { KeystoneLoader.log("WARN unknown sound " + sound); return; }
        var sp = w.mc();
        if (sp.connection != null) {
            Holder<net.minecraft.sounds.SoundEvent> holder = BuiltInRegistries.SOUND_EVENT.wrapAsHolder(ev);
            long seed = sp.getRandom().nextLong();
            sp.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(
                    holder, SoundSource.PLAYERS, sp.getX(), sp.getY(), sp.getZ(), volume, pitch, seed));
        } else if (player.world() != null) {
            playSound(player.world(), player.x(), player.y(), player.z(), sound, volume, pitch);
        }
    }

    static void spawnParticles(World world, Identifier type, double x, double y, double z, int count, double vx, double vy, double vz, double speed) {
        var opt = particle(type);
        if (opt == null) { KeystoneLoader.log("WARN unknown or non-simple particle " + type); return; }
        net.minecraft.world.level.Level level = ((Wrappers.WorldW) world).mc();
        if (level instanceof ServerLevel sl) {
            sl.sendParticles(opt, x, y, z, Math.max(0, count), vx, vy, vz, speed);
        } else {
            for (int i = 0; i < Math.max(0, count); i++) level.addParticle(opt, x, y, z, vx, vy, vz);
        }
    }

    static void registerKeyBinding(Identifier id, String defaultKey, String category, Runnable onPress) {
        KeyBindings26.register(id, defaultKey, category, onPress);
    }

    /** Called from {@code KeyboardHandlerMixin}. @return whether a listener cancelled the event */
    public static boolean onKey(int keyCode, int action, int modifiers, String name) {
        boolean pressed = action == 1;
        boolean released = action == 0;
        boolean repeat = action == 2;
        boolean shift = (modifiers & 0x1) != 0;
        boolean ctrl = (modifiers & 0x2) != 0;
        boolean alt = (modifiers & 0x4) != 0;
        String key = name == null || name.isEmpty() ? Integer.toString(keyCode) : normalizeKey(name);
        boolean[] cancelled = {false};
        Hooks.EVENTS.post(KeyEvents.KEY, new KeyEvents.KeyInput() {
            public String key() { return key; }
            public int keyCode() { return keyCode; }
            public boolean pressed() { return pressed; }
            public boolean released() { return released; }
            public boolean repeat() { return repeat; }
            public boolean shift() { return shift; }
            public boolean ctrl() { return ctrl; }
            public boolean alt() { return alt; }
            public boolean isCancelled() { return cancelled[0]; }
            public void setCancelled(boolean c) { cancelled[0] = c; }
        });
        return cancelled[0];
    }

    static String normalizeKey(String raw) {
        String s = raw.toLowerCase(Locale.ROOT);
        if (s.startsWith("key.keyboard.")) s = s.substring("key.keyboard.".length());
        if (s.startsWith("keyboard.")) s = s.substring("keyboard.".length());
        if (s.startsWith("key.")) s = s.substring(4);
        if (s.length() == 1) return s.toUpperCase(Locale.ROOT);
        return s.replace(' ', '_').toUpperCase(Locale.ROOT);
    }

    private static net.minecraft.sounds.SoundEvent soundEvent(Identifier id) {
        return BuiltInRegistries.SOUND_EVENT.getValue(Wrappers.mc(id));
    }

    private static ParticleOptions particle(Identifier id) {
        var t = BuiltInRegistries.PARTICLE_TYPE.getValue(Wrappers.mc(id));
        return t instanceof SimpleParticleType s ? s : null;
    }

    /** Custom effect; ticks every tick when a callback is present. */
    static final class KeystoneMobEffect extends net.minecraft.world.effect.MobEffect {
        private final dev.keystone.api.effect.EffectTick tick;
        KeystoneMobEffect(MobEffectDefinition d) {
            super(d.beneficial() ? MobEffectCategory.BENEFICIAL : MobEffectCategory.HARMFUL, d.color());
            this.tick = d.onTick();
        }
        @Override
        public boolean applyEffectTick(net.minecraft.server.level.ServerLevel level, net.minecraft.world.entity.LivingEntity entity, int amplifier) {
            if (tick != null) tick.onTick(new Wrappers.LivingW(entity), amplifier);
            return true;
        }
        @Override
        public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
            return tick != null;
        }
    }
}
