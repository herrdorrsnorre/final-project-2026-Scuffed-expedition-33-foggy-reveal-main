import greenfoot.*;
import java.util.List;
import java.util.ArrayList;
import java.util.*;

/**
 * GameWorld represents the main tactical grid where player and enemy units act
 * in turns.
 * It manages turns, The grid, and durations
 * 
 * Features Preview:
 * Obstacles generate every floor to block mechs from completing objective or could be used to their advantage
 * Procedural stage generation so every run and stage feels unique.
 * Animated attack sequences for impactful hits.
 * Enemies grow progressively stronger each stage
 * Randomly generated enemy stats make every encounter distinct.
 * Randomly assigned objective for each stage
 * upgrades given for every stage to build your own mech
 * upgrade inventory and edit system so you can customize mechs later if you reconsider previous choices
 * 
 * World Effects:
 * BlockedTileEffect — blocks movement and/or attacks (and can also block sight) on a specific tile.
 * SlowingTileEffect — modifies movement cost on a tile, slowing units (or speeding them up, depending on configuration).
 * DamageFloorEffect — damages (or heals) units when they step on the tile and/or at turn start/end while standing on it
 * 
 * Local Effects:
 * DamageOverTimeEffect — damages or heals a unit at the start and/or end of its turn for a duration.
 * StatDebuffEffect — adjusts unit stats (movement, attacks per turn, range, damage); can function as debuffs or buffs and can be stackable/non-stackable.
 * ForcedMovementEffect — forcibly moves a unit (push/pull relative to an origin) immediately on application.
 * 
 * Credits: 
 * - Explosion by freesound_community
 * - Attack animation, drawings used in gameworld, and mech sprites by Adam Fung
 * - Xenomorph image is a free image on pixilart
 * - inspiration and reference for mech by Bryan Heemskerk
 * - Mr Cohen Image by Mr Cohen
 * - game inspirations: Into the Breach and Slay the Spire
 * 
 * @author Joshua Stevens, Denny Ung, Adam Fung
 */
public class GameWorld extends World {

    /** Size (in pixels) of each grid tile. */
    public int TILE_SIZE;

    /** Grid width (number of tiles horizontally). */
    public int GRID_WIDTH;

    /** Grid width (number of tiles horizontally). */
    public int GRID_HEIGHT;
    
    /** Width (in pixels) reserved for the left sidebar panel. */
    private static final int SIDEBAR_WIDTH = 250;
    
    /** Width (in pixels) reserved for the right sidebar panel. */
    private static final int RIGHT_SIDEBAR_WIDTH = 250;
    
    private static final int SIDEBAR_PADDING = 8;
    private static final int END_TURN_BUTTON_HEIGHT = 32;
    private static final int MODE_BUTTON_HEIGHT = 28;
    
    // --- Tutorial ---
    private TutorialManager tutorialManager;
    
    /** Fixed screen dimensions - the screen size stays constant regardless of grid size. */
    private static final int FIXED_SCREEN_WIDTH = 1200;  // Total screen width
    private static final int FIXED_SCREEN_HEIGHT = 675;  // Total screen height
    private static final int FIXED_GRID_AREA_WIDTH = FIXED_SCREEN_WIDTH - SIDEBAR_WIDTH - RIGHT_SIDEBAR_WIDTH;  // Width for the grid area (excluding sidebars)
    private static final int FIXED_GRID_AREA_HEIGHT = FIXED_SCREEN_HEIGHT; // Height for the grid area (use full height)
    
    private static int stageNumber = 1;

    /** X offset (in pixels) where the grid starts. */
    private int GRID_OFFSET_X;

    // --- Input / mouse tracking ---
    private boolean wasMouseDown = false;
    private int pressX, pressY;
    private Mech pressedMech = null;
    private boolean isDraggingAttack = false;

    // --- Turn management ---
    private boolean playerTurn = true;
    private Mech selectedMech;
    private int selectedIndex = 0;

    // --- Turn management ---
    private List<Enemy> enemyQueue = new ArrayList<>();
    private int enemyIndex = 0;

    // --- Active map effects (e.g. acid, fire, slow tiles) ---
    private List<TileEffect> activeTileEffects = new ArrayList<>();

    // --- Tile grid for visibility tracking ---
    private Tile[][] tileGrid;
    private int[][] tileInfo;
    

    // Default tile size constant
    private static final int DEFAULT_TILE_SIZE = 64;

    private EncounterGenerator generator; // Reference to the generator used
    private int currentEncounterStrength; // Track current strength for progression

    // --- Deployment Phase ---
    private boolean inDeploymentPhase = true;
    private DeploymentManager deploymentManager;
    private boolean deploymentInitialized = false;
    private boolean statsInitialized = false;  // Track if mech stats have been printed

    // --- Win Condition ---
    private WinCondition winCondition;
    private int turnCount = 0;  // Tracks the number of turns played
    private CivilianNPC trackedCivilian;
    private DestructibleWall trackedBuilding;
    private Enemy trackedBoss;
    private int totalEnemiesSpawned = 0;
    private int defeatedEnemies = 0;
    
    // --- Dynamic Enemy Spawning ---
    private List<EnemySpawnPoint> spawnSchedule = new ArrayList<>();
    private Map<EnemySpawnPoint, Actor> spawnIndicators = new HashMap<>();
    
    // --- Objective and Reward System ---
    private boolean objectiveCompleted = false;
    private boolean objectiveFailed = false;
    private boolean rewardsShown = false;  // Track if rewards have been displayed
    private RewardConfig rewardConfig = RewardConfig.defaultConfig();
    
    // --- UI ---
    private InfoPopup infoPopup;
    private ObjectivePanel objectivePanel;
    private SidebarPanel sidebarPanel;
    private SidebarPanel rightSidebarPanel;
    private StagePanel stagePanel;
    private UnitInfoPanel unitInfoPanel;
    private EndTurnAllButton endTurnAllButton;
    private MechListPanel mechListPanel;
    private ModeToggleButton modeToggleButton;
    private HealActionPanel healActionPanel;
    
    // --- Movement/Attack Mode ---
    private ModeToggleButton.Mode currentMode = ModeToggleButton.Mode.MOVEMENT;
    private MovementPathIndicator movementPathIndicator;
    private List<TileIndicator> movementTileIndicators = new ArrayList<>();
    private ArrowIndicator attackArrowIndicator;
    
    // --- Mech Selection Popup ---
    private boolean pendingSelectionScreen = false;
    private boolean waitingForSelection = false;  // True while popup is visible
    
    // --- Pause System ---
    private boolean isPaused = false;
    private PausePopup pausePopup = null;
    private boolean escapeWasPressed = false;  // Track escape key state for toggle
    
    private int phase = 0;
    private boolean gameOver = false;
    private long phaseStartTime = 0;
    private ImageActor overlayCover = null;

    /**
     * Default constructor: shows mech selection popup on fresh game start (stage 1).
     * The map loads fully in the background while the popup is shown.
     * This is called when starting a new game, NOT when regenerating after a win.
     */
    public GameWorld() {
        super(FIXED_SCREEN_WIDTH, FIXED_SCREEN_HEIGHT, 1);
        overlayCover = new ImageActor(FIXED_SCREEN_WIDTH, FIXED_SCREEN_HEIGHT);
        overlayCover.setColor(Color.BLACK);
        overlayCover.fill();
        addObject(overlayCover, FIXED_SCREEN_WIDTH/2, FIXED_SCREEN_HEIGHT/2);
        phaseStartTime = System.currentTimeMillis();
        
        
        // Fresh game start - reset everything and show selection screen
        resetStageNumber();
        MechConfiguration.clear();
        MechHealthPersistence.clearAllStats();
        UpgradeInventory.clear();
        
        // Use default config for initial map generation (will be overwritten by selection)
        MechConfiguration.ensureDefaultConfig();
        this.pendingSelectionScreen = true;
        
        // Always initialize the world so the map appears behind the popup
        initializeWorld(15 + Greenfoot.getRandomNumber(10), System.currentTimeMillis(), EncounterConfig.defaultConfig());
    }

    /**
     * Main constructor: provide encounterStrength (points), seed, and configuration.
     * Uses EncounterGenerator for all procedural generation.
     * Screen size is fixed; tile size is calculated dynamically based on grid dimensions.
     */
    public GameWorld(int encounterStrength, long seed, EncounterConfig config) {
        super(FIXED_SCREEN_WIDTH, FIXED_SCREEN_HEIGHT, 1);
        initializeWorld(encounterStrength, seed, config);
        overlayCover = new ImageActor(FIXED_SCREEN_WIDTH, FIXED_SCREEN_HEIGHT);
        overlayCover.setColor(Color.BLACK);
        overlayCover.fill();
        overlayCover.setTransparency(0);
        addObject(overlayCover, FIXED_SCREEN_WIDTH/2, FIXED_SCREEN_HEIGHT/2);
        phase = 0;
        phaseStartTime = System.currentTimeMillis();
    }
    
    /**
     * Initializes the game world with the given parameters.
     */
    private void initializeWorld(int encounterStrength, long seed, EncounterConfig config) {
        // Set black background for areas without tiles
        GreenfootImage bg = getBackground();
        bg.setColor(Color.BLACK);
        bg.fill();
        
        // Initialize persistence - automatically detects if this is a fresh game start
        MechHealthPersistence.initializeForGameStart(this);
        
        this.currentEncounterStrength = encounterStrength;

        // Create the generator
        this.generator = new EncounterGenerator(encounterStrength, seed, config);

        this.GRID_WIDTH = generator.getGridWidth();
        this.GRID_HEIGHT = generator.getGridHeight();
        
        // Calculate tile size dynamically to fit the grid within the fixed screen area
        this.TILE_SIZE = calculateTileSize(GRID_WIDTH, GRID_HEIGHT);
        this.GRID_OFFSET_X = SIDEBAR_WIDTH;

        // Initialize arrays
        tileGrid = new Tile[GRID_WIDTH][GRID_HEIGHT];
        tileInfo = generator.getTileInfo();

        // Build the grid
        GridBuilder.buildGrid(this, GRID_WIDTH, GRID_HEIGHT, TILE_SIZE, GRID_OFFSET_X);

        // Store tiles
        for (Tile tile : getObjects(Tile.class)) {
            tileGrid[tile.getGridX()][tile.getGridY()] = tile;
        }

        // Generate map using EncounterGenerator
        generator.generateMap(this);

        // Spawn units using EncounterGenerator
        enemyQueue = generator.spawnUnits(this);
        enemyIndex = 0;
        
        // Get spawn schedule for dynamic enemy spawning
        this.spawnSchedule = new ArrayList<>(generator.getSpawnSchedule());
        
        // Validate and fix spawn points to ensure they're not on walls
        validateAndFixSpawnPoints();

        // Deployment manager will be initialized on first act() call
        inDeploymentPhase = true;
        deploymentInitialized = false;

        // Get the win condition from the generator
        this.winCondition = generator.getWinCondition();
        this.trackedCivilian = generator.getSpawnedCivilian();
        this.trackedBuilding = generator.getSpawnedBuilding();
        this.trackedBoss = generator.getBossEnemy();
        
        objectivePanel = new ObjectivePanel();
        int gridRightEdge = GRID_OFFSET_X + GRID_WIDTH * TILE_SIZE;
        addObject(objectivePanel, gridRightEdge - 10, 8);
        
        stagePanel = new StagePanel();
        addObject(stagePanel, getWidth() - 10, 8);
        
        sidebarPanel = new SidebarPanel(SIDEBAR_WIDTH, getHeight());
        addObject(sidebarPanel, SIDEBAR_WIDTH / 2, getHeight() / 2);
        
        rightSidebarPanel = new SidebarPanel(RIGHT_SIDEBAR_WIDTH, getHeight());
        addObject(rightSidebarPanel, getWidth() - (RIGHT_SIDEBAR_WIDTH / 2), getHeight() / 2);

        int infoPanelHeight = getHeight() - (SIDEBAR_PADDING * 2);
        int infoPanelCenterY = SIDEBAR_PADDING + (infoPanelHeight / 2);
        unitInfoPanel = new UnitInfoPanel(SIDEBAR_WIDTH - (SIDEBAR_PADDING * 2), infoPanelHeight);
        addObject(unitInfoPanel, SIDEBAR_WIDTH / 2, infoPanelCenterY);
        
        // Mode toggle button on the right side, at bottom
        int modeButtonY = getHeight() - SIDEBAR_PADDING - MODE_BUTTON_HEIGHT / 2;
        modeToggleButton = new ModeToggleButton(SIDEBAR_WIDTH - (SIDEBAR_PADDING * 2), MODE_BUTTON_HEIGHT);
        addObject(modeToggleButton, getWidth() - 110, modeButtonY);
        
        // End turn button on the right side, above mode button
        int endTurnButtonY = modeButtonY - SIDEBAR_PADDING - END_TURN_BUTTON_HEIGHT / 2;
        endTurnAllButton = new EndTurnAllButton(SIDEBAR_WIDTH - (SIDEBAR_PADDING * 2), END_TURN_BUTTON_HEIGHT);
        addObject(endTurnAllButton, getWidth() - 110, endTurnButtonY);
        
        // Mech list panel on the right side, centered between objective panel and end turn button
        int mechListPanelY = (20 + endTurnButtonY) / 2;
        mechListPanel = new MechListPanel();
        addObject(mechListPanel, getWidth() - 110, mechListPanelY);
        
        healActionPanel = new HealActionPanel();
        addObject(healActionPanel, getWidth() - 110, mechListPanelY + 80);

        setPaintOrder(
            ImageActor.class,
            TutorialOverlay.class,
            MechSelectionScreen.class,
            UpgradeInventoryEditScreen.class,
            StagePanel.class,
            ObjectivePanel.class,
            HealActionPanel.class,
            MechListPanel.class,
            InfoPopup.class,
            RewardScreen.class,
            DeploymentZone.class,
            BlastAnimation.class,
            FireballAnimation.class,
            Mech.class,
            ArrowIndicator.class,

            Enemy.class,
            MovementPathIndicator.class,
            TileIndicator.class,
            UnitEffectIndicator.class,
            ArrowIndicator.class,
            SpawnIndicator.class,
            ModeToggleButton.class,
            EndTurnAllButton.class,
            UnitInfoPanel.class,
            SidebarPanel.class,
            Tile.class
        );

        // Print encounter stats for debugging
        //generator.printEncounterStats();

        // Print objective details
        //printObjective();
        
        tutorialManager = new TutorialManager(this);
        
        // Start background music playlist (tracks 0-8.mp3)
        startBackgroundMusic();
    }

    /**
     * Convenience constructor with default configuration.
     */
    public GameWorld(int encounterStrength, long seed) {
        this(encounterStrength, seed, EncounterConfig.defaultConfig());
        overlayCover = new ImageActor(FIXED_SCREEN_WIDTH, FIXED_SCREEN_HEIGHT);
        overlayCover.setColor(Color.BLACK);
        overlayCover.fill();
        overlayCover.setTransparency(0);
        addObject(overlayCover, FIXED_SCREEN_WIDTH/2, FIXED_SCREEN_HEIGHT/2);
        phase = 0;
        phaseStartTime = System.currentTimeMillis();
    }

    /**
     * Backwards-compatible constructor for code that used GameWorld(w,h,t) directly.
     * Creates a default encounter with strength 200.
     * Note: TILE_SIZE parameter is now ignored since tile size is calculated dynamically.
     */
    public GameWorld(int GRID_WIDTH, int GRID_HEIGHT, int TILE_SIZE) {
        this(200, 1234567L, new EncounterConfig.Builder()
            .minGridSize(Math.min(GRID_WIDTH, GRID_HEIGHT))
            .maxGridSize(Math.max(GRID_WIDTH, GRID_HEIGHT))
            .build());
        overlayCover = new ImageActor(FIXED_SCREEN_WIDTH, FIXED_SCREEN_HEIGHT);
        overlayCover.setColor(Color.BLACK);
        overlayCover.fill();
        overlayCover.setTransparency(0);
        addObject(overlayCover, FIXED_SCREEN_WIDTH/2, FIXED_SCREEN_HEIGHT/2);
        phase = 0;
        phaseStartTime = System.currentTimeMillis();
    }

    /**
     * Calculates the optimal tile size to fit the grid within the fixed screen area.
     * The tile size is chosen so that the entire grid fits within FIXED_GRID_AREA_WIDTH x FIXED_GRID_AREA_HEIGHT.
     * 
     * @param gridWidth number of tiles horizontally
     * @param gridHeight number of tiles vertically
     * @return the tile size in pixels
     */
    private static int calculateTileSize(int gridWidth, int gridHeight) {
        int tileSizeByWidth = FIXED_GRID_AREA_WIDTH / gridWidth;
        int tileSizeByHeight = FIXED_GRID_AREA_HEIGHT / gridHeight;
        // Use the smaller of the two to ensure the grid fits in both dimensions
        return Math.min(tileSizeByWidth, tileSizeByHeight);
    }

    public Tile getTile(int x, int y) {
        if (x < 0 || y < 0 || x >= GRID_WIDTH || y >= GRID_HEIGHT) {
            return null;
        }
        return tileGrid[x][y];
    }

    public int gridToPixelX(int gx) {
        return GRID_OFFSET_X + gx * TILE_SIZE + TILE_SIZE / 2;
    }

    public int gridToPixelY(int gy) {
        return gy * TILE_SIZE + TILE_SIZE / 2;
    }
    
    public int screenToGridX(int pixelX) {
        return (pixelX - GRID_OFFSET_X) / TILE_SIZE;
    }

    public int screenToGridY(int pixelY) {
        return pixelY / TILE_SIZE;
    }

    public boolean isOnGridPixel(int pixelX, int pixelY) {
        return pixelX >= GRID_OFFSET_X
            && pixelX < GRID_OFFSET_X + GRID_WIDTH * TILE_SIZE
            && pixelY >= 0
            && pixelY < GRID_HEIGHT * TILE_SIZE;
    }


    /** @return the EncounterGenerator used to create this world */
    public EncounterGenerator getGenerator() {
        return generator;
    }
    
    public boolean isInDeploymentPhase() {
        return inDeploymentPhase;
    }
    
    /**
     * Gets all mechs, including those not yet placed during deployment phase.
     * Use this instead of getObjects(Mech.class) when you need all mechs regardless of placement status.
     */
    public List<Mech> getAllMechs() {
        if (inDeploymentPhase && deploymentManager != null) {
            return deploymentManager.getAllMechs();
        }
        // Fallback to world objects - includes mechs both during and after deployment
        List<Mech> worldMechs = getObjects(Mech.class);
        if (!worldMechs.isEmpty()) {
            return worldMechs;
        }
        // If still empty during deployment phase, try to initialize deployment manager
        if (inDeploymentPhase && !deploymentInitialized) {
            // Force initialization of deployment manager
            deploymentInitialized = true;
            List<Mech> mechs = getObjects(Mech.class);
            if (!mechs.isEmpty()) {
                deploymentManager = new DeploymentManager(this, mechs);
                return deploymentManager.getAllMechs();
            }
        }
        return new ArrayList<>();
    }

    public void endAllMechTurns() {
        if (inDeploymentPhase || !playerTurn) {
            return;
        }
        
        // Clear all indicators first
        clearModeIndicators();

        for (Mech mech : getObjects(Mech.class)) {
            if (!mech.isDead() && !mech.hasEndedTurn()) {
                mech.endTurnForUnit();
            }
        }

        if (selectedMech != null) {
            selectedMech.setSelected(false);
            selectedMech = null;
            selectedIndex = -1;
        }
    }

    /** @return the WinCondition for this encounter */
    public WinCondition getWinCondition() {
        return winCondition;
    }
    
    public boolean isTutorialActive() {
        return tutorialManager != null && tutorialManager.isActive();
    }

    public boolean isTutorialObjectiveActive() {
        return tutorialManager != null && tutorialManager.useTutorialObjective();
    }

    public boolean isTutorialModeToggleAllowed() {
        return tutorialManager == null || tutorialManager.allowModeToggle();
    }

    public boolean isTutorialEndTurnAllowed() {
        return tutorialManager == null || tutorialManager.allowEndTurn();
    }

    public String getTutorialRewardMessage() {
        return tutorialManager != null ? tutorialManager.getRewardMessage() : null;
    }

    public String getTutorialCustomizationMessage() {
        return tutorialManager != null ? tutorialManager.getCustomizationMessage() : null;
    }

    /**
     * Starts the background music playlist with tracks 0-7.mp3.
     * Tracks play randomly and cycle through continuously.
     * Only starts if music is not already playing (persists across stages).
     */
    private void startBackgroundMusic() {
        // Don't restart music if it's already playing (allows music to continue across stages)
        if (AudioManager.isPlaylistPlaying()) {
            return;
        }
        
        GreenfootSound[] tracks = new GreenfootSound[8];
        for (int i = 0; i <= 7; i++) {
            tracks[i] = new GreenfootSound("sounds/" + i + ".mp3");
        }
        AudioManager.playPlaylist(tracks);
    }
    
    /**
     * Called when the simulation is stopped or world is changed.
     * Stops all music and sound effects.
     */
    public void stopped() {
        AudioManager.stopPlaylistMusic();
        AudioManager.stopAllSFX();
        AudioManager.stopAllLoopingSFX();
    }
    
    public void markTutorialPendingCompletion() {
        if (tutorialManager != null) {
            tutorialManager.markPendingCompletion();
        }
    }

    public void notifyUpgradeScreenOpened() {
        if (tutorialManager != null) {
            tutorialManager.onUpgradeScreenShown();
        }
    }
    
    public void notifyTutorialMovementCompleted() {
        if (tutorialManager != null) {
            tutorialManager.onMovementCompleted();
        }
    }

    public void notifyTutorialAttackCompleted() {
        if (tutorialManager != null) {
            tutorialManager.onAttackCompleted();
        }
    }

    /** @return the current turn count */
    public int getTurnCount() {
        return turnCount;
    }
    
    public boolean isCivilianAlive() {
        return trackedCivilian != null && !trackedCivilian.isDead();
    }

    public boolean isBuildingIntact() {
        return trackedBuilding != null && !trackedBuilding.isDead();
    }

    public boolean isBuildingDestroyed() {
        return trackedBuilding != null && trackedBuilding.isDead();
    }

    public boolean isBossDefeated() {
        return trackedBoss != null && trackedBoss.isDead();
    }

    public void registerEnemySpawned(Enemy enemy) {
        if (enemy instanceof NPC) {
            return;
        }
        totalEnemiesSpawned++;
    }

    public void registerEnemyDefeated(Enemy enemy) {
        if (enemy instanceof NPC) {
            return;
        }
        defeatedEnemies++;
    }

    public int countTotalEnemies() {
        return totalEnemiesSpawned;
    }

    public int countDefeatedEnemies() {
        return defeatedEnemies;
    }

    public int getGridHeight() {
        return GRID_HEIGHT;
    }

    public int getGridWidth() {
        return GRID_WIDTH;
    }

    public int getTileSize() {
        return TILE_SIZE;
    }
    
    public int getGridOffsetX() {
        return GRID_OFFSET_X;
    }

    /**
     * Called every frame to process game logic.
     * Handles deployment phase, turn transitions, mouse input, and enemy AI updates.
     */
    public void act() {
        long elapsedMs = System.currentTimeMillis() - phaseStartTime;

        switch (phase) {
                case 0: // fade out into sim
                    if (elapsedMs < 500) {
                        
                        int progressAlpha = (int) Math.round(
                            Utils.map(elapsedMs, 0, 500, 255, 0)
                        );
                        
                        progressAlpha = (int) Utils.clamp(progressAlpha,0,255);
                        overlayCover.setTransparency(progressAlpha);
                    }
                    else
                    {
                        enterPhase(1);
                        if (overlayCover != null) overlayCover.setTransparency(0);
                        
                        
                        
                        setPaintOrder(
                            TutorialOverlay.class,
                            MechSelectionScreen.class,
                            UpgradeInventoryEditScreen.class,
                            StagePanel.class,
                            ObjectivePanel.class,
                            HealActionPanel.class,
                            MechListPanel.class,
                            InfoPopup.class,
                            RewardScreen.class,
                            DeploymentZone.class,
                            BlastAnimation.class,
                            FireballAnimation.class,
                            Mech.class,
                            Enemy.class,
                            MovementPathIndicator.class,
                            ArrowIndicator.class,
                            TileIndicator.class,
                            UnitEffectIndicator.class,
                            ArrowIndicator.class,
                            SpawnIndicator.class,
                            ModeToggleButton.class,
                            EndTurnAllButton.class,
                            UnitInfoPanel.class,
                            SidebarPanel.class,
                            Tile.class,
                            ImageActor.class
                        );
                    }
                    break;
                case 109:
                    setPaintOrder(
                            ImageActor.class,
                            TutorialOverlay.class,
                            MechSelectionScreen.class,
                            UpgradeInventoryEditScreen.class,
                            StagePanel.class,
                            ObjectivePanel.class,
                            HealActionPanel.class,
                            MechListPanel.class,
                            InfoPopup.class,
                            RewardScreen.class,
                            DeploymentZone.class,
                            BlastAnimation.class,
                            FireballAnimation.class,
                            Mech.class,
                            Enemy.class,
                            MovementPathIndicator.class,
                            ArrowIndicator.class,
                            TileIndicator.class,
                            UnitEffectIndicator.class,
                            ArrowIndicator.class,
                            SpawnIndicator.class,
                            ModeToggleButton.class,
                            EndTurnAllButton.class,
                            UnitInfoPanel.class,
                            SidebarPanel.class,
                            Tile.class
                        );
                // credits fade in
                    if (elapsedMs < 500)
                    {
                        int progressAlpha = (int) Math.round(
                            Utils.map(elapsedMs, 0, 500, 0,255)
                        );
                        progressAlpha = (int) Utils.clamp(progressAlpha,0,255);
                        overlayCover.setTransparency(progressAlpha);
                    } else {
                        overlayCover.setTransparency(255);
                        enterPhase(phase+1);
                        
                        WorldManager.setWorld(new CreditWorld());
                    }
                    break;
                case 119:
                    setPaintOrder(
                            ImageActor.class,
                            TutorialOverlay.class,
                            MechSelectionScreen.class,
                            UpgradeInventoryEditScreen.class,
                            StagePanel.class,
                            ObjectivePanel.class,
                            HealActionPanel.class,
                            MechListPanel.class,
                            InfoPopup.class,
                            RewardScreen.class,
                            DeploymentZone.class,
                            BlastAnimation.class,
                            FireballAnimation.class,
                            Mech.class,
                            Enemy.class,
                            MovementPathIndicator.class,
                            ArrowIndicator.class,
                            TileIndicator.class,
                            UnitEffectIndicator.class,
                            ArrowIndicator.class,
                            SpawnIndicator.class,
                            ModeToggleButton.class,
                            EndTurnAllButton.class,
                            UnitInfoPanel.class,
                            SidebarPanel.class,
                            Tile.class
                        );
                // credits fade in
                    if (elapsedMs < 500)
                    {
                        int progressAlpha = (int) Math.round(
                            Utils.map(elapsedMs, 0, 500, 0,255)
                        );
                        progressAlpha = (int) Utils.clamp(progressAlpha,0,255);
                        overlayCover.setTransparency(progressAlpha);
                    } else {
                        overlayCover.setTransparency(255);
                        enterPhase(phase+1);
                        
                        WorldManager.setWorld(new MainMenu());
                    }
                    break;
            }

        if (gameOver) return;
        
        // --- Pause System Handling ---
        handlePauseSystem();
        if (isPaused) {
            return; // Block all game input while paused
        }
        
        if (tutorialManager != null && tutorialManager.isActive()) {
            tutorialManager.handleBlockingClick();
            if (tutorialManager.blocksAllInput()) {
                return;
            }
        }

        // Check if we need to show selection popup
        if (pendingSelectionScreen) {
            if (tutorialManager != null && !tutorialManager.allowsSelectionScreen()) {
                return;
            }
            pendingSelectionScreen = false;
            waitingForSelection = true;  // Block further processing until selection complete
            // Create and add the selection popup overlay - map is already loaded behind it
            MechSelectionScreen popup = new MechSelectionScreen(
                getWidth(), getHeight(), 
                (mechConfig) -> {
                    // Callback when selection is complete
                    // Update the mech configuration and respawn mechs with new types
                    waitingForSelection = false;
                    respawnMechsWithConfig(mechConfig);
                    if (tutorialManager != null) {
                        tutorialManager.onSelectionComplete();
                    }
                }
            );
            addObject(popup, getWidth() / 2, getHeight() / 2);
            return;
        }
        
        // Don't process anything else while waiting for selection
        if (waitingForSelection) {
            return;
        }
        
        // Lazy-initialize deployment manager on first frame
        if (!deploymentInitialized) {
            deploymentInitialized = true;
            List<Mech> mechs = getObjects(Mech.class);
            deploymentManager = new DeploymentManager(this, mechs);
        }

        if (inDeploymentPhase) {
            deploymentManager.act();
            if (deploymentManager.isDeploymentComplete()) {
                inDeploymentPhase = false;
                //System.out.println("DEBUG: Deployment complete, applying saved stats...");
                // Apply saved stats to mechs after deployment
                for (Mech m : getObjects(Mech.class)) {
                    MechHealthPersistence.applySavedStats(m);
                }
                if (tutorialManager != null) {
                    tutorialManager.onDeploymentComplete();
                }
                //System.out.println("DEBUG: Saved stats applied, printing mech stats...");
                // Print mech stats once deployment is complete
                if (!statsInitialized) {
                    statsInitialized = true;
                    //printMechStats();
                }
            }
            return;
        }

        if (playerTurn) {
            boolean allEnded = true;
            for (Mech m : getObjects(Mech.class)) {
                if (!m.hasEndedTurn()) {
                    allEnded = false;
                    break;
                }
            }
            if (allEnded) {
                processAllTileEffectsTurnEnd(false);
                startEnemyPhase();
            }

            handleMouseClick();
        } else {
            processEnemyTurn();
        }
        checkVictoryCondition();
    }

    /**
     * Checks if the win condition has been met or if a loss condition has occurred.
     * Handles all different win condition types.
     * Only game over is when all mechs die. Objectives can fail without ending the game.
     */
    private void checkVictoryCondition() {
        // Only check for actual game over: all mechs dead
        int aliveCompanyMechs = 0;
        for (Mech m : getObjects(Mech.class)) {
            if (!m.isDead()) aliveCompanyMechs++;
        }
        if (aliveCompanyMechs == 0) {
            if (gameOver) return;
            gameOver = true; 
            EndGamePopup endPopup = new EndGamePopup(0, 0, 1);
            addObject(endPopup, FIXED_SCREEN_WIDTH/2, 0);
            return;
        }
        
        // Don't check objective conditions if already failed
        if (objectiveFailed) {
            return;  // Continue game, just don't give reward
        }
        
        boolean conditionMet = false;
        boolean conditionFailed = false;
        
        // Tutorial objective: Kill 1 enemy - ALWAYS takes priority and shows reward
        if (isTutorialObjectiveActive()) {
            conditionMet = (countDefeatedEnemies() >= 1);
            // Tutorial objective cannot fail - just need to kill 1 enemy
        } else {
            // Regular objective checking
            // Check for time limit failure first
            if (winCondition.hasTimeLimit && turnCount > winCondition.maxTurns) {
                conditionFailed = true;
            }
            
            if (!conditionFailed) {
                switch (winCondition.type) {
                    case KILL_ALL_ENEMIES:
                        conditionMet = checkKillAllEnemiesCondition();
                        break;
                        
                    case PROTECT_CIVILIAN:
                        conditionMet = checkProtectCivilianCondition();
                        conditionFailed = !checkCivilianAlive();
                        break;
                        
                    case PROTECT_BUILDING:
                        conditionMet = checkProtectBuildingCondition();
                        conditionFailed = !checkBuildingIntact();
                        break;
                        
                    case SURVIVE_TURNS:
                        // Win only after surviving the specified number of turns
                        // Enemies continue spawning, so defeating all is not a win condition
                        conditionMet = (turnCount >= winCondition.turnsLimit);
                        break;
                        
                    case DESTROY_BUILDING:
                        conditionMet = checkDestroyBuildingCondition();
                        // Fail if building is already destroyed before we can protect it
                        // (No failure condition - only win when building is destroyed)
                        break;
                        
                    case KILL_BOSS:
                        conditionMet = checkKillBossCondition();
                        // Fail if boss is already dead (shouldn't happen, but for safety)
                        // (No failure condition - only win when boss is defeated)
                        break;
                }
            }
        }
        
        if (conditionMet) {
            objectiveCompleted = true;
            // Only show rewards once
            if (!rewardsShown) {
                showRewardScreen();
                rewardsShown = true;
            }
        } else if (conditionFailed) {
            objectiveFailed = true;
            //System.out.println("Objective failed! No reward given. Regenerating with increased difficulty...");
            
            // Save mech stats before regenerating
            saveMechHealth();
            
            // Regenerate with harder difficulty (no reward)
            // Uses dedicated method so MechHealthPersistence can detect it's a regeneration
            regenerateAfterObjectiveFailed();
        }
    }

    /**
     * Checks if the kill all enemies condition is met.
     */
    private boolean checkKillAllEnemiesCondition() {
        List<Enemy> allEnemies = getObjects(Enemy.class);
        
        for (Enemy e : allEnemies) {
            if (e instanceof NPC) {
                continue; // Skip NPCs
            }
            if (!e.isDead()) {
                return false; // At least one actual enemy is still alive
            }
        }
        return true; // All enemies defeated
    }

    /**
     * Checks if the protect civilian condition is met.
     * If time limit exists: win only after time limit is reached (protect until time runs out)
     * If no time limit: win when all enemies are defeated
     */
    private boolean checkProtectCivilianCondition() {
        if (!checkCivilianAlive()) {
            return false;  // Civilian is dead, mission fails
        }
        
        // If there's a time limit, win only after time expires
        if (winCondition.hasTimeLimit) {
            return turnCount >= winCondition.maxTurns;
        }
        
        // Without time limit, win when all enemies are defeated
        return checkKillAllEnemiesCondition();
    }

    /**
     * Checks if the tracked civilian is alive.
     */
    private boolean checkCivilianAlive() {
        if (trackedCivilian == null) {
            return false;  // No civilian spawned
        }
        return !trackedCivilian.isDead();
    }

    /**
     * Checks if the protect building condition is met.
     * If time limit exists: win only after time limit is reached (protect until time runs out)
     * If no time limit: win when all enemies are defeated
     */
    private boolean checkProtectBuildingCondition() {
        if (!checkBuildingIntact()) {
            return false;  // Building is destroyed, mission fails
        }
        
        // If there's a time limit, win only after time expires
        if (winCondition.hasTimeLimit) {
            return turnCount >= winCondition.maxTurns;
        }
        
        // Without time limit, win when all enemies are defeated
        return checkKillAllEnemiesCondition();
    }

    /**
     * Checks if the tracked building is still standing.
     */
    private boolean checkBuildingIntact() {
        if (trackedBuilding == null) {
            return false;  // No building spawned
        }
        return !trackedBuilding.isDead();
    }

    /**
     * Checks if the destroy building condition is met.
     */
    private boolean checkDestroyBuildingCondition() {
        if (trackedBuilding == null) {
            return false;  // No building spawned
        }
        return trackedBuilding.isDead();  // Building destroyed = condition met
    }

    /**
     * Checks if the kill boss condition is met.
     */
    private boolean checkKillBossCondition() {
        if (trackedBoss == null) {
            return false;  // No boss identified
        }
        return trackedBoss.isDead();  // Boss defeated = condition met
    }

    /**
     * Regenerates the world with a new encounter of the same difficulty.
     * Uses the current configuration.
     */
    public void regenerateNewEncounter() {
        GameWorld newWorld = EncounterGenerator.regenerateWorld(
            currentEncounterStrength, generator.getConfig());
        Greenfoot.setWorld(newWorld);
        phase = 0;
    }
    
    /**
     * Respawns mechs based on the new configuration from selection screen.
     * Removes existing mechs and spawns new ones with the selected types.
     * @param mechConfig array of mech type codes (0=Basic, 1=Artillery, 2=HealerMech, 3=AoEHealerMech)
     */
    private void respawnMechsWithConfig(int[] mechConfig) {
        // Remove existing mechs
        for (Mech m : getObjects(Mech.class)) {
            removeObject(m);
        }

        // Clear any saved mech stats since we're starting fresh
        MechHealthPersistence.clearAllStats();
        UpgradeInventory.clear();

        // --- Spawn mechs based on selection ---
        List<Mech> selectedMechs = new ArrayList<>();
        int startX = generator.getDeploymentZoneStartX();
        int startY = generator.getDeploymentZoneStartY();
        int endX = generator.getDeploymentZoneEndX();
        int endY = generator.getDeploymentZoneEndY();
        int zoneWidth = endX - startX + 1;
        int zoneHeight = endY - startY + 1;

        for (int i = 0; i < mechConfig.length; i++) {
            Mech mech;
            switch (mechConfig[i]) {
                case 1: mech = new Artillery(); break;
                case 2: mech = new HealerMech(); break;
                case 3: mech = new AoEHealerMech(); break;
                default: mech = new Basic(); break;
            }
            mech.setSlotIndex(i);
            int gridX = startX + (i % zoneWidth);
            int gridY = startY + (i / zoneWidth) % zoneHeight;
            int pixelX = GRID_OFFSET_X + gridX * TILE_SIZE + TILE_SIZE / 2;
            int pixelY = gridY * TILE_SIZE + TILE_SIZE / 2;
            addObject(mech, pixelX, pixelY);
            selectedMechs.add(mech);
        }

        // Re-initialize deployment manager with new mechs
        deploymentManager = new DeploymentManager(this, selectedMechs);
        deploymentInitialized = true;
    }

    /**
     * Regenerates the world with a harder encounter while preserving mech health.
     * Increases difficulty by 20% plus 20 base points.
     * Uses normal health persistence (DO NOT re-save, the reward system already saved the rewarded mech).
     */
    public void regenerateHarder() {
        // NOTE: Do NOT call saveMechHealth() here - it would overwrite the rewarded mech's stats!
        // The RewardScreen already called saveMechStats() on the selected mech.
        incrementStageNumber();
        int newStrength = (int)(currentEncounterStrength *(1.0 + Greenfoot.getRandomNumber(41) / 100.0))+ Greenfoot.getRandomNumber(10);
        GameWorld newWorld = new GameWorld(newStrength, System.nanoTime(), generator.getConfig());
        Greenfoot.setWorld(newWorld);
    }

    /**
     * Saves current mech stats (health, buffs, modifiers) to a static map before regenerating.
     * Mechs restore their saved stats in the new encounter.
     */
    private void saveMechHealth() {
        for (Mech m : getObjects(Mech.class)) {
            MechHealthPersistence.saveMechStats(m);
        }
    }

    /**
     * Regenerates with full health restore every 5 wins.
     * Called by victory condition when win count reaches multiple of 5.
     */
    public void regenerateWithFullHeal(int winCount) {
        int stage = getStageNumber();
        int newStrength;
        if (stage <= 10) {
            newStrength = (int)(currentEncounterStrength * 1.2) + 20;
        } else if (stage <= 20) {
            newStrength = (int)(currentEncounterStrength * Math.pow(1.5, (stage - 10) / 2.0)) + 50;
        } else {
            newStrength = (int)(currentEncounterStrength * Math.pow(2.0, (stage - 20) / 1.0)) + 200;
        }
        incrementStageNumber();
        Greenfoot.setWorld(new GameWorld(newStrength, System.nanoTime(), generator.getConfig()));
    }
    
    /**
     * Regenerates the world after an objective failure.
     * Stats are preserved (already saved by saveMechHealth before calling this).
     * This method name is checked by MechHealthPersistence.isCalledFromRegeneration().
     */
    private void regenerateAfterObjectiveFailed() {
        incrementStageNumber();
        int stage = getStageNumber();
        int newStrength;
        if (stage <= 10) {
            newStrength = (int)(currentEncounterStrength * 1.2) + 20;
        } else if (stage <= 20) {
            newStrength = (int)(currentEncounterStrength * Math.pow(1.5, (stage - 10) / 2.0)) + 50;
        } else {
            newStrength = (int)(currentEncounterStrength * Math.pow(2.0, (stage - 20) / 1.0)) + 200;
        }
        GameWorld newWorld = new GameWorld(newStrength, System.nanoTime(), generator.getConfig());
        Greenfoot.setWorld(newWorld);
    }
    
    public int getStageNumber() {
        return stageNumber;
    }

    public static void resetStageNumber() {
        stageNumber = 1;
    }

    private static void incrementStageNumber() {
        stageNumber++;
    }

    // === Mech Selection ===
    public void selectFirstMech() {
        List<Mech> mechs = getObjects(Mech.class);
        if (!mechs.isEmpty()) {
            selectedIndex = 0;
            selectedMech = mechs.get(selectedIndex);
            selectedMech.setSelected(true);
        }
    }

    
    
    

    /**
     * Cycles selection to the next player mech that has not ended its turn.
     */
    public void cycleSelectedMech() {
        List<Mech> mechs = getObjects(Mech.class);
        if (mechs.isEmpty())
            return;

        int count = mechs.size();
        int nextIndex = (selectedIndex + 1) % count;
        int startIndex = selectedIndex;

        while (mechs.get(nextIndex).hasEndedTurn()) {
            nextIndex = (nextIndex + 1) % count;
            if (nextIndex == startIndex)
                return;
        }

        selectedIndex = nextIndex;
        selectedMech = mechs.get(selectedIndex);
    }
    // === Turn Management ===

    /** @return true if it is currently the player's turn. */
    public boolean isPlayerTurn() {
        return playerTurn;
    }

    /**
     * Starts the player's turn, resetting all mechs’ movement and attacks.
     * Also applies start-of-turn tile effects and updates visibility.
     */
    public void startPlayerTurn() {
        turnCount++;
        
        // Handle dynamic enemy spawning
        updateSpawnIndicators();
        handleDynamicSpawning();
        
        for (Mech mech : getObjects(Mech.class)) {
            mech.startTurnForUnit();
            mech.setSelected(false);

            // Apply start-of-turn tile effects
            processTileEffectsTurnStart(mech);
        }
        selectedMech = null;
        playerTurn = true;

        // Update visibility at the start of player turn
        updateVisibility();

        // Removed: processTileEffectsTurnEnd() previously decremented durations here
        // Duration decrement now happens **only at the end of the enemy phase**
        if (tutorialManager != null) {
            tutorialManager.onPlayerTurnStart();
        }
    }

    /**
     * Begins the enemy phase, resetting all enemies and preparing them to act.
     */
    private void startEnemyPhase() {
        playerTurn = false;
        enemyIndex = 0;

        for (Enemy e : getObjects(Enemy.class)) {
            e.setEndedTurn(false);
            e.clearTurnFlag();
            e.resetMoves();
            e.resetAttacks();

            // Apply start-of-turn tile effects
            processTileEffectsTurnStart(e);
        }
        if (tutorialManager != null) {
            tutorialManager.onEnemyTurnStart();
        }
    }

    /** @return true if given coordinates are within grid bounds. */
    public boolean isValidTile(int gx, int gy) {
        return gx >= 0 && gx < GRID_WIDTH && gy >= 0 && gy < GRID_HEIGHT;
    }

    // === Mech Selection Helpers ===

    /**
     * Selects a specific mech to become the active one.
     *
     * @param mech the mech to select
     */
    public void selectMech(Mech mech) {
        if (mech.hasEndedTurn())
            return;

        if (selectedMech != null) {
            selectedMech.setSelected(false);
        }
        
        // Clear old indicators
        clearModeIndicators();

        selectedMech = mech;
        selectedMech.setSelected(true);
        
        if (tutorialManager != null) {
            tutorialManager.onMechSelected();
        }
        
        // Update info panel to show selected mech
        if (unitInfoPanel != null) {
            unitInfoPanel.setTarget(mech);
        }
        
        // Show indicators based on current mode
        updateModeIndicators();
    }

    /** @return the currently selected mech, or null if none. */

    public Mech getSelectedMech() {
        return selectedMech;
    }
    
    /**
     * Called when the mode toggle button changes modes.
     */
    public void onModeChanged(ModeToggleButton.Mode mode) {
        this.currentMode = mode;
        clearModeIndicators();
        updateModeIndicators();
    }
    
    /**
     * Gets the current interaction mode (MOVEMENT or ATTACK).
     */
    public ModeToggleButton.Mode getCurrentMode() {
        return currentMode;
    }
    
    /**
     * Clears all movement and attack indicators.
     */
    private void clearModeIndicators() {
        // Remove movement path indicator
        if (movementPathIndicator != null) {
            movementPathIndicator.remove();
            movementPathIndicator = null;
        }
        
        // Remove movement tile indicators
        for (TileIndicator ti : movementTileIndicators) {
            removeObject(ti);
        }
        movementTileIndicators.clear();
        
        // Remove attack arrow indicator
        if (attackArrowIndicator != null) {
            attackArrowIndicator.remove();
            attackArrowIndicator = null;
        }
    }
    
    /**
     * Updates indicators based on current mode and selected mech.
     */
    private void updateModeIndicators() {
        if (selectedMech == null || selectedMech.hasEndedTurn()) {
            return;
        }
        
        if (currentMode == ModeToggleButton.Mode.MOVEMENT) {
            // Show movement range
            showMovementRange(selectedMech);
            
            // Add movement path indicator
            movementPathIndicator = new MovementPathIndicator(selectedMech);
            addObject(movementPathIndicator, selectedMech.getX(), selectedMech.getY());
        } else {
            // Attack mode - show attack arrow indicator that follows mouse
            if (selectedMech.canAttack()) {
                attackArrowIndicator = new ArrowIndicator(selectedMech, selectedMech.getAttack());
                addObject(attackArrowIndicator, selectedMech.getX(), selectedMech.getY());
            }
        }
    }
    
    /**
     * Shows the movement range tiles for a mech.
     */
    private void showMovementRange(Mech mech) {
        int startX = mech.getGridX();
        int startY = mech.getGridY();
        int range = (int) mech.getMovesLeft();
        
        Color moveColor = new Color(100, 180, 255, 100);
        
        // Simple flood-fill to find reachable tiles
        boolean[][] visited = new boolean[GRID_WIDTH][GRID_HEIGHT];
        double[][] costToReach = new double[GRID_WIDTH][GRID_HEIGHT];
        for (int x = 0; x < GRID_WIDTH; x++) {
            for (int y = 0; y < GRID_HEIGHT; y++) {
                costToReach[x][y] = Double.MAX_VALUE;
            }
        }
        
        java.util.Queue<int[]> queue = new java.util.LinkedList<>();
        queue.add(new int[]{startX, startY, 0});
        costToReach[startX][startY] = 0;
        visited[startX][startY] = true;
        
        while (!queue.isEmpty()) {
            int[] current = queue.poll();
            int cx = current[0];
            int cy = current[1];
            double currentCost = costToReach[cx][cy];
            
            // Check all 8 directions (including diagonals)
            int[][] dirs = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}, {-1, -1}, {-1, 1}, {1, -1}, {1, 1}};
            for (int[] dir : dirs) {
                int nx = cx + dir[0];
                int ny = cy + dir[1];
                
                if (!isValidTile(nx, ny)) continue;
                if (isTileOccupied(nx, ny)) continue;
                
                double moveCost = getMoveCostAt(nx, ny);
                double newCost = currentCost + moveCost;
                
                if (newCost <= mech.getMovesLeft() && newCost < costToReach[nx][ny]) {
                    costToReach[nx][ny] = newCost;
                    
                    if (!visited[nx][ny]) {
                        visited[nx][ny] = true;
                        queue.add(new int[]{nx, ny});
                        
                        // Add indicator for this tile
                        TileIndicator indicator = new TileIndicator(moveColor);
                        addObject(indicator, gridToPixelX(nx), gridToPixelY(ny));
                        movementTileIndicators.add(indicator);
                    }
                }
            }
        }
    }
    
    /**
     * Gets the movement cost for entering a specific tile.
     */
    private double getMoveCostAt(int gx, int gy) {
        double cost = 1.0;
        for (TileEffect effect : getTileEffectsAt(gx, gy)) {
            if (effect instanceof SlowingTileEffect) {
                SlowingTileEffect slow = (SlowingTileEffect) effect;
                cost = slow.getMoveCost(null, gx, gy, this);
            }
        }
        return cost;
    }
    
    /**
     * Sets the mode to movement and updates the toggle button.
     */
    public void setModeToMovement() {
        if (currentMode != ModeToggleButton.Mode.MOVEMENT) {
            currentMode = ModeToggleButton.Mode.MOVEMENT;
            if (modeToggleButton != null) {
                modeToggleButton.setMode(ModeToggleButton.Mode.MOVEMENT);
            }
            clearModeIndicators();
            updateModeIndicators();
        }
    }
    
    /**
     * Sets the mode to attack and updates the toggle button.
     */
    public void setModeToAttack() {
        if (currentMode != ModeToggleButton.Mode.ATTACK) {
            currentMode = ModeToggleButton.Mode.ATTACK;
            if (modeToggleButton != null) {
                modeToggleButton.setMode(ModeToggleButton.Mode.ATTACK);
            }
            clearModeIndicators();
            updateModeIndicators();
        }
    }
    
    /**
     * Refreshes mode indicators (called after movement or attack).
     */
    public void refreshModeIndicators() {
        clearModeIndicators();
        updateModeIndicators();
    }
    
    /**
     * Deselects the current mech and clears all indicators.
     * Used when ending turn via spacebar or button.
     */
    public void deselectAndClearIndicators() {
        clearModeIndicators();
        if (selectedMech != null) {
            selectedMech.setSelected(false);
            selectedMech = null;
            selectedIndex = -1;
        }
    }

    /**
     * Checks if a tile is occupied by a unit or blocking tile effect.
     *
     * @param gx grid x-coordinate
     * @param gy grid y-coordinate
     * @return true if movement into this tile is blocked
     */
    public boolean isTileOccupied(int gx, int gy) {
        for (Unit u : getObjects(Unit.class)) {
            if (u.getGridX() == gx && u.getGridY() == gy)
                return true;
        }
        for (TileEffect e : getTileEffectsAt(gx, gy)) {
            if (e.blocksMovement(null, gx, gy, this))
                return true;
        }
        return false;
    }

    /**
     * Gets a list of all enemy units at the specified grid location.
     */
    public List<Enemy> getEnemiesAt(int gx, int gy) {
        List<Enemy> result = new ArrayList<>();
        for (Enemy e : getObjects(Enemy.class)) {
            if (e.getGridX() == gx && e.getGridY() == gy)
                result.add(e);
        }
        return result;
    }

    public boolean isInBounds(int gx, int gy) {
        return gx >= 0 && gx < GRID_WIDTH && gy >= 0 && gy < GRID_HEIGHT;
    }

    /**
     * Gets a list of all mechs at the specified grid location.
     */
    public List<Mech> getMechsAt(int gx, int gy) {
        List<Mech> result = new ArrayList<>();
        for (Mech m : getObjects(Mech.class)) {
            if (m.getGridX() == gx && m.getGridY() == gy)
                result.add(m);
        }
        return result;
    }

    /**
     * Gets a list of all units (mechs and enemies) at the specified tile.
     */
    public List<Unit> getUnitsAt(int gx, int gy) {
        List<Unit> result = new ArrayList<>();
        for (Unit u : getObjects(Unit.class)) {
            if (u.getGridX() == gx && u.getGridY() == gy)
                result.add(u);
        }
        return result;
    }

    /**
     * Adds a new persistent tile effect (e.g. fire, acid, slow) at the given
     * position.
     *
     * @param effect the tile effect to add
     * @param gx     grid x-coordinate
     * @param gy     grid y-coordinate
     */
    public void addTileEffect(TileEffect effect, int gx, int gy) {
        if (!activeTileEffects.contains(effect)) {
            effect.setGridPosition(gx, gy);
            activeTileEffects.add(effect);
            effect.decrementDuration(); // counts the first turn immediately
            effect.spawnVisual(this);
        }
    }

    /**
     * Removes a tile effect from the world.
     *
     * @param effect the effect to remove
     */
    public void removeTileEffect(TileEffect effect) {
        activeTileEffects.remove(effect);
    }

    /**
     * Returns all active tile effects located on a specific grid tile.
     *
     * @param gx grid x-coordinate
     * @param gy grid y-coordinate
     * @return list of tile effects on that tile
     */
    public List<TileEffect> getTileEffectsAt(int gx, int gy) {
        List<TileEffect> result = new ArrayList<>();
        for (TileEffect e : activeTileEffects) {
            if (e.getGridX() == gx && e.getGridY() == gy)
                result.add(e);
        }
        return result;
    }

    // --- End-of-phase decrement for units ---
    private void decrementAllUnitEffects() {
        for (Unit u : getObjects(Unit.class)) {
            for (StatusEffect effect : new ArrayList<>(u.activeEffects)) {
                effect.decrementDuration();
                if (effect.isExpired())
                    u.removeStatusEffect(effect);
            }
        }
    }

    // --- End-of-phase decrement for tiles ---
    private void decrementAllTileEffects() {
        List<TileEffect> toRemove = new ArrayList<>();
        for (TileEffect e : activeTileEffects) {
            e.decrementDuration();
            if (e.isExpired()) {
                e.removeVisual(this);
                toRemove.add(e);
            }
        }
        activeTileEffects.removeAll(toRemove);
    }

    /**
     * Processes the current enemy's behavior for this frame.
     * Automatically advances turns, removes expired effects, and transitions to the
     * next phase.
     */
    public void processEnemyTurn() {
        if (playerTurn)
            return;

        while (enemyIndex < enemyQueue.size() && enemyQueue.get(enemyIndex).isDead()) {
            enemyIndex++;
        }

        if (enemyIndex >= enemyQueue.size()) {
            processAllTileEffectsTurnEnd(true);

            decrementAllUnitEffects();
            decrementAllTileEffects();
            startPlayerTurn();
            return;
        }

        Enemy current = enemyQueue.get(enemyIndex);

        if (!current.hasStartedTurn) {
            current.startTurnForUnit();
            current.hasStartedTurn = true;
        }

        current.actEnemyStep();

        if (current.hasEndedTurn()) {
            current.endTurnForUnit();
            enemyIndex++;
        }
    }

    /**
     * Checks if an attack targeting the specified grid coordinates would be blocked
     * by a tile effect (e.g. a shield wall or smoke tile).
     */
    public boolean isAttackBlocked(int gx, int gy) {
        for (TileEffect e : activeTileEffects) {
            if (e.blocksAttack(null, gx, gy, this))
                return true;
        }
        for (Unit u : getObjects(Unit.class)) 
        {
            if (u.blocksAttack()) 
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Applies tile-based effects that trigger at the start of a unit's turn (e.g.
     * damage or buffs).
     *
     * @param unit the unit currently starting its turn
     */
    public void processTileEffectsTurnStart(Unit unit) {
        int gx = unit.getGridX();
        int gy = unit.getGridY();
        for (TileEffect e : getTileEffectsAt(gx, gy)) {
            e.onTurnStart(unit, this);
        }
    }

    /**
     * Applies tile-based effects that trigger at the end of a unit's turn
     * (e.g. burn damage after moving off a fire tile, healing after standing on a
     * regen tile).
     *
     * @param unit the unit currently ending its turn
     */
    public void processTileEffectsTurnEnd(Unit unit) {
        int gx = unit.getGridX();
        int gy = unit.getGridY();
        for (TileEffect e : getTileEffectsAt(gx, gy)) {
            e.onTurnEnd(unit, this);
        }
    }
    
    public void enterPhase(int newPhase)
    {
        phaseStartTime = System.currentTimeMillis();
        phase = newPhase;
    }
    
    /**
     * Handles the pause system - toggling pause with Escape and managing popup state.
     */
    private void handlePauseSystem() {
        // Don't allow pause during certain phases
        if (phase == 0 || phase == 109 || phase == 119) {
            return;
        }
                
        // Don't allow pause during deployment or selection screens
        if (inDeploymentPhase || waitingForSelection || pendingSelectionScreen) {
            return;
        }
        
        // Handle escape key toggle (with debounce)
        boolean escapeDown = Greenfoot.isKeyDown("escape");
        if (escapeDown && !escapeWasPressed && !isPaused) {
            // Open pause menu
            showPausePopup();
        }
        escapeWasPressed = escapeDown;
        
        // Handle pause popup completion
        if (pausePopup != null) {
            if (pausePopup.shouldResume()) {
                // Resume game
                isPaused = false;
                pausePopup = null;
            } else if (pausePopup.shouldGoToMainMenu()) {
                // Go to main menu with fade transition
                isPaused = false;
                pausePopup = null;
                enterPhase(119); // Triggers main menu transition
            }
        }
    }
    
    /**
     * Shows the pause popup overlay.
     */
    private void showPausePopup() {
        if (pausePopup != null) {
            return; // Already showing
        }
        
        isPaused = true;
        pausePopup = new PausePopup(getWidth(), getHeight(), stageNumber);
        addObject(pausePopup, getWidth() / 2, -100); // Start off-screen
        
        // Update paint order to show pause popup on top
        setPaintOrder(
            Slider.class,
            CustomLabel.class,
            Button.class,
            PausePopup.class,
            ImageActor.class,
            TutorialOverlay.class,
            MechSelectionScreen.class,
            UpgradeInventoryEditScreen.class,
            StagePanel.class,
            ObjectivePanel.class,
            HealActionPanel.class,
            MechListPanel.class,
            InfoPopup.class,
            RewardScreen.class,
            DeploymentZone.class,
            BlastAnimation.class,
            FireballAnimation.class,
            Mech.class,
            Enemy.class,
            MovementPathIndicator.class,
            ArrowIndicator.class,
            TileIndicator.class,
            UnitEffectIndicator.class,
            SpawnIndicator.class,
            ModeToggleButton.class,
            EndTurnAllButton.class,
            UnitInfoPanel.class,
            SidebarPanel.class,
            Tile.class
        );
    }
    
    /**
     * @return true if the game is currently paused
     */
    public boolean isPaused() {
        return isPaused;
    }

    /**
     * Applies all end-of-turn tile effects for every unit on the current side.
     * Called automatically at the end of both the player and enemy phases.
     */
    private void processAllTileEffectsTurnEnd(boolean enemyTurn) {
        // Global tile reaction (for effects that tick regardless of unit presence)
        for (TileEffect e : new ArrayList<>(activeTileEffects)) {
            e.onTurnEnd(null, this);
        }

        // Unit-specific reactions
        if (enemyTurn) {
            for (Enemy e : getObjects(Enemy.class)) {
                if (!e.isDead())
                    processTileEffectsTurnEnd(e);
            }
        } else {
            for (Mech m : getObjects(Mech.class)) {
                if (!m.isDead())
                    processTileEffectsTurnEnd(m);
            }
        }
    }

    /** Enables or disables attack dragging visuals and behavior. */

    public void setDraggingAttack(boolean dragging) {
        isDraggingAttack = dragging;
    }

    /** @return true if an attack is currently being dragged by the player. */
    public boolean isDraggingAttack() {
        return isDraggingAttack;
    }

    /**
     * Handles player mouse input for selecting and interacting with mechs.
     * Differentiates between clicks and drags.
     */
    public void handleMouseClick() {
        MouseInfo mouse = Greenfoot.getMouseInfo();
        if (mouse == null)
            return;
        
        // Update attack arrow indicator position if in attack mode
        if (currentMode == ModeToggleButton.Mode.ATTACK && attackArrowIndicator != null && selectedMech != null) {
            if (isOnGridPixel(mouse.getX(), mouse.getY())) {
                int mouseGX = screenToGridX(mouse.getX());
                int mouseGY = screenToGridY(mouse.getY());
                int dx = mouseGX - selectedMech.getGridX();
                int dy = mouseGY - selectedMech.getGridY();
                
                // Clamp to attack direction
                Attack attack = selectedMech.getAttack();
                if (attack instanceof TargetedAttack) {
                    int distance = Math.max(Math.abs(dx), Math.abs(dy));
                    int range = attack.getRange();
                    if (distance > range) {
                        if (dx != 0) dx = dx * range / Math.abs(dx);
                        if (dy != 0) dy = dy * range / Math.abs(dy);
                    }
                } else {
                    if (dx != 0) dx = (dx > 0) ? 1 : -1;
                    if (dy != 0) dy = (dy > 0) ? 1 : -1;
                }
                
                attackArrowIndicator.setGridPosition(selectedMech.getGridX(), selectedMech.getGridY(), dx, dy);
            }
        }

        // --- Mouse pressed ---
        if (Greenfoot.mousePressed(null)) {
            pressX = mouse.getX();
            pressY = mouse.getY();

            if (!isOnGridPixel(pressX, pressY)) {
                pressedMech = null;
            } else {
                int gx = screenToGridX(pressX);
                int gy = screenToGridY(pressY);
                List<Mech> mechs = getMechsAt(gx, gy);
                pressedMech = mechs.isEmpty() ? null : mechs.get(0);
            }
        }

        // --- Mouse released without drag (a click) ---
        if (Greenfoot.mouseClicked(null)) {
            int dragDistance = (int) Math.hypot(mouse.getX() - pressX, mouse.getY() - pressY);

            if (!isOnGridPixel(mouse.getX(), mouse.getY())) {
                pressedMech = null;
                return;
            }

            int gx = screenToGridX(mouse.getX());
            int gy = screenToGridY(mouse.getY());
            
            // Handle action based on mode if we have a selected mech and clicked on empty tile
            if (dragDistance < 10 && selectedMech != null && pressedMech == null) {
                if (currentMode == ModeToggleButton.Mode.MOVEMENT) {
                    // Movement mode: try to move to clicked tile
                    handleMovementClick(gx, gy);
                } else {
                    // Attack mode: try to attack in direction of clicked tile
                    handleAttackClick(gx, gy);
                }
            }

            if (dragDistance < 10 && pressedMech != null && !isDraggingAttack) {
                List<Mech> mechs = getMechsAt(gx, gy);
                
                Unit clickedUnit = getPrimaryUnitAt(gx, gy);
                if (!showTileInfoIfNeeded(gx, gy, clickedUnit)) {
                    showInfoPopup(clickedUnit);
                }

                if (!mechs.isEmpty() && mechs.get(0) == pressedMech) {
                    // If clicking the currently selected mech: toggle selection OFF.
                    if (selectedMech == pressedMech) {
                        selectedMech.setSelected(false);
                        clearModeIndicators();
                        selectedMech = null;
                        selectedIndex = -1;
                        pressedMech = null;
                        return;
                    }

                    // Not the currently selected mech -> select it
                    selectMech(pressedMech);
                    isDraggingAttack = false;
                }
            }
            if (dragDistance < 10 && pressedMech == null) {
                Unit clickedUnit = getPrimaryUnitAt(gx, gy);
                
                if (!showTileInfoIfNeeded(gx, gy, clickedUnit)) {
                    showInfoPopup(clickedUnit);
                }
            }
            pressedMech = null;
        }

        // --- Mouse released after drag ---
        if (Greenfoot.mouseDragEnded(null)) {
            pressedMech = null;
            isDraggingAttack = false;
        }
    }
    
    /**
     * Handles a click in movement mode - move the mech towards the clicked tile.
     */
    private void handleMovementClick(int targetX, int targetY) {
        if (selectedMech == null || !selectedMech.canMove()) return;
        if (targetX == selectedMech.getGridX() && targetY == selectedMech.getGridY()) return;
        
        // Use the path from the movement indicator if available
        if (movementPathIndicator != null) {
            List<int[]> path = movementPathIndicator.getPath();
            if (!path.isEmpty()) {
                int startX = selectedMech.getGridX();
                int startY = selectedMech.getGridY();
                boolean moved = false;
                // Move along the path
                for (int[] pos : path) {
                    if (!selectedMech.canMove()) break;
                    if (isTileOccupied(pos[0], pos[1])) break;
                    
                    if (selectedMech.moveWithTileEffects(pos[0], pos[1])) {
                        moved = true;
                    }
                }
                
                // Refresh movement indicators
                clearModeIndicators();
                if (selectedMech.canMove()) {
                    updateModeIndicators();
                }
                if (moved && (startX != selectedMech.getGridX() || startY != selectedMech.getGridY())) {
                    notifyTutorialMovementCompleted();
                }
            }
        }
    }
    
    /**
     * Handles a click in attack mode - attack in the direction of the clicked tile.
     */
    private void handleAttackClick(int targetX, int targetY) {
        if (selectedMech == null || !selectedMech.canAttack()) return;
        
        int gx = selectedMech.getGridX();
        int gy = selectedMech.getGridY();
        int dx = targetX - gx;
        int dy = targetY - gy;
        
        // Don't attack self
        if (dx == 0 && dy == 0) return;
        
        Attack attack = selectedMech.getAttack();
        if (attack == null) return;
        
        // Clamp to attack direction/range
        if (attack instanceof TargetedAttack) {
            int distance = Math.max(Math.abs(dx), Math.abs(dy));
            int range = attack.getRange();
            if (distance > range) {
                if (dx != 0) dx = dx * range / Math.abs(dx);
                if (dy != 0) dy = dy * range / Math.abs(dy);
            }
        } else {
            if (dx != 0) dx = (dx > 0) ? 1 : -1;
            if (dy != 0) dy = (dy > 0) ? 1 : -1;
        }
        
        // Execute the attack
        attack.execute(this, gx, gy, dx, dy);
        selectedMech.spendAttack();
        notifyTutorialAttackCompleted();
        
        // Refresh attack indicator
        clearModeIndicators();
        if (selectedMech.canAttack()) {
            updateModeIndicators();
        }
    }
    
    private Unit getPrimaryUnitAt(int gx, int gy) {
        List<Mech> mechs = getMechsAt(gx, gy);
        if (!mechs.isEmpty()) {
            return mechs.get(0);
        }
        List<Unit> units = getUnitsAt(gx, gy);
        if (!units.isEmpty()) {
            return units.get(0);
        }
        return null;
    }

    private void showInfoPopup(Unit unit) {
        removeInfoPopup();
        if (unitInfoPanel != null) {
            unitInfoPanel.setTarget(unit);
        }
        if (tutorialManager != null) {
            tutorialManager.onInfoInspected();
        }
    }
    
    /**
     * Public method to show mech info from external sources (like MechListPanel).
     */
    public void showMechInfo(Mech mech) {
        showInfoPopup(mech);
    }
    
    private boolean showTileInfoIfNeeded(int gx, int gy, Unit clickedUnit) {
        if (clickedUnit != null) {
            return false;
        }

        List<TileEffect> effects = getTileEffectsAt(gx, gy);
        if (effects.isEmpty()) {
            return false;
        }

        removeInfoPopup();
        if (unitInfoPanel != null) {
            unitInfoPanel.setTileTarget(gx, gy);
        }
        if (tutorialManager != null) {
            tutorialManager.onInfoInspected();
        }
        return true;
    }

    private void removeInfoPopup() {
        if (infoPopup != null && infoPopup.getWorld() != null) {
            removeObject(infoPopup);
        }
    }

    // === Line of Sight / Visibility System ===

    /**
     * Called when a mech moves to update visibility.
     * This is a lightweight wrapper that can be called from Mech.
     */
    public void onMechMoved() {
        updateVisibility();
    }

    /**
     * Updates tile visibility based on line of sight from all player mechs.
     * Tiles are visible if they are within line of sight of at least one mech.
     * Line of sight is blocked by:
     * - Units (enemies, NPCs, destructible walls)
     * - Tile effects that block attacks (e.g., BlockedTileEffect with
     * blocksAttack=true)
     */
    public void updateVisibility() {
        // First, hide all tiles
        for (int x = 0; x < GRID_WIDTH; x++) {
            for (int y = 0; y < GRID_HEIGHT; y++) {
                if (tileGrid[x][y] != null) {
                    tileGrid[x][y].setVisible(false);
                }
            }
        }

        // Then, reveal tiles visible from each mech
        for (Mech mech : getObjects(Mech.class)) {
            if (!mech.isDead()) {
                revealVisibleTilesFrom(mech.getGridX(), mech.getGridY());
            }
        }

        // Also update visibility of units and tile effects
        updateActorVisibility();
    }

    /**
     * Reveals all tiles visible from a specific position using line of sight.
     * Uses a simple raycast algorithm to check visibility in all directions.
     *
     * @param sourceX the X coordinate of the viewing position
     * @param sourceY the Y coordinate of the viewing position
     */
    private void revealVisibleTilesFrom(int sourceX, int sourceY) {
        // The source tile is always visible
        if (isInBounds(sourceX, sourceY) && tileGrid[sourceX][sourceY] != null) {
            tileGrid[sourceX][sourceY].setVisible(true);
        }

        // Cast rays in all directions to determine visibility
        // We'll use a simple approach: check each tile and see if there's a clear line
        // of sight
        for (int x = 0; x < GRID_WIDTH; x++) {
            for (int y = 0; y < GRID_HEIGHT; y++) {
                if (x == sourceX && y == sourceY)
                    continue; // Already handled

                if (hasLineOfSight(sourceX, sourceY, x, y)) {
                    if (tileGrid[x][y] != null) {
                        tileGrid[x][y].setVisible(true);
                    }
                }
            }
        }
    }

    /**
     * Checks if there is a clear line of sight from one position to another.
     * Line of sight is blocked by units and tile effects that block attacks.
     *
     * @param x1 source X coordinate
     * @param y1 source Y coordinate
     * @param x2 target X coordinate
     * @param y2 target Y coordinate
     * @return true if there is a clear line of sight
     */
    private boolean hasLineOfSight(int x1, int y1, int x2, int y2) {
        // Use Bresenham's line algorithm to trace the path
        int dx = Math.abs(x2 - x1);
        int dy = Math.abs(y2 - y1);
        int sx = x1 < x2 ? 1 : -1;
        int sy = y1 < y2 ? 1 : -1;
        int err = dx - dy;

        int x = x1;
        int y = y1;

        while (true) {
            // Check if we've reached the target
            if (x == x2 && y == y2) {
                return true; // Clear line of sight
            }

            // Check if current tile blocks line of sight (but not the source tile)
            if (!(x == x1 && y == y1)) {
                if (tileBlocksLineOfSight(x, y)) {
                    // The target tile itself is visible even if it contains a blocking object
                    return (x == x2 && y == y2);
                }
            }

            // Move to next tile
            int e2 = 2 * err;
            if (e2 > -dy) {
                err -= dy;
                x += sx;
            }
            if (e2 < dx) {
                err += dx;
                y += sy;
            }
        }
    }

    /**
     * Checks if a tile blocks line of sight.
     * A tile blocks LOS if it contains:
     * - A unit (enemy, NPC, destructible wall) that has blocksLineOfSight=true
     * - A tile effect that blocks attacks
     *
     * @param gx grid X coordinate
     * @param gy grid Y coordinate
     * @return true if the tile blocks line of sight
     */
    private boolean tileBlocksLineOfSight(int gx, int gy) {
        // Check for units at this position
        for (Unit u : getObjects(Unit.class)) {
            if (u.getGridX() == gx && u.getGridY() == gy) {
                // Only block line of sight if the unit has the flag set
                if (u.blocksLineOfSight()) {
                    return true;
                }
            }
        }

        // Check for tile effects that block attacks
        for (TileEffect e : getTileEffectsAt(gx, gy)) {
            if (e.blocksSight()) {
                return true;
            }
        }

        return false;
    }

    /**
     * Updates the visibility of actors (units, tile effects) based on tile
     * visibility.
     * Actors on hidden tiles should also be hidden.
     */
    private void updateActorVisibility() {
        // Hide/show enemies and NPCs based on tile visibility
        for (Enemy enemy : getObjects(Enemy.class)) {
            int ex = enemy.getGridX();
            int ey = enemy.getGridY();
            if (isInBounds(ex, ey) && tileGrid[ex][ey] != null) {
                boolean visible = tileGrid[ex][ey].isVisible();
                enemy.getImage().setTransparency(visible ? 255 : 0);
            }
        }

        // Hide/show tile effect indicators based on tile visibility
        for (TileEffect effect : activeTileEffects) {
            int ex = effect.getGridX();
            int ey = effect.getGridY();
            if (isInBounds(ex, ey) && tileGrid[ex][ey] != null) {
                boolean visible = tileGrid[ex][ey].isVisible();
                TileIndicator indicator = effect.getIndicator();
                if (indicator != null && indicator.getImage() != null) {
                    indicator.getImage().setTransparency(visible ? 255 : 0);
                }
            }
        }
    }

    /**
     * Prints the current objective and relevant details to the console.
     * This is called automatically when the GameWorld is created, including when
     * encounters are regenerated, so you will see a new objective each time.
     */
    public void printObjective() {
        if (winCondition == null) {
            //System.out.println("=== CURRENT OBJECTIVE ===");
            //System.out.println("No objective set");
            return;
        }

        //System.out.println("=== CURRENT OBJECTIVE ===");
        //System.out.println("Objective: " + winCondition.toString());
        //System.out.println("Turn Count: " + turnCount);

        switch (winCondition.type) {
            case KILL_ALL_ENEMIES:
                List<Enemy> enemies = getObjects(Enemy.class);
                int actualEnemyCount = 0;
                for (Enemy e : enemies) {
                    if (!(e instanceof NPC)) {
                        actualEnemyCount++;
                    }
                }
                //System.out.println("Enemies Remaining: " + actualEnemyCount);
                break;

            case PROTECT_CIVILIAN:
                if (trackedCivilian != null) {
                    //System.out.println("Civilian Status: " + (trackedCivilian.isDead() ? "DEAD - MISSION FAILED" : "ALIVE"));
                    //System.out.println("Civilian Health: " + trackedCivilian.getHealth());
                    //System.out.println("Civilian Position: (" + trackedCivilian.getGridX() + ", " + trackedCivilian.getGridY() + ")");
                } else {
                    //System.out.println("Civilian Status: NOT SPAWNED");
                }
                List<Enemy> civEnemies = getObjects(Enemy.class);
                int civEnemyCount = 0;
                for (Enemy e : civEnemies) {
                    if (!(e instanceof NPC)) civEnemyCount++;
                }
                //System.out.println("Enemies Remaining: " + civEnemyCount);
                break;

            case PROTECT_BUILDING:
                if (trackedBuilding != null) {
                    //System.out.println("Building Status: " + (trackedBuilding.isDead() ? "DESTROYED - MISSION FAILED" : "INTACT"));
                    //System.out.println("Building Health: " + trackedBuilding.getHealth());
                    //System.out.println("Building Position: (" + trackedBuilding.getGridX() + ", " + trackedBuilding.getGridY() + ")");
                } else {
                    //System.out.println("Building Status: NOT SPAWNED");
                }
                List<Enemy> protEnemies = getObjects(Enemy.class);
                int protEnemyCount = 0;
                for (Enemy e : protEnemies) {
                    if (!(e instanceof NPC)) protEnemyCount++;
                }
                //System.out.println("Enemies Remaining: " + protEnemyCount);
                break;

            case SURVIVE_TURNS:
                int turnsNeeded = winCondition.turnsLimit - turnCount;
                //System.out.println("Turns to Survive: " + Math.max(0, turnsNeeded) + " / " + winCondition.turnsLimit);
                //System.out.println("Progress: " + turnCount + " / " + winCondition.turnsLimit + " turns completed");
                break;

            case DESTROY_BUILDING:
                if (trackedBuilding != null) {
                    //System.out.println("Enemy Building Status: " + (trackedBuilding.isDead() ? "DESTROYED - SUCCESS" : "STILL STANDING"));
                    //System.out.println("Building Health: " + trackedBuilding.getHealth());
                    //System.out.println("Building Position: (" + trackedBuilding.getGridX() + ", " + trackedBuilding.getGridY() + ")");
                } else {
                    //System.out.println("Enemy Building Status: NOT SPAWNED");
                }
                break;

            case KILL_BOSS:
                if (trackedBoss != null) {
                    //System.out.println("Boss Status: " + (trackedBoss.isDead() ? "DEFEATED - SUCCESS" : "ALIVE"));
                    //System.out.println("Boss Health: " + trackedBoss.getHealth());
                    //System.out.println("Boss Position: (" + trackedBoss.getGridX() + ", " + trackedBoss.getGridY() + ")");
                    //System.out.println("Boss Type: " + trackedBoss.getClass().getSimpleName());
                } else {
                    //System.out.println("Boss Status: NOT IDENTIFIED");
                }
                break;
        }

        if (winCondition.hasTimeLimit) {
            int turnsRemaining = winCondition.maxTurns - turnCount;
            //System.out.println("Time Limit: " + Math.max(0, turnsRemaining) + " / " + winCondition.maxTurns + " turns remaining");
        }

        //System.out.println("Mechs Alive: " + getObjects(Mech.class).stream().filter(m -> !m.isDead()).count());
        //System.out.println("=======================\n");
    }

    /**
     * Updates visual indicators showing where enemies will spawn on the next turn.
     */
    private void updateSpawnIndicators() {
        for (EnemySpawnPoint spawn : spawnSchedule) {
            if (spawn.shouldShowIndicator(turnCount)) {
                if (!spawnIndicators.containsKey(spawn)) {
                    // Create and add indicator
                    Tile tile = tileGrid[spawn.gridX][spawn.gridY];
                    if (tile != null) {
                        SpawnIndicator indicator = new SpawnIndicator();
                        spawnIndicators.put(spawn, indicator);
                        addObject(indicator, tile.getX(), tile.getY());
                    }
                }
            } else {
                // Remove indicator if it exists
                Actor indicator = spawnIndicators.remove(spawn);
                if (indicator != null) {
                    removeObject(indicator);
                }
            }
        }
    }

    /**
     * Handles the spawning of enemies from the schedule.
     * Checks if any mechs are blocking the spawn point or if the tile has a wall.
     * If a mech blocks, the spawn is delayed until the mech moves away.
     */
    private void handleDynamicSpawning() {
        for (EnemySpawnPoint spawn : spawnSchedule) {
            if (spawn.hasSpawned) continue;
            if (turnCount < spawn.spawnTurn) continue;  // Not ready to spawn yet
            
            // Check if tile has a wall in tileInfo
            int[][] tileInfo = generator.getTileInfo();
            if (tileInfo[spawn.gridX][spawn.gridY] != 0) {
                // Wall exists on this tile, skip spawn
                spawn.hasSpawned = true;  // Mark as spawned so we don't try again
                continue;
            }
            
            // Check if there are wall entities on this tile
            boolean wallBlocking = false;
            for (DestructibleWall wall : getObjects(DestructibleWall.class)) {
                if (wall.getGridX() == spawn.gridX && wall.getGridY() == spawn.gridY) {
                    wallBlocking = true;
                    break;
                }
            }
            for (ImportantWall wall : getObjects(ImportantWall.class)) {
                if (wall.getGridX() == spawn.gridX && wall.getGridY() == spawn.gridY) {
                    wallBlocking = true;
                    break;
                }
            }
            
            if (wallBlocking) {
                // Wall entity on tile, skip spawn
                spawn.hasSpawned = true;
                continue;
            }
            
            // Check if there are blocking tile effects on this tile
            List<TileEffect> effects = getTileEffectsAt(spawn.gridX, spawn.gridY);
            for (TileEffect effect : effects) {
                if (effect.blocksMovement(null, spawn.gridX, spawn.gridY, this)) {
                    wallBlocking = true;
                    break;
                }
            }
            
            if (wallBlocking) {
                // Blocking tile effect on tile, skip spawn
                spawn.hasSpawned = true;
                continue;
            }
            
            // Check if a mech is standing on this spawn point
            Tile spawnTile = tileGrid[spawn.gridX][spawn.gridY];
            if (spawnTile == null) continue;
            
            boolean mechBlocking = false;
            for (Mech m : getObjects(Mech.class)) {
                if (!m.isDead() && m.getGridX() == spawn.gridX && m.getGridY() == spawn.gridY) {
                    mechBlocking = true;
                    break;
                }
            }
            
            if (mechBlocking) {
                // Mech is blocking spawn - delay until mech moves away
                // Don't mark hasSpawned, so we keep retrying
                continue;
            }
            
            // Spawn the enemy
            Enemy newEnemy = EnemyBuilder.createRandomEnemy(spawn.enemyBudget);
            addObject(newEnemy, 0, 0);
            newEnemy.placeAt(spawn.gridX, spawn.gridY);
            enemyQueue.add(newEnemy);
            spawn.hasSpawned = true;
            
            // Remove the indicator
            Actor indicator = spawnIndicators.remove(spawn);
            if (indicator != null) {
                removeObject(indicator);
            }
            
            //System.out.println("Enemy spawned at (" + spawn.gridX + ", " + spawn.gridY + ")");
        }
    }

    /**
     * Displays the reward selection overlay when objective is completed.
     * Rewards are now generated when a mech is selected, tailored to that mech type.
     */
    private void showRewardScreen() {
        // Calculate base reward value based only on stage number, not encounter strength
        int baseRewardValue = Math.max(10, 20 + getStageNumber());
        
        // Create reward overlay - rewards will be generated when mech is selected
        if (tutorialManager != null) {
            tutorialManager.onRewardScreenShown();
        }
        RewardScreen overlay = new RewardScreen(baseRewardValue, rewardConfig, this);
        int overlayX = getWidth() / 2;
        int overlayY = getHeight() / 2;
        addObject(overlay, overlayX, overlayY);
    }
    
    /**
     * Prints the current stats of all mechs at the start of the encounter.
     */
    private void printMechStats() {
        List<Mech> mechs = getObjects(Mech.class);
        //System.out.println("\n=== MECH FORMATION ===");
        
        for (int i = 0; i < mechs.size(); i++) {
            Mech mech = mechs.get(i);
            Attack attack = mech.getAttack();
            
            //System.out.println("\nMech " + (i+1) + " - " + mech.getClass().getSimpleName());
            //System.out.println("Health: " + mech.getHealth() + "/" + mech.getMaxHealth());
            //System.out.println("Move Range: " + mech.getMoveRange());
            //System.out.println("Attacks Per Turn: " + mech.getAttacksPerTurn());
            
            if (attack != null) {
                //System.out.println("\n--- ATTACK ---");
                //System.out.println("Damage: " + attack.getDamage());
                //System.out.println("Range: " + attack.getRange());
                //System.out.println("Crit Rate: " + String.format("%.0f", attack.getCritRate()) + "%");
                
                // Check attack type
                if (attack instanceof AoEAttack) {
                    AoEAttack aoe = (AoEAttack) attack;
                    //System.out.println("Type: AoE Attack");
                    //System.out.println("Width: " + aoe.getWidth());
                } else if (attack instanceof TargetedAttack) {
                    TargetedAttack targeted = (TargetedAttack) attack;
                    //System.out.println("Type: Targeted Attack");
                    //System.out.println("Radius: " + targeted.getRadius());
                    //System.out.println("Min Range: " + targeted.getMinRange());
                    //System.out.println("Line of Sight: " + targeted.getLineOfSight());
                }
                
                // Status effects with parameters
                java.util.List<StatusEffect> effects = attack.getEffects();
                //System.out.println("DEBUG: Attack has " + effects.size() + " effects");
                if (!effects.isEmpty()) {
                    //System.out.println("\n--- STATUS EFFECTS (" + effects.size() + ") ---");
                    for (int j = 0; j < effects.size(); j++) {
                        StatusEffect effect = effects.get(j);
                        //System.out.println((j + 1) + ". " + effect.getClass().getSimpleName());
                        //printEffectDetails(effect);
                    }
                }
            }
        }
        
        //System.out.println("\n====================\n");
    }
    
    /**
     * Prints the details of a status effect using reflection.
     */
    private void printEffectDetails(StatusEffect effect) {
        try {
            Class<?> clazz = effect.getClass();
            boolean foundFields = false;
            while (clazz != null && clazz != Object.class) {
                java.lang.reflect.Field[] fields = clazz.getDeclaredFields();
                
                for (java.lang.reflect.Field field : fields) {
                    field.setAccessible(true);
                    Object value = field.get(effect);

                    String fieldName = field.getName();

                    // Skip internal / irrelevant fields
                    if (fieldName.equals("indicator") || fieldName.equals("gridX") || fieldName.equals("gridY") ||
                        fieldName.equals("color") || fieldName.equals("justApplied") ||
                        fieldName.equals("INFINITE_DURATION") || fieldName.equals("type") ||
                        fieldName.equals("origin") || fieldName.equals("dx") || fieldName.equals("dy") ||
                        fieldName.equals("applied") || fieldName.equals("appliedMove") ||
                        fieldName.equals("appliedAttack") || fieldName.equals("appliedRange") ||
                        fieldName.equals("unitsThatStepped") || fieldName.equals("unitsOnSpawn") ||
                        fieldName.equals("image")) {
                        continue;
                    }

                    // Skip nulls
                    if (value == null) {
                        continue;
                    }
                    
                    // Skip false booleans only (not zeros, not empty strings)
                    if (value instanceof Boolean && !(Boolean) value) {
                        continue;
                    }
                    
                    // Skip empty collections
                    if (value instanceof java.util.Collection && ((java.util.Collection<?>) value).isEmpty()) {
                        continue;
                    }

                    //System.out.println("   - " + fieldName + ": " + value);
                    foundFields = true;
                }
                clazz = clazz.getSuperclass();
            }
            
            // If no fields were found, print a note
            if (!foundFields) {
                //System.out.println("   - (no parameters)");
            }
        } catch (Exception e) {
            //System.out.println("   - Error reading effect details: " + e.getMessage());
        }
    }

    /**
     * Validates spawn points and moves them if they're on walls or blocking effects.
     * Called after the map is fully generated to ensure spawn indicators appear in valid locations.
     */
    private void validateAndFixSpawnPoints() {
        for (EnemySpawnPoint spawn : spawnSchedule) {
            // Check if spawn point is on a wall tile
            if (tileInfo[spawn.gridX][spawn.gridY] != 0) {
                // Wall on this tile, find a new location
                relocateSpawnPoint(spawn);
                continue;
            }
            
            // Check if there's a wall entity on this tile
            boolean wallOnTile = false;
            for (DestructibleWall wall : getObjects(DestructibleWall.class)) {
                if (wall.getGridX() == spawn.gridX && wall.getGridY() == spawn.gridY) {
                    wallOnTile = true;
                    break;
                }
            }
            if (wallOnTile) {
                relocateSpawnPoint(spawn);
                continue;
            }
            
            for (ImportantWall wall : getObjects(ImportantWall.class)) {
                if (wall.getGridX() == spawn.gridX && wall.getGridY() == spawn.gridY) {
                    wallOnTile = true;
                    break;
                }
            }
            if (wallOnTile) {
                relocateSpawnPoint(spawn);
                continue;
            }
            
            // Check if there's a blocking tile effect on this tile
            List<TileEffect> effects = getTileEffectsAt(spawn.gridX, spawn.gridY);
            for (TileEffect effect : effects) {
                if (effect.blocksMovement(null, spawn.gridX, spawn.gridY, this)) {
                    relocateSpawnPoint(spawn);
                    break;
                }
            }
        }
    }
    
    /**
     * Relocates a spawn point to a nearby valid empty tile.
     */
    private void relocateSpawnPoint(EnemySpawnPoint spawn) {
        // Search for a nearby empty tile (within 10 tiles distance)
        for (int distance = 1; distance <= 10; distance++) {
            // Check tiles in a square pattern at this distance
            for (int dx = -distance; dx <= distance; dx++) {
                for (int dy = -distance; dy <= distance; dy++) {
                    // Only check perimeter at this distance
                    if (Math.abs(dx) != distance && Math.abs(dy) != distance) continue;
                    
                    int newX = spawn.gridX + dx;
                    int newY = spawn.gridY + dy;
                    
                    // Check bounds
                    if (newX < 0 || newX >= GRID_WIDTH || newY < 0 || newY >= GRID_HEIGHT) continue;
                    
                    // Check if it's a valid spawn location
                    if (isValidSpawnLocation(newX, newY)) {
                        spawn.gridX = newX;
                        spawn.gridY = newY;
                        //System.out.println("Relocated spawn point from (" + (spawn.gridX - dx) + ", " + (spawn.gridY - dy) +                  ") to (" + newX + ", " + newY + ")");
                        return;
                    }
                }
            }
        }
        
        //System.out.println("WARNING: Could not find valid location for spawn point!");
    }
    
    /**
     * Checks if a tile is a valid spawn location (empty, no walls, no blocking effects).
     */
    private boolean isValidSpawnLocation(int gx, int gy) {
        // Check if it's a wall in tileInfo
        if (tileInfo[gx][gy] != 0) return false;
        
        // Check for wall entities
        for (DestructibleWall wall : getObjects(DestructibleWall.class)) {
            if (wall.getGridX() == gx && wall.getGridY() == gy) return false;
        }
        for (ImportantWall wall : getObjects(ImportantWall.class)) {
            if (wall.getGridX() == gx && wall.getGridY() == gy) return false;
        }
        
        // Check for blocking tile effects
        List<TileEffect> effects = getTileEffectsAt(gx, gy);
        for (TileEffect effect : effects) {
            if (effect.blocksMovement(null, gx, gy, this)) return false;
        }
        
        // Check if it's in deployment zone using generator's method
        if (generator.isInDeploymentZone(gx, gy)) return false;
        
        return true;
    }

}



