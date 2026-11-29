package net.neoforged.neoforge.common.util;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import java.util.stream.Stream;

/** If {@code key} is present, decode with the dispatch codec; otherwise use the vanilla fallback. */
final class DispatchMapOrElseCodec<E, B> extends MapCodec<Either<E, B>> {
    private final MapCodec<E> dispatchCodec;
    private final MapCodec<B> fallbackCodec;
    private final String key;

    @SuppressWarnings("unchecked")
    DispatchMapOrElseCodec(MapCodec<?> dispatchCodec, MapCodec<B> fallbackCodec, String key) {
        this.dispatchCodec = (MapCodec<E>) dispatchCodec;
        this.fallbackCodec = fallbackCodec;
        this.key = key;
    }

    @Override
    public <T> Stream<T> keys(DynamicOps<T> ops) {
        return Stream.concat(dispatchCodec.keys(ops), fallbackCodec.keys(ops)).distinct();
    }

    @Override
    public <T> DataResult<Either<E, B>> decode(DynamicOps<T> ops, MapLike<T> input) {
        if (input.get(key) != null) {
            return dispatchCodec.decode(ops, input).map(Either::left);
        }
        return fallbackCodec.decode(ops, input).map(Either::right);
    }

    @Override
    public <T> RecordBuilder<T> encode(Either<E, B> value, DynamicOps<T> ops, RecordBuilder<T> prefix) {
        return value.map(
                left -> dispatchCodec.encode(left, ops, prefix),
                right -> fallbackCodec.encode(right, ops, prefix));
    }

    @Override
    public String toString() {
        return "DispatchMapOrElse[" + dispatchCodec + " / " + fallbackCodec + "]";
    }
}
