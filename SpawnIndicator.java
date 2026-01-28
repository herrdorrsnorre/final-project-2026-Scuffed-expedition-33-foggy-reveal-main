import greenfoot.*;

/**
 * Visual indicator showing where an enemy will spawn on the next turn.
 * Displays as a pulsing warning icon on the tile.
 * 
 * @author Joshua Stevens
 */
public class SpawnIndicator extends Actor {
    
    private int animationCounter = 0;
    private static final int ANIMATION_SPEED = 3;  // Cycles every 3 frames for urgency
    private static final int TILE_SIZE = 64;  // Default, will match game world
    
    public SpawnIndicator() {
        updateImage();
    }
    
    @Override
    public void act() {
        animationCounter++;
        updateImage();
    }
    
    private void updateImage() {
        GreenfootImage image = new GreenfootImage(TILE_SIZE, TILE_SIZE);
        
        // Calculate pulse intensity (0 to 255 alpha)
        int pulse = (animationCounter / ANIMATION_SPEED) % 16;  // 16 frame cycle
        int alpha = 120 + (pulse < 8 ? pulse * 15 : (15 - pulse) * 15);  // Pulsing 120-240
        
        // Draw bright warning background
        image.setColor(new Color(255, 80, 0, alpha));  // Bright orange
        image.fillRect(0, 0, TILE_SIZE, TILE_SIZE);
        
        // Draw diagonal stripes for visual warning
        image.setColor(new Color(255, 180, 0, alpha + 30));
        for (int i = -TILE_SIZE; i < TILE_SIZE * 2; i += 12) {
            image.drawLine(i, 0, i + TILE_SIZE, TILE_SIZE);
            image.drawLine(i + 6, 0, i + TILE_SIZE + 6, TILE_SIZE);
        }
        
        // Draw thick border to make it stand out
        image.setColor(new Color(255, 50, 0, 255));  // Darker orange border
        image.fillRect(0, 0, TILE_SIZE, 3);      // Top
        image.fillRect(0, TILE_SIZE - 3, TILE_SIZE, 3);  // Bottom
        image.fillRect(0, 0, 3, TILE_SIZE);      // Left
        image.fillRect(TILE_SIZE - 3, 0, 3, TILE_SIZE);  // Right
        
        // Draw exclamation mark or warning symbol in center
        drawWarningSymbol(image, alpha);
        
        setImage(image);
    }
    
    private void drawWarningSymbol(GreenfootImage image, int alpha) {
        // Draw a large exclamation mark in the center
        int centerX = TILE_SIZE / 2;
        int centerY = TILE_SIZE / 2;
        
        image.setColor(new Color(255, 255, 0, 255));  // Yellow for contrast
        
        // Vertical line of exclamation mark
        image.fillRect(centerX - 2, centerY - 12, 4, 16);
        
        // Dot at bottom
        image.fillOval(centerX - 3, centerY + 8, 6, 6);
    }
}
