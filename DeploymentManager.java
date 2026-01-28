import greenfoot.*;
import java.util.List;
import java.util.ArrayList;

/**
 * DeploymentManager orchestrates the player deployment phase.
 * Handles mech placement validation, preview updates, and phase transitions.
 * Integrates with EncounterGenerator's deployment zone configuration.
 * @author Joshua Stevens
 */
public class DeploymentManager {
    private GameWorld world;
    private List<Mech> mechsToPlace = new ArrayList<>();
    private int currentMechIndex = 0;
    private DeploymentZone deploymentZone;
    private boolean deploymentComplete = false;

    /**
     * Constructs the deployment manager using a dynamically placed deployment zone.
     * 
     * @param world the game world
     * @param mechs the list of mechs to deploy (should be in desired order)
     */
    public DeploymentManager(GameWorld world, List<Mech> mechs) {
        this.world = world;
        this.mechsToPlace = new ArrayList<>(mechs);
        
        // Find a valid deployment zone (avoiding obstacles)
        int[] zoneCoords = findValidDeploymentZone();
        int startGridX = zoneCoords[0];
        int startGridY = zoneCoords[1];
        int endGridX = zoneCoords[2];
        int endGridY = zoneCoords[3];
        
        // Create the deployment zone and add to world
        deploymentZone = new DeploymentZone(world, startGridX, startGridY, endGridX, endGridY, world.getTileSize());
        world.addObject(deploymentZone, 0, 0);
        
        // Move all mechs off-screen initially
        for (Mech mech : mechsToPlace) {
            if (mech.getWorld() != null) {
                world.removeObject(mech);
            }
        }
        
        // Set preview for first mech
        updatePreview();
    }

    /**
     * Gets the deployment zone coordinates from the EncounterGenerator.
     * The generator computes a valid zone that can be on any edge of the map.
     * 
     * @return array [startX, startY, endX, endY] of the deployment zone
     */
    private int[] findValidDeploymentZone() {
        EncounterGenerator generator = world.getGenerator();
        return new int[]{
            generator.getDeploymentZoneStartX(),
            generator.getDeploymentZoneStartY(),
            generator.getDeploymentZoneEndX(),
            generator.getDeploymentZoneEndY()
        };
    }

    /**
     * Checks if a rectangular zone is clear of obstacles.
     * 
     * @return true if the zone contains no tile effects or blocking units
     */
    private boolean isZoneClear(int startX, int startY, int endX, int endY) {
        for (int x = startX; x <= endX; x++) {
            for (int y = startY; y <= endY; y++) {
                // Check for tile effects that block movement
                for (TileEffect e : world.getTileEffectsAt(x, y)) {
                    if (e.blocksMovement(null, x, y, world)) {
                        return false;
                    }
                }
                
                // Check for blocking units (enemies, destructible walls)
                List<Unit> units = world.getUnitsAt(x, y);
                for (Unit u : units) {
                    if (u instanceof Enemy || u instanceof DestructibleWall) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    /**
     * Called every frame to handle deployment input and logic.
     */
    public void act() {
        if (deploymentComplete) return;

        MouseInfo mouse = Greenfoot.getMouseInfo();
        if (mouse == null) return;

        // Handle mouse click for placement
        if (Greenfoot.mouseClicked(null)) {
            if (!world.isOnGridPixel(mouse.getX(), mouse.getY())) {
                return;
            }
            int gridX = world.screenToGridX(mouse.getX());
            int gridY = world.screenToGridY(mouse.getY());

            // Check if click is within deployment zone
            if (gridX >= deploymentZone.getStartGridX() && gridX <= deploymentZone.getEndGridX() &&
                gridY >= deploymentZone.getStartGridY() && gridY <= deploymentZone.getEndGridY()) {
                
                // Validate: no other unit already placed there
                if (!world.isTileOccupied(gridX, gridY)) {
                    placeMech(gridX, gridY);
                }
            }
        }
    }

    /**
     * Places the current mech at the specified grid location.
     * Advances to the next mech or completes deployment if all are placed.
     */
    private void placeMech(int gridX, int gridY) {
        if (mechsToPlace.isEmpty() || currentMechIndex < 0 || currentMechIndex >= mechsToPlace.size()) {
            System.err.println("ERROR: Attempted to place mech but mechsToPlace is empty or index out of bounds. currentMechIndex=" + currentMechIndex + ", size=" + mechsToPlace.size());
            return;
        }
        Mech currentMech = mechsToPlace.get(currentMechIndex);

        // Set grid position using placeAt (designed for initial placement)
        currentMech.placeAt(gridX, gridY);

        // Add mech to world at proper pixel coordinates
        int pixelX = world.gridToPixelX(gridX);
        int pixelY = world.gridToPixelY(gridY);
        world.addObject(currentMech, pixelX, pixelY);

        // Move to next mech
        currentMechIndex++;

        if (currentMechIndex >= mechsToPlace.size()) {
            // All mechs placed - complete deployment
            finishDeployment();
        } else {
            // Update preview for next mech
            updatePreview();
        }
    }

    /**
     * Updates the deployment zone's preview to show the current mech.
     */
    private void updatePreview() {
        if (currentMechIndex < mechsToPlace.size()) {
            deploymentZone.setPreviewMech(mechsToPlace.get(currentMechIndex));
        }
    }

    /**
     * Completes the deployment phase and transitions to the main game.
     */
    private void finishDeployment() {
        deploymentComplete = true;
        world.removeObject(deploymentZone);
        world.selectFirstMech();
        world.startPlayerTurn();
    }

    /** @return true if all mechs have been deployed */
    public boolean isDeploymentComplete() { return deploymentComplete; }
    
    /** @return the list of all mechs being deployed (includes both placed and unplaced) */
    public List<Mech> getAllMechs() { return new ArrayList<>(mechsToPlace); }
}
