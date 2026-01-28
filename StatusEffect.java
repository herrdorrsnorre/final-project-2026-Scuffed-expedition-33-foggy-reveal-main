import greenfoot.Color;
import greenfoot.GreenfootImage;

/**
 * Represents a status effect in the game, which can affect units, tiles, or force
 * movement. Effects can have a duration, visual color, and can modify behavior
 * such as movement or attacks.
 * @author Joshua Stevens
 */
public abstract class StatusEffect {
    /**
     * Enum representing the type of effect.
     */
    public enum Type { 
        TILE, // Effect is applied to a tile
        UNIT // Effect is applied to a unit
    }
    
    /** The type of this effect (UNIT, TILE, or FORCED_MOVEMENT). */
    protected Type type;
    
    /** Duration of the effect in turns. -1 = permanent. */
    protected int duration; 
    
    /** Duration of the effect in turns. -1 = permanent. */
    protected Color color;
    protected GreenfootImage image; 

    /**
     * Constructs a new StatusEffect.
     *
     * @param type the type of the effect
     * @param duration number of turns the effect lasts (-1 for permanent)
     * @param color visual color of the effect
     */
    public StatusEffect(Type type, int duration, Color color) {
        this.type = type;
        this.duration = duration;
        this.color = color;
        this.image = null;

    }
    /**
     * Constructs a new StatusEffect.
     *
     * @param type the type of the effect
     * @param duration number of turns the effect lasts (-1 for permanent)
     * @param color visual color of the effect
     */
    
    public StatusEffect(Type type, int duration, GreenfootImage image) {
        this.type = type;
        this.duration = duration;
        this.image = image;
        this.color = null;
    }
    
    /** Returns the visual color of the effect. */
    public GreenfootImage getVisualImage() { return image; }
    public Color getVisualColor() { return color; }

    
    /** Returns the type of the effect. */
    public Type getType() { return type; }
    
    /** Returns the remaining duration of the effect. */
    public int getDuration() { return duration; }
    
    /** Sets the duration of the effect. */
    public void setDuration(int newDuration) { 
        duration = Math.max(0, newDuration);
    }
    
    /** Decrements the effect's duration by 1 turn, minimum 0. */
    public void decrementDuration() {
        duration = Math.max(0, duration - 1);
    }    
    
    /** Returns true if the effect has expired (duration ≤ 0). */
    public boolean isExpired() { return duration <= 0; }
    /**
     * Called at the start of a game phase for the target unit.
     * Can be overridden for custom behavior.
     */    
    public void onPhaseStart(Unit unit, GameWorld world) {}
    /**
     * Called at the end of a game phase for the target unit.
     * Can be overridden for custom behavior.
     */
    public void onPhaseEnd(Unit unit, GameWorld world) {}

    /**
     * Called when the effect is first applied to a unit or tile.
     * Must be implemented in concrete subclasses.
     *
     * @param target the unit affected, or null for tile effects
     * @param world the game world
     */    
    public abstract void onApply(Unit target, GameWorld world);

    /**
     * Called at the start of a turn for the target unit.
     * Can be overridden for custom behavior.
     */    
    public void onTurnStart(Unit target, GameWorld world) { }
    /**
     * Called at the end of a turn for the target unit.
     * Can be overridden for custom behavior.
     */
    public void onTurnEnd(Unit target, GameWorld world) { }

    /**
     * Called when a unit steps on a tile affected by this effect.
     * Relevant only for TILE-type effects.
     *
     * @param target the unit stepping on the tile
     * @param gx the tile's X coordinate
     * @param gy the tile's Y coordinate
     * @param world the game world
     */    
    public void onStep(Unit target, int gx, int gy, GameWorld world) { }

    /**
     * Determines if this effect blocks movement.
     *
     * @param target the unit trying to move
     * @param gx the target tile's X coordinate
     * @param gy the target tile's Y coordinate
     * @param world the game world
     * @return true if movement is blocked
     */    
    public boolean blocksMovement(Unit target, int gx, int gy, GameWorld world) { return false; }
    /**
     * Determines if this effect blocks attacks.
     *
     * @param target the unit trying to attack
     * @param gx the target tile's X coordinate
     * @param gy the target tile's Y coordinate
     * @param world the game world
     * @return true if attacks are blocked
     */
    public boolean blocksAttack(Unit target, int gx, int gy, GameWorld world) { return false; }

    /**
     * Called when the effect expires on a unit or tile.
     *
     * @param target the affected unit, or null for tile effects
     * @param world the game world
     */    
    public void onExpire(Unit target, GameWorld world) { }

    /**
     * Creates a copy of this status effect for applying to multiple targets.
     * Must be implemented in concrete subclasses.
     *
     * @return a cloned copy of this effect
     */    
    public abstract StatusEffect copy();
    
}
