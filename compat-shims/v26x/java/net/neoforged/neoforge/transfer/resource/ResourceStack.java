package net.neoforged.neoforge.transfer.resource;

/** A resource with an amount. */
public record ResourceStack<T extends Resource>(T resource, int amount) {
    public ResourceStack {
        if (resource == null) throw new NullPointerException("resource");
        if (amount < 0) throw new IllegalArgumentException("Negative amount " + amount);
    }
    public boolean isEmpty() { return amount == 0 || resource.isEmpty(); }
    @Override public String toString() { return amount + " " + resource; }
}
