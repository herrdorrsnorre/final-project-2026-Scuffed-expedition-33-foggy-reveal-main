import greenfoot.GreenfootSound;
import java.util.List;

/**
 * Targeted attack for the artillery mech that plays a fireball animation and sound.
 *
 * @author Adam Fung
 */
public class ArtilleryAttack extends TargetedAttack {
    private static final String EXPLOSION_SFX = "Explosion.mp3";

    public ArtilleryAttack(Unit source, int damage, int range, int radius, int minRange, double critRate,
                           boolean obeysLineOfSight, boolean isHeal) {
        super(source, damage, range, radius, minRange, critRate, obeysLineOfSight, isHeal);
    }

    @Override
    public void execute(GameWorld world, int gx, int gy, int dx, int dy) {
        List<int[]> tiles = getAffectedTiles(gx, gy, dx, dy);
        if (tiles.isEmpty()) {
            return;
        }

        playImpactFX(world, gx + dx, gy + dy);
        super.execute(world, gx, gy, dx, dy);
    }

    private void playImpactFX(GameWorld world, int targetX, int targetY) {
        if (world == null || !world.isInBounds(targetX, targetY)) {
            return;
        }

        int tileSize = world.getTileSize();
        FireballAnimation animation = new FireballAnimation(tileSize, getRadius());
        world.addObject(animation, world.gridToPixelX(targetX), world.gridToPixelY(targetY));
        AudioManager.playSFX(new GreenfootSound(EXPLOSION_SFX));
    }
}
