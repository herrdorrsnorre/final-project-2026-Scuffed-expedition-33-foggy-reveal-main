import greenfoot.*;  // (World, Actor, GreenfootImage, Greenfoot and MouseInfo)

/**
 * Write a description of class importantWall here.
 * @author Joshua Stevens
 */

public class ImportantWall extends DestructibleWall
{
    private String imagePath;
    private int tileSize;

    public ImportantWall(int health) {
        super(health);
        imagePath = "ImportantWall.png";

    }
    @Override 
    protected void setTargetable() 
    {
        setTargetableByEnemies(true);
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
