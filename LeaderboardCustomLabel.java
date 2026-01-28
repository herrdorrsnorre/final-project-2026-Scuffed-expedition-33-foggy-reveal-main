import greenfoot.*;  // (World, Actor, GreenfootImage, Greenfoot and MouseInfo)

/**
 * Write a description of class LeaderboardCustomLabel here.
 * 
 * @author (your name) 
 * @version (a version number or a date)
 */
public class LeaderboardCustomLabel extends CustomLabel
{
    /**
     * Act - do whatever the LeaderboardCustomLabel wants to do. This method is called whenever
     * the 'Act' or 'Run' button gets pressed in the environment.
     */
    public LeaderboardCustomLabel(int value, int fontSize)
    {
        super(value, fontSize);
    }
    
    /**
     * Create a new label, initialise it with the needed text and the font size 
     */
    public LeaderboardCustomLabel(String value, int fontSize)
    {
        super(value,fontSize);
    }
}
