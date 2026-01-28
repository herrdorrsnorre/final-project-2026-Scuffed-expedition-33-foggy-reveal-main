import greenfoot.*;  // (World, Actor, GreenfootImage, Greenfoot and MouseInfo)

/**
 * Button that ends all player mech turns at once.
 * 
 * @author Adam Fung
 */
public class EndTurnAllButton extends Actor {
    private static final Color ENABLED_BG = new Color(45, 120, 70);
    private static final Color DISABLED_BG = new Color(45, 45, 55);
    private static final Color BORDER = new Color(110, 170, 130);
    private static final Color DISABLED_BORDER = new Color(80, 80, 90);
    private static final Color TEXT = new Color(240, 240, 240);

    private final int width;
    private final int height;
    private boolean enabledState;

    public EndTurnAllButton(int width, int height) {
        this.width = width;
        this.height = height;
        updateImage(false);
    }

    @Override
    public void act() {
        GameWorld world = (getWorld() instanceof GameWorld)
            ? (GameWorld) getWorld()
            : null;
        if (world == null) {
            return;
        }

        boolean enabled = world.isPlayerTurn() && !world.isInDeploymentPhase() && world.isTutorialEndTurnAllowed();
        if (enabled != enabledState) {
            updateImage(enabled);
        }

        if (enabled && Greenfoot.mouseClicked(this)) {
            world.endAllMechTurns();
        }
    }

    private void updateImage(boolean enabled) {
        enabledState = enabled;
        GreenfootImage image = new GreenfootImage(width, height);
        image.setColor(enabled ? ENABLED_BG : DISABLED_BG);
        image.fill();
        image.setColor(enabled ? BORDER : DISABLED_BORDER);
        image.drawRect(0, 0, width - 1, height - 1);
        image.drawRect(2, 2, width - 5, height - 5);
        image.setColor(TEXT);
        image.setFont(new Font("Arial", 14));
        image.drawString("End All Turns", 10, height / 2 + 5);
        setImage(image);
    }
}