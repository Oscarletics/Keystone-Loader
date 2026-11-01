package dev.keystone.api.world;

/** Immutable integer block position. */
public final class BlockPos {
    /** The origin. */
    public static final BlockPos ORIGIN = new BlockPos(0, 0, 0);
    private final int x, y, z;
    /**
     * @param x x
     * @param y y
     * @param z z
     */
    public BlockPos(int x, int y, int z) { this.x = x; this.y = y; this.z = z; }
    /**
     * @return x
     */ public int x() { return x; }
    /**
     * @return y
     */ public int y() { return y; }
    /**
     * @return z
     */ public int z() { return z; }
    /**
     * @param dx dx
     * @param dy dy
     * @param dz dz
     * @return offset position
     */
    public BlockPos offset(int dx, int dy, int dz) { return new BlockPos(x + dx, y + dy, z + dz); }
    /**
     * @param d direction
     * @return neighbour
     */
    public BlockPos offset(Direction d) { return offset(d.dx(), d.dy(), d.dz()); }
    @Override public boolean equals(Object o) { return o instanceof BlockPos && ((BlockPos) o).x == x && ((BlockPos) o).y == y && ((BlockPos) o).z == z; }
    @Override public int hashCode() { return (x * 31 + y) * 31 + z; }
    @Override public String toString() { return "(" + x + ", " + y + ", " + z + ")"; }
}
