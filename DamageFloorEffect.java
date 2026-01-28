import greenfoot.Color;
import greenfoot.GreenfootImage;
import java.util.HashSet;
import java.util.Set;

/**
 * Represents a tile effect that damages units stepping on it and/or
 * units starting their turn on the tile. Keeps track of which units
 * have stepped on it to prevent repeated step damage.
 * @author Joshua Stevens & Adam Fung
 */
public class DamageFloorEffect extends TileEffect {
    /** Damage dealt when a unit steps on the tile */
    private int stepDamage;
    /** Damage dealt at the start of a uainit's turn if standing on the tile */    
    private int turnStartDamage;
    /** Damage dealt at the end of a unit's turn if standing on the tile */    

    private int turnEndDamage;
    
    /** If true, this effect heals instead of dealing damage */
    private boolean isHeal;

    /** Tracks units that have already stepped on this tile to avoid repeated step damage */
    private Set<Unit> unitsThatStepped = new HashSet<>();
    /** Tracks units that were already on the tile when the effect was applied */
    
    private Set<Unit> unitsOnSpawn = new HashSet<>();
    /** Visual color for the tile indicator */

    private Color color; 
    
    public int getStepDamage() {
        return stepDamage;
    }

    public int getTurnStartDamage() {
        return turnStartDamage;
    }

    public int getTurnEndDamage() {
        return turnEndDamage;
    }

    public boolean isHeal() {
        return isHeal;
    }
    
    /**
     * Constructs a damage floor effect with a specified duration.
     *
     * @param duration duration in turns (-1 = infinite)
     * @param stepDamage damage dealt when stepping on the tile
     * @param turnStartDamage damage dealt at the start of the unit's turn
     * @param turnEndDamage damage dealt at the end of the unit's turn
     * @param color visual color for the effect
     * @param isHeal whether this effect heals instead of dealing damage
     */
    public DamageFloorEffect(int duration, int stepDamage, int turnStartDamage, int turnEndDamage, Color color, boolean isHeal) {
        super(duration, color);
        this.stepDamage = stepDamage;
        this.turnStartDamage = turnStartDamage;
        this.turnEndDamage = turnEndDamage;
        this.isHeal = isHeal;
    }
    
    /**
     * Constructs a damage floor effect with a specified duration and image.
     *
     * @param duration duration in turns (-1 = infinite)
     * @param stepDamage damage dealt when stepping on the tile
     * @param turnStartDamage damage dealt at the start of the unit's turn
     * @param turnEndDamage damage dealt at the end of the unit's turn
     * @param image visual image for the effect
     * @param isHeal whether this effect heals instead of dealing damage
     */
    public DamageFloorEffect(int duration, int stepDamage, int turnStartDamage, int turnEndDamage, GreenfootImage image, boolean isHeal) {
        super(duration, image);
        this.stepDamage = stepDamage;
        this.turnStartDamage = turnStartDamage;
        this.turnEndDamage = turnEndDamage;
        this.isHeal = isHeal;
    }
    
    /**
     * Constructs an infinite-duration damage floor effect.
     *
     * @param stepDamage damage dealt when stepping on the tile
     * @param turnStartDamage damage dealt at the start of the unit's turn
     * @param turnEndDamage damage dealt at the end of the unit's turn
     * @param color visual color for the effect
     * @param isHeal whether this effect heals instead of dealing damage
     */
    public DamageFloorEffect(int stepDamage, int turnStartDamage, int turnEndDamage, Color color, boolean isHeal) {
        super(color);
        this.stepDamage = stepDamage;
        this.turnStartDamage = turnStartDamage;
        this.turnEndDamage = turnEndDamage;
        this.isHeal = isHeal;
    }
    
    /**
     * Constructs an infinite-duration damage floor effect with an image.
     *
     * @param stepDamage damage dealt when stepping on the tile
     * @param turnStartDamage damage dealt at the start of the unit's turn
     * @param turnEndDamage damage dealt at the end of the unit's turn
     * @param image visual image for the effect
     * @param isHeal whether this effect heals instead of dealing damage
     */
    public DamageFloorEffect(int stepDamage, int turnStartDamage, int turnEndDamage, GreenfootImage image, boolean isHeal) {
        super(image);
        this.stepDamage = stepDamage;
        this.turnStartDamage = turnStartDamage;
        this.turnEndDamage = turnEndDamage;
        this.isHeal = isHeal;
    }

    /**
     * Called when the effect is applied to the world.
     * Adds itself to the world's tile effect list and
     * records any units currently standing on this tile.
     */
    @Override
    public void onApply(Unit target, GameWorld world) {
        if (world != null) {
            world.addTileEffect(this, getGridX(), getGridY());

            // Mark all units currently standing here as "on spawn"
            for (Unit u : world.getUnitsAt(getGridX(), getGridY())) {
                unitsOnSpawn.add(u);
            }
        }
    }

    /**
     * Called when a unit steps onto the tile.
     * Deals step damage only to units that were not on the tile when it spawned
     * and have not stepped on it before.
     */
    @Override
    public void onStep(Unit target, int gx, int gy, GameWorld world) {
        // Only damage if the unit was NOT on the tile when it spawned
        if (!unitsThatStepped.contains(target) && !unitsOnSpawn.contains(target)) {
            if (isHeal) {
                target.heal(stepDamage);
            } else {
                target.takeDamage(stepDamage);
            }
            unitsThatStepped.add(target);
        }
    }

    /**
     * Called at the start of a unit's turn.
     * Deals turn-start damage if the unit is on this tile.
     */
    @Override
    public void onTurnStart(Unit target, GameWorld world) {
        if (turnStartDamage > 0 &&
            target.getGridX() == getGridX() &&
            target.getGridY() == getGridY()) 
        {
            if (isHeal) {
                target.heal(turnStartDamage);
            } else {
                target.takeDamage(turnStartDamage);
            }
        }
    }
    @Override
    public void onTurnEnd(Unit target, GameWorld world) {
        if (target == null) return; // skip global calls
    
        if (turnEndDamage > 0 &&
            target.getGridX() == getGridX() &&
            target.getGridY() == getGridY()) 
        {
            if (isHeal) {
                target.heal(turnEndDamage);
            } else {
                target.takeDamage(turnEndDamage);
            }
        }
    }


     /**
     * This tile effect does not block movement.
     */
    @Override
    public boolean blocksMovement(Unit target, int gx, int gy, GameWorld world) { return false; }
    /**
     * This tile effect does not block attacks.
     */
    @Override
    public boolean blocksAttack(Unit target, int gx, int gy, GameWorld world) { return false; }
    
    @Override
    public boolean blocksSight() { return false; }

    /**
     * Creates a copy of this damage floor effect with the same properties.
     */
    @Override
    public StatusEffect copy() {
        if (getVisualImage() != null) {
            return new DamageFloorEffect(duration, stepDamage, turnStartDamage, turnEndDamage, new GreenfootImage(getVisualImage()), isHeal);
        }
        return new DamageFloorEffect(duration, stepDamage, turnStartDamage, turnEndDamage, getVisualColor(), isHeal);
    }

}
