/**
 * A randomly generated enemy with stats allocated via the EnemyBuilder point system.
 * This class serves as a concrete implementation of Enemy that can be instantiated
 * with any combination of stats.
 * 
 * @author Joshua Stevens
 */
public class RandomEnemy extends Enemy {
    
    /**
     * Constructs a RandomEnemy with the specified stats.
     * 
     * @param health maximum health
     * @param moveRange number of tiles it can move per turn
     * @param attacksPerTurn number of attacks per turn
     */
    public RandomEnemy(int health, int moveRange, int attacksPerTurn) {
        super(health, moveRange, attacksPerTurn, "images/enemy.png");
    }
    
    /**
     * Constructs a RandomEnemy with the specified stats and custom sprite image.
     * 
     * @param health maximum health
     * @param moveRange number of tiles it can move per turn
     * @param attacksPerTurn number of attacks per turn
     * @param imagePath path to the sprite image file
     */
    public RandomEnemy(int health, int moveRange, int attacksPerTurn, String imagePath) {
        super(health, moveRange, attacksPerTurn, imagePath);
    }
}

