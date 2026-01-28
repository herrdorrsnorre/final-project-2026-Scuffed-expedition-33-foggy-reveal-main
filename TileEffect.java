import greenfoot.*;
import greenfoot.Color;
/**
 * Represents a tile-based status effect in the game. These effects affect
 * specific tiles and can modify movement, block attacks, or trigger effects
 * when units step on the tile. Each tile effect can have a visual indicator
 * on the grid.
 * @author Joshua Stevens
 */
public abstract class TileEffect extends StatusEffect {
    /** X-coordinate of the tile this effect occupies. */
    protected int gridX;
    /** Y-coordinate of the tile this effect occupies. */
    protected int gridY;
    /** Visual overlay for the tile effect. */
    protected TileIndicator indicator;
    /** Visual overlay for the tile effect. */
    protected boolean justApplied = true; 
    /** Constant for infinite duration. */
    public static final int INFINITE_DURATION = -1;

    /**
     * Constructs a tile effect with a specified duration and color.
     * Duration counts collectively across all units' turns.
     *
     * @param duration duration in turns (-1 = infinite)
     * @param color visual color of the effect
     */
    public TileEffect(int duration, Color color) {
        super(Type.TILE, duration, color);
        this.gridX = -1;
        this.gridY = -1;
        this.indicator = null;
    }
    /**
     * Constructs a tile effect with infinite duration and specified color.
     *
     * @param color visual color of the effect
     */
    public TileEffect(Color color) { 
        this(INFINITE_DURATION, color);
    }
    public TileEffect(int duration, GreenfootImage image) {
        super(Type.TILE, duration, image);
    }

    
    public TileEffect(GreenfootImage image) {
        super(Type.TILE, INFINITE_DURATION, image);
    }

    public GreenfootImage getVisualImage() { return image; }
    public Color getVisualColor() { return color; }

    /** Sets the tile coordinates of this effect. */
    public void setGridPosition(int gx, int gy) { gridX = gx; gridY = gy; }
    
    /** Returns the X-coordinate of this effect. */
    public int getGridX() { return gridX; }

    /** Returns the Y-coordinate of this effect. */
    public int getGridY() { return gridY; }

    /** Returns the visual indicator for this effect, or null if none exists. */
    public TileIndicator getIndicator() { return indicator; }

    /**
     * Spawns a visual overlay on the tile when the effect is applied.
     *
     * @param world the game world
     * @param color color of the overlay
     */    
    public void onApplyVisual(GameWorld world, Color color) {
        if (world != null && indicator == null) {
            indicator = new TileIndicator(color);
            world.addObject(indicator,
                world.gridToPixelX(gridX),
                world.gridToPixelY(gridY));
        }
    }

    /**
     * Removes the visual overlay from the world when the effect expires.
     *
     * @param world the game world
     */    
    public void removeVisual(GameWorld world) {
        if (indicator != null && world != null) {
            world.removeObject(indicator);
            indicator = null;
        }
    }
    
    /**
     * Spawns the visual indicator for this effect if not already present.
     *
     * @param world the game world
     */    
    public void spawnVisual(GameWorld world) {
    if (world == null || indicator != null) return;

    if (image != null) {
        indicator = new TileIndicator(image);
    } else if (color != null) {
        indicator = new TileIndicator(color);
    } else {
        return; // nothing to display
    }

    world.addObject(indicator,
        world.gridToPixelX(gridX),
        world.gridToPixelY(gridY));
    }

    
    /**
     * Decrements the duration of the effect. Skips the first decrement after
     * application. Infinite-duration effects are not decremented.
     */
    public void decrementDuration() {
        // Skip decrement the first time this effect is processed
        if (justApplied) {
            justApplied = false;
            return;
        }
        if (duration == INFINITE_DURATION) return;
        duration--;
    }
    
    /**
     * Returns the movement cost for units on this tile.
     * Default is 1.0 (normal movement).
     *
     * @param target the unit attempting to move
     * @param gx X-coordinate of the tile
     * @param gy Y-coordinate of the tile
     * @param world the game world
     * @return movement cost multiplier
     */    
    public double getMoveCost(Unit target, int gx, int gy, GameWorld world) {
        return 1.0; // normal movement unless overridden
    }
    
    /**
     * Checks if this effect has expired.
     *
     * @return true if the effect has ended, false if infinite or active
     */
    @Override
    public boolean isExpired() { 
        if (duration == TileEffect.INFINITE_DURATION) return false;
        return duration <= 0; 
    }

    /** Determines if this effect blocks movement. Must be implemented by subclasses. */
    public abstract boolean blocksMovement(Unit target, int gx, int gy, GameWorld world);
        
    /** Determines if this effect blocks attacks. Must be implemented by subclasses. */
    public abstract boolean blocksAttack(Unit target, int gx, int gy, GameWorld world);
    /** Determines if this effect blocks attacks. Must be implemented by subclasses. */

    public abstract boolean blocksSight();
    /**
     * Called when a unit steps on the tile. Must be implemented by subclasses.
     *
     * @param target the unit stepping on the tile
     * @param gx X-coordinate of the tile
     * @param gy Y-coordinate of the tile
     * @param world the game world
     */
    public abstract void onStep(Unit target, int gx, int gy, GameWorld world);
    
}
