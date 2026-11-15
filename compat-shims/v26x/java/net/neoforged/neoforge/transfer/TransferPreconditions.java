package net.neoforged.neoforge.transfer;

import java.util.Objects;
import net.neoforged.neoforge.transfer.resource.Resource;

/** Argument checks shared by the transfer API. */
public final class TransferPreconditions {
    private TransferPreconditions() {}
    public static void checkNonNegative(int amount) { if (amount < 0) throw new IllegalArgumentException("Amount must be non-negative: " + amount); }
    public static void checkNonEmpty(Resource resource) { Objects.requireNonNull(resource, "resource"); if (resource.isEmpty()) throw new IllegalArgumentException("Resource must not be empty"); }
    public static void checkNonEmptyNonNegative(Resource resource, int amount) { checkNonEmpty(resource); checkNonNegative(amount); }
}
