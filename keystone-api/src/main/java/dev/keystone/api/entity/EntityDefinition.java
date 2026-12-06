package dev.keystone.api.entity;

import dev.keystone.api.Identifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/**
 * Version-independent description of a custom entity. Register it with
 * {@code Registries.entities().register(path, definition)}.
 * Mobs get attributes, optional AI (including custom {@link EntityBehaviour}s), an optional spawn egg,
 * an optional {@link MobModel} and optional natural spawning (all biomes in the category, or a biome list).
 * Projectiles are non-living; they render as a thrown item and vanish when they hit.
 */
public final class EntityDefinition {
    /** Mob vs projectile. */
    public enum Kind { MOB, PROJECTILE }

    private final Kind kind;
    private final float width, height;
    private final EntityCategory category;
    private final EntityAttributes attributes;
    private final EntityAi ai;
    private final Integer eggBackground, eggHighlight;
    private final int naturalWeight, naturalMin, naturalMax;
    private final boolean fireImmune;
    private final Identifier projectileItem;
    private final Consumer<Entity> onTick;
    private final MobModel model;
    private final List<Identifier> naturalBiomes;

    private EntityDefinition(Builder b) {
        kind = b.kind; width = b.width; height = b.height; category = b.category;
        attributes = b.attributes; ai = b.ai; eggBackground = b.eggBackground; eggHighlight = b.eggHighlight;
        naturalWeight = b.naturalWeight; naturalMin = b.naturalMin; naturalMax = b.naturalMax;
        fireImmune = b.fireImmune; projectileItem = b.projectileItem; onTick = b.onTick;
        model = b.model; naturalBiomes = Collections.unmodifiableList(new ArrayList<Identifier>(b.naturalBiomes));
    }

    /** @return a mob builder (peaceful wanderer AI by default) */
    public static Builder mob() { return new Builder(Kind.MOB); }
    /** @return a projectile builder */
    public static Builder projectile() { return new Builder(Kind.PROJECTILE); }

    /** @return kind */ public Kind kind() { return kind; }
    /** @return width */ public float width() { return width; }
    /** @return height */ public float height() { return height; }
    /** @return spawn category */ public EntityCategory category() { return category; }
    /** @return attributes, or {@code null} */ public EntityAttributes attributes() { return attributes; }
    /** @return AI, or {@code null} */ public EntityAi ai() { return ai; }
    /** @return spawn-egg shell colour, or {@code null} if no egg */ public Integer eggBackground() { return eggBackground; }
    /** @return spawn-egg spots colour, or {@code null} */ public Integer eggHighlight() { return eggHighlight; }
    /** @return whether a spawn egg should be registered */ public boolean hasSpawnEgg() { return eggBackground != null && eggHighlight != null; }
    /** @return natural-spawn weight, 0 if none */ public int naturalWeight() { return naturalWeight; }
    /** @return natural-spawn group min */ public int naturalMin() { return naturalMin; }
    /** @return natural-spawn group max */ public int naturalMax() { return naturalMax; }
    /** @return whether this entity is fire-immune */ public boolean fireImmune() { return fireImmune; }
    /** @return item id used to render a projectile, or {@code null} */ public Identifier projectileItem() { return projectileItem; }
    /** @return optional per-tick callback */ public Consumer<Entity> onTick() { return onTick; }
    /**
     * The model to render this mob with, or {@code null} to use {@link MobModel#mite()}.
     * @return the model, or {@code null}
     */
    public MobModel model() { return model; }
    /**
     * Biomes this mob may naturally spawn in, or an empty list to use every biome of its category.
     * @return biome ids
     */
    public List<Identifier> naturalBiomes() { return naturalBiomes; }

    /** Builder. */
    public static final class Builder {
        private final Kind kind;
        private float width = 0.6f, height = 0.6f;
        private EntityCategory category;
        private EntityAttributes attributes;
        private EntityAi ai;
        private Integer eggBackground, eggHighlight;
        private int naturalWeight, naturalMin = 1, naturalMax = 3;
        private boolean fireImmune;
        private Identifier projectileItem;
        private Consumer<Entity> onTick;
        private MobModel model;
        private final List<Identifier> naturalBiomes = new ArrayList<Identifier>();

        private Builder(Kind kind) {
            this.kind = kind;
            this.category = kind == Kind.PROJECTILE ? EntityCategory.MISC : EntityCategory.CREATURE;
            if (kind == Kind.MOB) this.ai = EntityAi.peaceful();
        }
        /** @param w width @param h height @return this */ public Builder size(float w, float h) {
            if (w <= 0 || h <= 0) throw new IllegalArgumentException("size must be positive");
            width = w; height = h; return this;
        }
        /** @param c category @return this */ public Builder category(EntityCategory c) { if (c == null) throw new IllegalArgumentException("category"); category = c; return this; }
        /** @param a attributes @return this */ public Builder attributes(EntityAttributes a) { attributes = a; return this; }
        /** @param a AI @return this */ public Builder ai(EntityAi a) { ai = a; return this; }
        /**
         * Registers a spawn egg ({@code <path>_spawn_egg}). Colours are used on 1.20.1/1.21.1;
         * 26.x uses the item texture in {@code assets/<mod>/textures/item/}.
         * @param background shell colour @param highlight spots colour @return this
         */
        public Builder spawnEgg(int background, int highlight) { eggBackground = Integer.valueOf(background); eggHighlight = Integer.valueOf(highlight); return this; }
        /**
         * Adds this mob to every overworld biome list of its category.
         * @param weight relative weight @param minGroup min @param maxGroup max @return this
         */
        public Builder naturalSpawn(int weight, int minGroup, int maxGroup) {
            return naturalSpawn(weight, minGroup, maxGroup, new Identifier[0]);
        }
        /**
         * Adds this mob to the listed biomes only. An empty biome list means every biome of the category.
         * @param weight relative weight @param minGroup min @param maxGroup max @param biomes biome ids @return this
         */
        public Builder naturalSpawn(int weight, int minGroup, int maxGroup, Identifier... biomes) {
            if (weight <= 0 || minGroup < 1 || maxGroup < minGroup) throw new IllegalArgumentException("natural spawn");
            naturalWeight = weight; naturalMin = minGroup; naturalMax = maxGroup;
            naturalBiomes.clear();
            if (biomes != null) {
                for (int i = 0; i < biomes.length; i++) {
                    if (biomes[i] == null) throw new IllegalArgumentException("biome");
                    naturalBiomes.add(biomes[i]);
                }
            }
            return this;
        }
        /**
         * A custom model shape. When omitted, the shared mite model is used. The mob's texture is
         * still {@code assets/<modid>/textures/entity/<path>.png}.
         * @param model model @return this
         */
        public Builder model(MobModel model) { this.model = model; return this; }
        /** @return this */ public Builder fireImmune() { fireImmune = true; return this; }
        /** @param item item shown for a projectile @return this */ public Builder projectileItem(Identifier item) { projectileItem = item; return this; }
        /** @param c tick callback @return this */ public Builder onTick(Consumer<Entity> c) { onTick = c; return this; }
        /** @return an immutable definition */ public EntityDefinition build() {
            if (kind == Kind.PROJECTILE && projectileItem == null) {
                throw new IllegalStateException("a projectile needs projectileItem(...)");
            }
            return new EntityDefinition(this);
        }
    }
}
