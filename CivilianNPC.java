import greenfoot.*;

/**
 * CivilianNPC:
 * - A simple non-hostile NPC that may flee from enemies.
 * - Movable and can receive status effects.
 * - Health and move range scale with encounter difficulty.
 * @author Joshua Stevens
 */
public class CivilianNPC extends NPC {

    /**
     * Creates a civilian with specified health and move range.
     * @param health the civilian's health points
     * @param moveRange the civilian's movement range per turn
     */
    public CivilianNPC(int health, int moveRange) {
        // can be moved, can be affected by status effects
        super(health, moveRange, 0, true, true, "man.png");
        setTargetableByEnemies(true);
    }
    
    /**
     * Default constructor for backwards compatibility.
     * Creates a civilian with 3 health and 3 move range.
     */
    public CivilianNPC() {
        this(3, 3);
    }

}
