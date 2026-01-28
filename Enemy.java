import greenfoot.*;
import java.util.List;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.Queue;
/**
 * Base class for all enemy units.
 * Handles autonomous movement, attack targeting,
 * and state-based behavior each turn.
 * @author Joshua Stevens
 */
public abstract class Enemy extends Unit {
    /** Internal state machine for AI actions. */

    private enum State { WAITING, MOVING, SHOW_INDICATOR, ATTACKING, DONE }
    private State state = State.WAITING;

    private Unit target;
    protected int moveStepsRemaining;
    protected int moveDirX, moveDirY;
    // Attack and indicator fields
    private List<ArrowIndicator> attackIndicators = new ArrayList<>();
    private int attackIndex = 0; 
    private int attacksRemaining;
    private int attackDelay = 10;
    private static final int ATTACK_COOLDOWN = 10; 
    private int stuckCounter = 0;
    private static final int MAX_STUCK_FRAMES = 10; 

    private final Color arrowColor = new Color(255, 0, 0, 150);
    // Per-attack state tracking
    protected int currentAttackDX = 0;
    protected int currentAttackDY = 0;
    protected Unit currentAttackTarget = null;
    private boolean indicatorShown = false;
    protected List<int[]> currentPath = new ArrayList<>();
    protected int pathIndex = 0;
    // last tile we moved to during this turn — prevents immediate back-and-forth
    private int lastMovedToX = -9999;
    private int lastMovedToY = -9999;
    private int tileSize;
    private String imagePath;
    /**
     * Constructs an enemy with given stats and sprite.
     * 
     * @param health         maximum health
     * @param moveRange      number of tiles it can move per turn
     * @param attacksPerTurn number of attacks per turn
     * @param imagePath      image file path for sprite
     */
    public Enemy(int health, int moveRange, int attacksPerTurn, String imagePath) {
        super(health, moveRange, attacksPerTurn);
        this.imagePath = imagePath;
    }
    
    protected void addedToWorld(GameWorld w) {
        tileSize = w.getTileSize();
        GreenfootImage enemy = new GreenfootImage(imagePath);
        enemy.scale(tileSize*4/5, tileSize*4/5);
        setImage(enemy);
    }
    
    protected void addedToWorld(World w) {
        if (w instanceof GameWorld) {
            GameWorld gw = (GameWorld) w;
            gw.registerEnemySpawned(this);
            tileSize = gw.getTileSize();
            GreenfootImage enemy = new GreenfootImage(imagePath);
            enemy.scale(tileSize * 4 / 5, tileSize * 4 / 5);
            setImage(enemy);
        }
    }

    @Override
    protected void die() {
        World world = getWorld();
        if (world instanceof GameWorld) {
            ((GameWorld) world).registerEnemyDefeated(this);
        }
        super.die();
    }

    // --- Refactored: decides movement using getAffectedTiles as the source of truth ---
    protected void decideMove(GameWorld world) {
        Unit moveTarget = getNearestAttackableUnit();
        if (moveTarget == null) { 
            moveStepsRemaining = 0; 
            currentPath = null;
            pathIndex = 0;

            return; 
        }
    
        int maxSteps = (int)Math.min(getEffectiveMoveRange(), movesLeft);
    
        if (attack instanceof TargetedAttack ta) {
            int dx = moveTarget.getGridX() - gridX;
            int dy = moveTarget.getGridY() - gridY;
            int dist = Math.max(Math.abs(dx), Math.abs(dy));
        
            int minR = ta.getMinRange();
            int maxR = getEffectiveAttackRange();
        
            // ✅ Only skip movement if ACTUAL target is in valid range
            if (dist >= minR && dist <= maxR && 
                attackHitsSomething(gridX, gridY, dx, dy, world)) {
                moveStepsRemaining = 0;
                currentPath = null;
                pathIndex = 0;

                return;
            }
    
            // If too close, retreat
            if (dist < minR) {
                boolean retreated = retreatFromTarget(world, moveTarget, minR, maxSteps);
                if (retreated) return;
            }
        }
    
        // Otherwise, move closer using pathfinding
        int tx = moveTarget.getGridX();
        int ty = moveTarget.getGridY();
        currentPath = findPathToTarget(tx, ty, world);
        if (currentPath == null || currentPath.size() <= 1) { 
            moveStepsRemaining = 0; 
            currentPath = null;
            pathIndex = 0;

            return; 
        }
    
        int stepsToMove = Math.min(maxSteps, currentPath.size() - 1);
        pathIndex = 1;
        int[] nextTile = currentPath.get(pathIndex);
        moveDirX = nextTile[0] - gridX;
        moveDirY = nextTile[1] - gridY;
        moveStepsRemaining = stepsToMove;
    }
    
    
    
    /** Updates moveDirX/Y to the next step along currentPath */
    private void updateNextMoveStep() {
        if (currentPath == null || pathIndex >= currentPath.size()) {
            moveDirX = 0;
            moveDirY = 0;
            moveStepsRemaining = 0;
            currentPath = null;
            pathIndex = 0;

            return;
        }
        int[] next = currentPath.get(pathIndex);
        moveDirX = next[0] - gridX;
        moveDirY = next[1] - gridY;
    }
    
    /**
     * BFS pathfinding from current grid to target grid.
     * - Uses grid dimensions from world.getWidth()/getHeight() only if those are grid counts.
     * - Avoids diagonal corner-cutting.
     * - Returns path starting with current tile [gridX,gridY] and ending at [targetX,targetY].
     */
    protected List<int[]> findPathToTarget(int targetX, int targetY, GameWorld world) {
        // be defensive about world bounds: prefer gridCount if available
        int width = world.getGridWidth();
        int height = world.getGridHeight();
    
        // guard in case width/height are pixel-based: clamp target to sensible range
        if (targetX < 0 || targetX >= width || targetY < 0 || targetY >= height) {
            // target outside assumed bounds — return empty
            return new ArrayList<>();
        }
    
        boolean[][] visited = new boolean[width][height];
        int[][][] prev = new int[width][height][2];
        for (int x = 0; x < width; x++) for (int y = 0; y < height; y++) prev[x][y] = new int[]{-1, -1};
    
        Queue<int[]> q = new LinkedList<>();
        q.add(new int[]{gridX, gridY});
        visited[gridX][gridY] = true;
    
        int[][] dirs = {
            {1,0},{-1,0},{0,1},{0,-1},
            {1,1},{1,-1},{-1,1},{-1,-1}
        };
    
        while (!q.isEmpty()) {
            int[] p = q.poll();
            int x = p[0], y = p[1];
            if (x == targetX && y == targetY) break;
    
            for (int[] d : dirs) {
                int nx = x + d[0], ny = y + d[1];
    
                // bounds
                if (nx < 0 || nx >= width || ny < 0 || ny >= height) continue;
    
                // diagonal corner cutting prevention
                if (Math.abs(d[0]) + Math.abs(d[1]) == 2) {
                    int ax = x + d[0], ay = y; // horizontal neighbor
                    int bx = x, by = y + d[1]; // vertical neighbor
                    if ( (ax < 0 || ax >= width || ay < 0 || ay >= height) ||
                         (bx < 0 || bx >= width || by < 0 || by >= height) ) {
                        continue;
                    }
                    if (world.isTileOccupied(ax, ay) || world.isTileOccupied(bx, by)) continue;
                }
    
                // allow target tile even if occupied (so we can path to enemy/Mech)
                if (world.isTileOccupied(nx, ny) && !(nx == targetX && ny == targetY)) continue;
    
                if (visited[nx][ny]) continue;
                visited[nx][ny] = true;
                prev[nx][ny] = new int[]{x, y};
                q.add(new int[]{nx, ny});
            }
        }
    
        // if target unreachable, return empty list
        if (!visited[targetX][targetY]) return new ArrayList<>();
    
        ArrayList<int[]> path = new ArrayList<>();
        int cx = targetX, cy = targetY;
        while (!(cx == gridX && cy == gridY)) {
            path.add(0, new int[]{cx, cy});
            int[] pr = prev[cx][cy];
            if (pr[0] == -1) break;
            cx = pr[0]; cy = pr[1];
        }
        // include start position at front:
        path.add(0, new int[]{gridX, gridY});
        return path;
    }
    
    
    /**
     * Returns the nearest attackable unit (Mech or targetable NPC),
     * ignoring itself, other enemies, and untargetable NPCs.
     */
    protected Unit getNearestAttackableUnit() {
        GameWorld world = (GameWorld)getWorld();
        if (world == null) return null;
    
        List<Unit> units = world.getObjects(Unit.class);
        Unit nearest = null;
        int minDist = Integer.MAX_VALUE;
    
        for (Unit u : units) {
            if (!isValidAttackTarget(u)) continue;
            int dist = Math.max(Math.abs(u.getGridX() - gridX), Math.abs(u.getGridY() - gridY));
    
            if (dist < minDist) {
                minDist = dist;
                nearest = u;
            }
        }
    
        return nearest;
    }




     /**
     * Attempts to retreat away from the given target to maintain minimum attack range.
     * 
     * @return true if retreat movement was set, false otherwise
     */
    private boolean retreatFromTarget(GameWorld world, Unit target, int minRange, int maxSteps) {
        if (target == null || maxSteps <= 0) return false;
    
        int tx = target.getGridX();
        int ty = target.getGridY();
    
        int curDist = Math.max(Math.abs(tx - gridX), Math.abs(ty - gridY));
    
        int[][] directions = {
            {1,0},{-1,0},{0,1},{0,-1},
            {1,1},{1,-1},{-1,1},{-1,-1}
        };
    
        int bestDX = 0, bestDY = 0, bestStep = 0;
        int bestDist = curDist;
    
        for (int step = 1; step <= maxSteps; step++) {
            for (int[] d : directions) {
                int nx = gridX + d[0]*step;
                int ny = gridY + d[1]*step;
    
                if (!world.isValidTile(nx, ny) || world.isTileOccupied(nx, ny)) continue;
    
                int newDist = Math.max(Math.abs(tx - nx), Math.abs(ty - ny));
    
                // ✅ prefer moves that increase distance, but allow moving away even if distance stays same
                if (newDist > bestDist || (bestStep == 0 && newDist >= minRange)) {
                    bestDX = d[0];
                    bestDY = d[1];
                    bestStep = step;
                    bestDist = newDist;
                }
            }
        }
    
        // --- fallback: if no step found, try moving to any adjacent tile that increases distance even by 0 ---
        if (bestStep == 0) {
            for (int[] d : directions) {
                int nx = gridX + d[0];
                int ny = gridY + d[1];
                if (!world.isValidTile(nx, ny) || world.isTileOccupied(nx, ny)) continue;
                int newDist = Math.max(Math.abs(tx - nx), Math.abs(ty - ny));
                if (newDist >= minRange) {
                    bestDX = d[0];
                    bestDY = d[1];
                    bestStep = 1;
                    break;
                }
            }
        }
    
        if (bestStep == 0) return false;
    
        moveDirX = bestDX;
        moveDirY = bestDY;
        moveStepsRemaining = bestStep;
        return true;
    }



    /**
     * Clears state flags at the end of a turn and resets attack counters.
     */    
    public void clearTurnFlag() {
        state = State.WAITING;
        target = null;
        resetMoves();
        resetAttacks();
        attacksRemaining = getAttacksPerTurn();
        attackIndicators.clear();
        attackIndex = 0;
    
        // reset per-attack state
        currentAttackDX = 0;
        currentAttackDY = 0;
        currentAttackTarget = null;
        indicatorShown = false;
        attackDelay = ATTACK_COOLDOWN;
    }
        
    // --- Refactored: returns the nearest attackable target that can actually be hit ---
    private Unit getActiveTarget() {
        GameWorld world = (GameWorld)getWorld();
        if (world == null || attack == null) return null;
    
        List<Unit> units = world.getObjects(Unit.class);
        Unit best = null;
        int bestDist = Integer.MAX_VALUE;
    
        for (Unit u : units) {
            if (!isValidAttackTarget(u)) continue;
    
            int dx = u.getGridX() - gridX;
            int dy = u.getGridY() - gridY;
            int dist = Math.max(Math.abs(dx), Math.abs(dy));
    
            if (attack instanceof TargetedAttack ta) {
                // Only consider targets that can actually be hit
                List<int[]> tiles = ta.getAffectedTiles(gridX, gridY, dx, dy);
                if (tiles.isEmpty()) continue;
            } else {
                if (dist > attack.getRange()) continue;
            }
    
            if (dist < bestDist) {
                best = u;
                bestDist = dist;
            }
        }
    
        return best;
    }
    
    private boolean isValidAttackTarget(Unit u) {
        if (u == null || u == this || u.isDead()) return false;
    
        // Skip other Enemies (except NPCs that are targetable)
        if (u instanceof Enemy) {
            if (!(u instanceof NPC && ((NPC)u).isTargetableByEnemies())) {
                return false;
            }
        }
    
        // Allow Mechs or targetable NPCs only
        if (u instanceof Mech) return true;
        if (u instanceof NPC) return ((NPC)u).isTargetableByEnemies();
    
        return false;
    }
    
        
        /** Sets currentAttackTarget, currentAttackDX/DY. Returns true if a target was acquired. */
    protected boolean findBestAttackTarget(GameWorld world) {
        Unit target = getActiveTarget();
    
        // --- add this null check ---
        if (target == null) {
            currentAttackTarget = null;
            currentAttackDX = 0;
            currentAttackDY = 0;
            return false; // no valid target
        }
    
    
        int[] delta = getOptimalAttackDirection(gridX, gridY, world, target);
    
        if (!attackHitsSomething(gridX, gridY, delta[0], delta[1], world)) {
            currentAttackTarget = null;
            currentAttackDX = 0;
            currentAttackDY = 0;
            return false;
        }
    
        currentAttackTarget = target;
        currentAttackDX = delta[0];
        currentAttackDY = delta[1];
        return true;
    }
    
        
    /**
     * Performs a single AI step — handles movement, targeting, and attacks.
     * Called once per frame during the enemy’s active turn.
     */
    public void actEnemyStep() {
    
        if (state == State.DONE) {
            return;
        }
    
        GameWorld world = (GameWorld) getWorld();
        if (world == null) {
            state = State.DONE;
            return;
        }
    
        // --- FAIL-SAFE: if no moves left and no attacks possible, end turn ---
        if (moveStepsRemaining <= 0 && (!canAttack() || attacksRemaining <= 0)) {
            state = State.DONE;
            clearIndicators();
            currentAttackTarget = null;
            return;
        }
    
        switch (state) {
    
            case WAITING:
                startTurnForUnit();
                attacksRemaining = getAttacksPerTurn();
                attackIndex = 0;
                moveStepsRemaining = 0;
                currentPath = null;
                pathIndex = 0;

    
                currentAttackTarget = null;
                currentAttackDX = 0;
                currentAttackDY = 0;
                indicatorShown = false;
                attackDelay = ATTACK_COOLDOWN;
    
                decideMove(world);
                state = (moveStepsRemaining > 0) ? State.MOVING : State.SHOW_INDICATOR;
                break;
    
            case MOVING:
                if (moveStepsRemaining > 0 && canMove()) {
                    int nx = gridX + moveDirX;
                    int ny = gridY + moveDirY;
    
                    if (world.isValidTile(nx, ny) && !world.isTileOccupied(nx, ny)) {
                        if (moveWithTileEffects(nx, ny)) {
                            moveStepsRemaining--;
    
                            if (currentPath != null && !currentPath.isEmpty()) {
                                pathIndex++;
                            }
    
                            if (currentPath != null && pathIndex < currentPath.size()) {
                                int[] nextStep = currentPath.get(pathIndex);
                                moveDirX = nextStep[0] - gridX;
                                moveDirY = nextStep[1] - gridY;
                            }
    
                        } else {
                            moveStepsRemaining = 0;
                            currentPath = null;
                            pathIndex = 0;
                        }
                    } else {
                        moveStepsRemaining = 0;
                        currentPath = null;
                        pathIndex = 0;
                    }
                } else if (moveStepsRemaining > 0 && !canMove()) {
                    // Can't move anymore (out of movement points, stunned, etc.) - stop trying
                    moveStepsRemaining = 0;
                    currentPath = null;
                    pathIndex = 0;
                }
    
                if (moveStepsRemaining <= 0) {
                    state = State.SHOW_INDICATOR;
                }
                break;
    
            case SHOW_INDICATOR:
                Mech closest = getNearestMech();
                int minRange = (attack != null) ? attack.getMinRange() : 1;
                int distToClosest = (closest != null)
                    ? Math.max(Math.abs(closest.getGridX() - gridX),
                               Math.abs(closest.getGridY() - gridY))
                    : Integer.MAX_VALUE;
    
                if (!findBestAttackTarget(world)) {
                    clearIndicators();
                    state = State.DONE;
                    break;
                }
    
                if (!canAttack() || attacksRemaining <= 0) {
                    clearIndicators();
                    state = State.DONE;
                    break;
                }
    
                if (attack instanceof TargetedAttack) {
                    TargetedAttack tAttack = (TargetedAttack) attack;
                    Unit closestTarget = getActiveTarget();
                    if (closestTarget != null) {
                        int dist = Math.max(Math.abs(closestTarget.getGridX() - gridX),
                                Math.abs(closestTarget.getGridY() - gridY));
                        if (dist <= tAttack.getMinRange()) {
                            boolean retreated = retreatFromTarget(world, closestTarget, tAttack.getMinRange(),
                                    (int) getEffectiveMoveRange());
                            state = retreated ? State.MOVING : State.DONE;
                            currentAttackTarget = null;
                            if (!retreated) clearIndicators();
                            break;
                        }
                    }
                }
    
                // Show attack indicator
                clearIndicators();
                ArrowIndicator ai = new ArrowIndicator(this, attack, arrowColor);
                world.addObject(ai, getX(), getY());
                ai.setGridPosition(gridX, gridY, currentAttackDX, currentAttackDY);
                attackIndicators.add(ai);
                indicatorShown = true;
    
                attackDelay = ATTACK_COOLDOWN;
                state = State.ATTACKING;
                break;
    
            case ATTACKING:
    
                if (!canAttack() || attacksRemaining <= 0) {
                    clearIndicators();
                    currentAttackTarget = null;
                    state = State.DONE;
                    break;
                }
    
                if (currentAttackTarget == null || currentAttackTarget.isDead()
                        || (currentAttackTarget instanceof NPC && !((NPC) currentAttackTarget).isTargetableByEnemies())) {
                    clearIndicators();
                    if (!findBestAttackTarget(world)) {
                        state = State.DONE;
                        break;
                    }
                }
    
                if (attack instanceof TargetedAttack) {
                    TargetedAttack tAttack = (TargetedAttack) attack;
                    int dist = Math.max(Math.abs(currentAttackTarget.getGridX() - gridX),
                            Math.abs(currentAttackTarget.getGridY() - gridY));
                    if (dist <= tAttack.getMinRange()) {
                        boolean retreated = retreatFromTarget(world, currentAttackTarget, tAttack.getMinRange(),
                                (int) getEffectiveMoveRange());
                        clearIndicators();
                        currentAttackTarget = null;
                        state = retreated ? State.MOVING : State.DONE;
                        break;
                    }
                }
    
                if (attackDelay > 0) {
                    attackDelay--;
                    break;
                }
    
                attack.execute(world, gridX, gridY, currentAttackDX, currentAttackDY);
                spendAttack();
                clearIndicators();
                currentAttackTarget = null;
                indicatorShown = false;
    
                if (!canAttack() || attacksRemaining <= 0 || !findBestAttackTarget(world)) {
                    state = State.DONE;
                } else {
                    state = State.SHOW_INDICATOR;
                }
                break;
        }
    }

    /**
     * Removes any existing visual attack indicators.
     */
    protected void clearIndicators() {
        for (ArrowIndicator aind : attackIndicators) {
            aind.remove();
        }
        attackIndicators.clear();
        indicatorShown = false;
    }

    
    // --- Refactored: computes DX/DY to a tile that can be hit, outside minRange ---
    protected int[] getOptimalAttackDirection(int gx, int gy, GameWorld world, Unit target) {
        if (target == null) return new int[]{0,0};
    
        if (attack instanceof TargetedAttack ta) {
            int dx = target.getGridX() - gx;
            int dy = target.getGridY() - gy;
    
            // Step 1: Clamp to max range
            int maxRange = getEffectiveAttackRange();
            int dist = Math.max(Math.abs(dx), Math.abs(dy));
            if (dist > maxRange) {
                dx = dx * maxRange / dist;
                dy = dy * maxRange / dist;
            }
    
            // Step 2: Ensure outside minRange
            int minRange = ta.getMinRange();
            dist = Math.max(Math.abs(dx), Math.abs(dy));
            if (dist < minRange) {
                int signX = Integer.signum(dx);
                int signY = Integer.signum(dy);
                dx = signX * minRange;
                dy = signY * minRange;
            }
    
            // Step 3: Pick a tile that actually hits something
            List<int[]> affected = ta.getAffectedTiles(gx, gy, dx, dy);
            if (affected.isEmpty()) {
                // fallback: try first valid direction among neighbors
                int[][] dirs = { {1,0},{-1,0},{0,1},{0,-1},{1,1},{1,-1},{-1,1},{-1,-1} };
                for (int[] d : dirs) {
                    affected = ta.getAffectedTiles(gx, gy, d[0], d[1]);
                    if (!affected.isEmpty()) {
                        dx = d[0]; dy = d[1];
                        break;
                    }
                }
            }
    
            return new int[]{dx, dy};
        }
    
        // --- fallback for basic attacks: straight line to target ---
        int dx = target.getGridX() - gx;
        int dy = target.getGridY() - gy;
        int dist = Math.max(Math.abs(dx), Math.abs(dy));
        int maxRange = getEffectiveAttackRange();
        if (dist > maxRange) {
            dx = dx * maxRange / dist;
            dy = dy * maxRange / dist;
        }
        return new int[]{dx, dy};
    }

    protected boolean isCloserToTarget(int[] candidate, int[] currentBest, int targetDX, int targetDY) {
        int candDist = Math.abs(targetDX - candidate[0]) + Math.abs(targetDY - candidate[1]);
        int bestDist = Math.abs(targetDX - currentBest[0]) + Math.abs(targetDY - currentBest[1]);
        return candDist < bestDist;
    }
    
    protected int countUnitsHit(int gx, int gy, int[] dir, GameWorld world) {
        int hits = 0;
        if (attack == null) return 0;
        List<int[]> tiles = attack.getAffectedTiles(gx, gy, dir[0], dir[1]);
    
        for (int[] t : tiles) {
            int tx = t[0], ty = t[1];
            if (!world.isInBounds(tx, ty)) continue;
            for (Unit u : world.getUnitsAt(tx, ty)) {
                if (u != this && !u.isDead()) {
                    // Only count Mechs or targetable NPCs
                    if (u instanceof Mech || (u instanceof NPC && ((NPC)u).isTargetableByEnemies())) {
                        hits++;
                    }
                }
            }
        }
        return hits;
    }
    
    
    protected boolean attackHitsSomething(int gx, int gy, int dx, int dy, GameWorld world) {
        List<int[]> tiles = attack.getAffectedTiles(gx, gy, dx, dy);
        for (int[] t : tiles) {
            int tx = t[0], ty = t[1];
            if (!world.isInBounds(tx, ty)) continue;
            for (Unit u : world.getUnitsAt(tx, ty)) {
                if (u != this && !u.isDead()) {
                    if (u instanceof Mech || (u instanceof NPC && ((NPC)u).isTargetableByEnemies())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean canAttackTargetFromHere(int gx, int gy, GameWorld world) {
        target = getActiveTarget();
        if (target==null) return false;
        int[] delta = getOptimalAttackDirection(gx, gy, world, target);
        return attackHitsSomething(gx, gy, delta[0], delta[1], world);
    }
    // --- rest of class unchanged, except clampToRange ---
    private int[] clampToRange(int dx, int dy) {
        int maxRange = getEffectiveAttackRange(); // ✅ use effective attack range
        int dist = Math.abs(dx) + Math.abs(dy);
        if (dist > maxRange) {
            if (dx != 0) dx = dx * maxRange / Math.abs(dx);
            if (dy != 0) dy = dy * maxRange / Math.abs(dy);
        }
        return new int[]{dx,dy};
    }
    /**
     * Returns the nearest valid Mech target.
     */
    private Mech getNearestMech() {
        List<Mech> mechs = getWorld().getObjects(Mech.class);
        Mech nearest = null; int minDist = Integer.MAX_VALUE;
        for (Mech m : mechs) {
            if (m.isDead()) continue;
            int dist = Math.abs(m.getGridX()-gridX) + Math.abs(m.getGridY()-gridY);
            if (dist < minDist) { minDist = dist; nearest = m; }
        }
        return nearest;
    }
    /**
     * @return current active attack target
     */
    public Unit getCurrentTarget() { return getActiveTarget(); }
    /**
     * @return true if the enemy has completed all actions this turn
     */
    public boolean hasEndedTurn() { return state==State.DONE; }
    /**
     * Force-sets whether this enemy has finished its turn.
     */
    public void setEndedTurn(boolean value) { state = value ? State.DONE : State.WAITING; }
    /**
     * @return number of remaining attacks for this turn
     */
    public int attacksLeft() {
        return Math.max(0, attacksRemaining);
    }
    /**
     * Reduces remaining attacks by one after each successful attack.
     */
    @Override
    public void spendAttack() {
        super.spendAttack(); // if Unit has logic
        attacksRemaining--;
    }

}
