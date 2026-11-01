package dev.keystone.loader.transform;

/**
 * Rewrites class bytes as they load. Adapters provide implementations through
 * {@code META-INF/services/dev.keystone.loader.transform.ClassTransformer}.
 * Mixin support is one of these (see {@code dev.keystone.loader.mixin}).
 */
public interface ClassTransformer {
    /**
     * @param internalName e.g. {@code net/minecraft/server/Main}
     * @return whether {@link #transform} should be called for this class
     */
    boolean handles(String internalName);

    /**
     * @param internalName class name
     * @param bytes original bytes
     * @return new bytes (or the same array)
     */
    byte[] transform(String internalName, byte[] bytes);

    /** @return true for the last-stage transformer (Mixin), which runs after all others */
    default boolean isFinal() { return false; }
}
