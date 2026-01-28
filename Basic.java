import greenfoot.Color;

/**
 * Basic Mech - balanced unit with AoE attack.
 * 
 * @author Joshua Stevens
 */
public class Basic extends Mech {
    public Basic() {
        super(6, 5, 2, "images/mech.png"); //health, move range, attacks per turn, image
        AoEAttack attack = new BasicAttack(this, 1, 3, 2, 0, false); //source, damage, range, width, crit rate
        //attack.addEffect(new BlockedTileEffect(5, false, true, true, Color.BLACK)); //blocks movement, attack, not sight
        //attack.addEffect(new DamageFloorEffect(5, 2, 2, 0, Color.GREEN, false)); //does 2 damage on step, 2 on start, none on end
        //attack.addEffect(new ForcedMovementEffect(this, 2, false)); // 2 magnitude, is pull
        //attack.addEffect(new StatDebuffEffect(1, 1, 1, 0, 1,true, Color.GREEN, false)); // 2 magnitude, is pull

        setAttack(attack);
    }
}
