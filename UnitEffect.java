import greenfoot.Color;
/**
 * Represents a status effect applied to a unit. These effects can modify
 * unit attributes (like movement or attacks), deal damage, or provide
 * visual feedback via indicators. Extends StatusEffect with Type.UNIT.
 * @author Joshua Stevens
 */
public abstract class UnitEffect extends StatusEffect {
    
    /** Visual indicator showing the effect on the unit. */
    protected UnitEffectIndicator indicator;
    
    /**
     * Constructs a UnitEffect with a specified duration and color.
     *
     * @param duration duration in turns (-1 for permanent)
     * @param color visual color of the effect
     */
    public UnitEffect(int duration, Color color) {
        super(Type.UNIT, duration, color);  // ensure the type is set correctly
    }

    // --- Helper methods for common unit operations ---

    /**
     * Apply direct damage to the target unit.
     *
     * @param target the unit to damage
     * @param amount the amount of damage to apply
     */
    protected void applyDamage(Unit target, int amount) {
        if (target != null) target.takeDamage(amount);
    }
    
    /**
     * Shows the visual indicator for this effect on the target unit.
     * Reuses existing indicator if present.
     *
     * @param target the unit affected
     * @param world the game world containing the unit
     */ 
    protected void showIndicator(Unit target, greenfoot.World world) {
        GameWorld gw = (GameWorld) world;

        if (target == null || world == null) return;
    
        if (indicator != null) {
            indicator.setColor(getVisualColor());
            return;
        }
    
        indicator = new UnitEffectIndicator(target, getVisualColor());
        world.addObject(indicator,
            gw.gridToPixelX(target.getGridX()),
            gw.gridToPixelY(target.getGridY()));
    }

    /**
     * Removes the visual indicator when the effect expires.
     *
     * @param world the game world containing the unit
     */    
    protected void removeIndicator(greenfoot.World world) {
        if (indicator != null && world != null) {
            world.removeObject(indicator);
            indicator = null;
        }
    }
    
    /**
     * Modifies the movement range of the unit.
     *
     * @param target the unit to modify
     * @param delta change in movement range
     * @param stackable whether multiple effects can stack (ignored here)
     */
    protected void modifyMove(Unit target, int delta, boolean stackable) {
        if (target != null) target.modifyMoveRange(delta);
    }
    
    /**
     * Modifies the number of attacks per turn for the unit.
     *
     * @param target the unit to modify
     * @param delta change in attacks per turn
     * @param stackable whether multiple effects can stack (ignored here)
     */
    protected void modifyAttacks(Unit target, int delta, boolean stackable) {
        if (target != null) target.modifyAttacksPerTurn(delta);
    }


    /**
     * Modifies the attack range of the unit's current attack.
     *
     * @param target the unit to modify
     * @param delta change in attack range
     */    
    protected void modifyRange(Unit target, int delta) {
        if (target != null && target.getAttack() != null)
            target.getAttack().modifyRange(delta);
    }
    
    /**
     * Modifies the attack range of the unit's current attack.
     *
     * @param target the unit to modify
     * @param delta change in attack range
     */
    public void setIndicator(UnitEffectIndicator ind) {
        this.indicator = ind;
    }
    
    /**
     * Returns the visual indicator associated with this effect.
     *
     * @return the UnitEffectIndicator
     */
    public UnitEffectIndicator getIndicator() {
        return indicator;
    }

}
