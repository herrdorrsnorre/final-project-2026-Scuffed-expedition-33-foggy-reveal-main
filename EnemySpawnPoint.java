import greenfoot.*;
import java.util.*;

/**
 * Represents a scheduled enemy spawn point.
 * Tracks when and where an enemy will spawn, and displays a visual indicator
 * the turn before spawning.
 * 
 * @author Joshua Stevens
 */
public class EnemySpawnPoint {
    public int gridX;
    public int gridY;
    public int spawnTurn;
    public int enemyBudget;  // Budget/strength for the spawned enemy
    public Tile indicatorTile;
    public boolean hasSpawned = false;
    
    /**
     * Creates a new spawn point.
     * 
     * @param gridX the grid X coordinate
     * @param gridY the grid Y coordinate
     * @param spawnTurn the turn on which the enemy will spawn
     * @param enemyBudget the budget/strength of the spawned enemy
     */
    public EnemySpawnPoint(int gridX, int gridY, int spawnTurn, int enemyBudget) {
        this.gridX = gridX;
        this.gridY = gridY;
        this.spawnTurn = spawnTurn;
        this.enemyBudget = enemyBudget;
    }
    
    /**
     * Checks if this spawn point has an indicator that should be shown.
     * Shows indicator the turn before spawning and until spawn happens.
     */
    public boolean shouldShowIndicator(int currentTurn) {
        return currentTurn >= (spawnTurn - 1) && !hasSpawned;
    }
}
