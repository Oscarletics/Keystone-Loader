package net.fabricmc.api;
import java.lang.annotation.*;
/** Side-only interface implementation. */
@Retention(RetentionPolicy.CLASS) @Repeatable(EnvironmentInterfaces.class) @Target(ElementType.TYPE)
public @interface EnvironmentInterface { EnvType value(); Class<?> itf(); }
