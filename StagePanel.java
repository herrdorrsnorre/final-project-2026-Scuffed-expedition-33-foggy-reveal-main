import greenfoot.*;  // (World, Actor, GreenfootImage, Greenfoot and MouseInfo)
import java.util.List;

/**
 * Displays the current stage number in a compact panel.
 * 
 * @author Adam Fung
 */
public class StagePanel extends Actor {
    private static final int FONT_SIZE = 16;
    private static final int PADDING = 8;
    private static final int MARGIN = 12;
    private static final int BORDER_THICKNESS = 1;
    private static final Color TEXT_COLOR = new Color(255, 255, 255);
    private static final Color BACKGROUND_COLOR = new Color(0, 0, 0, 150);
    private static final Color BORDER_COLOR = new Color(255, 255, 255, 140);

    private int lastStageNumber = -1;

    @Override
    public void act() {
        if (!(getWorld() instanceof GameWorld)) {
            return;
        }

        GameWorld world = (GameWorld) getWorld();
        int stageNumber = world.getStageNumber();

        if (stageNumber != lastStageNumber) {
            refreshImage(stageNumber);
            lastStageNumber = stageNumber;
        }

        updatePosition();
    }

    private void refreshImage(int stageNumber) {
        String label = "Stage " + stageNumber;
        GreenfootImage textImage = new GreenfootImage(label, FONT_SIZE, TEXT_COLOR, new Color(0, 0, 0, 0));
        int width = textImage.getWidth() + (PADDING * 2);
        int height = textImage.getHeight() + (PADDING * 2);

        GreenfootImage image = new GreenfootImage(width, height);
        image.setColor(BACKGROUND_COLOR);
        image.fillRect(0, 0, width, height);
        image.setColor(BORDER_COLOR);
        image.drawRect(0, 0, width - BORDER_THICKNESS, height - BORDER_THICKNESS);
        image.drawImage(textImage, PADDING, PADDING);

        setImage(image);
    }

    private void updatePosition() {
        if (getWorld() == null || getImage() == null) {
            return;
        }
        int x = getWorld().getWidth() - (getImage().getWidth() / 2) - MARGIN;
        int y = (getImage().getHeight() / 2) + MARGIN;
        
        if (getWorld() instanceof GameWorld) {
            GameWorld world = (GameWorld) getWorld();
            List<ObjectivePanel> objectives = world.getObjects(ObjectivePanel.class);
            if (!objectives.isEmpty()) {
                ObjectivePanel objectivePanel = objectives.get(0);
                if (objectivePanel.getImage() != null) {
                    int objectiveBottom = objectivePanel.getY() + (objectivePanel.getImage().getHeight() / 2);
                    y = objectiveBottom + MARGIN + (getImage().getHeight() / 2);
                    x = objectivePanel.getX();
                }
            }
        }
        
        setLocation(x, y);
    }
}