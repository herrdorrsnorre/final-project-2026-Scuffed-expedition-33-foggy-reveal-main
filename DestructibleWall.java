import greenfoot.*;

/**
 * DestructibleWall:
 * - An immovable, non-hostile neutral object that blocks movement and can be destroyed.
 * - Typically used as cover or an obstacle.
 * -Do not add this "enemy" to the enemy queue
 * @author JoshuaStevens
 */

public class DestructibleWall extends NPC {
    private int tileSize;
    private String imagePath;

    public DestructibleWall(int health) {
        // Immovable, unaffected by status
        super(health, 0, 0, false, false, "DestroyableWall.png");
        setTargetableByEnemies(false);
        setBlocksLineOfSight(true);
        setBlocksAttack(true);

        imagePath = "DestroyableWall.png";
    }
    @Override
    protected void addedToWorld(World w) {
        GameWorld gw = (GameWorld) w;
        tileSize = gw.getTileSize();
        GreenfootImage enemy = new GreenfootImage(imagePath);
        enemy.scale(tileSize, tileSize);
        setImage(enemy);
    }
    @Override
    public void actEnemyStep() {
        // Walls do nothing each turn
        endTurnForUnit();
    }
    
    protected void setTargetable() 
    {
        setTargetableByEnemies(false);

    }
    

}

