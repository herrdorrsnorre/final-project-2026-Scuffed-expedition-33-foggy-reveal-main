import greenfoot.*;  // (World, Actor, GreenfootImage, Greenfoot and MouseInfo)

/**
 * A building structure that cannot be targeted by enemies.
 * Used for the destroy building objective where the player must destroy the building
 * while enemies are NOT trying to destroy it.
 * 
 * @author Joshua Stevens
 */

public class VulnerableBuilding extends DestructibleWall
{
    private String imagePath;
    private int tileSize;

    public VulnerableBuilding(int health) {
        super(health);
        imagePath = "VulnerableWall.png";

    }
    @Override 
    protected void setTargetable() 
    {
        setTargetableByEnemies(false);
    }
    @Override
    protected void addedToWorld(World w) {
        GameWorld gw = (GameWorld) w;
        tileSize = gw.getTileSize();
        GreenfootImage enemy = new GreenfootImage(imagePath);
        enemy.scale(tileSize, tileSize);
        setImage(enemy);
    }
}
