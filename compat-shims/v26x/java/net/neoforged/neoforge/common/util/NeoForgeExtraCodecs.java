package net.neoforged.neoforge.common.util;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.util.function.Function;

/**
 * Partial 26.x ExtraCodecs; {@code dispatchMapOrElse} is used to parse custom blockstate {@code "type"} values.
 * Remaining members are filled in as stubs.
 */
@dev.keystone.compat.StubRest
public class NeoForgeExtraCodecs {
    public NeoForgeExtraCodecs() {}

    public static <A, E, B> MapCodec<Either<E, B>> dispatchMapOrElse(
            Codec<A> typeCodec,
            Function<? super E, ? extends A> type,
            Function<? super A, ? extends MapCodec<? extends E>> codec,
            MapCodec<B> fallback) {
        return dispatchMapOrElse("type", typeCodec, type, codec, fallback);
    }

    public static <A, E, B> MapCodec<Either<E, B>> dispatchMapOrElse(
            String key,
            Codec<A> typeCodec,
            Function<? super E, ? extends A> type,
            Function<? super A, ? extends MapCodec<? extends E>> codec,
            MapCodec<B> fallback) {
        MapCodec<E> dispatch = typeCodec.dispatchMap(key, type, codec);
        return new DispatchMapOrElseCodec<>(dispatch, fallback, key);
    }
}
