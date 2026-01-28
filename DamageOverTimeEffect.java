import greenfoot.Color;
/**
 * A unit effect that deals damage over time to a unit.
 * Can deal damage at the start of the unit's turn, at the end of the turn, or both.
 * @author Joshua Stevens
*/
public class DamageOverTimeEffect extends UnitEffect {

    /** Damage dealt at the start of the unit's turn */
    private int startTurnDamage;

    /** Damage dealt at the end of the unit's turn */
    private int endTurnDamage;
    
    /** If true, this effect heals instead of dealing damage */
    private boolean isHeal;

    /** Visual color of the effect */
    private Color color;

    /**
     * Constructs a DamageOverTimeEffect with a specified duration and damage values.
     *
     * @param duration number of turns the effect lasts (-1 = infinite)
     * @param startTurnDamage damage applied at the start of the unit's turn
     * @param endTurnDamage damage applied at the end of the unit's turn
     * @param color visual color for the effect
     * @param isHeal whether this effect heals instead of dealing damage
     */
    public DamageOverTimeEffect(int duration, int startTurnDamage, int endTurnDamage, Color color, boolean isHeal) {
        super(duration, color);
        this.startTurnDamage = startTurnDamage;
        this.endTurnDamage = endTurnDamage;
        this.isHeal = isHeal;
    }

    
    /**
     * Called at the start of the unit's turn.
     * Applies start-turn damage or healing if greater than zero.
     *
     * @param target the affected unit
     * @param world the game world
     */
    @Override
    public void onTurnStart(Unit target, GameWorld world) {
        if (startTurnDamage > 0) {
            if (isHeal) {
                target.heal(startTurnDamage);
            } else {
                applyDamage(target, startTurnDamage);
            }
        }
    }

    /**
     * Called at the end of the unit's turn.
     * Applies end-turn damage or healing if greater than zero.
     *
     * @param target the affected unit
     * @param world the game world
     */
    @Override
    public void onTurnEnd(Unit target, GameWorld world) {
        if (endTurnDamage > 0) {
            if (isHeal) {
                target.heal(endTurnDamage);
            } else {
                applyDamage(target, endTurnDamage);
            }
        }
    }

    /**
     * Called when the effect is first applied.
     * This effect does not have special logic on application.
     *
     * @param target the affected unit
     * @param world the game world
     */
    @Override
    public void onApply(Unit target, GameWorld world) {

    }

    /**
     * Creates a copy of this DamageOverTimeEffect with the same properties.
     *
     * @return a copy of the effect
     */
    @Override
    public StatusEffect copy() {
        return new DamageOverTimeEffect(duration, startTurnDamage, endTurnDamage, getVisualColor(), isHeal);
    }
    
    /** Returns true if this effect heals instead of damaging. */
    public boolean isHeal() {
        return isHeal;
    }
}
