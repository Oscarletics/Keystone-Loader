package net.minecraftforge.event.level;

import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.eventbus.api.Event;
public class LevelEvent extends Event {
    private final LevelAccessor level;
    public LevelEvent(LevelAccessor l) { level = l; }
    public LevelAccessor getLevel() { return level; }
    public static class Load extends LevelEvent { public Load(LevelAccessor l) { super(l); } }
    /** Not fired by Keystone yet. */
    public static class Unload extends LevelEvent { public Unload(LevelAccessor l) { super(l); } }
    /** Not fired by Keystone yet. */
    public static class Save extends LevelEvent { public Save(LevelAccessor l) { super(l); } }
}
