import greenfoot.GreenfootSound;
import java.util.List;

/**
 * AoE attack for the basic mech that plays a blast animation and impact sound.
 * 
 * @author Adam Fung
 */
public class BasicAttack extends AoEAttack {
    private static final String IMPACT_SFX = "Impact.mp3";

    public BasicAttack(Unit source, int damage, int range, int width, double critRate, boolean isHeal) {
        super(source, damage, range, width, critRate, isHeal);
    }

    @Override
    public void execute(GameWorld world, int gx, int gy, int dx, int dy) {
        if (world == null) {
            return;
        }
        List<int[]> tiles = getAffectedTiles(gx, gy, dx, dy);
        if (!tiles.isEmpty()) {
            playImpactFX(world, tiles, dx, dy);
        }
        super.execute(world, gx, gy, dx, dy);
    }

    private void playImpactFX(GameWorld world, List<int[]> tiles, int dx, int dy) {
        int minX = tiles.get(0)[0];
        int maxX = minX;
        int minY = tiles.get(0)[1];
        int maxY = minY;
        for (int[] tile : tiles) {
            minX = Math.min(minX, tile[0]);
            maxX = Math.max(maxX, tile[0]);
            minY = Math.min(minY, tile[1]);
            maxY = Math.max(maxY, tile[1]);
        }

        int centerPixelX = (world.gridToPixelX(minX) + world.gridToPixelX(maxX)) / 2;
        int centerPixelY = (world.gridToPixelY(minY) + world.gridToPixelY(maxY)) / 2;

        int tileSize = world.getTileSize();
        int widthTiles = Math.max(1, getWidth());
        int lengthTiles = Math.max(1, getRange());
        int pixelWidth = tileSize * lengthTiles;
        int pixelHeight = tileSize * widthTiles;
        double rotation = (dx == 0 && dy == 0) ? 0 : Math.toDegrees(Math.atan2(dy, dx));

        BlastAnimation animation = new BlastAnimation(pixelWidth, pixelHeight, rotation);
        world.addObject(animation, centerPixelX, centerPixelY);
        AudioManager.playSFX(new GreenfootSound(IMPACT_SFX));
    }
}
