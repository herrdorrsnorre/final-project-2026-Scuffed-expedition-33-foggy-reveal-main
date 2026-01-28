import greenfoot.Color;
import greenfoot.GreenfootImage;
/**
 * Represents a tile effect that modifies the movement cost for units standing on it.
 * Can slow units (higher cost) or speed them up (lower cost) based on the value and mode.
 * @author Joshua Stevens & Adam Fung 
 */
public class SlowingTileEffect extends TileEffect {
    /** Movement cost multiplier value (e.g., 2 = 2x slow or 2x fast depending on isSpeedup) */
    private int value; 
    
    /** If true, this effect speeds up units; if false, it slows them down */
    private boolean isSpeedup;
    
    /** Visual color for the tile indicator */    
    private Color color;
    
    public int getValue() {
        return value;
    }

    public boolean isSpeedup() {
        return isSpeedup;
    }
    
    /**
     * Constructs a SlowingTileEffect with a specified duration.
     *
     * @param duration number of turns the effect lasts (-1 = infinite)
     * @param value movement cost multiplier (e.g., 2 = 2x slower or 2x faster)
     * @param color visual color for the effect
     * @param isSpeedup if true, speeds up units; if false, slows them down
     */
    public SlowingTileEffect(int duration, int value, Color color, boolean isSpeedup) {
        super(duration, color);
        this.value = Math.max(1, value);
        this.isSpeedup = isSpeedup;
    }
    
    /**
     * Constructs a SlowingTileEffect with a specified duration and image.
     *
     * @param duration number of turns the effect lasts (-1 = infinite)
     * @param value movement cost multiplier (e.g., 2 = 2x slower or 2x faster)
     * @param image visual image for the effect
     * @param isSpeedup if true, speeds up units; if false, slows them down
     */
    public SlowingTileEffect(int duration, int value, GreenfootImage image, boolean isSpeedup) {
        super(duration, image);
        this.value = Math.max(1, value);
        this.isSpeedup = isSpeedup;
    }
    
    /**
     * Constructs an infinite-duration SlowingTileEffect.
     *
     * @param value movement cost multiplier (e.g., 2 = 2x slower or 2x faster)
     * @param color visual color for the effect
     * @param isSpeedup if true, speeds up units; if false, slows them down
     */
    public SlowingTileEffect(int value, Color color, boolean isSpeedup) {
        super(color);
        this.value = Math.max(1, value);
        this.isSpeedup = isSpeedup;
    }
    
    /**
     * Constructs an infinite-duration SlowingTileEffect with an image.
     *
     * @param value movement cost multiplier (e.g., 2 = 2x slower or 2x faster)
     * @param image visual image for the effect
     * @param isSpeedup if true, speeds up units; if false, slows them down
     */
    public SlowingTileEffect(int value, GreenfootImage image, boolean isSpeedup) {
        super(image);
        this.value = Math.max(1, value);
        this.isSpeedup = isSpeedup;
    }
    
    /**
     * Returns the movement cost multiplier applied to units on this tile.
     *
     * @param target the unit moving on the tile
     * @param gx grid X coordinate
     * @param gy grid Y coordinate
     * @param world the game world
     * @return the movement cost multiplier
     */
    @Override
    public double getMoveCost(Unit target, int gx, int gy, GameWorld world) {
        if (isSpeedup) {
            // Speedup: reduce cost (e.g., value=2 means 0.5x cost, which is 2x faster)
            return 1.0 / value;
        } else {
            // Slowdown: increase cost (e.g., value=2 means 2x cost)
            return (double) value;
        }
    }

    /**
     * This tile effect does not block movement.
     */
    @Override
    public boolean blocksMovement(Unit target, int gx, int gy, GameWorld world) {
        return false; // never blocks
    }

    /**
     * This tile effect does not block attacks.
     */
    @Override
    public boolean blocksAttack(Unit target, int gx, int gy, GameWorld world) {
        return false;
    }
    
    /**
     * This tile effect does not block sight.
     */
    @Override
    public boolean blocksSight() { return false; }

    /**
     * Called when a unit steps on the tile. Does nothing for this effect.
     */
    @Override
    public void onStep(Unit target, int gx, int gy, GameWorld world) {
     
    }

    /**
     * Called when the effect is applied. No special behavior for this effect.
     */
    @Override
    public void onApply(Unit target, GameWorld world) {
        // nothing special
    }
    /**
        * Creates a copy of this SlowingTileEffect with the same properties.
     *
     * @return a copy of the effect
     */
    @Override
    public StatusEffect copy() {
        if (getVisualImage() != null) {
            return new SlowingTileEffect(duration, value, new GreenfootImage(getVisualImage()), isSpeedup);
        }
        return new SlowingTileEffect(duration, value, getVisualColor(), isSpeedup);
    }
}
