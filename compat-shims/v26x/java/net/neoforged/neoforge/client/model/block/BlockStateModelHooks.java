package net.neoforged.neoforge.client.model.block;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.lang.reflect.Field;
import java.util.function.Function;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.SingleVariant;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.random.Weighted;
import net.neoforged.neoforge.client.event.RegisterBlockStateModels;
import net.neoforged.neoforge.common.util.NeoForgeExtraCodecs;

/**
 * Official 26.x hook for custom blockstate variant {@code "type"} values and custom definition types.
 * Codecs are installed onto vanilla {@link BlockStateModel.Unbaked#CODEC} before blockstate JSON is parsed.
 */
public final class BlockStateModelHooks {
    static final ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends CustomUnbakedBlockStateModel>> BLOCK_STATE_MODEL_IDS = new ExtraCodecs.LateBoundIdMapper<>();
    static final ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends CustomBlockModelDefinition>> BLOCK_MODEL_DEFINITION_IDS = new ExtraCodecs.LateBoundIdMapper<>();

    private static final MapCodec<SingleVariant.Unbaked> SINGLE_VARIANT_MAP =
            Variant.MAP_CODEC.xmap(SingleVariant.Unbaked::new, SingleVariant.Unbaked::variant);

    private static volatile boolean initialized;
    private static volatile boolean codecsInstalled;

    private BlockStateModelHooks() {}

    public static void init() {
        if (initialized) return;
        synchronized (BlockStateModelHooks.class) {
            if (initialized) return;
            installCodecs();
            dev.keystone.compat.neoforge.NeoForgeRuntime.postAll(
                    new RegisterBlockStateModels(BLOCK_STATE_MODEL_IDS, BLOCK_MODEL_DEFINITION_IDS));
            initialized = true;
            dev.keystone.loader.KeystoneLoader.log("Compat: registered " + BLOCK_STATE_MODEL_IDS.values().size()
                    + " custom blockstate model type(s) and " + BLOCK_MODEL_DEFINITION_IDS.values().size()
                    + " custom blockstate definition type(s)");
        }
    }

    /** Swap vanilla {@code Unbaked.CODEC} for one that understands custom {@code "type"} variants. */
    public static void installCodecs() {
        if (codecsInstalled) return;
        synchronized (BlockStateModelHooks.class) {
            if (codecsInstalled) return;
            try {
                Field field = BlockStateModel.Unbaked.class.getDeclaredField("CODEC");
                @SuppressWarnings("unchecked")
                Codec<BlockStateModel.Unbaked> vanilla = (Codec<BlockStateModel.Unbaked>) field.get(null);
                setStaticFinal(field, makeUnbakedCodec(vanilla));
                codecsInstalled = true;
            } catch (ReflectiveOperationException e) {
                dev.keystone.loader.KeystoneLoader.logError("Compat: failed to install custom blockstate model codecs: " + e);
            }
        }
    }

    public static MapCodec<Either<CustomUnbakedBlockStateModel, SingleVariant.Unbaked>> makeSingleModelCodec() {
        return NeoForgeExtraCodecs.dispatchMapOrElse(
                BLOCK_STATE_MODEL_IDS.codec(Identifier.CODEC),
                CustomUnbakedBlockStateModel::codec,
                Function.identity(),
                SINGLE_VARIANT_MAP);
    }

    public static Codec<Weighted<Either<CustomUnbakedBlockStateModel, SingleVariant.Unbaked>>> makeElementCodec() {
        return Weighted.codec(makeSingleModelCodec());
    }

    private static Codec<BlockStateModel.Unbaked> makeUnbakedCodec(Codec<BlockStateModel.Unbaked> vanilla) {
        Codec<BlockStateModel.Unbaked> single = makeSingleModelCodec().codec().xmap(
                either -> either.map(Function.identity(), Function.identity()),
                unbaked -> {
                    if (unbaked instanceof CustomUnbakedBlockStateModel custom) return Either.left(custom);
                    if (unbaked instanceof SingleVariant.Unbaked sv) return Either.right(sv);
                    throw new IllegalStateException("Cannot encode " + unbaked + " as a single blockstate model");
                });
        return new FirstMatchCodec<>(single, vanilla);
    }

    private static void setStaticFinal(Field field, Object value) throws ReflectiveOperationException {
        field.setAccessible(true);
        Field unsafeField = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        Object unsafe = unsafeField.get(null);
        long offset = (Long) unsafe.getClass().getMethod("staticFieldOffset", Field.class).invoke(unsafe, field);
        Object base = unsafe.getClass().getMethod("staticFieldBase", Field.class).invoke(unsafe, field);
        unsafe.getClass().getMethod("putObject", Object.class, long.class, Object.class).invoke(unsafe, base, offset, value);
    }

    /** Try {@code first}, and if that decode/encode fails, fall back to {@code second}. */
    private record FirstMatchCodec<T>(Codec<T> first, Codec<T> second) implements Codec<T> {
        @Override
        public <A> com.mojang.serialization.DataResult<com.mojang.datafixers.util.Pair<T, A>> decode(
                com.mojang.serialization.DynamicOps<A> ops, A input) {
            var result = first.decode(ops, input);
            if (result.result().isPresent()) return result;
            return second.decode(ops, input);
        }

        @Override
        public <A> com.mojang.serialization.DataResult<A> encode(T input, com.mojang.serialization.DynamicOps<A> ops, A prefix) {
            var result = first.encode(input, ops, prefix);
            if (result.result().isPresent()) return result;
            return second.encode(input, ops, prefix);
        }

        @Override
        public String toString() {
            return "FirstMatch[" + first + " / " + second + "]";
        }
    }
}
