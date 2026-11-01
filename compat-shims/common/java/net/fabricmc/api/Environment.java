package net.fabricmc.api;
import java.lang.annotation.*;
/** Marks side-only code; Keystone's converter strips it from the other side like Fabric does. */
@Retention(RetentionPolicy.CLASS) @Target({ElementType.TYPE, ElementType.METHOD, ElementType.FIELD, ElementType.CONSTRUCTOR, ElementType.PACKAGE})
public @interface Environment { EnvType value(); }
