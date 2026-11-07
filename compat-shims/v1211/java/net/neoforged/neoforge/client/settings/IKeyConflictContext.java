package net.neoforged.neoforge.client.settings;

/** When a key mapping is active, and which other mappings it can conflict with. */
public interface IKeyConflictContext {
    boolean isActive();
    boolean conflicts(IKeyConflictContext other);
}
