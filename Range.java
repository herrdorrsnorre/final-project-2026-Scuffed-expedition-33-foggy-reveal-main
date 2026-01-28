
import greenfoot.Color;
/**
 * Write a description of class x here.
 * 
 * @author Joshua Stevens
 * @version (a version number or a date)
 */
public class Range extends Enemy
{
    public Range() {
        super(4, 4, 4, "images/enemy.png");

        TargetedAttack atk = new TargetedAttack(this, 1, 4, 1, 2, 25, false, false);

        //atk.addEffect(new BlockedTileEffect(3, false, true, Color.BLACK));
        //atk.addEffect(new ForcedMovementEffect(this, 3, true));
        //atk.addEffect(new StatDebuffEffect(2, -2, -2, -2, -2, true, Color.RED));
        setAttack(atk);
    }
}
