package dev.keystone.api.entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A simple box-and-pivot model a mod can attach to a custom mob, instead of the shared mite
 * shape. Texture UVs are in pixels of the entity texture
 * ({@code assets/<modid>/textures/entity/<path>.png}).
 */
public final class MobModel {
    /** How a part is animated while the mob walks or looks around. */
    public enum Swing { NONE, LEG_A, LEG_B, HEAD }

    /** One cuboid, positioned relative to the entity origin (in model pixels). */
    public static final class Part {
        private final String name;
        private final float px, py, pz;
        private final float ox, oy, oz;
        private final float w, h, d;
        private final int u, v;
        private final Swing swing;
        Part(String name, float px, float py, float pz, float ox, float oy, float oz, float w, float h, float d, int u, int v, Swing swing) {
            this.name = name; this.px = px; this.py = py; this.pz = pz;
            this.ox = ox; this.oy = oy; this.oz = oz;
            this.w = w; this.h = h; this.d = d; this.u = u; this.v = v; this.swing = swing;
        }
        /** @return part name */ public String name() { return name; }
        /** @return pivot x */ public float pivotX() { return px; }
        /** @return pivot y */ public float pivotY() { return py; }
        /** @return pivot z */ public float pivotZ() { return pz; }
        /** @return box origin x (relative to the pivot) */ public float originX() { return ox; }
        /** @return box origin y */ public float originY() { return oy; }
        /** @return box origin z */ public float originZ() { return oz; }
        /** @return box width */ public float width() { return w; }
        /** @return box height */ public float height() { return h; }
        /** @return box depth */ public float depth() { return d; }
        /** @return texture u */ public int u() { return u; }
        /** @return texture v */ public int v() { return v; }
        /** @return walk / look swing */ public Swing swing() { return swing; }
    }

    private final int textureWidth, textureHeight;
    private final List<Part> parts;

    private MobModel(int tw, int th, List<Part> parts) {
        this.textureWidth = tw; this.textureHeight = th;
        this.parts = Collections.unmodifiableList(new ArrayList<Part>(parts));
    }

    /** @return texture width in pixels */ public int textureWidth() { return textureWidth; }
    /** @return texture height in pixels */ public int textureHeight() { return textureHeight; }
    /** @return parts in declaration order */ public List<Part> parts() { return parts; }

    /**
     * The shared four-legged mite used when a mob does not set a model of its own.
     * @return the default mite model
     */
    public static MobModel mite() {
        return builder().textureSize(64, 32)
                .box("body", 0, 20, 0, -3, 0, -3, 6, 4, 6, 0, 0)
                .box("leg_fl", -2.5f, 21, -2.5f, -1, 0, -1, 2, 3, 2, 24, 0, Swing.LEG_A)
                .box("leg_fr", 2.5f, 21, -2.5f, -1, 0, -1, 2, 3, 2, 24, 0, Swing.LEG_B)
                .box("leg_bl", -2.5f, 21, 2.5f, -1, 0, -1, 2, 3, 2, 24, 0, Swing.LEG_B)
                .box("leg_br", 2.5f, 21, 2.5f, -1, 0, -1, 2, 3, 2, 24, 0, Swing.LEG_A)
                .build();
    }

    /** @return a new builder (64×32 texture) */
    public static Builder builder() { return new Builder(); }

    /** Builder. */
    public static final class Builder {
        private int tw = 64, th = 32;
        private final List<Part> parts = new ArrayList<Part>();
        private Builder() {}
        /** @param width texture width @param height texture height @return this */
        public Builder textureSize(int width, int height) {
            if (width <= 0 || height <= 0) throw new IllegalArgumentException("texture size");
            tw = width; th = height; return this;
        }
        /**
         * Adds a cuboid.
         * @param name unique part name
         * @param px pivot x @param py pivot y @param pz pivot z
         * @param ox box origin x @param oy box origin y @param oz box origin z
         * @param w width @param h height @param d depth
         * @param u texture u @param v texture v
         * @return this
         */
        public Builder box(String name, float px, float py, float pz, float ox, float oy, float oz, float w, float h, float d, int u, int v) {
            return box(name, px, py, pz, ox, oy, oz, w, h, d, u, v, Swing.NONE);
        }
        /**
         * Adds a cuboid with walk or look animation.
         * @param name unique part name
         * @param px pivot x @param py pivot y @param pz pivot z
         * @param ox box origin x @param oy box origin y @param oz box origin z
         * @param w width @param h height @param d depth
         * @param u texture u @param v texture v @param swing animation
         * @return this
         */
        public Builder box(String name, float px, float py, float pz, float ox, float oy, float oz, float w, float h, float d, int u, int v, Swing swing) {
            if (name == null || name.isEmpty()) throw new IllegalArgumentException("part name");
            if (w <= 0 || h <= 0 || d <= 0) throw new IllegalArgumentException("box size");
            parts.add(new Part(name, px, py, pz, ox, oy, oz, w, h, d, u, v, swing == null ? Swing.NONE : swing));
            return this;
        }
        /** @return an immutable model */ public MobModel build() {
            if (parts.isEmpty()) throw new IllegalStateException("a model needs at least one box");
            return new MobModel(tw, th, parts);
        }
    }
}
