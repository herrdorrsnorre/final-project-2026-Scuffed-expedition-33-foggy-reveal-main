import greenfoot.Color;
/**
 * Write a description of class x here.
 * 
 * @author Joshua Stevens
 * @version (a version number or a date)
 */
public class Grunt extends Enemy
{
    public Grunt() {
        super(3, 3, 3, "images/enemy.png"); 
        AoEAttack atk = new AoEAttack(this, 1, 1, 2, 25, false); 
        
        //atk.addEffect(new BlockedTileEffect(3, true, true, Color.BLACK));
        atk.addEffect(new ForcedMovementEffect(this, 2, true));
        setAttack(atk);

    }
}
