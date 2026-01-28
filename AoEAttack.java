import greenfoot.*;
import java.util.List;
import java.util.ArrayList;
import java.util.Set;
import java.util.HashSet;

/**
 * Represents an Area-of-Effect (AoE) attack that can hit multiple tiles in a line
 * and with a configurable width. The attack propagates forward for a set range,
 * and can be blocked by tile effects that prevent attacks.
 * 
 * <p>AoE attacks differ from standard attacks in that they affect a wider region,
 * potentially hitting multiple units across several adjacent tiles.</p>
 * @author Joshua Stevens
 */
public class AoEAttack extends Attack {
    
    /** The width of the AoE in tiles (perpendicular spread). */
    private int width;  
    
    /** Keeps track of all units that have already been affected by this attack. */
    private Set<Unit> affectedUnits = new HashSet<>();
    
    /**
     * Constructs an AoEAttack with the given parameters.
     * 
     * @param source the unit performing the attack
     * @param damage the damage dealt per hit
     * @param range  how far the attack extends in tiles
     * @param width  the number of tiles wide the AoE extends per row (minimum 1)
     * @param critRate the critical hit chance (0-100)
     * @param isHeal whether this attack heals instead of dealing damage
     */
    public AoEAttack(Unit source, int damage, int range, int width, double critRate, boolean isHeal) {
        super(source, source.getModifiedDamage(damage), range, critRate);
        this.width = Math.max(1, width);
        this.isHeal = isHeal;
    }
    /**
     * Returns the AoE width in tiles.
     * 
     * @return the width of the AoE
     */
    public int getWidth() { return width; }
    
    /**
     * Modifies the AoE width by the given delta.
     */
    public void modifyWidth(int delta) {
        width = Math.max(1, width + delta);
    }
    
    /**
     * Sets the AoE width to a specific value.
     */
    public void setWidth(int newWidth) {
        width = Math.max(1, newWidth);
    }
    
    // === Stop propagation forward if blocked ===
    boolean allowOneMoreStep = false;
    boolean usedBonusStep = false;
    boolean blockedByUnit = false;
    /**
     * Computes all tiles affected by this AoE attack based on the attacker’s position,
     * attack direction, range, and width.
     * 
     * <p>The pattern expands outward in the given direction, adding perpendicular spread
     * to simulate a wider area of impact. The propagation stops early if a tile
     * blocks attacks via {@code TileEffect.blocksAttack()}.</p>
     * 
     * @param gx the grid X coordinate of the attack’s origin
     * @param gy the grid Y coordinate of the attack’s origin
     * @param dx the normalized X direction (−1, 0, or 1)
     * @param dy the normalized Y direction (−1, 0, or 1)
     * @return a list of integer arrays representing affected tile coordinates {x, y}
     */
@Override
public List<int[]> getAffectedTiles(int gx, int gy, int dx, int dy) {
    GameWorld world = (GameWorld)source.getWorld();
    List<int[]> tiles = new ArrayList<>();

    if (dx == 0 && dy == 0) return tiles;
    if (dx != 0) dx = Integer.signum(dx);
    if (dy != 0) dy = Integer.signum(dy);

    int effWidth = width;
    if (dx != 0 && dy != 0 && effWidth >= 3 && (effWidth % 2 == 1)) effWidth--;

    boolean even = (effWidth % 2 == 0);
    int half = effWidth / 2;
    int perpSign = 1;

    if (source instanceof Mech) {
        int centerX = world.gridToPixelX(gx);
        int centerY = world.gridToPixelY(gy);
        int dragX = source.getLastDragPixelX();
        int dragY = source.getLastDragPixelY();
        if (dx != 0) perpSign = Integer.compare(dragY - centerY, 0);
        else if (dy != 0) perpSign = Integer.compare(dragX - centerX, 0);
    }

    if (perpSign == 0) perpSign = 1;

    for (int f = 1; f <= range; f++) {
        int fx = gx + dx*f;
        int fy = gy + dy*f;

        // --- HARD BLOCK (TileEffect) ---
        boolean hardBlock = false;
        for (TileEffect effect : world.getTileEffectsAt(fx, fy)) {
            if (effect.blocksAttack(source, fx, fy, world)) {
                hardBlock = true;
                break;
            }
        }
        if (hardBlock) break; // tile effect blocks ATTACK BEFORE TILE

        boolean unitBlock = false;
        List<Unit> units = world.getUnitsAt(fx, fy);
        for (Unit u : units) {
            if (u.blocksAttack()) {
                unitBlock = true;  // but still HIT this tile
                break;
            }
        }

        // --- BUILD THE WIDTH SPREAD ---
        if (!even) {
            for (int o = -half; o <= half; o++) {
                int tx = fx, ty = fy;
                if (dx != 0) ty += o;
                if (dy != 0) tx += o;
                if (tx == gx && ty == gy) continue;

                // Tile-effects block that specific tile only
                boolean tileBlocked = false;
                for (TileEffect e : world.getTileEffectsAt(tx, ty)) {
                    if (e.blocksAttack(null, tx, ty, world)) {
                        tileBlocked = true;
                        break;
                    }
                }
                if (!tileBlocked) tiles.add(new int[]{tx, ty});
            }
        } else {
            for (int o = 0; o < effWidth; o++) {
                int tx = fx, ty = fy;
                if (dx != 0) ty += (perpSign > 0) ? o : -o;
                else if (dy != 0) tx += (perpSign > 0) ? o : -o;

                boolean tileBlocked = false;
                for (TileEffect e : world.getTileEffectsAt(tx, ty)) {
                    if (e.blocksAttack(null, tx, ty, world)) {
                        tileBlocked = true;
                        break;
                    }
                }
                if (!tileBlocked) tiles.add(new int[]{tx, ty});
            }
        }

        // ✅ STOP PROPAGATION AFTER HITTING A WALL UNIT
        if (unitBlock) break;
    }

    return tiles;
}



}   