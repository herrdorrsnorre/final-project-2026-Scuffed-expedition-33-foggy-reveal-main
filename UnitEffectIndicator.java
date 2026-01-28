import greenfoot.Actor;
import greenfoot.Color;
/**
 * Write a description of class x here.
 * 
 * @author Joshua Stevens
 * @version (a version number or a date)
 */
public class UnitEffectIndicator extends Actor {

    private Unit target;
    private Color color;

    public UnitEffectIndicator(Unit target, greenfoot.Color color) {
        this.target = target;
        this.color = color;
        updateVisual();
    }

    @Override
    public void act() {
        GameWorld gw = (GameWorld) getWorld();

        if (target == null || target.isDead()) {
            getWorld().removeObject(this);
            return;
        }

        // Follow the unit
        setLocation(gw.gridToPixelX(target.getGridX()), gw.gridToPixelY(target.getGridY()));
    }

    private void updateVisual() {
        setImage(new greenfoot.GreenfootImage(10, 10));
        getImage().setColor(color);
        getImage().fillOval(0, 0, 10, 10);
    }

    public void setColor(Color color) {
        this.color = color;
        updateVisual();
    }
    @Override
    public boolean intersects(Actor other) {
        return false; // never block other actors
    }
}
