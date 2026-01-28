import greenfoot.Color;
import greenfoot.GreenfootImage;

/**
 * Represents a tile effect that can block movement and/or attacks on a specific tile.
 * Can have a finite duration (decrements each turn) or infinite duration.
 * @author Joshua Stevens & Adam Fung
 */
public class BlockedTileEffect extends TileEffect {
    /** Whether this tile blocks movement. */
    private boolean blocksMovement; 
    /** Whether this tile blocks attacks. */
    private boolean blocksAttack;
    /** Whether this tile blocks line of sight. */
    private boolean blocksSight;
    /** Color used for visual representation. */
    private Color color;
    
    public boolean getBlocksMovement() {
        return blocksMovement;
    }

    public boolean getBlocksAttack() {
        return blocksAttack;
    }

    public boolean getBlocksSight() {
        return blocksSight;
    }
    
    /**
     * Constructs a blocked tile effect with a specified duration.
     *
     * @param duration number of turns this effect lasts (-1 for permanent)
     * @param blocksMovement whether the tile blocks movement
     * @param blocksAttack whether the tile blocks attacks
     * @param color visual color for the effect
     */
    public BlockedTileEffect(int duration, boolean blocksMovement, boolean blocksAttack, boolean blocksSight, Color color) {
        super(duration, color);
        this.blocksMovement = blocksMovement;
        this.blocksAttack = blocksAttack;
        this.blocksSight =blocksSight;
    }
    /**
     * Constructs an infinite-duration blocked tile effect.
     *
     * @param blocksMovement whether the tile blocks movement
     * @param blocksAttack whether the tile blocks attacks
     * @param color visual color for the effect
     */    
    public BlockedTileEffect(boolean blocksMovement, boolean blocksAttack, boolean blocksSight, Color color) {
        super(color); // calls TileEffect infinite-duration constructor
        this.blocksMovement = blocksMovement;
        this.blocksAttack = blocksAttack;
        this.blocksSight = blocksSight;
    }
    public BlockedTileEffect(int duration,boolean blocksMovement,boolean blocksAttack,boolean blocksSight,GreenfootImage image) {
        super(duration, image);
        this.blocksMovement = blocksMovement;
        this.blocksAttack = blocksAttack;
        this.blocksSight = blocksSight;
    }
    
    public BlockedTileEffect(boolean blocksMovement,boolean blocksAttack,boolean blocksSight,GreenfootImage image) {
        super(image);
        this.blocksMovement = blocksMovement;
        this.blocksAttack = blocksAttack;
        this.blocksSight = blocksSight;
    }

    /**
     * Called when a unit steps on this tile. No effect for blocked tiles.
     */
    @Override
    public void onStep(Unit target, int gx, int gy, GameWorld world) {
        // No effect when stepped on
    }

    /**
     * Determines whether movement is blocked on this tile.
     *
     * @param target the unit attempting to move
     * @param gx target tile X coordinate
     * @param gy target tile Y coordinate
     * @param world the game world
     * @return true if movement is blocked on this tile, false otherwise
     */
    @Override
    public boolean blocksMovement(Unit target, int gx, int gy, GameWorld world) {
        return this.getGridX() == gx && this.getGridY() == gy && blocksMovement;
    }

     /**
     * Determines whether an attack is blocked by this tile.
     * Works both for attacks with a source unit (line-of-sight) or with no attacker.
     *
     * @param attacker the unit performing the attack (can be null)
     * @param targetGX target tile X coordinate
     * @param targetGY target tile Y coordinate
     * @param world the game world
     * @return true if the attack is blocked, false otherwise
     */
    @Override
    public boolean blocksAttack(Unit attacker, int targetGX, int targetGY, GameWorld world) {
        if (!blocksAttack) return false;
    
        // If no attacker (e.g., TargetedAttack), just block this tile
        if (attacker == null) return targetGX == getGridX() && targetGY == getGridY();
    
        int dx = targetGX - attacker.getGridX();
        int dy = targetGY - attacker.getGridY();
    
        if (dx == 0 && dy == 0) return false;
    
        int stepX = Integer.compare(dx, 0);
        int stepY = Integer.compare(dy, 0);
    
        int x = attacker.getGridX();
        int y = attacker.getGridY();
    
        int maxSteps = Math.max(Math.abs(dx), Math.abs(dy));
        for (int i = 0; i < maxSteps; i++) {
            x += stepX;
            y += stepY;
    
            if (x == getGridX() && y == getGridY()) return true;
        }
    
        return false;
    }
    @Override
    public boolean blocksSight() 
    {
        return blocksSight;
    }


    /**
     * Creates a copy of this BlockedTileEffect with the same properties.
     *
     * @return a cloned BlockedTileEffect
     */
    @Override
    public StatusEffect copy() {
        BlockedTileEffect copy;
    
        if (getVisualImage() != null) {
            copy = new BlockedTileEffect(duration,
                                         blocksMovement,
                                         blocksAttack,
                                         blocksSight,
                                         new GreenfootImage(getVisualImage()));
        } else {
            copy = new BlockedTileEffect(duration,
                                         blocksMovement,
                                         blocksAttack,
                                         blocksSight,
                                         getVisualColor());
        }
    
        copy.setGridPosition(getGridX(), getGridY());
        return copy;
    }


    /**
     * Called when the effect is applied to the world.
     * Adds itself to the world's tile effect list.
     *
     * @param target the unit that triggered the effect (can be null)
     * @param world the game world
     */
    @Override
    public void onApply(Unit target, GameWorld world) {
        if (world != null) {
            world.addTileEffect(this, getGridX(), getGridY());
            world.updateVisibility();
        }
    }

}
