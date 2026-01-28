import java.util.*;

/**
 * Configuration class for encounter generation.
 * Holds all configurable parameters for map size, walls, effects, and enemies.
 * Use the Builder pattern for flexible configuration.
 * 
 * @author Joshua Stevens
 */
public class EncounterConfig {
    
    // === Map Size ===
    public final int minGridSize;
    public final int maxGridSize;
    public final int tileSize;
    
    // === Wall Configuration ===
    public final boolean allowWalls;
    public final boolean allowDestructibleWalls;
    public final boolean allowIndestructibleWalls;
    public final int minWallHealth;
    public final int maxWallHealth;
    
    // === Tile Effect Configuration ===
    public final boolean allowSlowTiles;
    public final boolean allowDamageFloors;
    public final boolean allowBlockedTiles;
    public final double effectDensityMultiplier; // 1.0 = normal, 0.5 = half, 2.0 = double
    public final int effectStrengthMin;
    public final int effectStrengthMax;
    
    // === Enemy Configuration ===
    public final double enemyBudgetRatio; // portion of encounterStrength for enemies (0.0 - 1.0)
    public final int minEnemiesPerEncounter;
    public final int maxEnemiesPerEncounter;
    public final boolean spawnNeutralNPC;
    
    // === Player Configuration ===
    public final int playerMechCount;
    
    // === Win Condition Configuration ===
    public final boolean allowKillAllEnemies;
    public final boolean allowProtectCivilian;
    public final boolean allowProtectBuilding;
    public final boolean allowSurviveTurns;
    public final boolean allowDestroyBuilding;
    public final boolean allowKillBoss;
    public final int minSurvivalTurns;
    public final int maxSurvivalTurns;
    public final boolean allowTimeLimits;
    public final int minTimeLimit;
    public final int maxTimeLimit;
    
    private EncounterConfig(Builder builder) {
        this.minGridSize = builder.minGridSize;
        this.maxGridSize = builder.maxGridSize;
        this.tileSize = builder.tileSize;
        
        this.allowWalls = builder.allowWalls;
        this.allowDestructibleWalls = builder.allowDestructibleWalls;
        this.allowIndestructibleWalls = builder.allowIndestructibleWalls;
        this.minWallHealth = builder.minWallHealth;
        this.maxWallHealth = builder.maxWallHealth;
        
        this.allowSlowTiles = builder.allowSlowTiles;
        this.allowDamageFloors = builder.allowDamageFloors;
        this.allowBlockedTiles = builder.allowBlockedTiles;
        this.effectDensityMultiplier = builder.effectDensityMultiplier;
        this.effectStrengthMin = builder.effectStrengthMin;
        this.effectStrengthMax = builder.effectStrengthMax;
        
        this.enemyBudgetRatio = builder.enemyBudgetRatio;
        this.minEnemiesPerEncounter = builder.minEnemiesPerEncounter;
        this.maxEnemiesPerEncounter = builder.maxEnemiesPerEncounter;
        this.spawnNeutralNPC = builder.spawnNeutralNPC;
        
        this.playerMechCount = builder.playerMechCount;
        
        this.allowKillAllEnemies = builder.allowKillAllEnemies;
        this.allowProtectCivilian = builder.allowProtectCivilian;
        this.allowProtectBuilding = builder.allowProtectBuilding;
        this.allowSurviveTurns = builder.allowSurviveTurns;
        this.allowDestroyBuilding = builder.allowDestroyBuilding;
        this.allowKillBoss = builder.allowKillBoss;
        this.minSurvivalTurns = builder.minSurvivalTurns;
        this.maxSurvivalTurns = builder.maxSurvivalTurns;
        this.allowTimeLimits = builder.allowTimeLimits;
        this.minTimeLimit = builder.minTimeLimit;
        this.maxTimeLimit = builder.maxTimeLimit;
    }
    
    /** Returns a default configuration. */
    public static EncounterConfig defaultConfig() {
        return new Builder().build();
    }
    
    /**
     * Builder class for EncounterConfig.
     */
    public static class Builder {
        // Defaults
        private int minGridSize = 10;
        private int maxGridSize = 14;
        private int tileSize = 64;
        
        private boolean allowWalls = true;
        private boolean allowDestructibleWalls = true;
        private boolean allowIndestructibleWalls = true;
        private int minWallHealth = 1;
        private int maxWallHealth = 5;
        
        private boolean allowSlowTiles = true;
        private boolean allowDamageFloors = true;
        private boolean allowBlockedTiles = true;
        private double effectDensityMultiplier = 1.0;
        private int effectStrengthMin = 5;
        private int effectStrengthMax = 15;
        
        private double enemyBudgetRatio = 0.85; // 85% of strength to enemies, 15% to terrain
        private int minEnemiesPerEncounter = 1;
        private int maxEnemiesPerEncounter = 20;
        private boolean spawnNeutralNPC = true;
        
        private int playerMechCount = 4;
        
        // Win condition defaults
        private boolean allowKillAllEnemies = true;
        private boolean allowProtectCivilian = true;
        private boolean allowProtectBuilding = true;
        private boolean allowSurviveTurns = true;
        private boolean allowDestroyBuilding = true;
        private boolean allowKillBoss = true;
        private int minSurvivalTurns = 3;
        private int maxSurvivalTurns = 10;
        private boolean allowTimeLimits = true;
        private int minTimeLimit = 5;
        private int maxTimeLimit = 15;
        
        public Builder() {}
        
        // === Map Size Setters ===
        public Builder minGridSize(int size) { this.minGridSize = size; return this; }
        public Builder maxGridSize(int size) { this.maxGridSize = size; return this; }
        public Builder tileSize(int size) { this.tileSize = size; return this; }
        public Builder gridSizeRange(int min, int max) { 
            this.minGridSize = min; 
            this.maxGridSize = max; 
            return this; 
        }
        
        // === Wall Setters ===
        public Builder allowWalls(boolean allow) { this.allowWalls = allow; return this; }
        public Builder allowDestructibleWalls(boolean allow) { this.allowDestructibleWalls = allow; return this; }
        public Builder allowIndestructibleWalls(boolean allow) { this.allowIndestructibleWalls = allow; return this; }
        public Builder wallHealthRange(int min, int max) { 
            this.minWallHealth = min; 
            this.maxWallHealth = max; 
            return this; 
        }
        public Builder noWalls() {
            this.allowWalls = false;
            this.allowDestructibleWalls = false;
            this.allowIndestructibleWalls = false;
            return this;
        }
        public Builder onlyDestructibleWalls() {
            this.allowWalls = true;
            this.allowDestructibleWalls = true;
            this.allowIndestructibleWalls = false;
            return this;
        }
        public Builder onlyIndestructibleWalls() {
            this.allowWalls = true;
            this.allowDestructibleWalls = false;
            this.allowIndestructibleWalls = true;
            return this;
        }
        
        // === Effect Setters ===
        public Builder allowSlowTiles(boolean allow) { this.allowSlowTiles = allow; return this; }
        public Builder allowDamageFloors(boolean allow) { this.allowDamageFloors = allow; return this; }
        public Builder allowBlockedTiles(boolean allow) { this.allowBlockedTiles = allow; return this; }
        public Builder effectDensity(double multiplier) { this.effectDensityMultiplier = multiplier; return this; }
        public Builder effectStrengthRange(int min, int max) { 
            this.effectStrengthMin = min; 
            this.effectStrengthMax = max; 
            return this; 
        }
        public Builder noEffects() {
            this.allowSlowTiles = false;
            this.allowDamageFloors = false;
            this.allowBlockedTiles = false;
            return this;
        }
        
        // === Enemy Setters ===
        public Builder enemyBudgetRatio(double ratio) { this.enemyBudgetRatio = ratio; return this; }
        public Builder enemyCountRange(int min, int max) { 
            this.minEnemiesPerEncounter = min; 
            this.maxEnemiesPerEncounter = max; 
            return this; 
        }
        public Builder spawnNeutralNPC(boolean spawn) { this.spawnNeutralNPC = spawn; return this; }
        
        // === Player Setters ===
        public Builder playerMechCount(int count) { this.playerMechCount = count; return this; }
        
        // === Win Condition Setters ===
        public Builder allowKillAllEnemies(boolean allow) { this.allowKillAllEnemies = allow; return this; }
        public Builder allowProtectCivilian(boolean allow) { this.allowProtectCivilian = allow; return this; }
        public Builder allowProtectBuilding(boolean allow) { this.allowProtectBuilding = allow; return this; }
        public Builder allowSurviveTurns(boolean allow) { this.allowSurviveTurns = allow; return this; }
        public Builder allowDestroyBuilding(boolean allow) { this.allowDestroyBuilding = allow; return this; }
        public Builder allowKillBoss(boolean allow) { this.allowKillBoss = allow; return this; }
        public Builder survivalTurnsRange(int min, int max) { 
            this.minSurvivalTurns = min; 
            this.maxSurvivalTurns = max; 
            return this; 
        }
        public Builder allowTimeLimits(boolean allow) { this.allowTimeLimits = allow; return this; }
        public Builder timeLimitRange(int min, int max) { 
            this.minTimeLimit = min; 
            this.maxTimeLimit = max; 
            return this; 
        }
        
        public EncounterConfig build() {
            return new EncounterConfig(this);
        }
    }
}

