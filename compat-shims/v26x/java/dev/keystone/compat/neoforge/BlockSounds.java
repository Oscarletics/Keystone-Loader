package dev.keystone.compat.neoforge;

import java.io.IOException;
import java.io.InputStream;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * Contextual block sounds across 26.1–26.4.
 *
 * <p>26.4 removed {@code SoundType}. The extension methods therefore return {@code Object}, so a
 * reflective walk of {@code Block} or {@code BlockState} can resolve every method. A 26.1–26.3 mod
 * that still overrides the old {@code SoundType} method does not override the {@code Object} one;
 * the class file is scanned (not {@code getDeclaredMethods}, which would resolve {@code SoundType}
 * on 26.4) and the override is invoked when that class exists.
 */
public final class BlockSounds {
    private static final String SOUND_TYPE = "net.minecraft.world.level.block.SoundType";
    private static final String BLOCK_SOUND_DESC =
            "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/Entity;)L" + SOUND_TYPE.replace('.', '/') + ";";
    private static final String STATE_SOUND_DESC =
            "(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/Entity;)L" + SOUND_TYPE.replace('.', '/') + ";";
    private static final String ITEM_PLACE_DESC =
            "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/sounds/SoundEvent;";
    /** ClassValue cannot store null. This handle means "no override". */
    private static final MethodHandle NONE = MethodHandles.constant(Integer.class, 0);

    private static volatile Boolean soundTypePresent;
    private static volatile MethodHandle vanillaSoundType;
    private static volatile MethodHandle vanillaSoundSet;

    private BlockSounds() {}

    /** {@code IBlockExtension.getSoundType}. A legacy {@code SoundType} override wins when that class exists. */
    public static Object blockSoundType(Object block, BlockState state, LevelReader level, BlockPos pos, Entity entity) {
        if (soundTypeExists()) {
            MethodHandle override = BLOCK_OVERRIDE.get(block.getClass());
            if (override != NONE) return invokeOrVanilla(override, () -> vanillaSoundType(state), block, state, level, pos, entity);
            return vanillaSoundType(state);
        }
        return vanillaSoundSet(state, level);
    }

    /** {@code IBlockStateExtension.getSoundType}. State overrides are consulted before the block. */
    public static Object stateSoundType(BlockState state, LevelReader level, BlockPos pos, Entity entity) {
        if (soundTypeExists()) {
            MethodHandle override = STATE_OVERRIDE.get(state.getClass());
            if (override != NONE) return invokeOrVanilla(override, () -> blockSoundType(state.getBlock(), state, level, pos, entity), state, level, pos, entity);
        }
        return blockSoundType(state.getBlock(), state, level, pos, entity);
    }

    /** Sound event a placed block should use, from the contextual sound type. */
    public static SoundEvent placeEvent(BlockState state, Level level, BlockPos pos, Player player) {
        return eventOf(stateSoundType(state, level, pos, player));
    }

    /**
     * Replacement for 26.4 {@code BlockItem.getPlaceSound(BlockSoundSet)}, which returns the holder
     * {@code place} plays. A mod item override or a different contextual event is wrapped; otherwise
     * the vanilla holder is returned so volume and pitch stay with {@code soundSet}.
     */
    public static Holder<?> placeSoundHolder(Object item, Object soundSet, BlockState state, Level level, BlockPos pos, Player player) {
        MethodHandle override = ITEM_PLACE.get(item.getClass());
        if (override != NONE) {
            try {
                SoundEvent event = (SoundEvent) override.invoke(item, state, level, pos, player);
                return event == null ? null : BuiltInRegistries.SOUND_EVENT.wrapAsHolder(event);
            } catch (LinkageError e) {
                return holderOf(soundSet);
            } catch (Throwable t) {
                if (t.getCause() instanceof LinkageError) return holderOf(soundSet);
                throw unchecked(t);
            }
        }
        SoundEvent event = placeEvent(state, level, pos, player);
        Holder<?> vanilla = holderOf(soundSet);
        if (event == null || vanilla != null && event.equals(vanilla.value())) return vanilla;
        return BuiltInRegistries.SOUND_EVENT.wrapAsHolder(event);
    }

    private static final ClassValue<MethodHandle> BLOCK_OVERRIDE = overrides("getSoundType", BLOCK_SOUND_DESC, Block.class, true);
    private static final ClassValue<MethodHandle> STATE_OVERRIDE = overrides("getSoundType", STATE_SOUND_DESC, BlockState.class, true);
    private static final ClassValue<MethodHandle> ITEM_PLACE = overrides("getPlaceSound", ITEM_PLACE_DESC, BlockItem.class, false);

    private static ClassValue<MethodHandle> overrides(String name, String desc, Class<?> stop, boolean soundTypeReturn) {
        return new ClassValue<>() {
            @Override protected MethodHandle computeValue(Class<?> type) {
                if (soundTypeReturn && !soundTypeExists()) return NONE;
                if (!declares(type, stop, name, desc)) return NONE;
                try {
                    MethodType mt = soundTypeReturn
                            ? MethodType.methodType(Class.forName(SOUND_TYPE, false, BlockSounds.class.getClassLoader()), params(desc))
                            : MethodType.methodType(SoundEvent.class, BlockState.class, Level.class, BlockPos.class, Player.class);
                    return MethodHandles.publicLookup().findVirtual(type, name, mt);
                } catch (ReflectiveOperationException e) {
                    return NONE;
                }
            }
        };
    }

    /** Parameter classes of a descriptor, ignoring the return type. */
    private static Class<?>[] params(String desc) {
        org.objectweb.asm.Type[] args = org.objectweb.asm.Type.getArgumentTypes(desc);
        Class<?>[] out = new Class<?>[args.length];
        for (int i = 0; i < args.length; i++) {
            try { out[i] = Class.forName(args[i].getClassName(), false, BlockSounds.class.getClassLoader()); }
            catch (ClassNotFoundException e) { throw new IllegalStateException(e); }
        }
        return out;
    }

    private static boolean declares(Class<?> type, Class<?> stop, String name, String desc) {
        for (Class<?> c = type; c != null && c != stop && c != Object.class; c = c.getSuperclass()) {
            if (classDeclares(c, name, desc)) return true;
        }
        return false;
    }

    /** Reads the class file so a missing {@code SoundType} is never resolved. */
    private static boolean classDeclares(Class<?> type, String name, String desc) {
        String res = type.getName().replace('.', '/') + ".class";
        ClassLoader loader = type.getClassLoader();
        InputStream in = loader == null ? ClassLoader.getSystemResourceAsStream(res) : loader.getResourceAsStream(res);
        if (in == null) return false;
        try (InputStream stream = in) {
            boolean[] found = {false};
            new ClassReader(stream).accept(new ClassVisitor(Opcodes.ASM9) {
                @Override public MethodVisitor visitMethod(int access, String m, String d, String signature, String[] exceptions) {
                    if (name.equals(m) && desc.equals(d)) found[0] = true;
                    return null;
                }
            }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            return found[0];
        } catch (IOException e) {
            return false;
        }
    }

    private static boolean soundTypeExists() {
        Boolean present = soundTypePresent;
        if (present != null) return present;
        boolean ok;
        try {
            Class.forName(SOUND_TYPE, false, BlockSounds.class.getClassLoader());
            ok = true;
        } catch (ClassNotFoundException | NoClassDefFoundError e) {
            ok = false;
        }
        soundTypePresent = ok;
        return ok;
    }

    private static Object vanillaSoundType(BlockState state) {
        try {
            MethodHandle h = vanillaSoundType;
            if (h == null) {
                Class<?> type = Class.forName(SOUND_TYPE, false, BlockSounds.class.getClassLoader());
                h = MethodHandles.publicLookup().findVirtual(BlockState.class, "getSoundType", MethodType.methodType(type));
                vanillaSoundType = h;
            }
            return h.invoke(state);
        } catch (Throwable t) { throw unchecked(t); }
    }

    private static Object vanillaSoundSet(BlockState state, LevelReader level) {
        try {
            MethodHandle h = vanillaSoundSet;
            if (h == null) {
                Class<?> type = Class.forName("net.minecraft.world.level.block.sounds.BlockSoundSet", false, BlockSounds.class.getClassLoader());
                h = MethodHandles.publicLookup().findVirtual(BlockState.class, "getSounds", MethodType.methodType(type, LevelReader.class));
                vanillaSoundSet = h;
            }
            return h.invoke(state, level);
        } catch (Throwable t) { throw unchecked(t); }
    }

    private interface Fallback { Object get(); }

    private static Object invokeOrVanilla(MethodHandle override, Fallback vanilla, Object... args) {
        try {
            return override.invokeWithArguments(args);
        } catch (LinkageError e) {
            return vanilla.get();
        } catch (Throwable t) {
            if (t.getCause() instanceof LinkageError) return vanilla.get();
            throw unchecked(t);
        }
    }

    private static SoundEvent eventOf(Object sound) {
        if (sound == null) return null;
        if (sound instanceof SoundEvent event) return event;
        try {
            MethodHandle place = find(sound.getClass(), "getPlaceSound", MethodType.methodType(SoundEvent.class));
            if (place != null) return (SoundEvent) place.invoke(sound);
            MethodHandle optional = find(sound.getClass(), "placeSound", MethodType.methodType(Optional.class));
            if (optional == null) return null;
            Object value = optional.invoke(sound);
            if (value instanceof Optional<?> o && o.orElse(null) instanceof Holder<?> holder && holder.value() instanceof SoundEvent event) return event;
        } catch (Throwable t) { throw unchecked(t); }
        return null;
    }

    private static Holder<?> holderOf(Object soundSet) {
        if (soundSet == null) return null;
        try {
            MethodHandle place = find(soundSet.getClass(), "placeSound", MethodType.methodType(Optional.class));
            if (place == null) return null;
            Object value = place.invoke(soundSet);
            if (value instanceof Optional<?> o && o.orElse(null) instanceof Holder<?> holder) return holder;
        } catch (Throwable t) { throw unchecked(t); }
        return null;
    }

    private static MethodHandle find(Class<?> owner, String name, MethodType type) throws IllegalAccessException {
        try { return MethodHandles.publicLookup().findVirtual(owner, name, type); }
        catch (NoSuchMethodException e) { return null; }
    }

    private static RuntimeException unchecked(Throwable t) {
        if (t instanceof RuntimeException re) return re;
        if (t instanceof Error e) throw e;
        return new IllegalStateException(t);
    }
}
