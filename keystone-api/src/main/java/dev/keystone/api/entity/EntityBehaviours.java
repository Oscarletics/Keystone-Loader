package dev.keystone.api.entity;

import java.util.function.Consumer;
import java.util.function.Predicate;

/** Factories for {@link EntityBehaviour}. */
public final class EntityBehaviours {
    private EntityBehaviours() {}

    /**
     * A goal that is always eligible and only implements {@link EntityBehaviour#tick(Entity)}.
     * @param tick tick callback @return the behaviour
     */
    public static EntityBehaviour ticking(Consumer<Entity> tick) {
        if (tick == null) throw new IllegalArgumentException("tick");
        return of(null, null, null, null, tick);
    }

    /**
     * Builds a behaviour from any combination of callbacks. A {@code null} argument uses the
     * interface default.
     * @param canStart can-start, or {@code null}
     * @param canContinue can-continue, or {@code null}
     * @param start start, or {@code null}
     * @param stop stop, or {@code null}
     * @param tick tick, or {@code null}
     * @return the behaviour
     */
    public static EntityBehaviour of(Predicate<Entity> canStart, Predicate<Entity> canContinue,
                                     Consumer<Entity> start, Consumer<Entity> stop, Consumer<Entity> tick) {
        return new EntityBehaviour() {
            @Override public boolean canStart(Entity entity) { return canStart == null || canStart.test(entity); }
            @Override public boolean canContinue(Entity entity) { return canContinue == null ? EntityBehaviour.super.canContinue(entity) : canContinue.test(entity); }
            @Override public void start(Entity entity) { if (start != null) start.accept(entity); }
            @Override public void stop(Entity entity) { if (stop != null) stop.accept(entity); }
            @Override public void tick(Entity entity) { if (tick != null) tick.accept(entity); }
        };
    }
}
