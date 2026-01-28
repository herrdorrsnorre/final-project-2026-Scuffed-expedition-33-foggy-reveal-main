import greenfoot.*;

/**
 * A toggle button to switch between Movement mode and Attack mode.
 * When in Attack mode, clicking on a tile will attack instead of move.
 * 
 * @author Joshua Stevens
 */
public class ModeToggleButton extends Actor {
    
    public enum Mode {
        MOVEMENT,
        ATTACK
    }
    
    private Mode currentMode = Mode.MOVEMENT;
    private int buttonWidth;
    private int buttonHeight;
    
    private static final Color MOVE_COLOR = new Color(60, 120, 200);
    private static final Color ATTACK_COLOR = new Color(200, 80, 60);
    private static final Color HOVER_MOVE_COLOR = new Color(80, 140, 220);
    private static final Color HOVER_ATTACK_COLOR = new Color(220, 100, 80);
    private static final Color TEXT_COLOR = new Color(255, 255, 255);
    private static final Color BORDER_COLOR = new Color(40, 40, 50);
    
    private boolean isHovered = false;
    
    public ModeToggleButton(int width, int height) {
        this.buttonWidth = width;
        this.buttonHeight = height;
        updateImage();
    }
    
    @Override
    public void act() {
        handleHover();
        handleClick();
    }
    
    private void handleHover() {
        MouseInfo mouse = Greenfoot.getMouseInfo();
        if (mouse == null) {
            if (isHovered) {
                isHovered = false;
                updateImage();
            }
            return;
        }
        
        int mx = mouse.getX();
        int my = mouse.getY();
        
        int left = getX() - buttonWidth / 2;
        int right = getX() + buttonWidth / 2;
        int top = getY() - buttonHeight / 2;
        int bottom = getY() + buttonHeight / 2;
        
        boolean nowHovered = mx >= left && mx <= right && my >= top && my <= bottom;
        
        if (nowHovered != isHovered) {
            isHovered = nowHovered;
            updateImage();
        }
    }
    
    private void handleClick() {
        if (Greenfoot.mouseClicked(this)) {
            if (getWorld() instanceof GameWorld world && !world.isTutorialModeToggleAllowed()) {
                return;
            }
            toggleMode();
        }
    }
    
    public void toggleMode() {
        if (currentMode == Mode.MOVEMENT) {
            currentMode = Mode.ATTACK;
        } else {
            currentMode = Mode.MOVEMENT;
        }
        updateImage();
        
        // Notify the world to update indicators
        if (getWorld() instanceof GameWorld) {
            GameWorld world = (GameWorld) getWorld();
            world.onModeChanged(currentMode);
        }
    }
    
    public Mode getMode() {
        return currentMode;
    }
    
    public void setMode(Mode mode) {
        if (this.currentMode != mode) {
            this.currentMode = mode;
            updateImage();
        }
    }
    
    private void updateImage() {
        GreenfootImage img = new GreenfootImage(buttonWidth, buttonHeight);
        
        // Background color based on mode
        Color bgColor;
        String text;
        if (currentMode == Mode.MOVEMENT) {
            bgColor = isHovered ? HOVER_MOVE_COLOR : MOVE_COLOR;
            text = "MOVE";
        } else {
            bgColor = isHovered ? HOVER_ATTACK_COLOR : ATTACK_COLOR;
            text = "ATTACK";
        }
        
        img.setColor(bgColor);
        img.fill();
        
        // Border
        img.setColor(BORDER_COLOR);
        img.drawRect(0, 0, buttonWidth - 1, buttonHeight - 1);
        
        // Text
        img.setColor(TEXT_COLOR);
        img.setFont(new Font("SansSerif", true, false, 14));
        
        // Center text
        int textWidth = text.length() * 8; // Approximate
        int textX = (buttonWidth - textWidth) / 2;
        int textY = buttonHeight / 2 + 5;
        img.drawString(text, textX, textY);
        
        // Mode indicator icon
        int iconSize = 12;
        int iconX = 8;
        int iconY = (buttonHeight - iconSize) / 2;
        
        if (currentMode == Mode.MOVEMENT) {
            // Arrow icon for movement
            img.setColor(TEXT_COLOR);
            int[] xPoints = {iconX, iconX + iconSize, iconX + iconSize/2};
            int[] yPoints = {iconY + iconSize, iconY + iconSize, iconY};
            img.fillPolygon(xPoints, yPoints, 3);
        } else {
            // Crosshair icon for attack
            img.setColor(TEXT_COLOR);
            int centerX = iconX + iconSize / 2;
            int centerY = iconY + iconSize / 2;
            img.drawLine(centerX - iconSize/2, centerY, centerX + iconSize/2, centerY);
            img.drawLine(centerX, centerY - iconSize/2, centerX, centerY + iconSize/2);
            img.drawOval(iconX + 2, iconY + 2, iconSize - 4, iconSize - 4);
        }
        
        setImage(img);
    }
}
