import greenfoot.*;
import java.util.List;

/**
 * DeploymentZone handles the visual representation and interaction logic
 * for the player deployment phase before the game starts.
 * 
 * Shows a colored grid area where mechs can be placed, with live preview
 * and validation feedback.
 * @author Joshua Stevens
 */
public class DeploymentZone extends Actor {
    private GameWorld world;
    private int startGridX, startGridY;
    private int endGridX, endGridY;
    private int tileSize;
    private boolean isValidPlacement = true;
    private Mech previewMech;
    private int previewGridX = -1, previewGridY = -1;

    /**
     * Constructs a deployment zone covering the specified grid rectangle.
     * 
     * @param world the game world
     * @param startGridX the starting X coordinate of the zone
     * @param startGridY the starting Y coordinate of the zone
     * @param endGridX the ending X coordinate of the zone (inclusive)
     * @param endGridY the ending Y coordinate of the zone (inclusive)
     * @param tileSize the size of each tile in pixels
     */
    public DeploymentZone(GameWorld world, int startGridX, int startGridY, 
                         int endGridX, int endGridY, int tileSize) {
        this.world = world;
        this.startGridX = startGridX;
        this.startGridY = startGridY;
        this.endGridX = endGridX;
        this.endGridY = endGridY;
        this.tileSize = tileSize;
        
        //System.out.println("Deployment zone: (" + startGridX + "," + startGridY + ") to (" + endGridX + "," + endGridY + ")");
        redrawZone();
    }

    /**
     * Sets the mech to preview when the cursor hovers over valid deployment spots.
     */
    public void setPreviewMech(Mech mech) {
        this.previewMech = mech;
    }

    /**
     * Updates the zone based on mouse position and validates placement.
     */
    @Override
    public void act() {
        MouseInfo mouse = Greenfoot.getMouseInfo();
        if (mouse == null) {
            previewGridX = -1;
            previewGridY = -1;
            redrawZone();
            return;
        }

        if (!world.isOnGridPixel(mouse.getX(), mouse.getY())) {
            previewGridX = -1;
            previewGridY = -1;
            redrawZone();
            return;
        }

        int gridX = world.screenToGridX(mouse.getX());
        int gridY = world.screenToGridY(mouse.getY());

        // Check if mouse is within deployment zone
        if (gridX >= startGridX && gridX <= endGridX && gridY >= startGridY && gridY <= endGridY) {
            previewGridX = gridX;
            previewGridY = gridY;
            
            // Validate placement (no tile effects or units)
            isValidPlacement = !world.isTileOccupied(gridX, gridY);
        } else {
            previewGridX = -1;
            previewGridY = -1;
            isValidPlacement = true;
        }

        redrawZone();
    }

    /**
     * Redraws the deployment zone with current state.
     */
    private void redrawZone() {
        int width = (endGridX - startGridX + 1) * tileSize;
        int height = (endGridY - startGridY + 1) * tileSize;
        GreenfootImage img = new GreenfootImage(width, height);

        // Base zone color (green for valid)
        img.setColor(new Color(50, 150, 50, 120));
        img.fillRect(0, 0, width, height);

        // Draw grid lines for clarity
        img.setColor(new Color(100, 255, 100, 200));
        //img.setLineWidth(2);
        for (int x = 0; x <= (endGridX - startGridX); x++) {
            img.drawLine(x * tileSize, 0, x * tileSize, height);
        }
        for (int y = 0; y <= (endGridY - startGridY); y++) {
            img.drawLine(0, y * tileSize, width, y * tileSize);
        }

        // Draw red overlay if hovering over invalid spot
        if (previewGridX >= startGridX && previewGridX <= endGridX && 
            previewGridY >= startGridY && previewGridY <= endGridY && !isValidPlacement) {
            int relX = (previewGridX - startGridX) * tileSize;
            int relY = (previewGridY - startGridY) * tileSize;
            img.setColor(new Color(255, 0, 0, 150));
            img.fillRect(relX, relY, tileSize, tileSize);
        }

        // Draw mech preview if hovering over valid spot
        if (previewMech != null && previewGridX >= startGridX && previewGridX <= endGridX && 
            previewGridY >= startGridY && previewGridY <= endGridY && isValidPlacement) {
            drawMechPreview(img);
        }

        setImage(img);
        setLocation(world.getGridOffsetX() + startGridX * tileSize + width / 2,
                    startGridY * tileSize + height / 2);
    }

    /**
     * Draws a translucent preview of the mech at the current hover position.
     */
    private void drawMechPreview(GreenfootImage zoneImg) {
        if (previewMech == null || previewMech.getImage() == null) return;

        GreenfootImage mechImg = new GreenfootImage(previewMech.getImage());
        mechImg.setTransparency(150);

        int relX = (previewGridX - startGridX) * tileSize + tileSize / 2 - mechImg.getWidth() / 2;
        int relY = (previewGridY - startGridY) * tileSize + tileSize / 2 - mechImg.getHeight() / 2;

        zoneImg.drawImage(mechImg, relX, relY);
    }

    /** @return the starting grid X coordinate of this zone */
    public int getStartGridX() { return startGridX; }
    
    /** @return the starting grid Y coordinate of this zone */
    public int getStartGridY() { return startGridY; }
    
    /** @return the ending grid X coordinate of this zone */
    public int getEndGridX() { return endGridX; }
    
    /** @return the ending grid Y coordinate of this zone */
    public int getEndGridY() { return endGridY; }
}
