package net.minecraftforge.api.distmarker;

import java.lang.annotation.*;
/** Marker only: Keystone does not strip classes by side. */
@Retention(RetentionPolicy.CLASS) @Target({ElementType.TYPE, ElementType.METHOD, ElementType.FIELD, ElementType.CONSTRUCTOR, ElementType.PACKAGE})
public @interface OnlyIn { Dist value(); }
