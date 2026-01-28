import greenfoot.*;
import java.util.List;
import java.util.ArrayList;
/**
 * Write a description of class x here.
 * 
 * @author Joshua Stevens
 * @version (a version number or a date)
 */
public class ArrowIndicator extends Actor {
    private Unit source;
    private Attack attack;
    private Color color;

    public ArrowIndicator(Unit source, Attack attack) {
        this(source, attack, new Color(0, 255, 0, 120)); // default green
    }

    public ArrowIndicator(Unit source, Attack attack, Color color) {
        this.source = source;
        this.attack = attack;
        this.color = color;
        setImage(new GreenfootImage(1, 1));
    }

    public void setGridPosition(int gx, int gy, int dx, int dy) {
        World w = source.getWorld();
        if (w == null || !(w instanceof GameWorld)) {
            setImage(new GreenfootImage(1,1));
            return;
        }
        GameWorld world = (GameWorld)w;

        // Filter tiles to only those within world bounds
        List<int[]> tiles = new ArrayList<>();
        for (int[] t : attack.getAffectedTiles(gx, gy, dx, dy)) {
            int tx = t[0], ty = t[1];
            if (world.isInBounds(tx, ty)) tiles.add(t);
        }

        if (tiles.isEmpty()) {
            setImage(new GreenfootImage(1,1));
            setLocation(source.getX(), source.getY());
            return;
        }

        int minGX = Integer.MAX_VALUE, minGY = Integer.MAX_VALUE;
        int maxGX = Integer.MIN_VALUE, maxGY = Integer.MIN_VALUE;
        for (int[] t : tiles) {
            minGX = Math.min(minGX, t[0]);
            minGY = Math.min(minGY, t[1]);
            maxGX = Math.max(maxGX, t[0]);
            maxGY = Math.max(maxGY, t[1]);
        }
        
        int tileW = world.getTileSize();
        int tileH = world.getTileSize();
        GreenfootImage img = new GreenfootImage((maxGX - minGX + 1) * tileW,
                                                (maxGY - minGY + 1) * tileH);
        img.setColor(color);
        for (int[] t : tiles) {
            int localX = (t[0] - minGX) * tileW;
            int localY = (t[1] - minGY) * tileH;
            img.fillRect(localX, localY, tileW, tileH);
        }

        setImage(img);
        int offsetX = world.getGridOffsetX();
        setLocation(offsetX + minGX * tileW + img.getWidth()/2,
                    minGY * tileH + img.getHeight()/2);
    }

    public void remove() {
        if (getWorld() != null) getWorld().removeObject(this);
    }
}
