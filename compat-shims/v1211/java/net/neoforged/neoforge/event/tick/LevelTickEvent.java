package net.neoforged.neoforge.event.tick;

import net.minecraft.world.level.Level;
import net.neoforged.bus.api.Event;
public abstract class LevelTickEvent extends Event {
    private final Level level;
    protected LevelTickEvent(Level l) { level = l; }
    public Level getLevel() { return level; }
    public boolean hasTime() { return true; }
    public static class Pre extends LevelTickEvent { public Pre(Level l) { super(l); } }
    public static class Post extends LevelTickEvent { public Post(Level l) { super(l); } }
}
