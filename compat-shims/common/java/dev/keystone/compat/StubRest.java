package dev.keystone.compat;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a handwritten API class that implements only part of the other loader's class: at build time ApiStubs adds
 * every field and method of the reference class that this class does not declare, as a throwing stub (same as a fully
 * generated stub). Lets Keystone implement the members mods actually use without hand-writing the rest.
 */
@Retention(RetentionPolicy.CLASS)
@Target(ElementType.TYPE)
public @interface StubRest {}
