package net.minecraftforge.fml.config;

/** A config description. */
public interface IConfigSpec {
    default boolean isEmpty() { return false; }
}
