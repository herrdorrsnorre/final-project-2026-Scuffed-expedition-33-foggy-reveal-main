import java.util.*;

/**
 * Builds random rewards based on point values and configuration.
 * Each reward is ONE type: stat buff, attack buff, or status effect.
 * 
 * @author Joshua Stevens
 */
public class RewardBuilder {
    
    private static Random rng = new Random();
    
    /**
     * Creates a random reward specifically tailored for the given mech type.
     * - Basic mechs: AoE attack buffs, stat buffs, damaging status effects
     * - Artillery mechs: Targeted attack buffs, stat buffs, damaging status effects
     * - Healer mechs: Buff/support status effects, stat buffs (no attack buffs)
     * 
     * @param pointValue the strength of the reward
     * @param config reward configuration
     * @param mech the mech to generate rewards for (determines available reward types)
     * @return a reward compatible with the given mech
     */
    public static Reward createRandomRewardForMech(int pointValue, RewardConfig config, Mech mech) {
        if (mech == null) {
            return createRandomReward(pointValue, config);
        }
        
        boolean isAoEHealer = (mech instanceof AoEHealerMech);
        boolean isTargetedHealer = (mech instanceof HealerMech) && !(mech instanceof AoEHealerMech);
        boolean isArtillery = (mech instanceof Artillery);
        boolean isBasic = (mech instanceof Basic);
        
        if (isAoEHealer) {
            return createAoEHealerReward(pointValue, config);
        } else if (isTargetedHealer) {
            return createTargetedHealerReward(pointValue, config);
        } else if (isArtillery) {
            return createArtilleryReward(pointValue, config);
        } else if (isBasic) {
            return createBasicReward(pointValue, config);
        } else {
            // Unknown mech type - use generic rewards
            return createRandomReward(pointValue, config);
        }
    }
    
    /**
     * Creates a reward specifically for AoE Healer mechs.
     * AoE attack buffs (width, range, etc), stat buffs, and buff status effects.
     */
    private static Reward createAoEHealerReward(int pointValue, RewardConfig config) {
        int typeRoll = rng.nextInt(100);
        
        if (typeRoll < 25) {
            // 25% stat buff (move range, health, heals per turn)
            return createStatBuffReward(pointValue, config);
        } else if (typeRoll < 60) {
            // 35% AoE attack buff (width, range, healing power)
            return createAoEAttackBuffReward(pointValue, config);
        } else {
            // 40% support/buff status effect
            return createBuffStatusEffectReward(pointValue, config);
        }
    }
    
    /**
     * Creates a reward specifically for Targeted Healer mechs.
     * Targeted attack buffs (radius, min range, LoS), stat buffs, and buff status effects.
     */
    private static Reward createTargetedHealerReward(int pointValue, RewardConfig config) {
        int typeRoll = rng.nextInt(100);
        
        if (typeRoll < 25) {
            // 25% stat buff (move range, health, heals per turn)
            return createStatBuffReward(pointValue, config);
        } else if (typeRoll < 60) {
            // 35% targeted attack buff (radius, range, healing power)
            return createTargetedAttackBuffReward(pointValue, config);
        } else {
            // 40% support/buff status effect
            return createBuffStatusEffectReward(pointValue, config);
        }
    }
    
    /**
     * Creates a reward specifically for Artillery mechs.
     * Targeted attack buffs, stat buffs, and damaging status effects.
     */
    private static Reward createArtilleryReward(int pointValue, RewardConfig config) {
        int typeRoll = rng.nextInt(100);
        
        if (typeRoll < 30) {
            // 30% stat buff
            return createStatBuffReward(pointValue, config);
        } else if (typeRoll < 70) {
            // 40% targeted attack buff
            return createTargetedAttackBuffReward(pointValue, config);
        } else {
            // 30% damaging status effect
            return createStatusEffectReward(pointValue, config);
        }
    }
    
    /**
     * Creates a reward specifically for Basic mechs.
     * AoE attack buffs, stat buffs, and damaging status effects.
     */
    private static Reward createBasicReward(int pointValue, RewardConfig config) {
        int typeRoll = rng.nextInt(100);
        
        if (typeRoll < 30) {
            // 30% stat buff
            return createStatBuffReward(pointValue, config);
        } else if (typeRoll < 70) {
            // 40% AoE attack buff
            return createAoEAttackBuffReward(pointValue, config);
        } else {
            // 30% damaging status effect
            return createStatusEffectReward(pointValue, config);
        }
    }
    
    /**
     * Creates an attack buff reward specifically for Artillery (targeted attack).
     * Only includes TARGETED-specific buffs plus common attack buffs.
     */
    private static Reward createTargetedAttackBuffReward(int pointValue, RewardConfig config) {
        Reward reward = new Reward(Reward.RewardType.ATTACK_BUFF, pointValue, "Targeted Attack Buff");
        
        if (pointValue <= 3) {
            int choice = rng.nextInt(4);
            switch(choice) {
                case 0:
                    reward.addAttackBuffBonus(Reward.AttackBuffType.DAMAGE, 1);
                    break;
                case 1:
                    reward.addAttackBuffBonus(Reward.AttackBuffType.RANGE, 1);
                    break;
                case 2:
                    reward.addAttackBuffBonus(Reward.AttackBuffType.CRIT_RATE, 5);
                    break;
                case 3:
                    reward.addAttackBuffBonus(Reward.AttackBuffType.TARGETED_RADIUS, 1);
                    break;
            }
        } else {
            // Allocate points to various buffs
            int damagePoints = (int)(pointValue * 0.3);
            int rangePoints = (int)(pointValue * 0.25);
            int critPoints = (int)(pointValue * 0.15);
            int targetedPoints = pointValue - damagePoints - rangePoints - critPoints;
            
            if (damagePoints > 0) {
                reward.addAttackBuffBonus(Reward.AttackBuffType.DAMAGE, Math.max(1, damagePoints));
            }
            if (rangePoints > 0) {
                reward.addAttackBuffBonus(Reward.AttackBuffType.RANGE, Math.max(1, rangePoints));
            }
            if (critPoints > 0) {
                reward.addAttackBuffBonus(Reward.AttackBuffType.CRIT_RATE, Math.max(1, critPoints * 5));
            }
            if (targetedPoints > 0) {
                // Targeted-specific buffs
                createTargetedAttackBuff(reward, targetedPoints);
            }
        }
        
        updateDescription(reward);
        return reward;
    }
    
    /**
     * Creates an attack buff reward specifically for Basic mechs (AoE attack).
     * Only includes AOE-specific buffs plus common attack buffs.
     */
    private static Reward createAoEAttackBuffReward(int pointValue, RewardConfig config) {
        Reward reward = new Reward(Reward.RewardType.ATTACK_BUFF, pointValue, "AoE Attack Buff");
        
        if (pointValue <= 3) {
            int choice = rng.nextInt(4);
            switch(choice) {
                case 0:
                    reward.addAttackBuffBonus(Reward.AttackBuffType.DAMAGE, 1);
                    break;
                case 1:
                    reward.addAttackBuffBonus(Reward.AttackBuffType.RANGE, 1);
                    break;
                case 2:
                    reward.addAttackBuffBonus(Reward.AttackBuffType.CRIT_RATE, 5);
                    break;
                case 3:
                    reward.addAttackBuffBonus(Reward.AttackBuffType.AOE_WIDTH, 1);
                    break;
            }
        } else {
            // Allocate points to various buffs
            int damagePoints = (int)(pointValue * 0.3);
            int rangePoints = (int)(pointValue * 0.25);
            int critPoints = (int)(pointValue * 0.15);
            int aoePoints = pointValue - damagePoints - rangePoints - critPoints;
            
            if (damagePoints > 0) {
                reward.addAttackBuffBonus(Reward.AttackBuffType.DAMAGE, Math.max(1, damagePoints));
            }
            if (rangePoints > 0) {
                reward.addAttackBuffBonus(Reward.AttackBuffType.RANGE, Math.max(1, rangePoints));
            }
            if (critPoints > 0) {
                reward.addAttackBuffBonus(Reward.AttackBuffType.CRIT_RATE, Math.max(1, critPoints * 5));
            }
            if (aoePoints > 0) {
                // AoE-specific buffs
                createAoEAttackBuff(reward, aoePoints);
            }
        }
        
        updateDescription(reward);
        return reward;
    }
    
    /**
     * Creates a random reward with the given point value
     */
    public static Reward createRandomReward(int pointValue, RewardConfig config) {
        // Decide reward type with equal weighting (now 4 types)
        int typeRoll = rng.nextInt(400);  // 0-399
        
        if (typeRoll < 100) {
            return createStatBuffReward(pointValue, config);
        } else if (typeRoll < 200) {
            return createAttackBuffReward(pointValue, config);
        } else if (typeRoll < 300) {
            return createStatusEffectReward(pointValue, config);
        } else {
            return createBuffStatusEffectReward(pointValue, config);
        }
    }
    
    /**
     * Creates a support/buff status effect reward.
     * All effects have their buff/heal flags set to true.
     * Excludes BlockedTileEffect and ForcedMovementEffect.
     */
    public static Reward createBuffStatusEffectReward(int pointValue, RewardConfig config) {
        Reward reward = new Reward(Reward.RewardType.STATUS_EFFECT, pointValue, "Support Effect");
        
        int remainingPoints = pointValue;
        int maxAttempts = 5;
        int attempts = 0;
        
        while (remainingPoints > 0 && attempts < maxAttempts) {
            attempts++;
            StatusEffect effect = createRandomBuffEffect(Math.max(1, remainingPoints / 2));
            
            if (effect != null) {
                reward.addStatusEffect(effect);
                remainingPoints -= 5;
            }
        }
        
        // Ensure at least one buff effect
        if (reward.statusEffects.isEmpty()) {
            StatusEffect effect = createStatBuffEffect(pointValue);
            if (effect != null) {
                reward.addStatusEffect(effect);
            }
        }
        
        updateBuffDescription(reward);
        return reward;
    }
    
    /**
     * Creates a random buff/support effect (healing/buffing variants only).
     * No BlockedTileEffect or ForcedMovementEffect.
     */
    private static StatusEffect createRandomBuffEffect(int pointBudget) {
        // Only buff-capable effects: StatBuff, HealOverTime, HealFloor, SpeedBoost
        int effectType = rng.nextInt(4);
        
        switch (effectType) {
            case 0:
                return createStatBuffEffect(pointBudget);
            case 1:
                return createHealOverTimeEffect(pointBudget);
            case 2:
                return createHealFloorEffect(pointBudget);
            case 3:
                return createSpeedBoostEffect(pointBudget);
            default:
                return createStatBuffEffect(pointBudget);
        }
    }
    
    /**
     * Creates a stat BUFF effect (isBuff = true) that increases stats.
     */
    private static StatusEffect createStatBuffEffect(int pointBudget) {
        int duration = 1 + Math.min(4, pointBudget / 2);
        int moveBonus = rng.nextInt(2) + 1;
        int attackBonus = rng.nextInt(2);
        int rangeBonus = rng.nextInt(2);
        int damageBonus = rng.nextInt(3);
        boolean stackable = rng.nextDouble() < 0.5;
        
        // isBuff = true makes this increase stats instead of decrease
        StatDebuffConfig config = new StatDebuffConfig(duration, moveBonus, attackBonus, 
                                                        rangeBonus, damageBonus, stackable, true);
        return config.create(null);
    }
    
    /**
     * Creates a healing over time effect (isHeal = true).
     */
    private static StatusEffect createHealOverTimeEffect(int pointBudget) {
        int duration = 1 + Math.min(3, pointBudget / 3);
        int startHeal = Math.max(1, pointBudget / 4);
        int endHeal = Math.max(1, pointBudget / 4);
        
        // isHeal = true makes this heal instead of damage
        DamageOverTimeConfig config = new DamageOverTimeConfig(duration, startHeal, endHeal, true);
        return config.create(null);
    }
    
    /**
     * Creates a healing floor effect (isHeal = true).
     */
    private static StatusEffect createHealFloorEffect(int pointBudget) {
        int duration = 1 + Math.min(3, pointBudget / 3);
        int stepHeal = Math.max(1, pointBudget / 5);
        int turnStartHeal = Math.max(0, (pointBudget - stepHeal * 3) / 4);
        int turnEndHeal = Math.max(0, (pointBudget - stepHeal * 3 - turnStartHeal * 2) / 2);
        
        // isHeal = true makes this heal instead of damage
        DamageFloorConfig config = new DamageFloorConfig(duration, stepHeal, turnStartHeal, turnEndHeal, true);
        return config.create(null);
    }
    
    /**
     * Creates a speed boost effect (isSpeedup = true).
     */
    private static StatusEffect createSpeedBoostEffect(int pointBudget) {
        int duration = 1 + Math.min(3, pointBudget / 4);
        int value = 2; // 2x speed (costs less movement to cross)
        
        // isSpeedup = true makes this speed up instead of slow down
        SlowingTileConfig config = new SlowingTileConfig(duration, value, true);
        return config.create(null);
    }
    
    /**
     * Updates description for buff rewards.
     */
    private static void updateBuffDescription(Reward reward) {
        StringBuilder desc = new StringBuilder("Support: ");
        if (reward.statusEffects.isEmpty()) {
            desc.append("No Effects");
        } else {
            for (int i = 0; i < reward.statusEffects.size(); i++) {
                if (i > 0) desc.append(", ");
                StatusEffect effect = reward.statusEffects.get(i);
                String effectName = effect.getClass().getSimpleName()
                    .replace("Effect", "")
                    .replace("Debuff", "Buff")
                    .replace("DamageOverTime", "HealOverTime")
                    .replace("DamageFloor", "HealFloor")
                    .replace("SlowingTile", "SpeedBoost");
                desc.append(effectName);
            }
        }
        reward.description = desc.toString();
    }
    
    /**
     * Creates a stat buff reward with various stat types
     * STAT BUFFS only affect the mech itself: health, attacks per turn, movement range
     */
    private static Reward createStatBuffReward(int pointValue, RewardConfig config) {
        Reward reward = new Reward(Reward.RewardType.STAT_BUFF, pointValue, "Stat Boost");
        
        // Collect available stats (MECH-ONLY stats)
        List<Reward.StatType> availableStats = new ArrayList<>();
        availableStats.add(Reward.StatType.HEALTH);
        availableStats.add(Reward.StatType.ATTACKS_PER_TURN);
        availableStats.add(Reward.StatType.MOVE_RANGE);
        
        // Distribute point value among 1-2 stats
        int statCount = Math.min(2, Math.max(1, rng.nextInt(2) + 1));
        Collections.shuffle(availableStats, rng);

        int remainingPoints = pointValue;
        for (int i = 0; i < statCount && i < availableStats.size(); i++) {
            Reward.StatType stat = availableStats.get(i);
            int bonus;

            if (i < statCount - 1) {
                bonus = remainingPoints / (statCount - i);
            } else {
                bonus = remainingPoints;
            }

            // Adjust bonus by stat type
            bonus = adjustBonusForStat(bonus, stat);
            bonus = Math.max(1, Math.min(100, bonus)); // Cap to 100
            reward.addStatBonus(stat, bonus);
            remainingPoints -= bonus;
        }
        
        updateDescription(reward);
        return reward;
    }
    
    /**
     * Creates an attack buff reward with damage, range, crit rate, and type-specific parameters
     * ATTACK BUFFS only affect attack parameters, not the mech itself
     */
    private static Reward createAttackBuffReward(int pointValue, RewardConfig config) {
        //System.out.println("Creating ATTACK BUFF with " + pointValue + " points");
        Reward reward = new Reward(Reward.RewardType.ATTACK_BUFF, pointValue, "Attack Buff");
        
        // For small point values, just pick one buff
        if (pointValue <= 3) {
            // Small reward: pick ONE buff type randomly
            int choice = rng.nextInt(3);
            switch(choice) {
                case 0:
                    reward.addAttackBuffBonus(Reward.AttackBuffType.DAMAGE, 1);
                    //System.out.println("  Added DAMAGE: 1");
                    break;
                case 1:
                    reward.addAttackBuffBonus(Reward.AttackBuffType.RANGE, 1);
                    //System.out.println("  Added RANGE: 1");
                    break;
                case 2:
                    // Crit rate should scale 5x higher than damage/range
                    reward.addAttackBuffBonus(Reward.AttackBuffType.CRIT_RATE, 5);
                    //System.out.println("  Added CRIT_RATE: 5");
                    break;
            }
        } else {
            // Larger rewards: allocate proportionally
            // Attack buffs get 1.3x boost to compete with other perk types
            int damagePoints = (int)(pointValue * 35 / 100 * 1.3);
            int rangePoints = (int)(pointValue * 35 / 100 * 1.3);
            int critPoints = pointValue * 15 / 100;
            int typeSpecificPoints = pointValue - (int)(damagePoints / 1.3) - (int)(rangePoints / 1.3) - critPoints;
            
            //System.out.println("  Damage: " + damagePoints + ", Range: " + rangePoints + ", Crit: " + critPoints + ", TypeSpecific: " + typeSpecificPoints);
            
            // Add common attack buffs (scaled up by 1.3x, capped to 100)
            if (damagePoints > 0) {
                int damageBonus = Math.max(1, Math.min(100, damagePoints / 1));
                reward.addAttackBuffBonus(Reward.AttackBuffType.DAMAGE, damageBonus);
            }

            if (rangePoints > 0) {
                int rangeBonus = Math.max(1, Math.min(100, rangePoints / 1));
                reward.addAttackBuffBonus(Reward.AttackBuffType.RANGE, rangeBonus);
            }

            if (critPoints > 0) {
                int critBonus = Math.max(1, Math.min(100, critPoints * 5));
                reward.addAttackBuffBonus(Reward.AttackBuffType.CRIT_RATE, critBonus);
            }
            
            // Decide between targeted and AOE for type-specific bonuses
            if (typeSpecificPoints > 0) {
                boolean isTargeted = rng.nextBoolean();
                //System.out.println("  Type-specific: " + (isTargeted ? "TARGETED" : "AOE"));
                
                if (isTargeted) {
                    createTargetedAttackBuff(reward, typeSpecificPoints);
                } else {
                    createAoEAttackBuff(reward, typeSpecificPoints);
                }
            }
        }
        
        //System.out.println("  Final size: " + reward.attackBufBonuses.size() + " buffs");
        updateDescription(reward);
        return reward;
    }
    
    /**
     * Creates targeted attack buff type-specific parameters
     * Radius is positive (scales less), min range and line of sight are negative tradeoffs
     */
    private static void createTargetedAttackBuff(Reward reward, int pointValue) {
        if (pointValue <= 0) return;
        
        // Allocate among radius, min range, and line of sight
        int radiusPoints = pointValue / 2;
        int minRangePoints = pointValue / 4;
        int losPoints = pointValue / 4;
        
        // Radius increases hit area (positive, scales less, capped to 6)
        if (radiusPoints > 0) {
            int radiusBonus = Math.max(1, Math.min(6, radiusPoints / 3));
            reward.addAttackBuffBonus(Reward.AttackBuffType.TARGETED_RADIUS, radiusBonus);
        }
        
        // Min range is a negative buff/tradeoff
        if (minRangePoints > 0 && rng.nextDouble() < 0.4) {
            int minRangeIncrease = Math.max(1, minRangePoints / 2);
            reward.addAttackBuffBonus(Reward.AttackBuffType.TARGETED_MIN_RANGE, minRangeIncrease);
        }
        
        // Line of sight enable/disable
        if (losPoints > 0 && rng.nextDouble() < 0.3) {
            reward.addAttackBuffBonus(Reward.AttackBuffType.TARGETED_LINE_OF_SIGHT, 1);
        }
    }
    
    /**
     * Creates AOE attack buff type-specific parameters
     * Width increases the AoE radius
     */
    private static void createAoEAttackBuff(Reward reward, int pointValue) {
        if (pointValue <= 0) return;
        
        // Most points go to width since it's the main AoE-specific parameter, capped to 6
        if (pointValue > 0) {
            int widthBonus = Math.max(1, Math.min(6, pointValue / 2));
            reward.addAttackBuffBonus(Reward.AttackBuffType.AOE_WIDTH, widthBonus);
        }
    }
    
    /**
     * Creates a status effect reward - only ONE effect per reward
     */
    private static Reward createStatusEffectReward(int pointValue, RewardConfig config) {
        Reward reward = new Reward(Reward.RewardType.STATUS_EFFECT, pointValue, "Status Effect Reward");
        
        // Use a map to ensure we only create ONE effect per type
        // If the same type is rolled multiple times, we merge them like EnemyBuilder does
        java.util.Map<Class<?>, StatusEffect> effectsMap = new java.util.LinkedHashMap<>();
        
        // Try to build effects, respecting the point budget
        // Each effect type can appear multiple times and will be merged
        int remainingPoints = pointValue;
        int maxAttempts = 10;
        int attempts = 0;
        
        while (remainingPoints > 0 && attempts < maxAttempts) {
            StatusEffect effect = createRandomEffect(Math.max(1, remainingPoints / 3));
            
            if (effect != null && !hasOnlyDuration(effect) && !blockedTileHasNoTrueBooleans(effect)) {
                Class<?> effectType = effect.getClass();
                
                if (effectsMap.containsKey(effectType)) {
                    // Effect type already exists - merge them
                    StatusEffect existing = effectsMap.get(effectType);
                    mergeEffectsForReward(existing, effect);
                } else {
                    // New effect type
                    effectsMap.put(effectType, effect);
                }
                
                remainingPoints -= 3;  // Rough estimate of points spent
            }
            attempts++;
        }
        
        // Add the merged effects to the reward
        for (StatusEffect effect : effectsMap.values()) {
            reward.addStatusEffect(effect);
        }
        
        // Fallback: if no effects were created, create at least one
        if (reward.statusEffects.isEmpty()) {
            StatusEffect effect = createStatDebuffEffect(pointValue);
            if (effect != null) {
                reward.addStatusEffect(effect);
            }
        }
        
        updateDescription(reward);
        return reward;
    }
    
    /**
     * Merges two status effects for reward generation (similar to EnemyBuilder).
     * Follows the same rules as Reward.mergeStatusEffects()
     */
    private static void mergeEffectsForReward(StatusEffect existing, StatusEffect newEffect) {
        try {
            java.lang.reflect.Field[] fields = existing.getClass().getDeclaredFields();
            boolean shouldIncreaseDuration = false;
            
            for (java.lang.reflect.Field field : fields) {
                field.setAccessible(true);
                String fieldName = field.getName();
                
                try {
                    if (field.getType() == int.class) {
                        int existingVal = field.getInt(existing);
                        int newVal = field.getInt(newEffect);
                        field.setInt(existing, existingVal + newVal);
                    } 
                    else if (field.getType() == double.class) {
                        double existingVal = field.getDouble(existing);
                        double newVal = field.getDouble(newEffect);
                        double merged;
                        
                        if (existing instanceof SlowingTileEffect) {
                            merged = existingVal * newVal;
                        } else {
                            merged = existingVal + newVal;
                        }
                        field.setDouble(existing, merged);
                    }
                    else if (field.getType() == boolean.class) {
                        boolean existingVal = field.getBoolean(existing);
                        boolean newVal = field.getBoolean(newEffect);
                        
                        if (existing instanceof ForcedMovementEffect && fieldName.equals("isPull")) {
                            // For ForcedMovementEffect.isPull: flip when duplicates merge
                            field.setBoolean(existing, !existingVal);
                        } else {
                            // If BOTH are true, mark to increase duration
                            if (existingVal && newVal) {
                                shouldIncreaseDuration = true;
                            }
                            
                            // For other booleans: OR them (set to true if either is true)
                            field.setBoolean(existing, existingVal || newVal);
                        }
                    }
                } catch (IllegalAccessException e) {
                    // Skip inaccessible fields
                }
            }
            
            // Add durations when merging (walk class hierarchy to find it)
            // If duplicate true booleans were found, add 1 extra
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
                    }
                    break;  // Found it, stop searching
                } catch (NoSuchFieldException e) {
                    clazz = clazz.getSuperclass();
                }
            }
        } catch (Exception e) {
            // Silent fail
        }
    }
    
    /**
     * Checks if a BlockedTileEffect has no true booleans (all blocking flags false)
     */
    private static boolean blockedTileHasNoTrueBooleans(StatusEffect effect) {
        if (!(effect instanceof BlockedTileEffect)) {
            return false;  // Only applies to BlockedTileEffect
        }
        
        try {
            java.lang.reflect.Field blocksMovementField = BlockedTileEffect.class.getDeclaredField("blocksMovement");
            java.lang.reflect.Field blocksAttackField = BlockedTileEffect.class.getDeclaredField("blocksAttack");
            java.lang.reflect.Field blocksSightField = BlockedTileEffect.class.getDeclaredField("blocksSight");
            
            blocksMovementField.setAccessible(true);
            blocksAttackField.setAccessible(true);
            blocksSightField.setAccessible(true);
            
            boolean blocksMovement = blocksMovementField.getBoolean(effect);
            boolean blocksAttack = blocksAttackField.getBoolean(effect);
            boolean blocksSight = blocksSightField.getBoolean(effect);
            
            // If all are false, this effect is meaningless
            return !blocksMovement && !blocksAttack && !blocksSight;
        } catch (Exception e) {
            return false;  // If reflection fails, assume it's valid
        }
    }

    /**
     * Checks if an effect only has duration and no other meaningful parameters
     */
    private static boolean hasOnlyDuration(StatusEffect effect) {
        try {
            Class<?> clazz = effect.getClass();
            while (clazz != null && !clazz.equals(StatusEffect.class)) {
                for (java.lang.reflect.Field field : clazz.getDeclaredFields()) {
                    field.setAccessible(true);
                    String fieldName = field.getName();
                    Object value = field.get(effect);
                    
                    // Skip internal/visual fields
                    if (fieldName.equals("indicator") || fieldName.equals("color") || 
                        fieldName.equals("duration") || fieldName.equals("type") ||
                        fieldName.equals("image") || fieldName.equals("justApplied") ||
                        fieldName.equals("applied") || fieldName.equals("appliedMove") ||
                        fieldName.equals("appliedAttack") || fieldName.equals("appliedRange")) {
                        continue;
                    }
                    
                    // If we find any non-null, non-false value, it has parameters
                    if (value != null) {
                        if (value instanceof Boolean && !(Boolean) value) continue;
                        if (value instanceof Integer && (Integer) value == 0) continue;
                        if (value instanceof Double && (Double) value == 0.0) continue;
                        return false;  // Has a meaningful parameter
                    }
                }
                clazz = clazz.getSuperclass();
            }
        } catch (Exception e) {
            return false;  // If reflection fails, assume it has parameters
        }
        return true;  // Only duration found
    }
    
    /**
     * Creates a random status effect based on point budget
     */
    private static StatusEffect createRandomEffect(int pointBudget) {
        // Available effect types with weighted selection
        int[] effectWeights = {12, 10, 9, 7, 7, 7};  // 6 effect types
        int totalWeight = 0;
        for (int w : effectWeights) totalWeight += w;
        
        int effectType = rng.nextInt(totalWeight);
        int sum = 0;
        
        // ForcedMovement (12 weight)
        sum += effectWeights[0];
        if (effectType < sum) {
            return createForcedMovementEffect(pointBudget);
        }
        
        // BlockedTile (10 weight)
        sum += effectWeights[1];
        if (effectType < sum) {
            return createBlockedTileEffect(pointBudget);
        }
        
        // StatDebuff (9 weight)
        sum += effectWeights[2];
        if (effectType < sum) {
            return createStatDebuffEffect(pointBudget);
        }
        
        // DamageOverTime (7 weight)
        sum += effectWeights[3];
        if (effectType < sum) {
            return createDamageOverTimeEffect(pointBudget);
        }
        
        // DamageFloor (7 weight)
        sum += effectWeights[4];
        if (effectType < sum) {
            return createDamageFloorEffect(pointBudget);
        }
        
        // SlowingTile (7 weight)
        sum += effectWeights[5];
        if (effectType < sum) {
            return createSlowingTileEffect(pointBudget);
        }
        
        // Default fallback to ForcedMovement
        return createForcedMovementEffect(pointBudget);
    }
    
    /**
     * Creates a ForcedMovement effect within point budget
     */
    private static StatusEffect createForcedMovementEffect(int pointBudget) {
        // Base cost is 3, can spend remaining points on distance
        // Push: 2 pts per tile, Pull: 3 pts per tile
        boolean isPull = rng.nextDouble() < 0.3;  // 30% chance of pull
        int costPerTile = isPull ? 3 : 2;
        int distance = Math.min(5, Math.max(1, pointBudget / costPerTile));
        
        ForcedMovementConfig config = new ForcedMovementConfig(distance, isPull);
        return config.create(null);
    }
    
    /**
     * Creates a BlockedTile effect within point budget
     */
    private static StatusEffect createBlockedTileEffect(int pointBudget) {
        // Base cost 1, +4 for movement, +3 for attack, +4 for sight, +1 per turn
        int duration = 1 + Math.min(3, pointBudget / 2);  // 1-4 turns
        
        // Allocate remaining points to blocking types
        int blockingPoints = pointBudget - (duration * 1);
        boolean blocksMovement = blockingPoints >= 4 && rng.nextDouble() < 0.7;
        blockingPoints -= (blocksMovement ? 4 : 0);
        
        boolean blocksAttack = blockingPoints >= 3 && rng.nextDouble() < 0.6;
        blockingPoints -= (blocksAttack ? 3 : 0);
        
        boolean blocksSight = blockingPoints >= 4 && rng.nextDouble() < 0.5;
        
        BlockedTileConfig config = new BlockedTileConfig(duration, blocksMovement, blocksAttack, blocksSight);
        return config.create(null);
    }
    
    /**
     * Creates a StatDebuff effect within point budget
     */
    private static StatusEffect createStatDebuffEffect(int pointBudget) {
        // Base cost 2, then allocate to: move (-3), attack (-4), range (-2), damage (-2)
        // Each turn costs 1, stackable costs 3, non-stackable -1
        int duration = 1 + Math.min(4, pointBudget / 2);  // 1-5 turns
        int debuffPoints = pointBudget - (duration * 1);
        
        int moveReduction = 0;
        int attackReduction = 0;
        int rangeReduction = 0;
        int damageReduction = 0;
        
        // Prioritize different debuffs randomly
        List<String> debuffTypes = new ArrayList<>();
        debuffTypes.add("move");
        debuffTypes.add("attack");
        debuffTypes.add("range");
        debuffTypes.add("damage");
        Collections.shuffle(debuffTypes, rng);
        
        for (String type : debuffTypes) {
            if (debuffPoints <= 0) break;
            switch (type) {
                case "move":
                    if (debuffPoints >= 3) {
                        moveReduction = 1 + Math.min(2, debuffPoints / 3);
                        debuffPoints -= moveReduction * 3;
                    }
                    break;
                case "attack":
                    if (debuffPoints >= 4) {
                        attackReduction = 1 + Math.min(2, debuffPoints / 4);
                        debuffPoints -= attackReduction * 4;
                    }
                    break;
                case "range":
                    if (debuffPoints >= 2) {
                        rangeReduction = 1 + Math.min(2, debuffPoints / 2);
                        debuffPoints -= rangeReduction * 2;
                    }
                    break;
                case "damage":
                    if (debuffPoints >= 2) {
                        damageReduction = 1 + Math.min(2, debuffPoints / 2);
                        debuffPoints -= damageReduction * 2;
                    }
                    break;
            }
        }
        
        // Ensure at least one debuff is applied
        if (moveReduction == 0 && attackReduction == 0 && rangeReduction == 0 && damageReduction == 0) {
            switch (rng.nextInt(4)) {
                case 0: moveReduction = 1; break;
                case 1: attackReduction = 1; break;
                case 2: rangeReduction = 1; break;
                case 3: damageReduction = 1; break;
            }
        }
        
        boolean stackable = rng.nextDouble() < 0.4;  // 40% chance stackable
        
        StatDebuffConfig config = new StatDebuffConfig(duration, moveReduction, attackReduction, 
                                                        rangeReduction, damageReduction, stackable, false);
        return config.create(null);
    }
    
    /**
     * Creates a DamageOverTime effect within point budget
     */
    private static StatusEffect createDamageOverTimeEffect(int pointBudget) {
        // Base cost 2, start damage 2 pts each, end damage 2 pts each, duration 1 pt each
        int duration = 1 + Math.min(3, pointBudget / 3);  // 1-4 turns
        int damagePoints = pointBudget - (duration * 1);
        
        int startDamage = Math.max(1, damagePoints / 4);
        int endDamage = Math.max(1, damagePoints / 4);
        
        DamageOverTimeConfig config = new DamageOverTimeConfig(duration, startDamage, endDamage, false);
        return config.create(null);
    }
    
    /**
     * Creates a DamageFloor effect within point budget
     */
    private static StatusEffect createDamageFloorEffect(int pointBudget) {
        // Base cost 2, step damage 3 pts, turn damages 2 pts each, duration 1 pt each
        int duration = 1 + Math.min(3, pointBudget / 3);  // 1-4 turns
        int damagePoints = pointBudget - (duration * 1);
        
        int stepDamage = Math.max(1, damagePoints / 5);
        int turnStart = Math.max(0, (damagePoints - stepDamage * 3) / 4);
        int turnEnd = Math.max(0, (damagePoints - stepDamage * 3 - turnStart * 2) / 2);
        
        DamageFloorConfig config = new DamageFloorConfig(duration, stepDamage, turnStart, turnEnd, false);
        return config.create(null);
    }
    
    /**
     * Creates a SlowingTile effect within point budget.
     * Base cost: 5 pts for 2x slow, then exponential: 3x=+5pts, 4x=+10pts, 5x=+20pts, etc.
     */
    private static StatusEffect createSlowingTileEffect(int pointBudget) {
        // Base cost of 5 points for the effect itself
        pointBudget -= 5;
        if (pointBudget < 0) pointBudget = 0;
        
        // Duration costs 2 points each
        int duration = 1 + Math.min(3, pointBudget / 4);  // 1-4 turns
        int valuePoints = pointBudget - (duration * 2);
        
        // Value starts at 2 (1 would be redundant)
        // Exponential cost: each level costs double the previous
        // 3x = 5 pts, 4x = 10 pts, 5x = 20 pts, etc.
        int value = 2;
        int nextCost = 5;
        while (valuePoints >= nextCost) {
            value++;
            valuePoints -= nextCost;
            nextCost *= 2;  // Double the cost for next level
        }
        
        SlowingTileConfig config = new SlowingTileConfig(duration, value, false);
        return config.create(null);
    }
    
    /**
     * Adjusts bonus amount based on stat type
     * Only handles STAT_BUFF types: HEALTH, ATTACKS_PER_TURN, MOVE_RANGE
     */
    private static int adjustBonusForStat(int bonus, Reward.StatType stat) {
        if (stat == Reward.StatType.ATTACKS_PER_TURN) {
            // Make attacks per turn much harder to get: require 30 points per attack
            return Math.max(1, bonus / 30);
        }
        return bonus;
    }
    
    /**
     * Updates the description of the reward based on its contents
     */
    private static void updateDescription(Reward reward) {
        if (reward.rewardType == Reward.RewardType.STAT_BUFF) {
            StringBuilder desc = new StringBuilder("Stat Boost: ");
            int count = 0;
            for (Map.Entry<Reward.StatType, Integer> entry : reward.statBonuses.entrySet()) {
                if (count > 0) desc.append(", ");
                desc.append(entry.getKey().displayName).append(" +").append(entry.getValue());
                count++;
            }
            reward.description = desc.toString();
        } else if (reward.rewardType == Reward.RewardType.ATTACK_BUFF) {
            StringBuilder desc = new StringBuilder("Attack Buff: ");
            int count = 0;
            for (Map.Entry<Reward.AttackBuffType, Integer> entry : reward.attackBufBonuses.entrySet()) {
                if (count > 0) desc.append(", ");
                Reward.AttackBuffType type = entry.getKey();
                int value = entry.getValue();
                if (type == Reward.AttackBuffType.TARGETED_LINE_OF_SIGHT || 
                    type == Reward.AttackBuffType.TARGETED_MIN_RANGE) {
                    desc.append(type.displayName);
                } else {
                    desc.append(type.displayName).append(" ");
                    if (value > 0) desc.append("+");
                    desc.append(value);
                }
                count++;
            }
            reward.description = desc.toString();
        } else if (reward.rewardType == Reward.RewardType.STATUS_EFFECT) {
            StringBuilder desc = new StringBuilder();
            if (reward.statusEffects.isEmpty()) {
                desc.append("Effect Reward (No Effects)");
            } else if (reward.statusEffects.size() == 1) {
                StatusEffect effect = reward.statusEffects.get(0);
                desc.append("Effect: ").append(getEffectName(effect));
            } else {
                desc.append("Effects (").append(reward.statusEffects.size()).append("): ");
                for (int i = 0; i < reward.statusEffects.size(); i++) {
                    if (i > 0) desc.append(", ");
                    desc.append(getEffectName(reward.statusEffects.get(i)));
                }
            }
            reward.description = desc.toString();
        }
    }
    
    /**
     * Gets a readable name for a status effect
     */
    private static String getEffectName(StatusEffect effect) {
        if (effect instanceof ForcedMovementEffect) return "Force Movement";
        if (effect instanceof BlockedTileEffect) return "Blocked Tile";
        if (effect instanceof StatDebuffEffect) return "Stat Debuff";
        if (effect instanceof DamageOverTimeEffect) return "Damage Over Time";
        if (effect instanceof DamageFloorEffect) return "Damage Floor";
        if (effect instanceof SlowingTileEffect) return "Slowing Tile";
        return "Unknown Effect";
    }
}
