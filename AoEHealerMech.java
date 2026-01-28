import greenfoot.*;

/**
 * An area-of-effect support Mech that heals allies in a zone instead of targeting individuals.
 * 
 * Key differences from HealerMech:
 * - Uses AoE attack for group healing
 * - Can heal multiple allies at once
 * - Shorter range but wider effect area
 * - Can only accept buffing types of status effects
 * 
 * @author Joshua Stevens
 */
public class AoEHealerMech extends Mech {
    
    /**
     * Constructs an AoEHealerMech with default healing stats.
     * Lower health but good mobility and area healing power.
     */
    public AoEHealerMech() {
        super(5, 5, 2, "images/healMech.png"); // Lower health, moderate mobility, 1 heal per turn
        
        // Create AoE healing attack - heals all allies in the area
        AoEAttack healAttack = new AoEAttack(this, 2, 3, 2, 0, true); // isHeal = true
        // 2 healing, 3 range, 2 width (3x3 area), 5% crit (bonus healing), is heal
        
        // Add a healing floor effect that creates a healing zone
        //healAttack.addEffect(new DamageFloorEffect(2, 1, 1, 0, Color.GREEN, true)); // 2 turns, 1 heal on step, 1 heal start
        
        setAttack(healAttack);
    }
    
    /**
     * Constructs an AoEHealerMech with custom stats.
     * 
     * @param health maximum health
     * @param moveRange movement range per turn
     * @param healsPerTurn number of heals per turn
     * @param healPower base healing amount
     * @param healRange healing range
     * @param healWidth AoE width (determines area size)
     */
    public AoEHealerMech(int health, int moveRange, int healsPerTurn, int healPower, int healRange, int healWidth) {
        super(health, moveRange, healsPerTurn, "images/mech2.png");
        
        AoEAttack healAttack = new AoEAttack(this, healPower, healRange, healWidth, 10, true);
        setAttack(healAttack);
    }
    
    @Override
    public String getDisplayName() {
        return "AoE Healer";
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
