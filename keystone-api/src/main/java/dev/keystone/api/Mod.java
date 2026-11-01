package dev.keystone.api;

import java.lang.annotation.*;

/** Marks a mod entrypoint class. The value must equal the {@code id} in {@code keystone.mod.json}. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Mod {
    /**
     * @return the mod id
     */
    String value();
}
