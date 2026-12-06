package dev.keystone.compat.neoforge;

/** Implemented by Ingredient through IngredientMixin: gives the shim its private {@code values} without widening access. */
public interface IngredientAccess {
    /** @return the ingredient's values (each an {@code Ingredient.Value}) */
    Object[] keystone$values();
}
