import java.util.*;

/**
 * Represents a reward that can be applied to a mech.
 * Each reward is a single type: stat buff, attack buff, or status effect.
 * 
 * @author Joshua Stevens
 */
public class Reward {
    
    /**
     * Types of stat bonuses available in rewards (MECH-ONLY stats)
     * These buffs directly affect the mech's ability to move and act
     */
    public enum StatType {
        HEALTH("Health", "Max health bonus"),
        ATTACKS_PER_TURN("Attacks/Turn", "Additional attacks per turn"),
        MOVE_RANGE("Movement Range", "Extra movement tiles");
        
        public final String displayName;
        public final String description;
        
        StatType(String displayName, String description) {
            this.displayName = displayName;
            this.description = description;
        }
    }
    
    /**
     * Types of attack buff parameters (affects attacks, not the mech itself)
     */
    public enum AttackBuffType {
        // Common to both Targeted and AoE
        DAMAGE("Damage", "Increase attack damage"),
        RANGE("Range", "Increase attack range"),
        CRIT_RATE("Crit Rate", "Increase critical hit chance (scales 5x)"),
        
        // Targeted Attack only
        TARGETED_RADIUS("Radius", "Increase targeted attack radius (positive)"),
        TARGETED_MIN_RANGE("Min Range", "Increase minimum range (negative buff)"),
        TARGETED_LINE_OF_SIGHT("Line of Sight", "Enable/disable line of sight"),
        
        // AoE Attack only
        AOE_WIDTH("AoE Width", "Increase AoE width");
        
        public final String displayName;
        public final String description;
        
        AttackBuffType(String displayName, String description) {
            this.displayName = displayName;
            this.description = description;
        }
    }
    
    public enum RewardType {
        STAT_BUFF,
        ATTACK_BUFF,
        STATUS_EFFECT
    }
    
    public RewardType rewardType;
    public int pointValue;  // Strength/value of the reward
    public String description;
    
    // For stat buffs
    public Map<StatType, Integer> statBonuses = new HashMap<>();
    
    // For attack buffs
    public Map<AttackBuffType, Integer> attackBufBonuses = new HashMap<>();
    
    // For status effects
    public List<StatusEffect> statusEffects = new ArrayList<>();
    
    /**
     * Creates a stat buff reward
     */
    public Reward(RewardType type, int pointValue, String description) {
        this.rewardType = type;
        this.pointValue = pointValue;
        this.description = description;
    }
    
    /**
     * Adds an attack buff bonus to this reward
     */
    public void addAttackBuffBonus(AttackBuffType type, int amount) {
        attackBufBonuses.put(type, attackBufBonuses.getOrDefault(type, 0) + amount);
    }
    
    /**
     * Checks if this reward is compatible with the given mech.
     * Returns false if the reward cannot be applied (incompatible attack buffs or status effect restrictions).
     * - Healer mechs can only accept buff status effects (not damaging ones)
     * - Non-healer mechs can only accept damaging status effects (not buff ones)
     * - Attack and stat rewards have no healer-specific restrictions
     */
    public boolean isCompatibleWith(Mech mech) {
        if (mech == null) return false;
        
        // Status effect restrictions based on mech type
        if (rewardType == RewardType.STATUS_EFFECT) {
            boolean isHealer = (mech instanceof HealerMech) || (mech instanceof AoEHealerMech);
            boolean hasBuff = containsBuffEffects();
            boolean hasDamaging = containsDamagingEffects();
            
            // Healer mechs can only accept buff effects
            if (isHealer && hasDamaging) {
                return false;
            }
            
            // Non-healer mechs can only accept damaging effects
            if (!isHealer && hasBuff) {
                return false;
            }
        }
        
        // Only attack buffs can be incompatible based on attack type
        if (rewardType != RewardType.ATTACK_BUFF) {
            return true;
        }
        
        Attack attack = mech.getAttack();
        if (attack == null) return false;
        
        // Check each buff for compatibility
        for (Reward.AttackBuffType type : attackBufBonuses.keySet()) {
            switch (type) {
                case TARGETED_RADIUS:
                case TARGETED_MIN_RANGE:
                case TARGETED_LINE_OF_SIGHT:
                    // These require TargetedAttack (Artillery)
                    if (!(attack instanceof TargetedAttack)) {
                        return false;
                    }
                    break;
                    
                case AOE_WIDTH:
                    // This requires AoEAttack (Basic)
                    if (!(attack instanceof AoEAttack)) {
                        return false;
                    }
                    break;
                    
                default:
                    // DAMAGE, RANGE, CRIT_RATE work with any attack
                    break;
            }
        }
        
        return true;
    }
    
    /**
     * Gets a user-friendly message explaining why a reward is incompatible.
     */
    public String getIncompatibilityReason(Mech mech) {
        if (mech == null) return "Invalid mech";
        
        // Check status effect compatibility based on mech type
        if (rewardType == RewardType.STATUS_EFFECT) {
            boolean isHealer = (mech instanceof HealerMech) || (mech instanceof AoEHealerMech);
            
            // Healer mechs can't use damaging effects
            if (isHealer && containsDamagingEffects()) {
                return "Healer mechs can only use support effects!";
            }
            
            // Non-healer mechs can't use buff effects
            if (!isHealer && containsBuffEffects()) {
                return "Support effects can only be applied to Healer mechs!";
            }
        }
        
        Attack attack = mech.getAttack();
        if (attack == null) return "Mech has no attack";
        
        // Check which buff is incompatible
        for (Reward.AttackBuffType type : attackBufBonuses.keySet()) {
            switch (type) {
                case TARGETED_RADIUS:
                case TARGETED_MIN_RANGE:
                case TARGETED_LINE_OF_SIGHT:
                    if (!(attack instanceof TargetedAttack)) {
                        return type.displayName + " can only be applied to Artillery mechs!";
                    }
                    break;
                    
                case AOE_WIDTH:
                    if (!(attack instanceof AoEAttack)) {
                        return type.displayName + " can only be applied to Basic mechs!";
                    }
                    break;
                    
                default:
                    break;
            }
        }
        
        return "Unknown incompatibility";
    }
    
    /**
     * Checks if this reward contains buff/healing status effects.
     * Returns true if any effect has isHeal, isBuff, or isSpeedup set to true.
     */
    private boolean containsBuffEffects() {
        for (StatusEffect effect : statusEffects) {
            if (isBuffEffect(effect)) {
                return true;
            }
        }
        return false;
    }
    
    /**
     * Checks if a status effect is a buff (beneficial) effect.
     */
    private boolean isBuffEffect(StatusEffect effect) {
        try {
            // Check DamageOverTimeEffect.isHeal
            if (effect instanceof DamageOverTimeEffect) {
                java.lang.reflect.Field field = DamageOverTimeEffect.class.getDeclaredField("isHeal");
                field.setAccessible(true);
                if (field.getBoolean(effect)) return true;
            }
            // Check DamageFloorEffect.isHeal
            if (effect instanceof DamageFloorEffect) {
                java.lang.reflect.Field field = DamageFloorEffect.class.getDeclaredField("isHeal");
                field.setAccessible(true);
                if (field.getBoolean(effect)) return true;
            }
            // Check StatDebuffEffect.isBuff
            if (effect instanceof StatDebuffEffect) {
                java.lang.reflect.Field field = StatDebuffEffect.class.getDeclaredField("isBuff");
                field.setAccessible(true);
                if (field.getBoolean(effect)) return true;
            }
            // Check SlowingTileEffect.isSpeedup
            if (effect instanceof SlowingTileEffect) {
                java.lang.reflect.Field field = SlowingTileEffect.class.getDeclaredField("isSpeedup");
                field.setAccessible(true);
                if (field.getBoolean(effect)) return true;
            }
        } catch (Exception e) {
            // Reflection failed, assume not a buff
        }
        return false;
    }
    
    /**
     * Checks if this reward contains damaging (non-buff) status effects.
     * Returns true if any effect does NOT have isHeal/isBuff/isSpeedup set to true.
     */
    private boolean containsDamagingEffects() {
        for (StatusEffect effect : statusEffects) {
            if (!isBuffEffect(effect)) {
                return true;
            }
        }
        return false;
    }
    
    /**
     * Applies this reward to a mech with GameWorld context
     */
    public void applyToMech(Mech mech, GameWorld world) {
        applyToMech(mech, (GameWorld) mech.getWorld(), true);
    }

    /**
     * Applies this reward to a mech with optional healing for max-health upgrades.
     */
    public void applyToMech(Mech mech, GameWorld world, boolean allowHealing) {
        if (mech == null) {
            //System.out.println("ERROR: Cannot apply reward to null mech!");
            return;
        }
        
        /*System.out.println("\n=== APPLYING REWARD ===");
        System.out.println("Mech: " + mech.getClass().getSimpleName());
        System.out.println("Reward Type: " + rewardType);
        System.out.println("StatBonuses size: " + statBonuses.size());
        System.out.println("AttackBuffs size: " + attackBufBonuses.size());
        System.out.println("StatusEffects size: " + statusEffects.size());*/
        
        if (rewardType == RewardType.STAT_BUFF) {
            applyStatBonuses(mech, allowHealing);
        } else if (rewardType == RewardType.ATTACK_BUFF) {
            applyAttackBuffs(mech);
        } else if (rewardType == RewardType.STATUS_EFFECT) {
            applyStatusEffects(mech, world);
        }
        
        //System.out.println("Mech Health After: " + mech.getHealth() + "/" + mech.getMaxHealth());
        //System.out.println("=== END REWARD ===\n");
    }
    
    /**
     * Legacy method for backward compatibility
     */
    public void applyToMech(Mech mech) {
        applyToMech(mech, (GameWorld) mech.getWorld());
    }
    
    private void applyStatBonuses(Mech mech, boolean allowHealing) {
        //System.out.println("Applying " + statBonuses.size() + " stat bonuses");
        for (Map.Entry<StatType, Integer> entry : statBonuses.entrySet()) {
            StatType stat = entry.getKey();
            int amount = entry.getValue();
            
            //System.out.println("  " + stat.displayName + ": +" + amount);
            switch (stat) {
                case HEALTH:
                    //System.out.println("    Before: MaxHealth=" + mech.getMaxHealth() + ", Health=" + mech.getHealth());
                    mech.setMaxHealth(mech.getMaxHealth() + amount);
                    if (allowHealing) {
                        mech.heal(amount);
                    }
                    //System.out.println("    After: MaxHealth=" + mech.getMaxHealth() + ", Health=" + mech.getHealth());
                    break;
                case ATTACKS_PER_TURN:
                    //System.out.println("    Before: AttacksPerTurn=" + mech.getAttacksPerTurn());
                    mech.addAttacksPerTurn(amount);
                    //System.out.println("    After: AttacksPerTurn=" + mech.getAttacksPerTurn());
                    break;
                case MOVE_RANGE:
                    //System.out.println("    Before: MoveRange=" + mech.getMoveRange());
                    mech.modifyMoveRange(amount);
                    //System.out.println("    After: MoveRange=" + mech.getMoveRange());
                    break;
            }
        }
    }
    
    private void applyAttackBuffs(Mech mech) {
        //System.out.println("Applying " + attackBufBonuses.size() + " attack buffs");
        Attack attack = mech.getAttack();
        if (attack == null) {
            //System.out.println("  ERROR: Mech has no attack!");
            return;
        }
        
        //System.out.println("  Attack class: " + attack.getClass().getSimpleName());
        
        for (Map.Entry<AttackBuffType, Integer> entry : attackBufBonuses.entrySet()) {
            AttackBuffType type = entry.getKey();
            int amount = entry.getValue();
            //System.out.println("  Applying: " + type.displayName + ": " + (amount > 0 ? "+" : "") + amount);
            
            // Common attack buffs (apply to all attack types)
            switch (type) {
                case DAMAGE:
                    attack.modifyDamage(amount);
                    //System.out.println("    New Damage: " + attack.getDamage());
                    break;
                case RANGE:
                    attack.modifyRange(amount);
                    //System.out.println("    New Range: " + attack.getRange());
                    break;
                case CRIT_RATE:
                    // Crit rate scales 5x more than other stats
                    mech.addCritRate(amount);
                    //System.out.println("    New Crit Rate: " + attack.getCritRate());
                    break;
                    
                // Targeted Attack only
                case TARGETED_RADIUS:
                    if (attack instanceof TargetedAttack) {
                        TargetedAttack ta = (TargetedAttack) attack;
                        ta.modifyRadius(amount);
                        //System.out.println("    New Radius: " + ta.getRadius());
                    }
                    break;
                case TARGETED_MIN_RANGE:
                    if (attack instanceof TargetedAttack) {
                        TargetedAttack ta = (TargetedAttack) attack;
                        ta.modifyMinRange(amount);
                        //System.out.println("    New Min Range: " + ta.getMinRange());
                    }
                    break;
                case TARGETED_LINE_OF_SIGHT:
                    if (attack instanceof TargetedAttack) {
                        TargetedAttack ta = (TargetedAttack) attack;
                        ta.setLineOfSight(amount > 0);
                        //System.out.println("    New Line of Sight: " + ta.getLineOfSight());
                    }
                    break;
                    
                // AoE Attack only
                case AOE_WIDTH:
                    if (attack instanceof AoEAttack) {
                        AoEAttack aa = (AoEAttack) attack;
                        aa.modifyWidth(amount);
                        //System.out.println("    New Width: " + aa.getWidth());
                    }
                    break;
            }
        }
    }
    
    private void applyStatusEffects(Mech mech, GameWorld world) {
        //System.out.println("Applying " + statusEffects.size() + " status effects to attack");
        if (world == null) {
            //System.out.println("  ERROR: GameWorld is null, cannot apply status effects!");
            return;
        }
        
        // Get the mech's attack
        Attack attack = mech.getAttack();
        if (attack == null) {
            //System.out.println("  ERROR: Mech has no attack, cannot apply status effects!");
            return;
        }
        
        // Build a map of existing effects by type
        java.util.Map<Class<?>, StatusEffect> existingEffects = new java.util.HashMap<>();
        for (StatusEffect existing : attack.getEffects()) {
            existingEffects.put(existing.getClass(), existing);
        }
        
        // Add each new effect, merging if needed
        for (StatusEffect effect : statusEffects) {
            Class<?> effectClass = effect.getClass();
            
            // For ForcedMovementEffect, set the origin to the mech
            if (effect instanceof ForcedMovementEffect) {
                setForcedMovementOrigin((ForcedMovementEffect) effect, mech);
            }
            
            if (existingEffects.containsKey(effectClass)) {
                //System.out.println("  Merging " + effect.getClass().getSimpleName() + " with existing effect");
                StatusEffect existing = existingEffects.get(effectClass);
                mergeStatusEffects(existing, effect);
            } else {
                //System.out.println("  Adding " + effect.getClass().getSimpleName() + " to attack");
                try {
                    attack.addEffect(effect);
                    existingEffects.put(effectClass, effect);
                    //System.out.println("    Successfully added to attack");
                } catch (Exception e) {
                    //System.out.println("    ERROR: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        }
    }
    
    /**
     * Sets the origin unit for a ForcedMovementEffect using reflection.
     */
    private void setForcedMovementOrigin(ForcedMovementEffect effect, Unit origin) {
        try {
            java.lang.reflect.Field originField = ForcedMovementEffect.class.getDeclaredField("origin");
            originField.setAccessible(true);
            originField.set(effect, origin);
        } catch (Exception e) {
            //System.out.println("  WARNING: Could not set ForcedMovementEffect origin: " + e.getMessage());
        }
    }
    
    /**
     * Merges a new status effect into an existing one.
     * - For integer fields: add them together
     * - For boolean fields: OR them (set to true if either is true), except ForcedMovement.isPull which swaps
     * - For double fields in SlowingTile: multiply to reduce speed (lower = slower)
     * - For duration: always increase by 1 if the effect is already active
     */
    private void mergeStatusEffects(StatusEffect existing, StatusEffect newEffect) {
        //System.out.println("    Merging into existing " + existing.getClass().getSimpleName());
        
        try {
            // Use reflection to merge all fields
            java.lang.reflect.Field[] fields = existing.getClass().getDeclaredFields();
            boolean shouldIncreaseDuration = false;
            
            for (java.lang.reflect.Field field : fields) {
                field.setAccessible(true);
                String fieldName = field.getName();
                
                try {
                    if (field.getType() == int.class) {
                        // For integers: add them
                        int existingVal = field.getInt(existing);
                        int newVal = field.getInt(newEffect);
                        int merged = existingVal + newVal;
                        field.setInt(existing, merged);
                        //System.out.println("      " + fieldName + ": " + existingVal + " + " + newVal + " = " + merged);
                    } 
                    else if (field.getType() == double.class) {
                        // For doubles in SlowingTileEffect: multiply to reduce (make slower)
                        // For other doubles: add them
                        double existingVal = field.getDouble(existing);
                        double newVal = field.getDouble(newEffect);
                        double merged;
                        
                        if (existing instanceof SlowingTileEffect) {
                            // Multiply to make slower (lower decimal = slower)
                            merged = existingVal * newVal;
                            //System.out.println("      " + fieldName + " (SlowingTile): " + existingVal + " * " + newVal + " = " + merged + " (slower)");
                        } else {
                            // For other doubles: add them
                            merged = existingVal + newVal;
                            //System.out.println("      " + fieldName + ": " + existingVal + " + " + newVal + " = " + merged);
                        }
                        field.setDouble(existing, merged);
                    }
                    else if (field.getType() == boolean.class) {
                        boolean existingVal = field.getBoolean(existing);
                        boolean newVal = field.getBoolean(newEffect);
                        
                        // Special case: ForcedMovementEffect.isPull flips when duplicates merge
                        if (existing instanceof ForcedMovementEffect && fieldName.equals("isPull")) {
                            field.setBoolean(existing, !existingVal);
                        } else {
                            // If BOTH are true, mark to increase duration
                            if (existingVal && newVal) {
                                shouldIncreaseDuration = true;
                            }
                            
                            // For other booleans: OR them (set to true if either is true)
                            boolean merged = existingVal || newVal;
                            field.setBoolean(existing, merged);
                            //System.out.println("      " + fieldName + ": " + existingVal + " OR " + newVal + " = " + merged);
                        }
                    }
                } catch (IllegalAccessException e) {
                    // Field might be private or inaccessible, skip it
                }
            }
            
            // Special handling for duration: add the new duration to the existing one (walk class hierarchy)
            // If duplicate true booleans were found, add 1 extra
            try {
                Class<?> clazz = existing.getClass();
                while (clazz != null && !clazz.equals(Object.class)) {
                    try {
                        java.lang.reflect.Field durationField = clazz.getDeclaredField("duration");
                        durationField.setAccessible(true);
                        if (durationField.getType() == int.class) {
                            int oldDuration = durationField.getInt(existing);
                            int newDuration = durationField.getInt(newEffect);
                            int merged = oldDuration + newDuration;
                            if (shouldIncreaseDuration) {
                                merged += 1;  // Add 1 for duplicate true booleans
                            }
                            durationField.setInt(existing, merged);
                            //System.out.println("      duration (merged duplicate): " + oldDuration + " + " + newDuration + (shouldIncreaseDuration ? " + 1" : "") + " = " + merged);
                        }
                        break;  // Found it, stop searching
                    } catch (NoSuchFieldException e) {
                        clazz = clazz.getSuperclass();
                    }
                }
            } catch (Exception e) {
                // Some effects might not have duration field
            }
            
            //System.out.println("    Merge complete");
        } catch (Exception e) {
            //System.out.println("    ERROR during merge: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Adds a stat bonus to this reward
     */
    public void addStatBonus(StatType stat, int amount) {
        statBonuses.put(stat, statBonuses.getOrDefault(stat, 0) + amount);
    }
    
    /**
     * Adds a status effect to this reward
     */
    public void addStatusEffect(StatusEffect effect) {
        statusEffects.add(effect);
    }
    
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(description).append(" [");
        
        if (!statBonuses.isEmpty()) {
            for (Map.Entry<StatType, Integer> entry : statBonuses.entrySet()) {
                sb.append(entry.getKey().displayName).append(" +").append(entry.getValue()).append(", ");
            }
        }
        
        if (!attackBufBonuses.isEmpty()) {
            for (Map.Entry<AttackBuffType, Integer> entry : attackBufBonuses.entrySet()) {
                sb.append(entry.getKey().displayName).append(" ");
                if (entry.getValue() > 0) sb.append("+");
                sb.append(entry.getValue()).append(", ");
            }
        }
        
        if (!statusEffects.isEmpty()) {
            sb.append(statusEffects.size()).append(" status effects");
        }
        
        sb.append("]");
        return sb.toString();
    }
}
