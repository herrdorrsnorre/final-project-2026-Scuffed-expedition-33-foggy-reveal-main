import greenfoot.Color;
/**
 * A unit effect that forcibly moves a unit on the grid.
 * Can either move in a fixed direction or relative to an origin unit (push or pull).
 * @author Joshua Stevens
 */
public class ForcedMovementEffect extends UnitEffect {
    /** Fixed horizontal movement direction (used if relative=false) */
    private Integer dx;

    /** Fixed vertical movement direction (used if relative=false) */
    private Integer dy;

    /** Number of tiles to move */
    private int distance;

    /** Whether movement is relative to another unit */
    private boolean relative;

    /** If relative, whether the unit is pulled toward the origin (true) or pushed away (false) */
    private boolean isPull;

    /** Origin unit for relative movement */
    private Unit origin;

    /** Visual color (transparent in this effect) */
    private Color color;

    /**
     * Creates a ForcedMovementEffect with a fixed direction.
     *
     * @param dx horizontal movement per tile
     * @param dy vertical movement per tile
     * @param distance number of tiles to move
     */
    /*public ForcedMovementEffect(int dx, int dy, int distance) {
        super(0, new Color(0,0,0,0));
        this.dx = dx;
        this.dy = dy;
        this.distance = distance;
        this.relative = false;
    }*/
    /**
     * Creates a ForcedMovementEffect relative to an origin unit.
     * Can either pull toward or push away from the origin.
     *
     * @param origin unit relative to which movement occurs
     * @param distance number of tiles to move
     * @param isPull true = pull toward origin, false = push away
     */
    public ForcedMovementEffect(Unit origin, int distance, boolean isPull) {
        super(0, new Color(0,0,0,0));
        this.origin = origin;
        this.distance = distance;
        this.isPull = isPull;
        this.relative = true;
    }
    /**
     * Applies the forced movement immediately when the effect is applied.
     * Movement stops if the target reaches an invalid or occupied tile.
     *
     * @param target the unit to move
     * @param world the game world
     */
    @Override
    public void onApply(Unit target, GameWorld world) {
        int stepX = 0, stepY = 0;
    
        if (relative) {
            if (origin == null) return;
            int ox = origin.getGridX();
            int oy = origin.getGridY();
    
            int relX = target.getGridX() - ox;
            int relY = target.getGridY() - oy;
    
            stepX = (relX != 0) ? relX / Math.abs(relX) : 0;
            stepY = (relY != 0) ? relY / Math.abs(relY) : 0;
    
            if (isPull) {
                stepX = -stepX;
                stepY = -stepY;
            }
        } else {
            stepX = dx;
            stepY = dy;
        }
    
        for (int i = 0; i < distance; i++) {
            int nx = target.getGridX() + stepX;
            int ny = target.getGridY() + stepY;
    
            if (!world.isValidTile(nx, ny)) break;
            if (world.isTileOccupied(nx, ny)) break;
    
            target.setGridLocation(nx, ny);
        }
    }
    /**
     * Creates a copy of this ForcedMovementEffect.
     *
     * @return a new instance with the same properties
     */
    @Override
    public StatusEffect copy() {
        //if (relative) {
            return new ForcedMovementEffect(origin, distance, isPull);
        //} /*else {
            //return new ForcedMovementEffect(dx, dy, distance);
        //}
    }

    /**
     * Returns the visual color for this effect.
     * ForcedMovementEffect is invisible by design.
     *
     * @return transparent color
     */
    @Override
    public Color getVisualColor() {
        return new Color(0,0,0,0);
    }
}
