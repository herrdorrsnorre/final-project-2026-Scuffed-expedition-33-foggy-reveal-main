import greenfoot.*;
import java.util.List;

/**
 * A support Mech that heals allies instead of damaging enemies.
 * 
 * Key differences from regular mechs:
 * - Heals instead of damages
 * - Can only accept buffing types of status effects
 * - Targets allies (other mechs) instead of enemies
 * - Uses green/healing themed visuals
 * 
 * @author Joshua Stevens
 */
public class HealerMech extends Mech {
    
    /**
     * Constructs a HealerMech with default healing stats.
     * Lower health but good mobility and healing power.
     */
    public HealerMech() {
        super(3, 5, 1, "images/healMech2.png"); // Uses existing mech2 image for visual distinction
        
        // Create healing attack - targeted for precision healing
        TargetedAttack healAttack = new TargetedAttack(this, 2, 4, 1, 0, 5, false, true); // isHeal = true
        // 2 healing, 4 range, 1 radius, 0 min range, 5% crit (bonus healing), no LoS, is heal
        
        // Add a healing over time buff
        //healAttack.addEffect(new DamageOverTimeEffect(2, 1, 1, Color.GREEN, true)); // 2 turns, 1 heal start/end
        
        setAttack(healAttack);
    }
    
    /**
     * Constructs a HealerMech with custom stats.
     * 
     * @param health maximum health
     * @param moveRange movement range per turn
     * @param healsPerTurn number of heals per turn
     * @param healPower base healing amount
     * @param healRange healing range
     */
    public HealerMech(int health, int moveRange, int healsPerTurn, int healPower, int healRange) {
        super(health, moveRange, healsPerTurn, "images/mech2.png");
        
        TargetedAttack healAttack = new TargetedAttack(this, healPower, healRange, 1, 0, 10, false, true);
        setAttack(healAttack);
    }
    
    @Override
    public String getDisplayName() {
        return "Healer Mech";
    }
    
    
    /**
     * Checks if a status effect is a buff (beneficial) effect.
     * 
     * @param effect the effect to check
     * @return true if the effect is beneficial
     */
    private boolean isBuffEffect(StatusEffect effect) {
        // Check for healing variants
        if (effect instanceof DamageOverTimeEffect) {
            return isDamageEffectHealing(effect);
        }
        if (effect instanceof DamageFloorEffect) {
            return isDamageFloorHealing(effect);
        }
        if (effect instanceof StatDebuffEffect) {
            return isStatEffectBuff(effect);
        }
        if (effect instanceof SlowingTileEffect) {
            return isSlowingEffectSpeedup(effect);
        }
        
        // Block harmful effects entirely
        if (effect instanceof ForcedMovementEffect) {
            return false;
        }
        if (effect instanceof BlockedTileEffect) {
            return false;
        }
        
        // Default: accept other effects
        return true;
    }
    
    /**
     * Uses reflection to check if a DamageOverTimeEffect is a heal.
     */
    private boolean isDamageEffectHealing(StatusEffect effect) {
        try {
            java.lang.reflect.Field field = DamageOverTimeEffect.class.getDeclaredField("isHeal");
            field.setAccessible(true);
            return field.getBoolean(effect);
        } catch (Exception e) {
            return false;
        }
    }
    
    /**
     * Uses reflection to check if a DamageFloorEffect is a heal.
     */
    private boolean isDamageFloorHealing(StatusEffect effect) {
        try {
            java.lang.reflect.Field field = DamageFloorEffect.class.getDeclaredField("isHeal");
            field.setAccessible(true);
            return field.getBoolean(effect);
        } catch (Exception e) {
            return false;
        }
    }
    
    /**
     * Uses reflection to check if a StatDebuffEffect is a buff.
     */
    private boolean isStatEffectBuff(StatusEffect effect) {
        try {
            java.lang.reflect.Field field = StatDebuffEffect.class.getDeclaredField("isBuff");
            field.setAccessible(true);
            return field.getBoolean(effect);
        } catch (Exception e) {
            return false;
        }
    }
    
    /**
     * Uses reflection to check if a SlowingTileEffect is a speedup.
     */
    private boolean isSlowingEffectSpeedup(StatusEffect effect) {
        try {
            java.lang.reflect.Field field = SlowingTileEffect.class.getDeclaredField("isSpeedup");
            field.setAccessible(true);
            return field.getBoolean(effect);
        } catch (Exception e) {
            return false;
        }
    }
}
