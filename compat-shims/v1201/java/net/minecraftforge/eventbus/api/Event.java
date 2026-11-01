package net.minecraftforge.eventbus.api;

/** Base of every Forge event. Cancelable events carry {@link Cancelable}. */
public class Event implements dev.keystone.compat.forge.EventCore.Cancel {
    private boolean canceled; private Result result = Result.DEFAULT; private EventPriority phase;
    public enum Result { DENY, DEFAULT, ALLOW }
    public Event() {}
    public boolean isCancelable() { return getClass().isAnnotationPresent(Cancelable.class) || hasAnn(getClass()); }
    private static boolean hasAnn(Class<?> c) { for (Class<?> k = c; k != null; k = k.getSuperclass()) if (k.isAnnotationPresent(Cancelable.class)) return true; return false; }
    public boolean isCanceled() { return canceled; }
    public void setCanceled(boolean c) { if (c && !isCancelable()) throw new UnsupportedOperationException("Attempted to cancel an uncancelable event " + getClass().getName()); canceled = c; }
    public boolean hasResult() { return false; }
    public Result getResult() { return result; }
    public void setResult(Result r) { result = r; }
    public EventPriority getPhase() { return phase; }
    public void setPhase(EventPriority p) { phase = p; }
    @Override public boolean keystone$isCanceled() { return canceled; }
}
