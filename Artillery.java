import greenfoot.Color;

/**
 * Artillery Mech - ranged unit with targeted attack.
 * 
 * @author Joshua Stevens
 */
public class Artillery extends Mech {
    public Artillery() {
        super(4, 4, 1, "images/mech2.png");
        TargetedAttack attack = new ArtilleryAttack(this, 1, 8, 0, 1, 0, false, false);
        setAttack(attack);
        //addStatusEffect(new ForcedMovementEffect(this, 2, true)); // this unit, magnitude of push or pull, 
        //addStatusEffect(new ForcedMovementEffect(this, 2, true));}
    }
}
