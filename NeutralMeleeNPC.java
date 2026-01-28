import greenfoot.*;  // (World, Actor, GreenfootImage, Greenfoot and MouseInfo)

/**
 * Write a description of class d here.
 * 
 * @author Joshua Stevens
 * @version (a version number or a date)
 */
public class NeutralMeleeNPC extends NPC
{
    public NeutralMeleeNPC () 
    {
        super(1, 2, 2, true, true, "man.png");
        AoEAttack atk = new AoEAttack(this, 1, 2, 2, 25, false); 
        atk.addEffect(new ForcedMovementEffect(this, 3, false));
        setAttack(atk);
        setTargetableByEnemies(true);

    }
}
