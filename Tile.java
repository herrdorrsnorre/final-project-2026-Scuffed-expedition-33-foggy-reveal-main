import greenfoot.*;
/**
 * Represents a single grid tile in the game world.
 * Supports visibility states for fog of war / line of sight mechanics.
 *
 * @author Joshua Stevens
 * @version (a version number or a date)
 */
public class Tile extends Actor {

    private int tileSize;
    private int gridX;
    private int gridY;
    private boolean visible = true; // Tiles start visible by default

    private GreenfootImage visibleImage;
    private GreenfootImage hiddenImage;

    public Tile(int tileSize, int gridX, int gridY) {
        this.tileSize = tileSize;
        this.gridX = gridX;
        this.gridY = gridY;

        GreenfootImage tileImage = new GreenfootImage("Tile.png");
        tileImage.scale(tileSize, tileSize);
        
        GreenfootImage darkTileImage = new GreenfootImage("DarkTile.png");
        darkTileImage.scale(tileSize, tileSize);

        // Visible uses the provided tile image
        visibleImage = new GreenfootImage(tileImage);

        // Hidden remains a dark tile to represent no line of sight
        hiddenImage = new GreenfootImage(darkTileImage);
        
        // Initialize the image immediately so tiles display during deployment phase
        updateImage();
    }

    /**
     * Sets whether this tile is visible to the player.
     * @param visible true if the tile should be visible, false if hidden
     */
    public void setVisible(boolean visible) {
        if (this.visible != visible) {
            this.visible = visible;
            updateImage();
        }
    }

    /**
     * @return true if this tile is currently visible
     */
    public boolean isVisible() {
        return visible;
    }

    /**
     * @return the grid X coordinate of this tile
     */
    public int getGridX() {
        return gridX;
    }

    /**
     * @return the grid Y coordinate of this tile
     */
    public int getGridY() {
        return gridY;
    }

    /**
     * Updates the tile's image based on its visibility state.
     */
    private void updateImage() {
        setImage(visible ? visibleImage : hiddenImage);
    }
}

