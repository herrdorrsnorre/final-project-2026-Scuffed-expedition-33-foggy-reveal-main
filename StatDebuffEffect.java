import greenfoot.Color;
import java.util.ArrayList;

/**
 * Applies a debuff to a unit's stats: movement, attacks per turn, and attack range.
 * Supports stackable and non-stackable variants.
 * @author Joshua Stevens
 */
public class StatDebuffEffect extends UnitEffect {

    /** Amount to reduce movement range */
    private int moveReduction;

    /** Amount to reduce attacks per turn */
    private int attackReduction;

    /** Amount to reduce attack range */
    private int rangeReduction;
    
    /** Amount to reduce damage */
    private int damageChange;
    
    /** If true, this effect applies buffs instead of debuffs (reverses the stat changes) */
    private boolean isBuff;

    /** Whether multiple of this effect can stack */
    private boolean stackable;

    /** Track what was actually applied to the unit for proper expiration */
    private int appliedMove = 0;
    private int appliedAttack = 0;
    private int appliedRange = 0;
    private boolean applied = false;

    /** Visual color for the effect */
    private Color color;

    /**
     * Creates a StatDebuffEffect.
     *
     * @param duration number of turns this effect lasts
     * @param moveReduction movement range reduction
     * @param attackReduction attacks per turn reduction
     * @param rangeReduction attack range reduction
     * @param damageChange damage reduction
     * @param stackable whether multiple of this effect can stack
     * @param color visual color for the effect
     * @param isBuff whether this effect applies buffs instead of debuffs
     */
    public StatDebuffEffect(int duration, int moveReduction, int attackReduction, int rangeReduction, int damageChange, boolean stackable, Color color, boolean isBuff) {
        super(duration, color);
        this.moveReduction = moveReduction;
        this.attackReduction = attackReduction;
        this.rangeReduction = rangeReduction;
        this.damageChange = damageChange;
        this.stackable = stackable;
        this.isBuff = isBuff;
    }

    /**
 * Applies the debuff (or buff) to the target unit.
 * If non-stackable, removes existing non-stackable instances of the same type first.
 */
@Override
public void onApply(Unit target, GameWorld world) {
    if (target == null) return;

    // Non-stackable: remove any existing non-stackable effect of this type
    if (!stackable) {
        for (StatusEffect eff : new ArrayList<>(target.activeEffects)) {
            if (eff instanceof StatDebuffEffect sde && !sde.stackable && sde != this) {
                sde.onExpire(target, world);
                target.removeStatusEffect(sde);
            }
        }
    }

    // Apply this effect
    if (isBuff) {
        // BUFF: apply positive values to increase stats
        target.modifyMoveRange(moveReduction);          // Apply positive to increase
        target.modifyAttacksPerTurn(attackReduction);   // Apply positive to increase
        if (target.getAttack() != null) target.getAttack().modifyRange(rangeReduction);  // Apply positive to increase
        if (damageChange != 0) {
            target.modifyFlatDamageModifier(damageChange);  // Apply positive to increase
        }
    } else {
        // DEBUFF: negate the reductions to actually reduce stats
        target.modifyMoveRange(-moveReduction);          // Negate to reduce
        target.modifyAttacksPerTurn(-attackReduction);   // Negate to reduce
        if (target.getAttack() != null) target.getAttack().modifyRange(-rangeReduction);  // Negate to reduce
        if (damageChange != 0) {
            target.modifyFlatDamageModifier(-damageChange);  // Negate to reduce
        }
    }

    appliedMove = moveReduction;
    appliedAttack = attackReduction;
    appliedRange = rangeReduction;
    applied = true;
}

@Override
public void onExpire(Unit target, GameWorld world) {
    if (target == null || !applied) return;

    if (isBuff) {
        // BUFF: use negative values to undo the positive changes
        target.modifyMoveRange(-appliedMove);
        target.modifyAttacksPerTurn(-appliedAttack);
        if (target.getAttack() != null) target.getAttack().modifyRange(-appliedRange);
        if (damageChange != 0) {
            target.modifyFlatDamageModifier(-damageChange);
        }
    } else {
        // DEBUFF: restore the stats - use positive values to undo the negation
        target.modifyMoveRange(appliedMove);
        target.modifyAttacksPerTurn(appliedAttack);
        if (target.getAttack() != null) target.getAttack().modifyRange(appliedRange);
        if (damageChange != 0) {
            target.modifyFlatDamageModifier(damageChange);
        }
    }

    appliedMove = 0;
    appliedAttack = 0;
    appliedRange = 0;
    applied = false;
}

    /**
     * Creates a copy of this effect.
     */
    @Override
    public StatusEffect copy() {
        return new StatDebuffEffect(duration, moveReduction, attackReduction, rangeReduction, damageChange, stackable, getVisualColor(), isBuff);
    }
    
    /** Returns true when this effect is treated as a buff instead of a debuff. */
    public boolean isBuff() {
        return isBuff;
    }

}
