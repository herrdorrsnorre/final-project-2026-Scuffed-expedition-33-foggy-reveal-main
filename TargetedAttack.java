import greenfoot.*;
import java.util.List;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
/**
 * Represents a targeted attack in the game that affects a specific area centered
 * on a target tile, defined by a radius and optional minimum range.
 * 
 * <p>This attack type is typically used for abilities or weapons that hit a 
 * designated tile and optionally affect neighboring tiles within the radius.
 * Tiles within {@code minRange} from the attacker cannot be targeted.</p>
 * @author Joshua Stevens
 */
public class TargetedAttack extends Attack {
    /** Radius of the effect around the target tile. 0 = 1x1, 1 = 3x3, 2 = 5x5, etc. */
    private int radius;
        
    /** Minimum range before the attack can target a tile. 0 = adjacent tiles allowed. */
    private int minRange; 
    
    private boolean obeysLineOfSight = false;

    /**
     * Constructs a new TargetedAttack.
     * 
     * @param source the unit performing the attack
     * @param damage the damage dealt by the attack
     * @param range  the maximum distance from the attacker
     * @param radius the radius around the target tile affected
     * @param minRange the minimum range from the attacker required to target
     * @param critRate the critical hit chance (0-100)
     * @param obeysLineOfSight whether this attack requires line of sight
     * @param isHeal whether this attack heals instead of dealing damage
     */
    public TargetedAttack(Unit source, int damage, int range, int radius, int minRange, double critRate, boolean obeysLineOfSight, boolean isHeal) {
        super(source, source.getModifiedDamage(damage), range, critRate);
        this.radius = Math.max(0, radius);
        this.minRange = Math.max(0, minRange);
        this.obeysLineOfSight = obeysLineOfSight;
        this.isHeal = isHeal;
    }
    /** Returns the attack's radius. */
    public int getRadius() { return radius; }
    /** Returns the attack's minimum range. */
    public int getMinRange() { return minRange; }
    public boolean getLineOfSight() { 
        return obeysLineOfSight;
    }
    
    /**
     * Modifies the attack radius by the given delta.
     */
    public void modifyRadius(int delta) {
        radius = Math.max(0, radius + delta);
    }
    
    /**
     * Sets the attack radius to a specific value.
     */
    public void setRadius(int newRadius) {
        radius = Math.max(0, newRadius);
    }
    
    /**
     * Modifies the minimum attack range by the given delta.
     */
    public void modifyMinRange(int delta) {
        minRange = Math.max(0, minRange + delta);
    }
    
    /**
     * Sets the minimum range to a specific value.
     */
    public void setMinRange(int newMinRange) {
        minRange = Math.max(0, newMinRange);
    }
    
    /**
     * Sets whether this attack obeys line of sight.
     */
    public void setLineOfSight(boolean value) {
        this.obeysLineOfSight = value;
    }
    
    /**
     * Returns a list of grid coordinates affected by this attack.
     * 
     * <p>The attack affects a square area of tiles around the target tile, defined by {@code radius}.
     * Tiles that are blocked by {@link TileEffect} are skipped. Tiles within {@code minRange} from
     * the attacker are also skipped.</p>
     * 
     * @param gx the attacker's grid X coordinate
     * @param gy the attacker's grid Y coordinate
     * @param dx the X direction offset to the target tile
     * @param dy the Y direction offset to the target tile
     * @return a list of integer arrays representing affected tile coordinates {x, y}
     */
@Override
public List<int[]> getAffectedTiles(int gx, int gy, int dx, int dy) {
    List<int[]> tiles = new ArrayList<>();
    GameWorld world = (GameWorld) source.getWorld();

    int targetX = gx + dx;
    int targetY = gy + dy;

    int distance = Math.max(Math.abs(dx), Math.abs(dy));
    if (distance <= minRange) return tiles;

    // If target tile has a blocking TileEffect -> it's never affected and it blocks everything
    for (TileEffect e : world.getTileEffectsAt(targetX, targetY)) {
        if (e.blocksAttack(null, targetX, targetY, world)) {
            return tiles; // empty
        }
    }

    // --- NEW: Line-of-sight blocking ---
    if (obeysLineOfSight) {
        int dirX = Integer.signum(dx);
        int dirY = Integer.signum(dy);

        int cx = gx;
        int cy = gy;

        // Step toward the target, stopping before reaching it
        for (int s = 1; s < distance; s++) {
            cx += dirX;
            cy += dirY;

            if (!world.isInBounds(cx, cy)) return tiles;

            // Check tile effects that block sight
            for (TileEffect e : world.getTileEffectsAt(cx, cy)) {
                if (e.blocksSight()) {
                    return tiles; // line of sight blocked
                }
            }

            // Check units that block sight
            for (Unit u : world.getUnitsAt(cx, cy)) {
                if (u.blocksLineOfSight()) {
                    return tiles; // line of sight blocked
                }
            }
        }
    }
    // If the target tile contains a blocking unit (e.g. a destructible wall),
    // include only the center tile and DO NOT spread to neighbors.
    for (Unit u : world.getUnitsAt(targetX, targetY)) {
        if (u.blocksAttack()) {
            tiles.add(new int[]{targetX, targetY});
            return tiles;
        }
    }

    // Normal case: build the square but clip any tile that is behind a blocker.
    for (int ox = -radius; ox <= radius; ox++) {
        for (int oy = -radius; oy <= radius; oy++) {

            int tx = targetX + ox;
            int ty = targetY + oy;

            if (!world.isInBounds(tx, ty)) continue;

            // Skip tiles that have a blocking TileEffect (they are not affected and they block)
            boolean blockedByTileEffect = false;
            for (TileEffect e : world.getTileEffectsAt(tx, ty)) {
                if (e.blocksAttack(null, tx, ty, world)) {
                    blockedByTileEffect = true;
                    break;
                }
            }
            if (blockedByTileEffect) continue;

            // Check whether there is any blocking unit or tile-effect strictly BETWEEN
            // the center and this tile. If so, skip this tile.
            int dirX = Integer.signum(ox);
            int dirY = Integer.signum(oy);

            int steps = Math.max(Math.abs(ox), Math.abs(oy));
            boolean blockedBefore = false;
            int cx = targetX;
            int cy = targetY;

            // step strictly before the target tile (1..steps-1)
            for (int s = 1; s < steps; s++) {
                cx += dirX;
                cy += dirY;

                if (!world.isInBounds(cx, cy)) { blockedBefore = true; break; }

                // tile-effect in the path blocks propagation
                for (TileEffect e : world.getTileEffectsAt(cx, cy)) {
                    if (e.blocksAttack(null, cx, cy, world)) {
                        blockedBefore = true;
                        break;
                    }
                }
                if (blockedBefore) break;

                // unit in the path that blocks attacks stops propagation (but that unit tile itself would have been included
                // if it were the target in another iteration)
                for (Unit u : world.getUnitsAt(cx, cy)) {
                    if (u.blocksAttack()) {
                        blockedBefore = true;
                        break;
                    }
                }
                if (blockedBefore) break;
            }

            if (blockedBefore) continue;

            // At this point there is no blocker strictly between center and this tile.
            // If the tile itself contains a blocking Unit, we *include* it (hit the wall),
            // but the logic above ensured we won't include tiles beyond (because they'd find this wall in their "blockedBefore").
            tiles.add(new int[]{tx, ty});
        }
    }

    return tiles;
}



    /**
     * Executes the attack on the affected tiles, applying damage to units and
     * triggering any associated status effects.
     * 
     * @param world the current game world
     * @param gx the attacker's grid X coordinate
     * @param gy the attacker's grid Y coordinate
     * @param dx the X direction offset to the target tile
     * @param dy the Y direction offset to the target tile
     */
    @Override
    public void execute(GameWorld world, int gx, int gy, int dx, int dy) {
        if (source == null || source.isDead()) return;
        Set<Unit> affectedUnits = new HashSet<>(); // track units hit only once
        List<int[]> tiles = getAffectedTiles(gx, gy, dx, dy);

        for (int[] t : tiles) {
            int tx = t[0], ty = t[1];

            if (!world.isInBounds(tx, ty)) continue;

            // Apply damage/healing and effects to units on this tile
            for (Unit u : world.getUnitsAt(tx, ty)) {
                if (u != source && !affectedUnits.contains(u)) {
                    int damageOrHeal = source.getModifiedDamage(calculateDamage());
                    if (isHeal) {
                        u.heal(damageOrHeal);
                    } else {
                        u.takeDamage(damageOrHeal);
                        if (u instanceof NPC && source instanceof Enemy) {
                            NPC npc = (NPC) u;
                            npc.registerAttacker((Enemy) source);
                        }
                        if (u instanceof NPC && source instanceof Mech) {
                            try {
                                ((NPC)u).registerAttacker((Mech) source);
                            } catch (ClassCastException ignored) {}
                        }
                    }
                    affectedUnits.add(u);

                    for (StatusEffect effect : effects) {
                        StatusEffect copy = effect.copy();
                        if (copy instanceof UnitEffect) {
                            u.addStatusEffect(copy, world);
                        }
                    }
                }
            }

            // Apply tile effects if any
            for (StatusEffect effect : effects) {
                StatusEffect copy = effect.copy();
                if (copy instanceof TileEffect tileEffect) {
                    tileEffect.setGridPosition(tx, ty);
                    world.addTileEffect(tileEffect, tx, ty);
                    tileEffect.onApply(null, world);
                    tileEffect.spawnVisual(world);
                }
            }
        }
        world.updateVisibility();

    }

    /**
     * Displays a preview of the attack on the game grid using {@link ArrowIndicator}.
     * 
     * @param world the current game world
     * @param gx the attacker's grid X coordinate
     * @param gy the attacker's grid Y coordinate
     * @param dx the X direction offset to the target tile
     * @param dy the Y direction offset to the target tile
     */
    @Override
    public void showPreview(GameWorld world, int gx, int gy, int dx, int dy) {
        List<int[]> tiles = getAffectedTiles(gx, gy, dx, dy);
        for (int[] t : tiles) {
            int tx = t[0], ty = t[1];
            ArrowIndicator ind = new ArrowIndicator(source, this);
            ind.setGridPosition(gx, gy, dx, dy);

            world.addObject(ind,
                world.gridToPixelX(tx),
                world.gridToPixelY(ty));
        }
    }
}
