import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;
import java.lang.reflect.Field;

/**
 * Builder class for creating randomly generated enemies with point-allocated stats.
 *
 * This system allows for granular control over enemy stats, where each parameter
 * (health, damage, effect duration, etc.) is individually allocated points.
 *
 * Features:
 * - No forced minimums (0 move, 0 damage, 0 attacks are valid)
 * - Negative modifiers (min range, restrictions) give points back
 * - Targeted attacks cost more than AoE
 * - Every effect parameter is individually costed
 *
 * @author Joshua Stevens
 */
public class EnemyBuilder {

    // Base stats
    private int health = 0;
    private int moveRange = 0;
    private int attacksPerTurn = 0;
    private int damage = 0;
    private int range = 0;
    private double critRate = 0;

    // Attack type
    private boolean useTargeted = false;
    private int aoeWidth = 1;
    private int targetedRadius = 0;
    private int minRange = 0;
    private boolean obeysLineOfSight = false;

    // Effect configurations — single config per effect class; subsequent allocations upgrade existing config
    private java.util.Map<Class<?>, EffectConfig> effects = new java.util.HashMap<>();


    // Point tracking
    private int pointsSpent = 0;
    private int pointsGained = 0;
    
    // Boss flag for special sprite
    private boolean isBoss = false;

    /**
     * Creates a randomly generated enemy with the specified point budget.
     * Points are randomly allocated across all possible stats and effects.
     * Uses exponential scaling: each stat increase costs progressively more.
     *
     * @param totalPoints the point budget for this enemy
     * @return a fully configured Enemy instance
     */
    public static Enemy createRandomEnemy(int totalPoints) {
        return createRandomEnemy(totalPoints, false);
    }
    
    /**
     * Creates a randomly generated enemy with the specified point budget.
     * Points are randomly allocated across all possible stats and effects.
     * Uses exponential scaling: each stat increase costs progressively more.
     *
     * @param totalPoints the point budget for this enemy
     * @param isBoss whether this enemy is a boss (uses different sprite)
     * @return a fully configured Enemy instance
     */
    public static Enemy createRandomEnemy(int totalPoints, boolean isBoss) {
        Random rand = new Random();
        EnemyBuilder builder = new EnemyBuilder();
        builder.isBoss = isBoss;
        int remainingPoints = totalPoints;

        // Create list of all possible allocations and track how many times each is allocated
        AllocationTracker tracker = new AllocationTracker(builder, rand);

        // Randomly allocate points
        int maxIterations = 1000; // Safety limit
        int iterations = 0;

        while (remainingPoints > 0 && iterations < maxIterations) {
            iterations++;

            // Filter allocations we can afford and calculate their weights
            final int pointsAvailable = remainingPoints;
            List<Allocation> affordable = new ArrayList<>();
            List<Integer> weights = new ArrayList<>();
            int totalWeight = 0;
            
            for (String statName : tracker.getAllStatNames()) {
                int cost = tracker.getCostForStat(statName);
                boolean allowNegative = pointsAvailable < 10;
                
                if (cost <= pointsAvailable && (cost >= 0 || allowNegative)) {
                    Allocation alloc = tracker.getAllocation(statName);
                    int weight = tracker.getWeightForStat(statName);
                    if (weight > 0) {
                        affordable.add(alloc);
                        weights.add(weight);
                        totalWeight += weight;
                    }
                }
            }

            if (affordable.isEmpty() || totalWeight <= 0) break;

            // Weighted random selection
            int roll = rand.nextInt(totalWeight);
            Allocation chosen = null;
            int cumulative = 0;
            for (int i = 0; i < affordable.size(); i++) {
                cumulative += weights.get(i);
                if (roll < cumulative) {
                    chosen = affordable.get(i);
                    break;
                }
            }
            if (chosen == null) chosen = affordable.get(affordable.size() - 1);
            
            chosen.apply();
            int actualCost = tracker.getCostForStat(chosen.name);
            remainingPoints -= actualCost;
            tracker.incrementAllocation(chosen.name);

            // Update points gained from negative modifiers
            if (actualCost < 0) {
                builder.pointsGained += Math.abs(actualCost);
            } else {
                builder.pointsSpent += actualCost;
            }
        }

        return builder.build();
    }

    /**
     * Prints comprehensive stats of an enemy including private effect fields.
     * Uses reflection to access private fields.
     * 
     * @param enemy the enemy to analyze
     */
    public static void printDetailedEnemyStats(Enemy enemy) {
        System.out.println("=== DETAILED ENEMY STATS ===");
        
        // Base stats
        System.out.println("Health: " + enemy.getHealth());
        System.out.println("Move Range: " + enemy.getMoveRange());
        System.out.println("Attacks Per Turn: " + enemy.getAttacksPerTurn());
        
        // Attack stats
        Attack attack = enemy.getAttack();
        if (attack != null) {
            System.out.println("\n--- ATTACK ---");
            System.out.println("Damage: " + attack.getDamage());
            System.out.println("Range: " + attack.getRange());
            System.out.println("CritRate: " + attack.getCritRate());

            // Check attack type
            if (attack instanceof AoEAttack) {
                AoEAttack aoe = (AoEAttack) attack;
                System.out.println("Type: AoE Attack");
                System.out.println("Width: " + aoe.getWidth());
            } else if (attack instanceof TargetedAttack) {
                TargetedAttack targeted = (TargetedAttack) attack;
                System.out.println("Type: Targeted Attack");
                System.out.println("Radius: " + targeted.getRadius());
                System.out.println("Min Range: " + targeted.getMinRange());
                System.out.println("Line of Sight: " + targeted.getLineOfSight());

            }
            
            // Status effects with reflection
            List<StatusEffect> effects = attack.getEffects();
            if (!effects.isEmpty()) {
                System.out.println("\n--- STATUS EFFECTS (" + effects.size() + ") ---");
                for (int i = 0; i < effects.size(); i++) {
                    StatusEffect effect = effects.get(i);
                    System.out.println((i + 1) + ". " + effect.getClass().getSimpleName());
                    printEffectDetailsWithReflection(effect);
                }
            } else {
                System.out.println("\nNo status effects");
            }
        } else {
            System.out.println("\nNo attack (passive unit)");
        }
        
        System.out.println("============================\n");
    }
    
    /**
     * Uses reflection to print all fields of a status effect.
     */
private static void printEffectDetailsWithReflection(StatusEffect effect) {
    try {
        Class<?> clazz = effect.getClass();
        while (clazz != null) {
            for (Field field : clazz.getDeclaredFields()) {
                field.setAccessible(true);
                Object value = field.get(effect);

                String fieldName = field.getName();

                // Skip internal / irrelevant fields
                if (fieldName.equals("indicator") || fieldName.equals("gridX") || fieldName.equals("gridY") ||
                    fieldName.equals("color") || fieldName.equals("justApplied") ||
                    fieldName.equals("INFINITE_DURATION") || fieldName.equals("type") ||
                    fieldName.equals("origin") || fieldName.equals("dx") || fieldName.equals("dy") ||
                    fieldName.equals("applied") || fieldName.equals("appliedMove") ||
                    fieldName.equals("appliedAttack") || fieldName.equals("appliedRange") ||
                    fieldName.equals("unitsThatStepped") || fieldName.equals("unitsOnSpawn")) {
                    continue;
                }

                // Skip nulls, false flags, or empty collections
                if (value == null) continue;
                if (value instanceof Boolean && !(Boolean) value) continue;
                if (value instanceof java.util.Collection && ((java.util.Collection<?>) value).isEmpty()) continue;

                //System.out.println("   - " + fieldName + ": " + value);
            }
            clazz = clazz.getSuperclass();
        }
    } catch (Exception e) {
        //System.out.println("   - Could not read effect details");
    }
}


    private static List<Allocation> createAllocationList(EnemyBuilder builder, Random rand) {
        List<Allocation> allocations = new ArrayList<>();
    
        // --- BASE STATS (HIGHEST PRIORITY, EXPONENTIAL COST) ---
        // These have lower base costs but scale exponentially
        allocations.add(new Allocation("health", 2, 15, () -> builder.health++));
        allocations.add(new Allocation("move", 1, 12, () -> builder.moveRange++));
        allocations.add(new Allocation("range", 8, 12, () -> builder.range++));
    
        // --- COMBAT STATS (MEDIUM PRIORITY, EXPONENTIAL COST) ---
        allocations.add(new Allocation("damage", 3, 8, () -> builder.damage++));
        allocations.add(new Allocation("attacks", 8, 4, () -> builder.attacksPerTurn++));
        allocations.add(new Allocation("crit_rate", 8, 4, () -> builder.critRate++));

        // --- ATTACK TYPE MODIFICATIONS (LOW WEIGHT, HIGH COST) ---
        // These are now VERY expensive to prevent huge AoE attacks
        allocations.add(new Allocation("use_targeted", 5, 1, () -> builder.useTargeted = true));
        allocations.add(new Allocation("aoe_width", 15, 1, () -> {
            builder.useTargeted = false;
            builder.aoeWidth++;
        }));
        allocations.add(new Allocation("targeted_radius", 40, 1, () -> {
            builder.useTargeted = true;
            builder.targetedRadius++;
        }));
        allocations.add(new Allocation("min_range", -2, 1, () -> {
            builder.useTargeted = true;
            builder.minRange++;
        }));
        allocations.add(new Allocation("line_of_sight", -2, 1, () -> {
            builder.useTargeted = true;
            builder.obeysLineOfSight = true;
        }));
    
        // --- EFFECTS (VERY LOW WEIGHT, HIGH COST) ---
        allocations.add(new Allocation("add_forced_movement", 8, 1, () ->
            builder.addForcedMovementEffect(rand)));
        allocations.add(new Allocation("add_blocked_tile", 15, 1, () ->
            builder.addBlockedTileEffect(rand)));
        allocations.add(new Allocation("add_stat_debuff", 7, 1, () ->
            builder.addStatDebuffEffect(rand)));
        allocations.add(new Allocation("add_damage_over_time", 7, 1, () ->
            builder.addDamageOverTimeEffect(rand)));
        allocations.add(new Allocation("add_damage_floor", 7, 1, () ->
            builder.addDamageFloorEffect(rand)));
        allocations.add(new Allocation("add_slowing_tile", 7, 1, () ->
            builder.addSlowingTileEffect(rand)));
    
        return allocations;
    }

    /**
     * Adds a ForcedMovementEffect with random parameters.
     */
    private void addForcedMovementEffect(Random rand) {
        int distance = 1 + rand.nextInt(3); // 1-3 tiles
        boolean isPull = rand.nextBoolean();
        Class<?> key = ForcedMovementConfig.class;
        ForcedMovementConfig existing = (ForcedMovementConfig) effects.get(key);
        if (existing == null) {
            ForcedMovementConfig cfg = new ForcedMovementConfig(distance, isPull);
            effects.put(key, cfg);
        } else {
            // Merge: increase distance and prefer pull if any allocation chooses pull
            existing.extendDistance(distance);
            if (isPull) existing.setPull(true);
        }
    }

    /**
     * Adds or upgrades a BlockedTileEffect with random parameters.
     * Ensures only ONE BlockedTileConfig exists, and repeated allocations
     * increase duration or blocking strength instead of duplicating the effect.
     */
    private void addBlockedTileEffect(Random rand) {
        int duration = rand.nextInt(5) + 1; // 1–5 turns
        boolean blocksMove = rand.nextBoolean();
        boolean blocksAttack = rand.nextBoolean();
        boolean blocksSight = rand.nextBoolean();
        // Ensure at least one blocking type
        if (!blocksMove && !blocksAttack) {
            blocksMove = true;
        }
    
        Class<?> key = BlockedTileConfig.class;
        BlockedTileConfig existing = (BlockedTileConfig) effects.get(key);
     
        if (existing == null) {
            // Create new effect configuration
            if (duration > 5) duration = 5;
            BlockedTileConfig cfg = new BlockedTileConfig(duration, blocksMove, blocksAttack, blocksSight);
            effects.put(key, cfg);
        } else {
            // --- MERGE UPGRADE LOGIC ---
    
            // Increase duration when effect is rolled again
            if (existing.getDuration() < 5) 
            {
                existing.extendDuration(duration);
            }
           
            // Merge blocking behavior (OR logic)
            existing.setBlocksMovement(existing.blocksMovement || blocksMove);
            existing.setBlocksAttack(existing.blocksAttack || blocksAttack);
            existing.setBlocksSight(existing.blocksSight || blocksSight); 

        }
    }

    
    /**
     * Adds or upgrades a StatDebuffEffect with random parameters.
     * Ensures only ONE StatDebuffConfig exists and all repeated rolls
     * upgrade the same effect instead of creating duplicates.
     */
    private void addStatDebuffEffect(Random rand) {
        int duration = rand.nextInt(4) + 1;  // 1–4 turns
        int moveReduction = rand.nextInt(3); // 0–2
        int attackReduction = rand.nextInt(2); // 0–1
        int rangeReduction = rand.nextInt(3); // 0–2
        int damageReduction = rand.nextInt(3); // 0–2
        boolean stackable = rand.nextBoolean();
        boolean isBuff = false; // Always debuff
    
        Class<?> key = StatDebuffConfig.class;
        StatDebuffConfig existing = (StatDebuffConfig) effects.get(key);
    
        if (existing == null) {
            // Create a new configuration
            StatDebuffConfig cfg = new StatDebuffConfig(
                duration,
                moveReduction,
                attackReduction,
                rangeReduction,
                damageReduction,
                stackable,
                isBuff
            );
            effects.put(key, cfg);
        } else {
            // --- MERGING LOGIC (UPGRADES) ---
    
            // Extend duration
            existing.extendDuration(duration);
    
            // Increase stat reductions (max of old vs new)
            existing.setMoveReduction(Math.max(existing.getMoveReduction(), moveReduction));
            existing.setAttackReduction(Math.max(existing.getAttackReduction(), attackReduction));
            existing.setRangeReduction(Math.max(existing.getRangeReduction(), rangeReduction));
            existing.setDamageReduction(Math.max(existing.getDamageReduction(), damageReduction));
    
            // Stackable becomes true if ANY added roll wants it
            if (stackable) {
                existing.setStackable(true);
            }
        }
    }
    
    /**
     * Adds or upgrades a DamageOverTimeEffect with random parameters.
     * Ensures only ONE DamageOverTimeConfig exists, and repeated rolls
     * increase duration and damage instead of creating duplicates.
     */
    private void addDamageOverTimeEffect(Random rand) {
        int duration = rand.nextInt(4) + 1;     // 1–4 turns
        int startDamage = rand.nextInt(3);      // 0–2
        int endDamage = rand.nextInt(3);        // 0–2
        boolean isHeal = false; // Always damage
    
        Class<?> key = DamageOverTimeConfig.class;
        DamageOverTimeConfig existing = (DamageOverTimeConfig) effects.get(key);
    
        if (existing == null) {
            // First time adding this effect
            DamageOverTimeConfig cfg = new DamageOverTimeConfig(duration, startDamage, endDamage, isHeal);
            effects.put(key, cfg);
        } else {
            // --- MERGE (UPGRADE) LOGIC ---
    
            // Increase duration
            existing.extendDuration(duration);
    
            // Upgrade damage (use the highest rolled value)
            existing.setStartDamage(Math.max(existing.getStartDamage(), startDamage));
            existing.setEndDamage(Math.max(existing.getEndDamage(), endDamage));
        }
    }
    
    
     /**
     * Adds or upgrades a DamageFloorEffect with random parameters.
     * Ensures only ONE DamageFloorConfig exists, and repeated rolls
     * increase duration and damages instead of creating duplicates.
     */
    private void addDamageFloorEffect(Random rand) {
        int duration = rand.nextInt(5) + 1; // 1–5 turns
        int stepDamage = rand.nextInt(3);   // 0–2
        int startDamage = rand.nextInt(2);  // 0–1
        int endDamage = rand.nextInt(2);    // 0–1
        boolean isHeal = false; // Always damage
    
        Class<?> key = DamageFloorConfig.class;
        DamageFloorConfig existing = (DamageFloorConfig) effects.get(key);
    
        if (existing == null) {
            // First allocation → create effect
            DamageFloorConfig cfg = new DamageFloorConfig(duration, stepDamage, startDamage, endDamage, isHeal);
            effects.put(key, cfg);
        } else {
            // --- MERGE (UPGRADE) LOGIC ---
    
            // Duration stacks
            existing.extendDuration(duration);
    
            // Damage values increase using max
            existing.setStepDamage(Math.max(existing.getStepDamage(), stepDamage));
            existing.setStartDamage(Math.max(existing.getStartDamage(), startDamage));
            existing.setEndDamage(Math.max(existing.getEndDamage(), endDamage));
        }
    }
    
    
      /**
     * Adds or upgrades a SlowingTileEffect with random parameters.
     * Ensures only ONE SlowingTileConfig exists, and repeated rolls
     * increase duration and slow value instead of creating duplicates.
     */
    private void addSlowingTileEffect(Random rand) {
        int duration = rand.nextInt(4) + 1;     // 1–4 turns
        int value = 2 + (rand.nextInt(2));      // 2–3x value (1 would be redundant)
        boolean isSpeedup = false; // Always slowdown
    
        Class<?> key = SlowingTileConfig.class;
        SlowingTileConfig existing = (SlowingTileConfig) effects.get(key);
    
        if (existing == null) {
            // First time applying slow
            SlowingTileConfig cfg = new SlowingTileConfig(duration, value, isSpeedup);
            effects.put(key, cfg);
        } else {
            // --- MERGING LOGIC ---
    
            // Duration adds up
            existing.extendDuration(duration);
    
            // Value takes the maximum rolled value (strongest slow)
            existing.setValue(Math.max(existing.getValue(), value));
        }
    }

    
    private Enemy build() {
    
        // --- ENSURE COMBATANT ---
        attacksPerTurn = Math.max(1, attacksPerTurn);
        damage = Math.max(1, damage);
        range = Math.max(1, range);
        health = Math.max(1, health);
        moveRange = Math.max(1, moveRange);
        critRate = Math.max(0, critRate);
        
        // Attack type allocation as before
        if (!useTargeted && aoeWidth <= 1 && targetedRadius <= 0) {
            if (Math.random() < 0.5) {
                useTargeted = true;
                targetedRadius = Math.max(targetedRadius, 1);
                minRange = Math.max(minRange, 0);
            } else {
                useTargeted = false;
                aoeWidth = Math.max(aoeWidth, 1);
            }
        }
    
        // Targeted / AoE adjustments as before
        if (useTargeted) {
            targetedRadius = Utils.clamp(targetedRadius, 0, 4);  // Max radius of 4
            
            if (range <= minRange) range = minRange + 1 + (int)(Math.random() * 2);
            if (range < 3) range = 3;
            range = Math.max(3,range);
            if (minRange >= 5) {
                minRange = 5;
            }
        } else {
            aoeWidth = Utils.clamp(aoeWidth,1,4);
        }
    
        // --- INSTANTIATE ENEMY ---
        String imagePath = isBoss ? "images/boss_enemy.png" : "images/enemy.png";
        Enemy enemy = new RandomEnemy(health, moveRange, attacksPerTurn, imagePath);
    
        // --- BUILD ATTACK ---
        Attack attack = useTargeted
            ? new TargetedAttack(enemy, damage, range, targetedRadius, minRange, critRate, obeysLineOfSight, false)
            : new AoEAttack(enemy, damage, range, aoeWidth, critRate, false);
    
        for (EffectConfig config : effects.values()) {
            attack.addEffect(config.create(enemy));
        }
    
        enemy.setAttack(attack);
        return enemy;
    }

    /**
     * Helper class for tracking allocation counts and calculating exponential costs.
     */
    private static class AllocationTracker {
        private List<Allocation> allocations;
        private java.util.Map<String, Integer> allocationCounts = new java.util.HashMap<>();
        
        AllocationTracker(EnemyBuilder builder, Random rand) {
            this.allocations = createAllocationList(builder, rand);
            
            // Initialize counts to 0
            for (Allocation a : allocations) {
                allocationCounts.put(a.name, 0);
            }
        }
        
        /**
         * Get the cost for a stat given how many times it's been allocated.
         * Uses exponential formula with different growth rates by priority:
         * - High priority (health, move): 1.2x (gentle growth)
         * - Medium priority (damage, attacks, crit): 1.4x (moderate growth)
         * - Range: 2.0x (very harsh - doubles each time, prevents long-range spam)
         * - AoE Width: 2.5x (extremely harsh - prevents wide AoE spam)
         * - Targeted Radius: 3.0x (THE HARSHEST - triples cost each time!)
         *   Radius 0->1 = 25pts, 1->2 = 75pts, 2->3 = 225pts, 3->4 = 675pts
         * - Blocked Tile & Damage Floor: 1.8x (very harsh - prevents effect stacking)
         * - Other effects: 1.5x (steep growth)
         */
        int getCostForStat(String statName) {
            int baseCost = 0;
            for (Allocation a : allocations) {
                if (a.name.equals(statName)) {
                    baseCost = a.cost;
                    break;
                }
            }
            
            int count = allocationCounts.getOrDefault(statName, 0);
            
            // Determine multiplier based on stat type
            double multiplier = 1.5; // Default for effects/low priority
            
            if (statName.equals("health") || statName.equals("move")) {
                // High priority: gentle growth (1.2x per allocation)
                multiplier = 1.2;
            } else if (statName.equals("range")) {
                // Range: very harsh (2.0x per allocation) - doubles each time
                multiplier = 2.0;
            } else if (statName.equals("damage") || statName.equals("attacks") || statName.equals("crit_rate")) {
                // Medium priority: moderate growth (1.4x per allocation)
                multiplier = 1.4;
            } else if (statName.equals("aoe_width")) {
                // AoE Width: extremely harsh (2.5x per allocation)
                multiplier = 2.5;
            } else if (statName.equals("targeted_radius")) {
                // Targeted Radius: THE HARSHEST (3.0x per allocation) - triples each time!
                multiplier = 3.0;
            } else if (statName.equals("add_blocked_tile") || statName.equals("add_damage_floor")) {
                // Blocked Tile & Damage Floor: very harsh (1.8x per allocation)
                multiplier = 1.8;
            }
            
            double exponentialMultiplier = Math.pow(multiplier, count);
            return (int) Math.ceil(baseCost * exponentialMultiplier);
        }
        
        /**
         * Get the weight for a stat given how many times it's been allocated.
         * Weight decreases for AoE-related stats to discourage repeated upgrades.
         * - Targeted Radius: weight halves each upgrade (very discouraging)
         * - AoE Width: weight decreases by 60% each upgrade
         * - Range: weight decreases by 40% for AoE enemies, normal for targeted
         */
        int getWeightForStat(String statName) {
            int baseWeight = 0;
            for (Allocation a : allocations) {
                if (a.name.equals(statName)) {
                    baseWeight = a.weight;
                    break;
                }
            }
            
            int count = allocationCounts.getOrDefault(statName, 0);
            
            // Dynamic weight reduction for AoE-related stats
            if (statName.equals("targeted_radius")) {
                // First upgrade is okay (weight stays), then halves each time
                if (count > 0) {
                    double reduction = Math.pow(0.5, count);
                    return Math.max(1, (int)(baseWeight * reduction));
                }
            } else if (statName.equals("aoe_width")) {
                // First upgrade is okay, then decreases by 60% each time
                if (count > 0) {
                    double reduction = Math.pow(0.4, count);
                    return Math.max(1, (int)(baseWeight * reduction));
                }
            } else if (statName.equals("range")) {
                // For targeted enemies, boost range weight significantly
                int targetedCount = allocationCounts.getOrDefault("use_targeted", 0);
                int radiusCount = allocationCounts.getOrDefault("targeted_radius", 0);
                if (targetedCount > 0 || radiusCount > 0) {
                    // Targeted enemies: range weight INCREASES by 50% to encourage long-range snipers
                    return (int)(baseWeight * 1.5);
                }
                // For AoE enemies (aoeWidth > 1), range weight decreases faster
                int aoeCount = allocationCounts.getOrDefault("aoe_width", 0);
                if (aoeCount > 0 && count > 1) {
                    // AoE enemies: range weight decreases by 50% per upgrade after first 2
                    double reduction = Math.pow(0.5, count - 1);
                    return Math.max(1, (int)(baseWeight * reduction));
                }
            }
            
            return baseWeight;
        }
        
        void incrementAllocation(String statName) {
            allocationCounts.put(statName, allocationCounts.getOrDefault(statName, 0) + 1);
        }
        
        Allocation getAllocation(String statName) {
            for (Allocation a : allocations) {
                if (a.name.equals(statName)) {
                    return a;
                }
            }
            return null;
        }
        
        java.util.Set<String> getAllStatNames() {
            return allocationCounts.keySet();
        }
    }

    /**
     * Helper class representing a single stat allocation option.
     */
    private static class Allocation {
        String name;
        int cost;
        int weight;
        Runnable action;
    
        Allocation(String name, int cost, int weight, Runnable action) {
            this.name = name;
            this.cost = cost;
            this.weight = weight;
            this.action = action;
        }
    
        void apply() { action.run(); }
    }
}
