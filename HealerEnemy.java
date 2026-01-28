import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import greenfoot.*;

/**
 * A randomly generated healer enemy that supports allies instead of attacking mechs.
 * 
 * Key differences from regular enemies:
 * - Always heals instead of damages (isHeal = true for all damage effects)
 * - AI targets allies (other enemies) instead of mechs
 * - Always uses buffing variants of status effects (isBuff = true)
 * - Never uses BlockedTileEffect or ForcedMovementEffect
 * 
 * @author Joshua Stevens
 */
public class HealerEnemy extends Enemy {
    
    /**
     * Constructs a HealerEnemy with the specified stats.
     * 
     * @param health maximum health
     * @param moveRange number of tiles it can move per turn
     * @param attacksPerTurn number of heals per turn
     */
    public HealerEnemy(int health, int moveRange, int attacksPerTurn) {
        super(health, moveRange, attacksPerTurn, "images/enemy.png"); // Uses existing enemy image (green tint can be added)
    }
    
    /**
     * Override movement to stay away from mechs while positioning to heal allies.
     * Healers should retreat from mechs and maintain distance.
     */
    @Override
    protected void decideMove(GameWorld world) {
        // First, find nearest mech to stay away from
        Mech nearestMech = findNearestMech(world);
        Unit healTarget = getNearestAttackableUnit();
        
        if (healTarget == null && nearestMech == null) {
            moveStepsRemaining = 0;
            currentPath = null;
            pathIndex = 0;
            return;
        }
        
        int maxSteps = (int)Math.min(getEffectiveMoveRange(), movesLeft);
        
        // Calculate distance to nearest mech
        int mechDist = nearestMech != null ? 
            Math.max(Math.abs(nearestMech.getGridX() - gridX), Math.abs(nearestMech.getGridY() - gridY)) : Integer.MAX_VALUE;
        
        // If too close to a mech (within 3 tiles), prioritize retreating
        if (nearestMech != null && mechDist <= 3) {
            if (retreatFromMech(world, nearestMech, 4, maxSteps)) {
                return; // Successfully retreating
            }
        }
        
        // If we have a heal target, check if we can heal from here
        if (healTarget != null) {
            int healDist = Math.max(Math.abs(healTarget.getGridX() - gridX), Math.abs(healTarget.getGridY() - gridY));
            int healRange = getEffectiveAttackRange();
            
            // If target is in healing range and we're far enough from mechs, stay put
            if (healDist <= healRange && mechDist > 3) {
                moveStepsRemaining = 0;
                currentPath = null;
                pathIndex = 0;
                return;
            }
            
            // Move toward heal target but try to stay away from mechs
            currentPath = findSafePath(healTarget.getGridX(), healTarget.getGridY(), nearestMech, world);
            if (currentPath != null && currentPath.size() > 1) {
                int stepsToMove = Math.min(maxSteps, currentPath.size() - 1);
                pathIndex = 1;
                int[] nextTile = currentPath.get(pathIndex);
                moveDirX = nextTile[0] - gridX;
                moveDirY = nextTile[1] - gridY;
                moveStepsRemaining = stepsToMove;
                return;
            }
        }
        
        // Fallback: just retreat from mech if nothing else works
        if (nearestMech != null) {
            retreatFromMech(world, nearestMech, 5, maxSteps);
        } else {
            moveStepsRemaining = 0;
            currentPath = null;
            pathIndex = 0;
        }
    }
    
    /**
     * Finds the nearest mech to this healer.
     */
    private Mech findNearestMech(GameWorld world) {
        List<Mech> mechs = world.getObjects(Mech.class);
        Mech nearest = null;
        int minDist = Integer.MAX_VALUE;
        
        for (Mech m : mechs) {
            int dist = Math.max(Math.abs(m.getGridX() - gridX), Math.abs(m.getGridY() - gridY));
            if (dist < minDist) {
                minDist = dist;
                nearest = m;
            }
        }
        return nearest;
    }
    
    /**
     * Attempts to retreat away from a mech.
     * Returns true if a retreat path was found.
     */
    private boolean retreatFromMech(GameWorld world, Mech mech, int desiredDist, int maxSteps) {
        // Calculate direction away from mech
        int dx = gridX - mech.getGridX();
        int dy = gridY - mech.getGridY();
        
        // Normalize direction
        if (dx != 0) dx = dx / Math.abs(dx);
        if (dy != 0) dy = dy / Math.abs(dy);
        
        // Try to find a tile in the retreat direction
        for (int dist = maxSteps; dist >= 1; dist--) {
            int targetX = gridX + dx * dist;
            int targetY = gridY + dy * dist;
            
            if (isValidRetreatTile(targetX, targetY, world)) {
                currentPath = findPathToTarget(targetX, targetY, world);
                if (currentPath != null && currentPath.size() > 1) {
                    int stepsToMove = Math.min(maxSteps, currentPath.size() - 1);
                    pathIndex = 1;
                    int[] nextTile = currentPath.get(pathIndex);
                    moveDirX = nextTile[0] - gridX;
                    moveDirY = nextTile[1] - gridY;
                    moveStepsRemaining = stepsToMove;
                    return true;
                }
            }
        }
        return false;
    }
    
    /**
     * Checks if a tile is valid for retreating to.
     */
    private boolean isValidRetreatTile(int x, int y, GameWorld world) {
        if (x < 0 || x >= world.getGridWidth() || y < 0 || y >= world.getGridHeight()) {
            return false;
        }
        return !world.isTileOccupied(x, y);
    }
    
    /**
     * Finds a path to the target while trying to stay away from the mech.
     * Uses standard pathfinding but prefers tiles farther from the mech.
     */
    private List<int[]> findSafePath(int targetX, int targetY, Mech avoidMech, GameWorld world) {
        // For now, use standard pathfinding - the retreat logic handles avoidance
        return findPathToTarget(targetX, targetY, world);
    }
    
    /**
     * Override to target allies (other enemies) instead of mechs.
     * Returns the nearest ally enemy that needs healing.
     * If no allies exist, returns self to heal itself.
     */
    @Override
    protected Unit getNearestAttackableUnit() {
        GameWorld world = (GameWorld)getWorld();
        if (world == null) return this; // Heal self if no world
    
        List<Enemy> enemies = world.getObjects(Enemy.class);
        Enemy nearest = null;
        int minDist = Integer.MAX_VALUE;
        int lowestHealthPercent = 100;
    
        for (Enemy e : enemies) {
            if (e == this) continue; // Don't target self in the loop
            
            int dist = Math.max(Math.abs(e.getGridX() - getGridX()), Math.abs(e.getGridY() - getGridY()));
            int healthPercent = (e.getHealth() * 100) / e.getMaxHealth();
            
            // Prioritize injured allies, then closest
            if (healthPercent < lowestHealthPercent || 
                (healthPercent == lowestHealthPercent && dist < minDist)) {
                minDist = dist;
                lowestHealthPercent = healthPercent;
                nearest = e;
            }
        }
    
        // If no allies found, heal self
        if (nearest == null) {
            return this;
        }
        
        return nearest;
    }
    
    /**
     * Creates a randomly generated healer enemy with the specified point budget.
     * Uses the same EnemyBuilder point allocation system as regular enemies,
     * but with healing/buff flags enabled and blocked/forced movement excluded.
     *
     * @param totalPoints the point budget for this healer
     * @return a fully configured HealerEnemy instance
     */
    public static HealerEnemy createRandomHealer(int totalPoints) {
        // Use EnemyBuilder to create a base enemy with normal random generation
        Enemy baseEnemy = EnemyBuilder.createRandomEnemy(totalPoints);
        
        // Create healer with same stats as the randomly generated enemy
        HealerEnemy healer = new HealerEnemy(
            baseEnemy.getMaxHealth(),
            baseEnemy.getMoveRange(),
            baseEnemy.getAttacksPerTurn()
        );
        
        // Get the base enemy's attack and convert it to healing
        Attack baseAttack = baseEnemy.getAttack();
        Attack healerAttack;
        
        if (baseAttack instanceof TargetedAttack) {
            TargetedAttack ta = (TargetedAttack) baseAttack;
            // Create targeted healing attack with same parameters but isHeal = true
            healerAttack = new TargetedAttack(
                healer,
                ta.getDamage(),
                ta.getRange(),
                ta.getRadius(),
                ta.getMinRange(),
                ta.getCritRate(),
                ta.getLineOfSight(),
                true  // isHeal = true
            );
        } else if (baseAttack instanceof AoEAttack) {
            AoEAttack aa = (AoEAttack) baseAttack;
            // Create AoE healing attack with same parameters but isHeal = true
            healerAttack = new AoEAttack(
                healer,
                aa.getDamage(),
                aa.getRange(),
                aa.getWidth(),
                aa.getCritRate(),
                true  // isHeal = true
            );
        } else {
            // Fallback - create basic targeted heal
            healerAttack = new TargetedAttack(healer, 2, 4, 1, 0, 5, false, true);
        }
        
        // Copy status effects from base attack, converting to buff variants
        // and excluding blocked tile and forced movement effects
        for (StatusEffect effect : baseAttack.getEffects()) {
            StatusEffect convertedEffect = convertToBuff(effect, healer);
            if (convertedEffect != null) {
                healerAttack.addEffect(convertedEffect);
            }
        }
        
        healer.setAttack(healerAttack);
        
        // DEBUG: Print healer stats
        String attackType = healerAttack instanceof TargetedAttack ? "Targeted" : "AoE";
        //System.out.println("=== HEALER ENEMY SPAWNED ===");
        //System.out.println("  Health: " + healer.getMaxHealth());
        //System.out.println("  Move Range: " + healer.getMoveRange());
        //System.out.println("  Attacks/Turn: " + healer.getAttacksPerTurn());
        //System.out.println("  Attack Type: " + attackType + " (isHeal=true)");
        //System.out.println("  Heal Amount: " + healerAttack.getDamage());
        //System.out.println("  Range: " + healerAttack.getRange());
        //System.out.println("  Status Effects: " + healerAttack.getEffects().size());
        //System.out.println("============================");
        
        return healer;
    }
    
    /**
     * Converts a status effect to its buff/healing variant.
     * Returns null for effects that should be excluded (BlockedTile, ForcedMovement).
     */
    private static StatusEffect convertToBuff(StatusEffect effect, Unit source) {
        // Exclude blocked tile and forced movement effects
        if (effect instanceof BlockedTileEffect) {
            return null;
        }
        if (effect instanceof ForcedMovementEffect) {
            return null;
        }
        
        // Convert DamageOverTimeEffect to healing
        if (effect instanceof DamageOverTimeEffect) {
            try {
                java.lang.reflect.Field durationField = StatusEffect.class.getDeclaredField("duration");
                durationField.setAccessible(true);
                int duration = durationField.getInt(effect);
                
                java.lang.reflect.Field startField = DamageOverTimeEffect.class.getDeclaredField("startTurnDamage");
                startField.setAccessible(true);
                int startDamage = startField.getInt(effect);
                
                java.lang.reflect.Field endField = DamageOverTimeEffect.class.getDeclaredField("endTurnDamage");
                endField.setAccessible(true);
                int endDamage = endField.getInt(effect);
                
                return new DamageOverTimeEffect(duration, startDamage, endDamage, Color.GREEN, true); // isHeal = true
            } catch (Exception e) {
                return null;
            }
        }
        
        // Convert DamageFloorEffect to healing
        if (effect instanceof DamageFloorEffect) {
            try {
                java.lang.reflect.Field durationField = StatusEffect.class.getDeclaredField("duration");
                durationField.setAccessible(true);
                int duration = durationField.getInt(effect);
                
                java.lang.reflect.Field stepField = DamageFloorEffect.class.getDeclaredField("stepDamage");
                stepField.setAccessible(true);
                int stepDamage = stepField.getInt(effect);
                
                java.lang.reflect.Field startField = DamageFloorEffect.class.getDeclaredField("turnStartDamage");
                startField.setAccessible(true);
                int startDamage = startField.getInt(effect);
                
                java.lang.reflect.Field endField = DamageFloorEffect.class.getDeclaredField("turnEndDamage");
                endField.setAccessible(true);
                int endDamage = endField.getInt(effect);
                
                return new DamageFloorEffect(duration, stepDamage, startDamage, endDamage, Color.GREEN, true); // isHeal = true
            } catch (Exception e) {
                return null;
            }
        }
        
        // Convert StatDebuffEffect to buff
        if (effect instanceof StatDebuffEffect) {
            try {
                java.lang.reflect.Field durationField = StatusEffect.class.getDeclaredField("duration");
                durationField.setAccessible(true);
                int duration = durationField.getInt(effect);
                
                java.lang.reflect.Field moveField = StatDebuffEffect.class.getDeclaredField("moveReduction");
                moveField.setAccessible(true);
                int moveRed = moveField.getInt(effect);
                
                java.lang.reflect.Field attackField = StatDebuffEffect.class.getDeclaredField("attackReduction");
                attackField.setAccessible(true);
                int attackRed = attackField.getInt(effect);
                
                java.lang.reflect.Field rangeField = StatDebuffEffect.class.getDeclaredField("rangeReduction");
                rangeField.setAccessible(true);
                int rangeRed = rangeField.getInt(effect);
                
                java.lang.reflect.Field damageField = StatDebuffEffect.class.getDeclaredField("damageReduction");
                damageField.setAccessible(true);
                int damageRed = damageField.getInt(effect);
                
                java.lang.reflect.Field stackField = StatDebuffEffect.class.getDeclaredField("stackable");
                stackField.setAccessible(true);
                boolean stackable = stackField.getBoolean(effect);
                
                return new StatDebuffEffect(duration, moveRed, attackRed, rangeRed, damageRed, stackable, Color.GREEN, true); // isBuff = true
            } catch (Exception e) {
                return null;
            }
        }
        
        // Convert SlowingTileEffect to speedup
        if (effect instanceof SlowingTileEffect) {
            try {
                java.lang.reflect.Field durationField = StatusEffect.class.getDeclaredField("duration");
                durationField.setAccessible(true);
                int duration = durationField.getInt(effect);
                
                java.lang.reflect.Field valueField = SlowingTileEffect.class.getDeclaredField("value");
                valueField.setAccessible(true);
                int value = valueField.getInt(effect);
                
                return new SlowingTileEffect(duration, value, Color.CYAN, true); // isSpeedup = true
            } catch (Exception e) {
                return null;
            }
        }
        
        // Unknown effect type - exclude
        return null;
    }
}
