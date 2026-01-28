import greenfoot.*;  // (World, Actor, GreenfootImage, Greenfoot and MouseInfo)
import java.lang.Math;
/**
 * PolyRender Test World, Now shows credits of the game :3
 * 
 * @author Denny Ung
 * @version Version 1.0.0 (May 21 2025)
 */
public class CreditWorld extends World
{    
    
    private Camera camera;
    private PolyRender poly;
    private PolyRender poly2;
    private PolyRender roomPoly3;  
    private PolyRender creditTitlePoly;
    private PolyRender creditTextPoly;

    private double rotation = 0.0;
    private double scale = 1.0;
    private double position = 0.0;
    private double position2 = 0.0;
    
    public CreditWorld()
    {    
        // Create a new world with 600x400 cells with a cell size of 1x1 pixels.
        //super(1280,720, 1); 
        super(1160,600, 1); 
        //super(256,144, 1); 
        Greenfoot.setSpeed(50);
        
        double[][][] cube = new double[0][][];
        double[][][] room3 = new double[0][][];
        double[][][] monke = new double[0][][];
        double[][][] creditTitle = new double[0][][];
        double[][][] creditText = new double[0][][];
        try 
        {
            // Load 3D models
            cube = ObjParser.parseObj("3dModels/cube.obj", 100);
            monke = ObjParser.parseObj("3dModels/monkey.obj", 100);
            room3 = ObjParser.parseObj("3dModels/room4.obj", 100);
            creditTitle = ObjParser.parseObj("3dModels/Credits.obj", 100);
            creditText = ObjParser.parseObj("3dModels/CreditsText.obj", 100);
        } 
        catch(Exception err) 
        {
            
        }
        
        
        
        
        // Initialize camera and poly renders
        // Note: PolyRender is a custom class that handles rendering of 3D polygons
        camera = new Camera();
        roomPoly3 = new PolyRender(room3);
        poly2 = new PolyRender(cube);
        poly = new PolyRender(monke);
        creditTitlePoly = new PolyRender(creditTitle);
        creditTextPoly = new PolyRender(creditText);
        
        //set the shades of the poly renders, so they dont have crazy lighting.
        creditTitlePoly.setVersionOneRender_MinMaxLighting(100,255);
        creditTextPoly.setVersionOneRender_MinMaxLighting(200,255);
        
        
        // Set the camera position and rotation and all everything to world
        addObject(camera, 0,0);
        addObject(roomPoly3, getWidth()/2,getHeight()/2);
        addObject(creditTitlePoly, getWidth()/2,getHeight()/2);
        addObject(creditTextPoly, getWidth()/2,getHeight()/2);
        addObject(poly2, getWidth()/2,getHeight()/2);
        addObject(poly, getWidth()/2,getHeight()/2);
        ImageActor overlay = new ImageActor("ui/polyrenderui.png");
        overlay.setTransparency(155);
        GreenfootImage bg = new GreenfootImage("sky.jpg");
        bg.scale(1160,600);
        setBackground(bg);
        
        addObject(overlay, getWidth()/2,getHeight()/2);
    }
    
    public void act()
    {
        
        
        // Check for escape key to return to main menu
         // If the escape key is pressed, set the world to MainMenu
         // This allows players to exit the credits and return to the main menu
        if (Greenfoot.isKeyDown("escape")) {
            WorldManager.setWorld(new MainMenu());
        }
        
        rotation+= 0.5;
        position+= 0.05;
        position2+=2;
        if (rotation > 360) rotation = 0;
        
        creditTitlePoly.setScale(-15);
        creditTextPoly.setScale(-15);
        
        creditTitlePoly.position(0,2500,3700);
        creditTextPoly.position(0,position2 -500,3700);
        
        
        
        creditTitlePoly.rotate(
                    Math.sin(Math.toRadians(rotation))*0.25, 
                    Math.sin(Math.toRadians(rotation))*0.25, 
                    Math.sin(Math.toRadians(rotation))*0.25
                );
        
        poly.position(0,Math.sin(position)*30,500);
        poly.rotate(Math.toRadians(180), Math.toRadians(rotation), 0);        
        poly.setScale(scale);
        
        poly2.rotate(0, 0, 0);
        poly2.position(0,-300,500);
        poly2.setScale(1.5);
        
        roomPoly3.setScale(-20);
        roomPoly3.rotate(0,0,0);
        roomPoly3.position(0,-500,0);
        
    }
}
