import greenfoot.*;  // (World, Actor, GreenfootImage, Greenfoot and MouseInfo)

/**
 * Write a description of class a here.
 * 
 * @author Adam Fung, Joshua Stevens
 * @version (a version number or a date)
 */
public class SidebarPanel extends Actor {
    public SidebarPanel(int width, int height) {
        GreenfootImage image = new GreenfootImage(width, height);
        image.setColor(new Color(18, 18, 24));
        image.fill();
        image.setColor(new Color(60, 60, 80));
        image.drawRect(0, 0, width - 1, height - 1);
        setImage(image);
    }
}
