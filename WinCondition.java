/**
 * Represents a win condition for an encounter.
 * Different encounters can have different objectives.
 * 
 * @author Joshua Stevens
 */
public class WinCondition {
    
    /** The type of win condition */
    public enum Type {
        KILL_ALL_ENEMIES,      // Defeat all enemies
        PROTECT_CIVILIAN,      // Keep civilian alive until end
        PROTECT_BUILDING,      // Keep building intact until end
        SURVIVE_TURNS,         // Survive for N turns
        DESTROY_BUILDING,      // Destroy enemy building
        KILL_BOSS              // Defeat a specific boss unit
    }
    
    public final Type type;
    public final int turnsLimit;        // For SURVIVE_TURNS condition
    public final int targetEntityId;    // For PROTECT_CIVILIAN, PROTECT_BUILDING, DESTROY_BUILDING, KILL_BOSS
    public final boolean hasTimeLimit;  // Whether a turn limit is applied
    public final int maxTurns;          // Maximum turns allowed before automatic loss
    
    /**
     * Creates a kill all enemies condition.
     */
    public WinCondition() {
        this(Type.KILL_ALL_ENEMIES, 0, -1, false, 0);
    }
    
    /**
     * Internal builder constructor.
     */
    private WinCondition(Builder builder) {
        this.type = builder.type;
        this.turnsLimit = builder.turnsLimit;
        this.targetEntityId = builder.targetEntityId;
        this.hasTimeLimit = builder.hasTimeLimit;
        this.maxTurns = builder.maxTurns;
    }
    
    /**
     * Private constructor for static factory methods.
     */
    private WinCondition(Type type, int turnsLimit, int targetEntityId, boolean hasTimeLimit, int maxTurns) {
        this.type = type;
        this.turnsLimit = turnsLimit;
        this.targetEntityId = targetEntityId;
        this.hasTimeLimit = hasTimeLimit;
        this.maxTurns = maxTurns;
    }
    
    /**
     * Creates a survive X turns condition.
     */
    public static WinCondition surviveTurns(int turns) {
        return new WinCondition(Type.SURVIVE_TURNS, turns, -1, false, 0);
    }
    
    /**
     * Creates a survive X turns condition with an additional hard time limit.
     */
    public static WinCondition surviveTurnsWithLimit(int surviveTurns, int hardLimit) {
        return new WinCondition(Type.SURVIVE_TURNS, surviveTurns, -1, true, hardLimit);
    }
    
    /**
     * Creates a protect civilian condition.
     */
    public static WinCondition protectCivilian(int civilianId) {
        return new WinCondition(Type.PROTECT_CIVILIAN, 0, civilianId, false, 0);
    }
    
    /**
     * Creates a protect civilian condition with a time limit.
     */
    public static WinCondition protectCivilianWithLimit(int civilianId, int turnsLimit) {
        return new WinCondition(Type.PROTECT_CIVILIAN, 0, civilianId, true, turnsLimit);
    }
    
    /**
     * Creates a protect building condition.
     */
    public static WinCondition protectBuilding(int buildingId) {
        return new WinCondition(Type.PROTECT_BUILDING, 0, buildingId, false, 0);
    }
    
    /**
     * Creates a protect building condition with a time limit.
     */
    public static WinCondition protectBuildingWithLimit(int buildingId, int turnsLimit) {
        return new WinCondition(Type.PROTECT_BUILDING, 0, buildingId, true, turnsLimit);
    }
    
    /**
     * Creates a destroy building condition.
     */
    public static WinCondition destroyBuilding(int buildingId) {
        return new WinCondition(Type.DESTROY_BUILDING, 0, buildingId, false, 0);
    }
    
    /**
     * Creates a destroy building condition with a time limit.
     */
    public static WinCondition destroyBuildingWithLimit(int buildingId, int turnsLimit) {
        return new WinCondition(Type.DESTROY_BUILDING, 0, buildingId, true, turnsLimit);
    }
    
    /**
     * Creates a kill boss condition.
     */
    public static WinCondition killBoss(int bossId) {
        return new WinCondition(Type.KILL_BOSS, 0, bossId, false, 0);
    }
    
    /**
     * Creates a kill boss condition with a time limit.
     */
    public static WinCondition killBossWithLimit(int bossId, int turnsLimit) {
        return new WinCondition(Type.KILL_BOSS, 0, bossId, true, turnsLimit);
    }
    
    /**
     * Creates a kill all enemies condition with a time limit.
     */
    public static WinCondition killAllWithLimit(int turnsLimit) {
        return new WinCondition(Type.KILL_ALL_ENEMIES, 0, -1, true, turnsLimit);
    }
    
    /**
     * Builder class for WinCondition.
     */
    public static class Builder {
        private Type type = Type.KILL_ALL_ENEMIES;
        private int turnsLimit = 0;
        private int targetEntityId = -1;
        private boolean hasTimeLimit = false;
        private int maxTurns = 0;
        
        public Builder type(Type type) {
            this.type = type;
            return this;
        }
        
        public Builder turnsLimit(int turns) {
            this.turnsLimit = turns;
            return this;
        }
        
        public Builder targetEntityId(int id) {
            this.targetEntityId = id;
            return this;
        }
        
        public Builder hasTimeLimit(boolean limit) {
            this.hasTimeLimit = limit;
            return this;
        }
        
        public Builder maxTurns(int turns) {
            this.maxTurns = turns;
            return this;
        }
        
        public WinCondition build() {
            return new WinCondition(this);
        }
    }
    
    @Override
    public String toString() {
        switch (type) {
            case KILL_ALL_ENEMIES:
                return hasTimeLimit ? "Kill all enemies (" + maxTurns + " turn limit)" : "Kill all enemies";
            case PROTECT_CIVILIAN:
                return hasTimeLimit ? "Protect civilian (" + maxTurns + " turn limit)" : "Protect civilian";
            case PROTECT_BUILDING:
                return hasTimeLimit ? "Protect building (" + maxTurns + " turn limit)" : "Protect building";
            case SURVIVE_TURNS:
                return "Survive " + turnsLimit + " turns" + (hasTimeLimit ? " (" + maxTurns + " max)" : "");
            case DESTROY_BUILDING:
                return hasTimeLimit ? "Destroy building (" + maxTurns + " turn limit)" : "Destroy building";
            case KILL_BOSS:
                return hasTimeLimit ? "Defeat boss (" + maxTurns + " turn limit)" : "Defeat boss";
            default:
                return "Unknown condition";
        }
    }
}
