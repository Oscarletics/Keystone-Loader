package net.fabricmc.api;
import java.lang.annotation.*;
/** Container for {@link EnvironmentInterface}. */
@Retention(RetentionPolicy.CLASS) @Target(ElementType.TYPE)
public @interface EnvironmentInterfaces { EnvironmentInterface[] value(); }
