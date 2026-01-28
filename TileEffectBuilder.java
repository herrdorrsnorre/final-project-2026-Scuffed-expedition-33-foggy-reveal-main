import java.util.Random;

/**
 * TileEffectBuilder is a utility class for generating and cloning 
 * tile effect configurations with point-based allocation.
 * It can generate three types of tile effects: BLOCKED, SLOW, and DAMAGE_FLOOR.
 * Each effect can be randomized based on allocated points and printed for debugging.
 * 
 * Usage examples:
 * <pre>
 * EffectConfig cfg = TileEffectBuilder.generate(TileEffectBuilder.Type.DAMAGE_FLOOR, 10);
 * TileEffectBuilder.printTileEffectConfigStats(cfg);
 * TileEffect effect = (TileEffect) cfg.create(null);
 * </pre>
 * @author Joshua Stevens
 */
public class TileEffectBuilder {

    /**
     * Enumeration of tile effect types supported by this builder.
     */
    public enum Type {
        BLOCKED,
        SLOW,
        DAMAGE_FLOOR
    }

    /** Random number generator used for point allocation and effect randomness. */
    private static final Random rand = new Random();

    // Create or load a fog image for blocked-tile visuals. If `Fog.png` isn't
    // available in the project assets, create a translucent generated image.
    private static greenfoot.GreenfootImage createFogImage() {
        try {
            greenfoot.GreenfootImage img = new greenfoot.GreenfootImage("Fog.png");
            if (img != null && img.getWidth() > 1 && img.getHeight() > 1) return img;
        } catch (Exception e) {
            // fallthrough to generated image
        }

        int size = 48;
        greenfoot.GreenfootImage gen = new greenfoot.GreenfootImage(size, size);
        gen.setColor(new greenfoot.Color(160, 160, 180, 160));
        gen.fillRect(0, 0, size, size);
        gen.setColor(new greenfoot.Color(200, 200, 220, 80));
        for (int i = 0; i < 6; i++) {
            int inset = 4 + i * 6;
            gen.fillOval(inset, inset, size - inset * 2, size - inset * 2);
        }
        return gen;
    }

    // ---------------------------------------------------------------------
    // PUBLIC FACTORY METHODS
    // ---------------------------------------------------------------------

    /**
     * Generates a random tile effect configuration of the specified type,
     * using the provided number of points for stat allocation.
     *
     * @param type   the type of tile effect to generate
     * @param points the number of points to allocate to the effect
     * @return a configured EffectConfig instance
     * @throws IllegalArgumentException if the type is unknown
     */
    public static EffectConfig generate(Type type, int points) {
        switch (type) {
            case BLOCKED: return generateBlocked(points);
            case SLOW: return generateSlowing(points);
            case DAMAGE_FLOOR: return generateDamageFloor(points);
            default: throw new IllegalArgumentException("Unknown tile effect type");
        }
    }

    /**
     * Creates a deep copy of an existing EffectConfig.
     * Useful if you want to reuse or modify an existing configuration independently.
     *
     * @param cfg the EffectConfig to clone
     * @return a new EffectConfig instance with the same stats
     * @throws IllegalArgumentException if the effect type cannot be cloned
     */
    public static EffectConfig clone(EffectConfig cfg) {
        if (cfg instanceof BlockedTileConfig b) {
            if (b.getImage() != null) {
                return new BlockedTileConfig(-1, b.blocksMovement, b.blocksAttack, b.blocksSight, new greenfoot.GreenfootImage(b.getImage()));
            }
            return new BlockedTileConfig(-1, b.blocksMovement, b.blocksAttack, b.blocksSight);
        } else if (cfg instanceof SlowingTileConfig s) {
            return new SlowingTileConfig(-1, s.getValue(), s.getIsSpeedup());
        } else if (cfg instanceof DamageFloorConfig d) {
            return new DamageFloorConfig(-1, d.getStepDamage(), d.getStartDamage(), d.getEndDamage(), false);
        }

        throw new IllegalArgumentException("Cannot clone this effect type.");
    }

    /**
     * Prints the stats of the given EffectConfig to the console.
     * Supports BLOCKED, SLOW, and DAMAGE_FLOOR types.
     *
     * @param cfg the EffectConfig to print
     */
    public static void printTileEffectConfigStats(EffectConfig cfg) {
        if (cfg instanceof BlockedTileConfig b) {
            //System.out.println("Type: BLOCKED");
            //System.out.println("Blocks Movement: " + b.blocksMovement);
            //System.out.println("Blocks Attack: " + b.blocksAttack);
            //System.out.println("Blocks Sight: " + b.blocksSight);
            //System.out.println("Point Cost: " + b.getPointCost());
        } 
        else if (cfg instanceof SlowingTileConfig s) {
            //System.out.println("Type: SLOW");
            //System.out.println("Value: " + s.getValue());
            //System.out.println("Is Speedup: " + s.getIsSpeedup());
            //System.out.println("Point Cost: " + s.getPointCost());
        } 
        else if (cfg instanceof DamageFloorConfig d) {
            //System.out.println("Type: DAMAGE_FLOOR");
            //System.out.println("Step Damage: " + d.getStepDamage());
            //System.out.println("Turn Start Damage: " + d.getStartDamage());
            //System.out.println("Turn End Damage: " + d.getEndDamage());
            //System.out.println("Point Cost: " + d.getPointCost());
        } 
        else {
            //System.out.println("Unknown EffectConfig type: " + cfg.getClass().getSimpleName());
        }
    }

    // ---------------------------------------------------------------------
    // PRIVATE TILE GENERATION METHODS
    // ---------------------------------------------------------------------

    /**
     * Generates a BLOCKED tile effect configuration based on point allocation.
     * Blocks movement by default and may block attacks if points allow.
     *
     * @param points the number of points to allocate
     * @return a configured BlockedTileConfig
     */
    private static BlockedTileConfig generateBlocked(int points) {
        boolean blocksMove = false;
        boolean blocksAttack = false;
        boolean blocksSight = false;

        // Increase flag cost to make single-flag (1/3) outcomes more common.
        // Each flag now costs 3 points to enable instead of 2.
        while (points > 0) {
            int roll = rand.nextInt(3);
            if (roll == 0 && !blocksAttack && points >= 3) {
                blocksAttack = true;
                points -= 3;
            } else if (roll == 1 && !blocksMove && points >= 3) {
                blocksMove = true;
                points -= 3;
            } else if (roll == 2 && !blocksSight && points >= 3) { 
                blocksSight = true ;
                points -= 3;
            }
            else {
                points--;
            }
        }

        // Ensure at least one blocking type is enabled
        if (!blocksMove && !blocksAttack && !blocksSight) {
            blocksMove = true;
        }

        // Prevent fully-blocking tiles (movement+attack+sight) here —
        // encounter terrain should only ever have 1-2 of the three flags.
        if (blocksMove && blocksAttack && blocksSight) {
            int drop = rand.nextInt(3);
            if (drop == 0) blocksMove = false;
            else if (drop == 1) blocksAttack = false;
            else blocksSight = false;
        }

        // Attach a fog image for terrain-blocked tiles (1-2 blocking flags)
        int flags = (blocksMove ? 1 : 0) + (blocksAttack ? 1 : 0) + (blocksSight ? 1 : 0);
        if (flags >= 1 && flags <= 2) {
            return new BlockedTileConfig(-1, blocksMove, blocksAttack, blocksSight,
                createFogImage() );
        }

        return new BlockedTileConfig(-1, blocksMove, blocksAttack, blocksSight);
    }

    /**
     * Generates a SLOW tile effect configuration based on point allocation.
     * Starts with a baseline slow value and increases it using points.
     * Base cost: 5 pts for 2x slow, then exponential: 3x=+5pts, 4x=+10pts, 5x=+20pts, etc.
     *
     * @param points the number of points to allocate
     * @return a configured SlowingTileConfig
     */
    private static SlowingTileConfig generateSlowing(int points) {
        int value = 2;  // Start at 2 (1 would be redundant - normal speed)
        boolean isSpeedup = false; // Always slowdown
        
        // Base cost of 5 points for the effect itself
        points -= 5;
        if (points < 0) points = 0;
        
        // Exponential cost for upgrades: each level costs double the previous
        // 3x = 5 pts, 4x = 10 pts, 5x = 20 pts, etc.
        int nextCost = 5;
        while (points >= nextCost) {
            value++;
            points -= nextCost;
            nextCost *= 2;  // Double the cost for next level
        }

        return new SlowingTileConfig(-1, value, isSpeedup);
    }

    /**
     * Generates a DAMAGE_FLOOR tile effect configuration based on point allocation.
     * Points are distributed between step damage, start-of-turn damage, and end-of-turn damage.
     *
     * @param points the number of points to allocate
     * @return a configured DamageFloorConfig
     */
    private static DamageFloorConfig generateDamageFloor(int points) {
        int stepDamage = 0;
        int startDamage = 0;
        int endDamage = 0;
        boolean isHeal = false; // Always damage

        while (points > 0) {
            int roll = rand.nextInt(3);
            if (roll == 0 && points >= 3) {
                stepDamage++;
                points -= 3;
            } else if (roll == 1 && points >= 2) {
                startDamage++;
                points -= 2;
            } else if (roll == 2 && points >= 2) {
                endDamage++;
                points -= 2;
            } else {
                points--;
            }
        }

        return new DamageFloorConfig(-1, stepDamage, startDamage, endDamage, isHeal);
    }
}
