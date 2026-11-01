package dev.keystone.api.world;

/** The six block faces. */
public enum Direction {
    /** -y */ DOWN(0, -1, 0), /** +y */ UP(0, 1, 0), /** -z */ NORTH(0, 0, -1),
    /** +z */ SOUTH(0, 0, 1), /** -x */ WEST(-1, 0, 0), /** +x */ EAST(1, 0, 0);
    private final int dx, dy, dz;
    Direction(int dx, int dy, int dz) { this.dx = dx; this.dy = dy; this.dz = dz; }
    /**
     * @return x step
     */ public int dx() { return dx; }
    /**
     * @return y step
     */ public int dy() { return dy; }
    /**
     * @return z step
     */ public int dz() { return dz; }
    /**
     * @return the opposite face
     */
    public Direction opposite() { return values()[ordinal() ^ 1]; }
}
