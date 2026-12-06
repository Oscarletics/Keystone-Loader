package dev.keystone.api.client.render;

/** How a block's model is drawn in the world. */
public enum RenderLayer {
    /** opaque */ SOLID,
    /** fully transparent pixels cut out (leaves, glass panes) */ CUTOUT,
    /** cutout with mipmaps */ CUTOUT_MIPPED,
    /** partly transparent pixels blend (stained glass, ice) */ TRANSLUCENT
}
