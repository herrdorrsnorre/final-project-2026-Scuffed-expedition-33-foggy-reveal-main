import greenfoot.*;  // (World, Actor, GreenfootImage, Greenfoot and MouseInfo)

/**
 * Write a description of class d here.
 * 
 * @author Joshua Stevens
 * @version (a version number or a date)
 */
public class NeutralRangeNPC extends NPC
{
    public NeutralRangeNPC () 
    {
        super(50, 4, 4, true, true, "man.png");
        TargetedAttack atk = new TargetedAttack(this, 1, 10, 0, 0, 25, false, false); 
        atk.addEffect(new ForcedMovementEffect(this, 3, true));
        setTargetableByEnemies(true);

        setAttack(atk);
    }
}
