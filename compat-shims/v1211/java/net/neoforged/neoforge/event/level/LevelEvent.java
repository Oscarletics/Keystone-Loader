package net.neoforged.neoforge.event.level;

import net.minecraft.world.level.LevelAccessor;
import net.neoforged.bus.api.Event;
public abstract class LevelEvent extends Event {
    private final LevelAccessor level;
    protected LevelEvent(LevelAccessor l) { level = l; }
    public LevelAccessor getLevel() { return level; }
    public static class Load extends LevelEvent { public Load(LevelAccessor l) { super(l); } }
    /** Not fired by Keystone yet. */
    public static class Unload extends LevelEvent { public Unload(LevelAccessor l) { super(l); } }
    /** Not fired by Keystone yet. */
    public static class Save extends LevelEvent { public Save(LevelAccessor l) { super(l); } }
}
