import greenfoot.*;
import java.util.*;

/**
 * NPC that can flee or retaliate.
 * @author Joshua Stevens
 */
public class NPC extends Enemy {
    private final boolean canBeMovedForcefully;
    private final boolean canBeAffectedByStatus;
    private boolean actedThisTurn = false;
    private Unit firstAggressor = null;
    private transient boolean allowNextSetGrid = false;
    private boolean targetableByEnemies = false;
    public NPC(int health, int moveRange, int attacksPerTurn,
               boolean canBeMovedForcefully, boolean canBeAffectedByStatus,
               String imagePath) {
        super(health, moveRange, attacksPerTurn, imagePath);
        this.canBeMovedForcefully = canBeMovedForcefully;
        this.canBeAffectedByStatus = canBeAffectedByStatus;
    }

    public void registerAttacker(Unit attacker) {
    if (firstAggressor == null && attacker != null && attacker != this) {
        firstAggressor = attacker;
    }
}
    

    @Override
    public void startTurnForUnit() {
        super.startTurnForUnit();
        actedThisTurn = false;
    }

    @Override
    public void actEnemyStep() {
        if (hasEndedTurn() || actedThisTurn) return;
        GameWorld world = (GameWorld) getWorld();
        if (world == null) return;

        if (!hasStartedTurn()) startTurnForUnit();
        actedThisTurn = true;
      

        // === Retaliation (multi-indicator, Enemy-style) ===
        if (getAttacksPerTurn() > 0 && firstAggressor != null && !firstAggressor.isDead()) {
            if (world == null) return;
        
            int attacksRemaining = getAttacksPerTurn();
        
            while (attacksRemaining > 0 && firstAggressor != null && !firstAggressor.isDead()) {
                // --- Recalculate distance and movement if needed ---
                int rawDX = firstAggressor.getGridX() - getGridX();
                int rawDY = firstAggressor.getGridY() - getGridY();
                int cheb = Math.max(Math.abs(rawDX), Math.abs(rawDY));
                int attackRange = getEffectiveAttackRange();
        
                if (cheb > attackRange && getMovesLeft() > 0) {
                    int stepX = Integer.signum(rawDX);
                    int stepY = Integer.signum(rawDY);
                    int stepsAvailable = Math.min((int) Math.floor(getMovesLeft()), getMoveRange());
                    for (int steps = stepsAvailable; steps >= 1; steps--) {
                        int nx = getGridX() + stepX * steps;
                        int ny = getGridY() + stepY * steps;
                        if (!world.isInBounds(nx, ny)) continue;
                        if (!world.isTileOccupied(nx, ny) && world.isValidTile(nx, ny)) {
                            moveWithTileEffects(nx, ny);
                            break;
                        }
                    }
                    rawDX = firstAggressor.getGridX() - getGridX();
                    rawDY = firstAggressor.getGridY() - getGridY();
                    cheb = Math.max(Math.abs(rawDX), Math.abs(rawDY));
                }
        
                // --- Compute optimal attack direction like Enemy ---
                int[] dir = getOptimalAttackDirection(getGridX(), getGridY(), world, firstAggressor);
                if (dir == null) {
                    break;
                }
        
                // --- Show new indicator for this specific attack ---
                clearIndicators();
                ArrowIndicator ai = new ArrowIndicator(this, attack, new Color(255, 0, 0, 150));
                world.addObject(ai, getX(), getY());
                ai.setGridPosition(getGridX(), getGridY(), dir[0], dir[1]);
                Greenfoot.delay(5); // short pause to display indicator
        
                // --- Execute the attack ---
                if (attack != null && canAttack()) {
                    int attackX = getGridX() + dir[0];
                    int attackY = getGridY() + dir[1];
                   
                    attack.execute(world, getGridX(), getGridY(), dir[0], dir[1]);
                    spendAttack();
                }

        
                // --- Remove indicator after this attack ---
                ai.remove();
                attacksRemaining--;
        
                // --- Optional: small cooldown between multiple hits ---
                if (attacksRemaining > 0) Greenfoot.delay(4);
        
                // Stop if aggressor is dead
                if (firstAggressor.isDead()) break;
            }
        
            clearIndicators();
            firstAggressor = null;
        }



        // === Flee ===
        else if (getMoveRange() > 0 && getMovesLeft() > 0) {
            attemptFlee(world);
        } else {
        }

        setEndedTurn(true);
    }

    private void attemptFlee(GameWorld world) {
        List<Enemy> enemies = world.getObjects(Enemy.class);
        if (enemies == null || enemies.isEmpty()) {
            return;
        }

        Enemy nearest = null;
        int bestDist = Integer.MAX_VALUE;
        for (Enemy e : enemies) {
            if (e == this || e.isDead()) continue;
            int d = Math.abs(e.getGridX() - getGridX()) + Math.abs(e.getGridY() - getGridY());
            if (d < bestDist) { bestDist = d; nearest = e; }
        }

        if (nearest == null) {
            return;
        }

        int dx = getGridX() - nearest.getGridX();
        int dy = getGridY() - nearest.getGridY();
        int stepX = Integer.signum(dx);
        int stepY = Integer.signum(dy);
        int stepsAvailable = (int)Math.max(0, Math.floor(getMovesLeft()));
        stepsAvailable = Math.min(stepsAvailable, getMoveRange());


        for (int steps = stepsAvailable; steps >= 1; steps--) {
            int tx = getGridX() + stepX * steps;
            int ty = getGridY() + stepY * steps;
            if (!world.isInBounds(tx, ty)) continue;
            if (!world.isTileOccupied(tx, ty) && world.isValidTile(tx, ty)) {
                boolean ok = moveWithTileEffects(tx, ty);
                return;
            }
        }

        int[][] dirs = {
            {1,0},{-1,0},{0,1},{0,-1},
            {1,1},{1,-1},{-1,1},{-1,-1}
        };
        for (int[] d : dirs) {
            int tx = getGridX() + d[0], ty = getGridY() + d[1];
            if (world.isInBounds(tx, ty) && world.isValidTile(tx, ty) && !world.isTileOccupied(tx, ty)) {
                boolean ok = moveWithTileEffects(tx, ty);
                return;
            }
        }
    }

    @Override
    public boolean moveWithTileEffects(int gx, int gy) {
        allowNextSetGrid = true;
        boolean ok = super.moveWithTileEffects(gx, gy);
        allowNextSetGrid = false;
        return ok;
    }

    @Override
    public boolean setGridLocation(int gx, int gy) {
        if (allowNextSetGrid) {
            return super.setGridLocation(gx, gy);
        }
        if (!canBeMovedForcefully) {
            return false;
        }
        return super.setGridLocation(gx, gy);
    }


    /** Called when this NPC is damaged by another unit (e.g., a Mech). */
public void receiveDamageFrom(Unit source, int amount) {

    // Register first aggressor if valid and not self
    if (firstAggressor == null && source != null && source != this) {
        firstAggressor = source;
    }

    // Apply normal damage
    takeDamage(amount);
}

@Override
protected int[] getOptimalAttackDirection(int gx, int gy, GameWorld world, Unit primaryTarget) {
    if (primaryTarget == null) return new int[]{0,0};

    // TargetedAttack: aim directly at the primary target (works for any Unit)
    if (attack instanceof TargetedAttack) {
        int dx = primaryTarget.getGridX() - gx;
        int dy = primaryTarget.getGridY() - gy;
        int dist = Math.max(Math.abs(dx), Math.abs(dy));
        int maxRange = getEffectiveAttackRange();
        if (dist > maxRange) {
            dx = dx * maxRange / dist;
            dy = dy * maxRange / dist;
        }
        return new int[]{dx, dy};
    }

// --- AoE: only 8 directions, allow blocked tiles BEYOND first enemy ---
int[][] directions = {
    {1,0},{-1,0},{0,1},{0,-1},
    {1,1},{1,-1},{-1,1},{-1,-1}
};

int bestHits = -1;
int[] bestDir = {0,0};
boolean bestHitsTarget = false;
int mainDX = primaryTarget.getGridX() - gx;
int mainDY = primaryTarget.getGridY() - gy;

for (int[] dir : directions) {
    int dx = dir[0], dy = dir[1];
    boolean pathClear = true;
    boolean targetSeen = false;

    for (int step = 1; step <= getEffectiveAttackRange(); step++) {
        int nx = gx + dx * step;
        int ny = gy + dy * step;
        if (!world.isInBounds(nx, ny)) break;

        // Stop if a blocked tile appears BEFORE reaching the target
        if (world.isAttackBlocked(nx, ny)) {
            if (!targetSeen) {
                pathClear = false;
            }
            break;
        }

        // If target is on this tile, mark as seen
        if (nx == primaryTarget.getGridX() && ny == primaryTarget.getGridY()) {
            targetSeen = true;
        }
    }

    if (!pathClear) continue;

    int hits = countUnitsHit(gx, gy, dir, world);
    boolean hitsTarget = willHitUnit(gx, gy, dir, primaryTarget, world);

    // --- Pick the best direction ---
    if (!bestHitsTarget && hitsTarget) {
        bestHits = hits;
        bestDir = dir;
        bestHitsTarget = true;
    } else if ((hitsTarget && bestHitsTarget) || (!hitsTarget && !bestHitsTarget)) {
        if (hits > bestHits ||
            (hits == bestHits && isCloserToTarget(dir, bestDir, mainDX, mainDY))) {
            bestHits = hits;
            bestDir = dir;
        }
    }

    int ax = gx + dx, ay = gy + dy;
 
}

// Debug final chosen direction
int ax = gx + bestDir[0];
int ay = gy + bestDir[1];

    return bestDir;
}

@Override
protected int countUnitsHit(int gx, int gy, int[] dir, GameWorld world) {
    int hits = 0;
    if (attack == null) return 0;
    List<int[]> tiles = attack.getAffectedTiles(gx, gy, dir[0], dir[1]);
    for (int[] t : tiles) {
        int tx = t[0], ty = t[1];
        if (!world.isInBounds(tx, ty)) continue;
        for (Unit u : world.getUnitsAt(tx, ty)) {
            if (u != this && !u.isDead()) hits++;
        }
    }
    return hits;
}


private boolean attackHitsAnyUnit(int gx, int gy, int dx, int dy, GameWorld world) {
    if (attack == null) return false;
    List<int[]> tiles = attack.getAffectedTiles(gx, gy, dx, dy);
    for (int[] t : tiles) {
        int tx = t[0], ty = t[1];
        if (!world.isInBounds(tx, ty)) continue;
        for (Unit u : world.getUnitsAt(tx, ty)) {
            if (u != this && !u.isDead()) return true;
        }
    }
    return false;
}


@Override
protected boolean findBestAttackTarget(GameWorld world) {
    // If we have a recorded aggressor, try to pick a direction that hits them
    if (firstAggressor != null && !firstAggressor.isDead()) {
        int[] delta = getOptimalAttackDirection(gridX, gridY, world, firstAggressor);
        if (delta == null) return false;

        // Validate that the attack would hit at least one unit (unit-aware)
        if (!attackHitsAnyUnit(gridX, gridY, delta[0], delta[1], world)) {
            return false;
        }

        // set per-attack state (if aggressor is a Mech, we store it; otherwise leave null)
        currentAttackTarget = (firstAggressor instanceof Mech) ? (Mech) firstAggressor : null;
        currentAttackDX = delta[0];
        currentAttackDY = delta[1];
        return true;
    }
    return false;
}
private boolean willHitUnit(int gx, int gy, int[] dir, Unit target, GameWorld world) {
    if (attack == null || target == null || target.isDead()) return false;
    int tx = target.getGridX();
    int ty = target.getGridY();
    List<int[]> tiles = attack.getAffectedTiles(gx, gy, dir[0], dir[1]);
    for (int[] t : tiles) {
        if (t[0] == tx && t[1] == ty) return true;
    }
    return false;
}


@Override
public void addStatusEffect(StatusEffect effect) {
    // Prevent status effects if this NPC is immune
    if (!canBeAffectedByStatus || effect == null) return;
    super.addStatusEffect(effect);
}

@Override
public void addStatusEffect(StatusEffect effect, GameWorld world) {
    // Prevent status effects if this NPC is immune
    if (!canBeAffectedByStatus || effect == null) return;
    super.addStatusEffect(effect, world);
}


    /** ✅ Controls whether enemies can target this NPC */
    public void setTargetableByEnemies(boolean value) {
        targetableByEnemies = value;
    }

    /** ✅ Returns whether this NPC can be targeted by enemies */
    public boolean isTargetableByEnemies() {
        return targetableByEnemies;
    }    

}
