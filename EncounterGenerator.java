import greenfoot.*;
import java.util.*;

/**
 * EncounterGenerator handles all procedural generation of encounters.
 * Encapsulates map size calculation, wall placement, tile effects, and enemy spawning.
 * 
 * @author Joshua Stevens & Adam Fung
 */
public class EncounterGenerator {
    
    private final EncounterConfig config;
    private final int encounterStrength;
    private final long seed;
    private final Random rng;
    
    // Computed values
    private int gridWidth;
    private int gridHeight;
    private int[][] tileInfo; // 0=empty, 1=destructible wall, 2=indestructible wall

    // Deployment zone (rectangle of clear tiles for player placement)
    private int deployZoneX;
    private int deployZoneY;
    private int deployZoneWidth;
    private int deployZoneHeight;

    // Win condition for this encounter
    private WinCondition winCondition;
    
    // Entities spawned for specific win conditions
    private CivilianNPC spawnedCivilian = null;
    private DestructibleWall spawnedBuilding = null;  // ImportantWall for PROTECT_BUILDING, VulnerableBuilding for DESTROY_BUILDING
    private Enemy bossEnemy = null;
    
    // Enemy spawn scheduling for objectives
    private List<EnemySpawnPoint> spawnSchedule = new ArrayList<>();

    // Wall theme constants
    public static final int THEME_NO_WALLS = 0;
    public static final int THEME_MOSTLY_DESTRUCTIBLE = 1;
    public static final int THEME_MOSTLY_INDESTRUCTIBLE = 2;
    public static final int THEME_FULLY_DESTRUCTIBLE = 3;
    public static final int THEME_FULLY_INDESTRUCTIBLE = 4;
    
    /**
     * Creates a new EncounterGenerator with the specified parameters.
     * 
     * @param encounterStrength total point budget for the encounter
     * @param seed random seed for deterministic generation
     * @param config configuration for encounter parameters
     */
    public EncounterGenerator(int encounterStrength, long seed, EncounterConfig config) {
        this.encounterStrength = encounterStrength;
        this.seed = seed;
        this.config = config;
        this.rng = new Random(seed);
        
        computeGridSize();
        this.tileInfo = new int[gridWidth][gridHeight];
        
        // Generate win condition for this encounter
        this.winCondition = generateWinCondition();
        
        // Generate spawn schedule for dynamic enemy spawning (except for kill all enemies)
        this.spawnSchedule = generateSpawnSchedule();
    }
    
    /**
     * Creates a new EncounterGenerator with default configuration.
     */
    public EncounterGenerator(int encounterStrength, long seed) {
        this(encounterStrength, seed, EncounterConfig.defaultConfig());
    }
    
    // === Getters ===
    public int getGridWidth() { return gridWidth; }
    public int getGridHeight() { return gridHeight; }
    public int getTileSize() { return config.tileSize; }
    public int[][] getTileInfo() { return tileInfo; }
    public EncounterConfig getConfig() { return config; }
    public WinCondition getWinCondition() { return winCondition; }
    public CivilianNPC getSpawnedCivilian() { return spawnedCivilian; }
    public DestructibleWall getSpawnedBuilding() { return spawnedBuilding; }
    public Enemy getBossEnemy() { return bossEnemy; }
    public List<EnemySpawnPoint> getSpawnSchedule() { return spawnSchedule; }

    // Deployment zone getters
    public int getDeployZoneX() { return deployZoneX; }
    public int getDeployZoneY() { return deployZoneY; }
    public int getDeployZoneWidth() { return deployZoneWidth; }
    public int getDeployZoneHeight() { return deployZoneHeight; }

    /**
     * Checks if a tile is within the deployment zone.
     */
    public boolean isInDeploymentZone(int x, int y) {
        return x >= deployZoneX && x < deployZoneX + deployZoneWidth &&
               y >= deployZoneY && y < deployZoneY + deployZoneHeight;
    }

    /**
     * Computes grid dimensions based on encounter strength and content density.
     * Larger encounters with more enemies/walls get larger maps.
     * Smaller maps are harder (more cramped, less maneuvering room).
     */
    private void computeGridSize() {
        Random sizeRng = new Random(seed + 1);

        // Calculate expected enemy count
        int enemyBudget = (int)(encounterStrength * config.enemyBudgetRatio);
        int expectedEnemies = Math.max(config.minEnemiesPerEncounter,
            Math.min(config.maxEnemiesPerEncounter, enemyBudget / 30));

        // Calculate content density factor
        // More enemies = need more space
        // Wall density also factors in (from WFC, roughly 30-40% of tiles become walls)
        double wallFactor = config.allowWalls ? 0.35 : 0.0;
        double effectFactor = config.effectDensityMultiplier * 0.1;

        // Total content: enemies + player mechs need clear tiles
        int totalUnits = expectedEnemies + config.playerMechCount;

        // Minimum tiles needed:
        // - Each unit needs at least 2-3 tiles of maneuvering room
        // - Account for walls taking up space
        double minClearTiles = totalUnits * 3.0;
        double wallRatio = wallFactor + effectFactor;
        double minTotalTiles = minClearTiles / (1.0 - Math.min(0.7, wallRatio));

        // Calculate base grid size from minimum tiles
        int baseGridSize = (int)Math.ceil(Math.sqrt(minTotalTiles));

        // Add larger randomness for more variety
        // Variance is now -4 to +4 instead of -2 to +2
        int variance = sizeRng.nextInt(9) - 4;
        int targetSize = baseGridSize + variance;

        // Clamp to config bounds
        int finalSize = Math.max(config.minGridSize, Math.min(config.maxGridSize, targetSize));

        // Allow width and height to vary independently for more dynamic maps
        // Width variance: -3 to +3 tiles
        Random widthRng = new Random(seed + 2);
        int widthVariance = widthRng.nextInt(7) - 3;
        
        // Height variance: -3 to +3 tiles  
        Random heightRng = new Random(seed + 3);
        int heightVariance = heightRng.nextInt(7) - 3;

        this.gridWidth = Math.max(config.minGridSize,
                          Math.min(config.maxGridSize, finalSize + widthVariance));
        this.gridHeight = Math.max(config.minGridSize,
                          Math.min(config.maxGridSize, finalSize + heightVariance));

        // Compute deployment zone (bottom-left corner, sized for player mechs)
        computeDeploymentZone();
    }

    /**
     * Computes the deployment zone where players can place their mechs.
     * This zone will be kept clear of walls and effects.
     * The zone can spawn on any edge of the map (top, bottom, left, or right).
     */
    private void computeDeploymentZone() {
        // Size the zone to fit player mechs with some breathing room
        // Minimum 2 rows/columns, enough space for all mechs plus 1
        int baseSize = config.playerMechCount + 2;
        
        // Randomly pick a location: 0=bottom, 1=top, 2=left, 3=right, 4=center
        int edge = rng.nextInt(5);
        
        if (edge == 0) {
            // Bottom edge (horizontal zone)
            this.deployZoneWidth = Math.min(gridWidth, baseSize);
            this.deployZoneHeight = Math.min(gridHeight / 3, 3);
            this.deployZoneHeight = Math.max(2, deployZoneHeight);
            this.deployZoneX = rng.nextInt(Math.max(1, gridWidth - deployZoneWidth + 1));
            this.deployZoneY = gridHeight - deployZoneHeight;
        } else if (edge == 1) {
            // Top edge (horizontal zone)
            this.deployZoneWidth = Math.min(gridWidth, baseSize);
            this.deployZoneHeight = Math.min(gridHeight / 3, 3);
            this.deployZoneHeight = Math.max(2, deployZoneHeight);
            this.deployZoneX = rng.nextInt(Math.max(1, gridWidth - deployZoneWidth + 1));
            this.deployZoneY = 0;
        } else if (edge == 2) {
            // Left edge (vertical zone)
            this.deployZoneWidth = Math.min(gridWidth / 3, 3);
            this.deployZoneWidth = Math.max(2, deployZoneWidth);
            this.deployZoneHeight = Math.min(gridHeight, baseSize);
            this.deployZoneX = 0;
            this.deployZoneY = rng.nextInt(Math.max(1, gridHeight - deployZoneHeight + 1));
        } else if (edge == 3) {
            // Right edge (vertical zone)
            this.deployZoneWidth = Math.min(gridWidth / 3, 3);
            this.deployZoneWidth = Math.max(2, deployZoneWidth);
            this.deployZoneHeight = Math.min(gridHeight, baseSize);
            this.deployZoneX = gridWidth - deployZoneWidth;
            this.deployZoneY = rng.nextInt(Math.max(1, gridHeight - deployZoneHeight + 1));
        } else {
            // Center (square zone)
            int centerSize = (int) Math.ceil(Math.sqrt(baseSize + 1));
            centerSize = Math.max(2, centerSize);
            this.deployZoneWidth = Math.min(gridWidth / 2, centerSize);
            this.deployZoneHeight = Math.min(gridHeight / 2, centerSize);
            this.deployZoneX = (gridWidth - deployZoneWidth) / 2;
            this.deployZoneY = (gridHeight - deployZoneHeight) / 2;
        }
    }

    /**
     * Generates the complete map including walls and tile effects.
     * Respects the deployment zone by keeping it clear.
     *
     * @param world the GameWorld to populate
     */
    public void generateMap(GameWorld world) {
        // Generate WFC-based wall layout
        boolean[][] wallLayout = generateWallLayout();

        // Clear deployment zone from wall layout
        clearDeploymentZone(wallLayout);

        // Determine wall theme
        int theme = determineWallTheme();
        double indestructibleChance = getIndestructibleChance(theme);

        // Place walls (respecting deployment zone)
        placeWalls(world, wallLayout, theme, indestructibleChance);

        // Generate and place tile effects (respecting deployment zone)
        placeTileEffects(world);
    }
    
    /**
     * Generates the wall layout using clustered blobs to create open dungeon-like spaces.
     */
    private boolean[][] generateWallLayout() {
        boolean[][] layout = new boolean[gridWidth][gridHeight];
        int totalTiles = gridWidth * gridHeight;
        double density = 0.18 + rng.nextDouble() * 0.08;
        int targetWalls = Math.max(0, (int) Math.round(totalTiles * density));
        if (targetWalls == 0) {
            return layout;
        }

        int clusters = Math.max(3, totalTiles / 60);
        clusters = Math.min(clusters, targetWalls);
        int remaining = targetWalls;
        int[][] directions = {
            {1, 0}, {-1, 0}, {0, 1}, {0, -1},
            {1, 1}, {-1, -1}, {1, -1}, {-1, 1}
        };

        for (int i = 0; i < clusters; i++) {
            int averageSize = Math.max(2, targetWalls / clusters);
            int clusterSize = (i == clusters - 1)
                ? remaining
                : Math.max(2, (int) Math.round(averageSize * (0.7 + rng.nextDouble() * 0.6)));
            clusterSize = Math.min(clusterSize, remaining);
            remaining -= clusterSize;

            int x = rng.nextInt(gridWidth);
            int y = rng.nextInt(gridHeight);

            for (int placed = 0; placed < clusterSize; placed++) {
                layout[x][y] = true;
                if (rng.nextDouble() < 0.25) {
                    int[] branchDir = directions[rng.nextInt(directions.length)];
                    int bx = Math.max(0, Math.min(gridWidth - 1, x + branchDir[0]));
                    int by = Math.max(0, Math.min(gridHeight - 1, y + branchDir[1]));
                    layout[bx][by] = true;
                }

                int[] dir = directions[rng.nextInt(directions.length)];
                x = Math.max(0, Math.min(gridWidth - 1, x + dir[0]));
                y = Math.max(0, Math.min(gridHeight - 1, y + dir[1]));
            }
        }

        return layout;
    }

    /**
     * Clears the deployment zone from the wall layout so players have a safe spawn area.
     */
    private void clearDeploymentZone(boolean[][] layout) {
        for (int x = deployZoneX; x < deployZoneX + deployZoneWidth && x < layout.length; x++) {
            for (int y = deployZoneY; y < deployZoneY + deployZoneHeight && y < layout[0].length; y++) {
                layout[x][y] = false; // No walls in deployment zone
            }
        }
    }

    /**
     * Determines the wall theme for this encounter.
     */
    private int determineWallTheme() {
        if (!config.allowWalls) {
            return THEME_NO_WALLS;
        }
        
        if (config.allowDestructibleWalls && !config.allowIndestructibleWalls) {
            return THEME_FULLY_DESTRUCTIBLE;
        }
        
        if (!config.allowDestructibleWalls && config.allowIndestructibleWalls) {
            return THEME_FULLY_INDESTRUCTIBLE;
        }
        
        // Both allowed - pick randomly
        return rng.nextInt(5);
    }
    
    /**
     * Gets the indestructible wall chance based on theme.
     */
    private double getIndestructibleChance(int theme) {
        switch (theme) {
            case THEME_NO_WALLS: return 0.0;
            case THEME_MOSTLY_DESTRUCTIBLE: return 0.2 + rng.nextDouble() * 0.3;
            case THEME_MOSTLY_INDESTRUCTIBLE: return 0.5 + rng.nextDouble() * 0.3;
            case THEME_FULLY_DESTRUCTIBLE: return 0.0;
            case THEME_FULLY_INDESTRUCTIBLE: return 1.0;
            default: return 0.0;
        }
    }

    /**
     * Places walls on the map based on the generated layout and theme.
     */
    private void placeWalls(GameWorld world, boolean[][] layout, int theme, double indestructibleChance) {
        int maxX = Math.min(tileInfo.length, layout.length);
        int maxY = Math.min(tileInfo[0].length, layout[0].length);

        for (int x = 0; x < maxX; x++) {
            for (int y = 0; y < maxY; y++) {
                if (layout[x][y] && config.allowWalls) {
                    boolean indestructible = rng.nextDouble() < indestructibleChance;

                    if (indestructible && config.allowIndestructibleWalls) {
                        tileInfo[x][y] = 2; // indestructible wall
                        BlockedTileConfig cfg = new BlockedTileConfig(-1, true, true, true,
                            new GreenfootImage("Wall.png"));
                        TileEffect effect = (TileEffect) cfg.create(null);
                        world.addTileEffect(effect, x, y);
                    } else if (theme != THEME_NO_WALLS && config.allowDestructibleWalls) {
                        // Wall health scales very slowly with encounter strength
                        // Base range from config, plus slow scaling (+1 per 300 strength)
                        int baseHealthRange = config.maxWallHealth - config.minWallHealth + 1;
                        int strengthBonus = encounterStrength / 300;
                        int minHealth = config.minWallHealth + strengthBonus;
                        int health = minHealth + rng.nextInt(Math.max(1, baseHealthRange));
                        tileInfo[x][y] = 1; // destructible wall
                        DestructibleWall wall = new DestructibleWall(health);
                        world.addObject(wall, 0, 0);
                        wall.placeAt(x, y);
                    }
                } else {
                    tileInfo[x][y] = 0;
                }
            }
        }
    }

    /**
     * Places tile effects on empty tiles based on configuration.
     * Effects are placed in blob-like clusters rather than individual tiles.
     */
    private void placeTileEffects(GameWorld world) {
        // Calculate terrain budget and density
        int terrainBudget = Math.max(0, (int)(encounterStrength * (1.0 - config.enemyBudgetRatio)));
        double baseDensity = Math.min(0.85, Math.max(0.02,
            terrainBudget / (double)Math.max(1, encounterStrength) * 0.5));
        baseDensity *= config.effectDensityMultiplier;

        // Determine which effect types are allowed
        List<TileEffectBuilder.Type> allowedEffects = getAllowedEffectTypes();
        if (allowedEffects.isEmpty()) return;

        // Generate effect configs for each allowed type
        Map<TileEffectBuilder.Type, EffectConfig> effectConfigs = new EnumMap<>(TileEffectBuilder.Type.class);
        for (TileEffectBuilder.Type type : allowedEffects) {
            int strength = config.effectStrengthMin +
                rng.nextInt(Math.max(1, config.effectStrengthMax - config.effectStrengthMin + 1));

            // Allocate a small random strength range for BLOCKED effects so
            // sometimes they get only 1 point (likely 1/3) and sometimes
            // more (can produce 2/3 occasionally).
            if (type == TileEffectBuilder.Type.BLOCKED) {
                strength = 1 + rng.nextInt(8); // 1..8
            }

            effectConfigs.put(type, TileEffectBuilder.generate(type, strength));
        }

        // Track which tiles already have effects
        boolean[][] hasEffect = new boolean[gridWidth][gridHeight];
        
        // Calculate number of blobs to place based on density and grid size
        int totalTiles = gridWidth * gridHeight;
        int targetCoverage = (int)(totalTiles * baseDensity);
        int minBlobSize = 3;
        int maxBlobSize = 6 + encounterStrength / 100; // Larger blobs at higher difficulty
        int avgBlobSize = (minBlobSize + maxBlobSize) / 2;
        int numBlobs = Math.max(1, targetCoverage / avgBlobSize);
        
        // Place blob clusters
        for (int blob = 0; blob < numBlobs; blob++) {
            // Pick a random effect type for this blob
            TileEffectBuilder.Type type = new ArrayList<>(effectConfigs.keySet())
                .get(rng.nextInt(effectConfigs.size()));
            
            // Skip fully-blocked tiles (reserved for indestructible walls)
            if (type == TileEffectBuilder.Type.BLOCKED) {
                EffectConfig cfg = effectConfigs.get(type);
                if (cfg instanceof BlockedTileConfig b &&
                    b.blocksMovement && b.blocksAttack && b.blocksSight) {
                    continue;
                }
            }
            
            // Find a valid starting position for the blob
            int startX = rng.nextInt(gridWidth);
            int startY = rng.nextInt(gridHeight);
            int attempts = 0;
            while (attempts < 50 && !isValidEffectTile(startX, startY, hasEffect)) {
                startX = rng.nextInt(gridWidth);
                startY = rng.nextInt(gridHeight);
                attempts++;
            }
            if (attempts >= 50) continue; // Couldn't find valid start position
            
            // Determine blob size
            int blobSize = minBlobSize + rng.nextInt(maxBlobSize - minBlobSize + 1);
            
            // Grow the blob using flood-fill style expansion
            List<int[]> blobTiles = new ArrayList<>();
            List<int[]> frontier = new ArrayList<>();
            frontier.add(new int[]{startX, startY});
            
            while (!frontier.isEmpty() && blobTiles.size() < blobSize) {
                // Pick a random tile from the frontier
                int idx = rng.nextInt(frontier.size());
                int[] tile = frontier.remove(idx);
                int tx = tile[0];
                int ty = tile[1];
                
                if (!isValidEffectTile(tx, ty, hasEffect)) continue;
                
                // Add this tile to the blob
                blobTiles.add(tile);
                hasEffect[tx][ty] = true;
                
                // Add neighbors to frontier with some randomness
                int[][] neighbors = {{tx-1, ty}, {tx+1, ty}, {tx, ty-1}, {tx, ty+1}};
                for (int[] n : neighbors) {
                    if (rng.nextDouble() < 0.7) { // 70% chance to consider each neighbor
                        frontier.add(n);
                    }
                }
            }
            
            // Place effects on all blob tiles
            EffectConfig baseCfg = effectConfigs.get(type);
            for (int[] tile : blobTiles) {
                EffectConfig cfg = TileEffectBuilder.clone(baseCfg);
                TileEffect effect = (TileEffect) cfg.create(null);
                world.addTileEffect(effect, tile[0], tile[1]);
            }
        }
    }
    
    /**
     * Checks if a tile is valid for placing an effect.
     */
    private boolean isValidEffectTile(int x, int y, boolean[][] hasEffect) {
        if (x < 0 || x >= gridWidth || y < 0 || y >= gridHeight) return false;
        if (tileInfo[x][y] != 0) return false; // skip walls
        if (isInDeploymentZone(x, y)) return false; // skip deployment zone
        if (hasEffect[x][y]) return false; // already has an effect
        return true;
    }

    /**
     * Gets the list of allowed effect types based on configuration.
     */
    private List<TileEffectBuilder.Type> getAllowedEffectTypes() {
        List<TileEffectBuilder.Type> possibleEffects = new ArrayList<>();

        if (config.allowBlockedTiles) possibleEffects.add(TileEffectBuilder.Type.BLOCKED);
        if (config.allowSlowTiles) possibleEffects.add(TileEffectBuilder.Type.SLOW);
        if (config.allowDamageFloors) possibleEffects.add(TileEffectBuilder.Type.DAMAGE_FLOOR);

        if (possibleEffects.isEmpty()) return possibleEffects;

        // Randomly filter which types appear in this encounter (50% chance each)
        List<TileEffectBuilder.Type> allowed = new ArrayList<>();
        for (TileEffectBuilder.Type type : possibleEffects) {
            if (rng.nextDouble() < 0.5) {
                allowed.add(type);
            }
        }

        // Ensure at least one type if any were possible
        if (allowed.isEmpty() && !possibleEffects.isEmpty()) {
            allowed.add(possibleEffects.get(rng.nextInt(possibleEffects.size())));
        }

        return allowed;
    }

    /**
     * Spawns enemies and player mechs for the encounter.
     *
     * @param world the GameWorld to populate
     * @return list of spawned enemies for the enemy queue
     */
    public List<Enemy> spawnUnits(GameWorld world) {
        List<Enemy> enemyQueue = new ArrayList<>();

        // Spawn player mechs
        spawnPlayerMechs(world);

        // Calculate enemy budget
        int terrainBudget = (int)(encounterStrength * (1.0 - config.enemyBudgetRatio));
        int enemyBudget = Math.max(10, encounterStrength - terrainBudget);

        // Determine enemy count
        int approxCount = Math.max(config.minEnemiesPerEncounter,
            Math.min(config.maxEnemiesPerEncounter,
                Math.min(enemyBudget / 30, gridWidth * gridHeight / 16)));

        // Split budget among enemies
        List<Integer> enemyBudgets = splitBudgetRandomly(enemyBudget, approxCount);

        // Get free tiles for spawning
        List<int[]> freeTiles = getFreeTiles(world);
        Collections.shuffle(freeTiles, rng);

        int freeIndex = 0;
        Enemy strongestEnemy = null;
        int highestBudget = 0;
        boolean hasHealer = false;
        int healerChance = 15;
        boolean isKillBossObjective = (winCondition != null && winCondition.type == WinCondition.Type.KILL_BOSS);

        for (int b : enemyBudgets) {
            if (freeIndex >= freeTiles.size()) break;

            Enemy e;
            boolean willBeBoss = false;
            if (isKillBossObjective && b > highestBudget) {
                willBeBoss = true;
            }

            if (freeIndex > 0 && !hasHealer && rng.nextInt(100) < healerChance) {
                e = HealerEnemy.createRandomHealer(b);
                hasHealer = true;
            } else if (hasHealer && rng.nextInt(100) < healerChance / 2) {
                e = HealerEnemy.createRandomHealer(b);
            } else {
                e = EnemyBuilder.createRandomEnemy(b, willBeBoss);
            }

            world.addObject(e, 0, 0);
            int[] pos = freeTiles.get(freeIndex++);
            e.placeAt(pos[0], pos[1]);
            enemyQueue.add(e);

            if (isKillBossObjective && b > highestBudget) {
                highestBudget = b;
                strongestEnemy = e;
            }
        }

        // Only set bossEnemy if the objective is KILL_BOSS
        if (isKillBossObjective) {
            this.bossEnemy = strongestEnemy;
        } else {
            this.bossEnemy = null;
        }
        
        // Spawn civilians if protect civilian condition exists
        if (winCondition.type == WinCondition.Type.PROTECT_CIVILIAN) {
            if (freeIndex < freeTiles.size()) {
                // Scale civilian health and move range based on encounter strength (scales infinitely)
                // with random variance of +/- 1-2
                int baseHealth = 2 + encounterStrength / 100;
                int healthVariance = rng.nextInt(3) - 1;  // -1 to +1
                int civilianHealth = Math.max(2, baseHealth + healthVariance);
                
                int baseMoveRange = 2 + encounterStrength / 200;
                int moveVariance = rng.nextInt(3) - 1;  // -1 to +1
                int civilianMoveRange = Math.max(2, baseMoveRange + moveVariance);
                
                this.spawnedCivilian = new CivilianNPC(civilianHealth, civilianMoveRange);
                world.addObject(spawnedCivilian, 0, 0);
                int[] pos = freeTiles.get(freeIndex++);
                spawnedCivilian.placeAt(pos[0], pos[1]);
                // Add civilian to enemy queue so it participates in turn order
                enemyQueue.add(spawnedCivilian);
            }
        }
        
        // Spawn building if protect/destroy building condition exists
        if (winCondition.type == WinCondition.Type.PROTECT_BUILDING || 
            winCondition.type == WinCondition.Type.DESTROY_BUILDING) {
            if (freeIndex < freeTiles.size()) {
                // Scale building health based on encounter strength (scales infinitely)
                // with random variance of +/- 2-3
                int baseHealth = 3 + encounterStrength / 40;
                int healthVariance = rng.nextInt(5) - 2;  // -2 to +2
                int buildingHealth = Math.max(3, baseHealth + healthVariance);
                
                // Use ImportantWall (targetable by enemies) for PROTECT_BUILDING
                // Use VulnerableBuilding (not targetable by enemies) for DESTROY_BUILDING
                if (winCondition.type == WinCondition.Type.PROTECT_BUILDING) {
                    this.spawnedBuilding = new ImportantWall(buildingHealth);
                } else {
                    this.spawnedBuilding = new VulnerableBuilding(buildingHealth);
                }
                world.addObject(spawnedBuilding, 0, 0);
                int[] pos = freeTiles.get(freeIndex++);
                spawnedBuilding.placeAt(pos[0], pos[1]);
            }
        }

        // Add neutral NPC if configured
        // ✅ Do NOT add to enemy queue — NPCs are not enemies
        /*if (config.spawnNeutralNPC && freeIndex < freeTiles.size()) {
            Enemy npc = new NeutralRangeNPC();
            world.addObject(npc, 0, 0);
            int[] pos = freeTiles.get(freeIndex++);
            npc.placeAt(pos[0], pos[1]);
            // ❌ Removed: enemyQueue.add(npc);
        }*/

        return enemyQueue;
    }

    /**
     * Spawns player mechs in the deployment zone.
     * Mechs are placed in a row within the deployment zone.
     * Uses MechConfiguration if set, otherwise defaults to Basic/Artillery rotation.
     */
    private void spawnPlayerMechs(GameWorld world) {
        int tileSize = world.getTileSize();
        int mechY = deployZoneY + (deployZoneHeight / 2); // Center row of deployment zone
        
        // Get mech configuration - if not set, ensure default
        MechConfiguration.ensureDefaultConfig();
        int mechCount = MechConfiguration.hasConfig() ? MechConfiguration.getMechCount() : config.playerMechCount;

        for (int i = 0; i < mechCount; i++) {
            // Skip this mech slot if it has been permanently eliminated
            if (MechHealthPersistence.isMechSlotDead(i)) {
                //System.out.println("Mech slot #" + i + " is permanently dead - skipping respawn");
                continue;
            }
            
            int mechX = deployZoneX + i;
            if (mechX >= deployZoneX + deployZoneWidth) {
                // If too many mechs for one row, wrap to next row
                mechX = deployZoneX + (i % deployZoneWidth);
                mechY = deployZoneY + (i / deployZoneWidth);
            }

            Mech mech;
            // Use player's mech configuration
            int mechType = MechConfiguration.getMechType(i);
            switch (mechType) {
                case MechConfiguration.BASIC:
                    mech = new Basic();
                    break;
                case MechConfiguration.ARTILLERY:
                    mech = new Artillery();
                    break;
                case MechConfiguration.HEALER_MECH:
                    mech = new HealerMech();
                    break;
                case MechConfiguration.AOE_HEALER_MECH:
                    mech = new AoEHealerMech();
                    break;
                default:
                    // Fallback to Basic if unknown
                    mech = new Basic();
                    break;
            }
            
            // Assign the permanent slot index before adding to world
            mech.setSlotIndex(i);
            
            // Calculate correct pixel coordinates to avoid visible placement at (0,0)
            int pixelX = mechX * tileSize + tileSize / 2;
            int pixelY = mechY * tileSize + tileSize / 2;
            world.addObject(mech, pixelX, pixelY);
            mech.placeAt(mechX, mechY);
            
            // Load saved upgrades immediately so they're visible during deployment
            MechHealthPersistence.applySavedUpgradesOnly(mech);
        }
    }

    /**
     * Splits a total budget into random parts.
     */
    private List<Integer> splitBudgetRandomly(int total, int count) {
        List<Integer> parts = new ArrayList<>();
        if (count <= 0) {
            parts.add(Math.max(1, total));
            return parts;
        }

        int remaining = total;
        for (int i = 0; i < count - 1; i++) {
            int maxHere = Math.max(1, remaining - (count - 1 - i));
            int value = 1 + rng.nextInt(Math.max(1, Math.min(maxHere, remaining - (count - 1 - i))));
            parts.add(value);
            remaining -= value;
        }
        parts.add(Math.max(1, remaining));
        Collections.shuffle(parts, rng);
        return parts;
    }

    /**
     * Gets free tiles (no walls, no units).
     */
    private List<int[]> getFreeTiles(GameWorld world) {
        List<int[]> free = new ArrayList<>();
        for (int x = 0; x < gridWidth; x++) {
            for (int y = 0; y < gridHeight; y++) {
                if (tileInfo[x][y] != 0) continue;
                if (world.isTileOccupied(x, y)) continue;
                free.add(new int[]{x, y});
            }
        }
        return free;
    }

    /**
     * Creates a new GameWorld with the specified encounter strength.
     * Useful for regenerating/progressing to the next encounter.
     *
     * @param newStrength the encounter strength for the new world
     * @return a new GameWorld with a new random seed
     */
    public static GameWorld regenerateWorld(int newStrength) {
        return new GameWorld(newStrength, System.nanoTime());
    }

    /**
     * Creates a new GameWorld with the specified encounter strength and configuration.
     *
     * @param newStrength the encounter strength for the new world
     * @param config the configuration to use
     * @return a new GameWorld with a new random seed
     */
    public static GameWorld regenerateWorld(int newStrength, EncounterConfig config) {
        return new GameWorld(newStrength, System.nanoTime(), config);
    }

    /**
     * Creates a new GameWorld with increased difficulty based on current strength.
     * Strength increases by a base amount plus a percentage.
     *
     * @param currentStrength the current encounter strength
     * @param baseIncrease flat amount to add
     * @param percentIncrease percentage increase (e.g., 0.1 for 10%)
     * @return a new GameWorld with increased difficulty
     */
    public static GameWorld regenerateHarder(int currentStrength, int baseIncrease, double percentIncrease) {
        int newStrength = (int)(currentStrength * (1.0 + percentIncrease)) + baseIncrease;
        return regenerateWorld(newStrength);
    }

    /**
     * Prints encounter stats to console for debugging.
     */
    public void printEncounterStats() {
        //System.out.println("=== ENCOUNTER STATS ===");
        //System.out.println("Strength: " + encounterStrength);
        //System.out.println("Seed: " + seed);
        //System.out.println("Grid Size: " + gridWidth + "x" + gridHeight);
        //System.out.println("Tile Size: " + config.tileSize);
        //System.out.println("\n--- Configuration ---");
        //System.out.println("Walls: " + (config.allowWalls ? "Yes" : "No"));
        if (config.allowWalls) {
            //System.out.println("  Destructible: " + config.allowDestructibleWalls);
            //System.out.println("  Indestructible: " + config.allowIndestructibleWalls);
        }
        //System.out.println("Slow Tiles: " + config.allowSlowTiles);
        //System.out.println("Damage Floors: " + config.allowDamageFloors);
        //System.out.println("Blocked Tiles: " + config.allowBlockedTiles);
        //System.out.println("Effect Density: " + config.effectDensityMultiplier + "x");
        //System.out.println("Enemy Budget Ratio: " + (config.enemyBudgetRatio * 100) + "%");
        //System.out.println("=======================\n");
    }

    /**
     * Gets the starting X coordinate of the player deployment zone.
     * @return the deployment zone start X
     */
    public int getDeploymentZoneStartX() {
        return deployZoneX;
    }

    /**
     * Gets the starting Y coordinate of the player deployment zone.
     * @return the deployment zone start Y
     */
    public int getDeploymentZoneStartY() {
        return deployZoneY;
    }

    /**
     * Gets the ending X coordinate of the player deployment zone (inclusive).
     * @return the deployment zone end X
     */
    public int getDeploymentZoneEndX() {
        return deployZoneX + deployZoneWidth - 1;
    }

    /**
     * Gets the ending Y coordinate of the player deployment zone (inclusive).
     * @return the deployment zone end Y
     */
    public int getDeploymentZoneEndY() {
        return deployZoneY + deployZoneHeight - 1;
    }

    /**
     * Generates a random win condition based on configuration.
     * Chooses from available win condition types and optionally adds a time limit.
     * 
     * @return a new WinCondition for this encounter
     */
    private WinCondition generateWinCondition() {
        // Collect available win condition types
        List<WinCondition.Type> availableTypes = new ArrayList<>();
        
        if (config.allowKillAllEnemies) availableTypes.add(WinCondition.Type.KILL_ALL_ENEMIES);
        if (config.allowProtectCivilian) availableTypes.add(WinCondition.Type.PROTECT_CIVILIAN);
        if (config.allowProtectBuilding) availableTypes.add(WinCondition.Type.PROTECT_BUILDING);
        if (config.allowSurviveTurns) availableTypes.add(WinCondition.Type.SURVIVE_TURNS);
        if (config.allowDestroyBuilding) availableTypes.add(WinCondition.Type.DESTROY_BUILDING);
        
        // KILL_BOSS only appears in mid-to-late game (encounter strength >= 120)
        if (config.allowKillBoss && encounterStrength >= 120) {
            availableTypes.add(WinCondition.Type.KILL_BOSS);
        }
        
        // If no types available, default to kill all enemies
        if (availableTypes.isEmpty()) {
            return new WinCondition();
        }
        
        // Pick a random win condition type
        WinCondition.Type chosen = availableTypes.get(rng.nextInt(availableTypes.size()));
        
        WinCondition result;
        
        switch (chosen) {
            case KILL_ALL_ENEMIES:
                result = new WinCondition();
                break;
                
            case PROTECT_CIVILIAN:
                result = new WinCondition.Builder()
                    .type(WinCondition.Type.PROTECT_CIVILIAN)
                    .targetEntityId(0) // Civilian will be spawned with ID 0
                    .build();
                break;
                
            case PROTECT_BUILDING:
                result = new WinCondition.Builder()
                    .type(WinCondition.Type.PROTECT_BUILDING)
                    .targetEntityId(0) // Building will be spawned with ID 0
                    .build();
                break;
                
            case SURVIVE_TURNS:
                int survivalTurns = config.minSurvivalTurns + 
                    rng.nextInt(Math.max(1, config.maxSurvivalTurns - config.minSurvivalTurns + 1));
                result = WinCondition.surviveTurns(survivalTurns);
                break;
                
            case DESTROY_BUILDING:
                result = new WinCondition.Builder()
                    .type(WinCondition.Type.DESTROY_BUILDING)
                    .targetEntityId(0)
                    .build();
                break;
                
            case KILL_BOSS:
                result = new WinCondition.Builder()
                    .type(WinCondition.Type.KILL_BOSS)
                    .targetEntityId(0)
                    .build();
                break;
                
            default:
                result = new WinCondition();
        }
        
        // Optionally add time limit to only certain condition types
        // Time limits only apply to: kill all enemies, kill boss, destroy building
        if (config.allowTimeLimits && rng.nextDouble() < 0.4) { // 40% chance of time limit
            boolean canHaveTimeLimit = result.type == WinCondition.Type.KILL_ALL_ENEMIES ||
                                       result.type == WinCondition.Type.KILL_BOSS ||
                                       result.type == WinCondition.Type.DESTROY_BUILDING;
            
            if (canHaveTimeLimit) {
                int timeLimit = config.minTimeLimit + 
                    rng.nextInt(Math.max(1, config.maxTimeLimit - config.minTimeLimit + 1));
                
                // Create a new condition with time limit
                result = addTimeLimitToCondition(result, timeLimit);
            }
        }
        
        return result;
    }
    
    /**
     * Adds a time limit to an existing win condition.
     * Only called for KILL_ALL_ENEMIES, KILL_BOSS, and DESTROY_BUILDING conditions.
     * 
     * @param condition the base condition
     * @param turns the time limit in turns
     * @return a new condition with the time limit applied
     */
    private WinCondition addTimeLimitToCondition(WinCondition condition, int turns) {
        switch (condition.type) {
            case KILL_ALL_ENEMIES:
                return WinCondition.killAllWithLimit(turns);
            case DESTROY_BUILDING:
                return WinCondition.destroyBuildingWithLimit(condition.targetEntityId, turns);
            case KILL_BOSS:
                return WinCondition.killBossWithLimit(condition.targetEntityId, turns);
            default:
                return condition;
        }
    }

    /**
     * Generates a spawn schedule for dynamic enemy spawning during non-kill objectives.
     * Does not create spawns for KILL_ALL_ENEMIES objectives (all enemies spawn initially).
     * 
     * @return list of scheduled spawn points
     */
    private List<EnemySpawnPoint> generateSpawnSchedule() {
        List<EnemySpawnPoint> schedule = new ArrayList<>();
        
        // Only add dynamic spawns for non-kill objectives
        if (winCondition.type == WinCondition.Type.KILL_ALL_ENEMIES) {
            return schedule;  // No spawning waves for this objective type
        }
        
        // Calculate spawn wave parameters based on encounter strength
        int baseEnemyBudget = (int)(encounterStrength * config.enemyBudgetRatio);
        
        // SURVIVE_TURNS objectives are more aggressive
        boolean isSurvivalObjective = (winCondition.type == WinCondition.Type.SURVIVE_TURNS);
        int waveCount = isSurvivalObjective ? 
            Math.max(4, baseEnemyBudget / 30) :      // More waves (every ~30 budget)
            Math.max(2, baseEnemyBudget / 50);       // Standard waves (every ~50 budget)
        int budgetPerWave = baseEnemyBudget / waveCount;
        
        // Determine spawn start and spacing
        int spawnStartTurn = isSurvivalObjective ? 2 : 3;  // Survival starts earlier
        int spawnInterval = isSurvivalObjective ? 
            Math.max(1, (config.maxGridSize - config.minGridSize) / 4) :  // Shorter interval for survival
            Math.max(2, (config.maxGridSize - config.minGridSize) / 2);   // Standard interval
        
        // Get free tiles available for spawning (not in deployment zone, not walls, and not adjacent to walls)
        List<int[]> spawnableTiles = new ArrayList<>();
        for (int x = 0; x < gridWidth; x++) {
            for (int y = 0; y < gridHeight; y++) {
                // Only use empty tiles away from deployment zone
                if (tileInfo[x][y] == 0 && !isInDeploymentZone(x, y)) {
                    // Additional check: ensure no walls are adjacent (avoid spawning next to walls)
                    boolean adjacentToWall = false;
                    for (int dx = -1; dx <= 1; dx++) {
                        for (int dy = -1; dy <= 1; dy++) {
                            if (dx == 0 && dy == 0) continue; // Skip self
                            int nx = x + dx;
                            int ny = y + dy;
                            if (nx >= 0 && nx < gridWidth && ny >= 0 && ny < gridHeight) {
                                if (tileInfo[nx][ny] != 0) {
                                    adjacentToWall = true;
                                    break;
                                }
                            }
                        }
                        if (adjacentToWall) break;
                    }
                    
                    // Only add if not adjacent to walls
                    if (!adjacentToWall) {
                        spawnableTiles.add(new int[]{x, y});
                    }
                }
            }
        }
        
        Collections.shuffle(spawnableTiles, rng);
        
        int tileIndex = 0;
        // Create spawn waves
        for (int wave = 0; wave < waveCount; wave++) {
            int spawnTurn = spawnStartTurn + (wave * spawnInterval);
            
            // Each wave spawns 1-3 enemies based on budget
            int enemiesInWave = Math.max(1, Math.min(3, budgetPerWave / 25));
            int budgetPerEnemy = budgetPerWave / enemiesInWave;
            
            for (int i = 0; i < enemiesInWave; i++) {
                if (tileIndex >= spawnableTiles.size()) break;
                
                int[] tile = spawnableTiles.get(tileIndex++);
                EnemySpawnPoint spawn = new EnemySpawnPoint(
                    tile[0], tile[1], 
                    spawnTurn,
                    budgetPerEnemy + rng.nextInt(10) - 5  // Slight variance in budget
                );
                schedule.add(spawn);
            }
        }
        
        return schedule;
    }
}

