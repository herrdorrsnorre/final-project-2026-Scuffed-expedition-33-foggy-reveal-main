import greenfoot.*;
/**
 * 
 * @author Joshua Stevens
 */
public class TileIndicator extends Actor {

    private Color color;
    private GreenfootImage sourceImage;

    // Color-based indicator
    public TileIndicator(Color color) {
        this.color = color;
        this.sourceImage = null;
    }

    // Image-based indicator
    public TileIndicator(GreenfootImage img) {
        this.color = null;
        this.sourceImage = new GreenfootImage(img); // clone to be safe
    }

    @Override
    protected void addedToWorld(World w) {
        GameWorld gw = (GameWorld) w;
        int size = gw.getTileSize();

        if (sourceImage != null) {
            // scale image to tile size
            GreenfootImage scaled = new GreenfootImage(sourceImage);
            scaled.scale(size, size);
            setImage(scaled);
            scaled.setTransparency(255);
            return;
        }

        if (color != null) {
            GreenfootImage img = new GreenfootImage(size, size);
            img.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 150));
            img.fillRect(0, 0, size, size);
            setImage(img);
        }
    }

    @Override
    public boolean intersects(Actor other) {
        return false;
    }
}
