import greenfoot.*;
import java.util.*;

/**
 * Selection popup overlay where players choose their mech composition before battle.
 * Displays as a popup on top of GameWorld with the map visible behind.
 * 
 * Shows 4 mech slots - click to toggle between Basic/Artillery, checkbox to make healer.
 * 
 * @author Joshua Stevens
 */
public class MechSelectionScreen extends Actor {
    
    // Overlay dimensions
    private int OVERLAY_WIDTH = 650;
    private int OVERLAY_HEIGHT = 320;
    
    // Selection state - 4 mechs
    private int maxMechs = 4;
    private int[] mechTypes; // 0 = Basic, 1 = Artillery
    private boolean[] isHealer; // true if mech should be healer variant
    
    // UI positioning
    private int centerX;
    private int centerY;
    
    // Button areas for click detection (in local overlay coordinates)
    // [x, y, width, height, action]
    private List<int[]> buttonAreas = new ArrayList<>();
    
    // Action codes
    private static final int ACTION_TOGGLE_TYPE_BASE = 0;  // 0-3 for mech type toggle
    private static final int ACTION_TOGGLE_HEALER_BASE = 10; // 10-13 for healer checkbox
    private static final int ACTION_START_GAME = 20;
    
    // Callback for when selection is complete
    private SelectionCallback callback;
    
    /**
     * Interface for notifying when mech selection is complete
     */
    public interface SelectionCallback {
        void onSelectionComplete(int[] mechConfig);
    }
    
    /**
     * Creates a mech selection popup overlay
     */
    public MechSelectionScreen(int worldWidth, int worldHeight, SelectionCallback callback) {
        this.callback = callback;
        
        centerX = OVERLAY_WIDTH / 2;
        centerY = OVERLAY_HEIGHT / 2;
        
        // Default: 2 Basic, 2 Artillery, no healers
        mechTypes = new int[] {0, 1, 0, 1};
        isHealer = new boolean[maxMechs];
        
        drawUI();
    }
    
    /**
     * Called by the Greenfoot framework on each frame.
     * Handles mouse input for mech selection and UI interaction.
     */
    @Override
    public void act() {
        if (Greenfoot.mouseClicked(null)) {
            MouseInfo mouse = Greenfoot.getMouseInfo();
            if (mouse != null) {
                World world = getWorld();
                if (world != null) {
                    // Convert world coordinates to overlay-local coordinates
                    int overlayX = (world.getWidth() - OVERLAY_WIDTH) / 2;
                    int overlayY = (world.getHeight() - OVERLAY_HEIGHT) / 2;
                    
                    int localX = mouse.getX() - overlayX;
                    int localY = mouse.getY() - overlayY;
                    
                    // Only process if click is within overlay bounds
                    if (localX >= 0 && localX < OVERLAY_WIDTH &&
                        localY >= 0 && localY < OVERLAY_HEIGHT) {
                         handleClick(localX, localY);
                    }
                }
            }
        }
    }
    
    private void handleClick(int x, int y) {
        for (int[] button : buttonAreas) {
            int bx = button[0];
            int by = button[1];
            int bw = button[2];
            int bh = button[3];
            int action = button[4];
            
            if (x >= bx && x < bx + bw && y >= by && y < by + bh) {
                performAction(action);
                break;
            }
        }
    }
    
    private void performAction(int action) {
        if (action >= ACTION_TOGGLE_TYPE_BASE && action < ACTION_TOGGLE_TYPE_BASE + maxMechs) {
            // Toggle mech type (Basic <-> Artillery)
            int slot = action - ACTION_TOGGLE_TYPE_BASE;
            mechTypes[slot] = (mechTypes[slot] + 1) % 2;
            drawUI();
        } else if (action >= ACTION_TOGGLE_HEALER_BASE && action < ACTION_TOGGLE_HEALER_BASE + maxMechs) {
            // Toggle healer checkbox
            int slot = action - ACTION_TOGGLE_HEALER_BASE;
            isHealer[slot] = !isHealer[slot];
            drawUI();
        } else if (action == ACTION_START_GAME) {
            startGame();
        }
    }
    
    private void drawUI() {
        buttonAreas.clear();
        GreenfootImage bg = new GreenfootImage(OVERLAY_WIDTH, OVERLAY_HEIGHT);
        
        // Semi-transparent background with border
        bg.setColor(new Color(15, 20, 30, 210));
        bg.fill();
        bg.setColor(new Color(70, 130, 200));
        for (int i = 0; i < 2; i++) {
            bg.drawRect(i, i, OVERLAY_WIDTH - 1 - 2*i, OVERLAY_HEIGHT - 1 - 2*i);
        }
        
        // Title
        bg.setColor(Color.WHITE);
        bg.setFont(new Font("Arial", true, false, 22));
        String title = "Select Your Mech Squad";
        bg.drawString(title, centerX - 105, 32);
        
        // Instructions
        bg.setFont(new Font("Arial", false, false, 12));
        bg.setColor(new Color(180, 180, 180));
        bg.drawString("Click mech type to switch  |  Check box to make healer variant", centerX - 175, 52);
        
        // Draw 4 mech slots
        int slotWidth = 140;
        int slotHeight = 170;
        int spacing = 12;
        int totalWidth = maxMechs * slotWidth + (maxMechs - 1) * spacing;
        int startX = centerX - totalWidth / 2;
        int slotY = 65;
        
        for (int i = 0; i < maxMechs; i++) {
            int slotX = startX + i * (slotWidth + spacing);
            drawMechSlot(bg, i, slotX, slotY, slotWidth, slotHeight);
        }
        
        // Start Game button
        int btnX = centerX - 85;
        int btnY = slotY + slotHeight + 15;
        int btnW = 170;
        int btnH = 36;
        
        bg.setColor(new Color(40, 120, 200));
        bg.fillRect(btnX, btnY, btnW, btnH);
        bg.setColor(Color.WHITE);
        bg.drawRect(btnX, btnY, btnW, btnH);
        bg.setFont(new Font("Arial", true, false, 16));
        bg.drawString("Start Battle!", btnX + 40, btnY + 24);
        
        buttonAreas.add(new int[]{btnX, btnY, btnW, btnH, ACTION_START_GAME});
        
        setImage(bg);
    }
    
    private void drawMechSlot(GreenfootImage bg, int index, int x, int y, int width, int height) {
        int type = mechTypes[index];
        boolean healer = isHealer[index];
        
        // Determine display info
        String typeName = (type == 0) ? "Basic" : "Artillery";
        String finalName;
        Color borderColor;
        Color slotBgColor;
        
        if (healer) {
            finalName = (type == 0) ? "AoE Healer" : "Healer";
            borderColor = new Color(100, 200, 100);
            slotBgColor = new Color(25, 50, 30, 180);
        } else {
            finalName = typeName;
            if (type == 0) {
                borderColor = new Color(100, 130, 220);
                slotBgColor = new Color(25, 30, 55, 180);
            } else {
                borderColor = new Color(220, 120, 100);
                slotBgColor = new Color(55, 30, 30, 180);
            }
        }
        
        // Slot background
        bg.setColor(slotBgColor);
        bg.fillRect(x, y, width, height);
        bg.setColor(borderColor);
        bg.drawRect(x, y, width, height);
        bg.drawRect(x+1, y+1, width-2, height-2);
        
        // Mech number
        bg.setColor(Color.WHITE);
        bg.setFont(new Font("Arial", true, false, 13));
        bg.drawString("Mech " + (index + 1), x + width/2 - 25, y + 20);
        
        // Type toggle button
        int typeBtnX = x + 15;
        int typeBtnY = y + 30;
        int typeBtnW = width - 30;
        int typeBtnH = 32;
        
        bg.setColor(new Color(50, 50, 70));
        bg.fillRect(typeBtnX, typeBtnY, typeBtnW, typeBtnH);
        bg.setColor(borderColor);
        bg.drawRect(typeBtnX, typeBtnY, typeBtnW, typeBtnH);
        
        bg.setColor(Color.WHITE);
        bg.setFont(new Font("Arial", true, false, 14));
        int textX = typeBtnX + (typeBtnW - typeName.length() * 8) / 2;
        bg.drawString(typeName, textX, typeBtnY + 22);
        
        buttonAreas.add(new int[]{typeBtnX, typeBtnY, typeBtnW, typeBtnH, ACTION_TOGGLE_TYPE_BASE + index});
        
        // Small hint under type button
        bg.setFont(new Font("Arial", false, false, 9));
        bg.setColor(new Color(140, 140, 140));
        bg.drawString("(click to change)", x + width/2 - 38, typeBtnY + typeBtnH + 12);
        
        // Final mech name display
        bg.setFont(new Font("Arial", true, false, 15));
        bg.setColor(borderColor);
        int nameX = x + (width - finalName.length() * 9) / 2;
        bg.drawString(finalName, nameX, y + 100);
        
        // Healer checkbox
        int checkX = x + 20;
        int checkY = y + height - 45;
        int checkSize = 18;
        
        bg.setColor(new Color(60, 60, 80));
        bg.fillRect(checkX, checkY, checkSize, checkSize);
        bg.setColor(healer ? new Color(100, 200, 100) : new Color(120, 120, 140));
        bg.drawRect(checkX, checkY, checkSize, checkSize);
        
        if (healer) {
            // Draw checkmark
            bg.setColor(new Color(100, 220, 100));
            bg.drawLine(checkX + 3, checkY + 9, checkX + 7, checkY + 14);
            bg.drawLine(checkX + 7, checkY + 14, checkX + 15, checkY + 4);
            bg.drawLine(checkX + 3, checkY + 10, checkX + 7, checkY + 15);
            bg.drawLine(checkX + 7, checkY + 15, checkX + 15, checkY + 5);
        }
        
        bg.setFont(new Font("Arial", false, false, 11));
        bg.setColor(healer ? new Color(150, 220, 150) : new Color(160, 160, 160));
        bg.drawString("Healer", checkX + checkSize + 6, checkY + 14);
        
        // Checkbox click area (includes label)
        buttonAreas.add(new int[]{checkX, checkY, width - 40, checkSize + 4, ACTION_TOGGLE_HEALER_BASE + index});
    }
    
    private void startGame() {
        // Build the mech configuration
        // 0 = Basic, 1 = Artillery, 2 = HealerMech, 3 = AoEHealerMech
        int[] mechConfig = new int[maxMechs];
        
        for (int i = 0; i < maxMechs; i++) {
            if (isHealer[i]) {
                if (mechTypes[i] == 0) {
                    mechConfig[i] = 3; // AoEHealerMech (from Basic)
                } else {
                    mechConfig[i] = 2; // HealerMech (from Artillery)
                }
            } else {
                mechConfig[i] = mechTypes[i]; // 0 = Basic, 1 = Artillery
            }
        }
        
        // Store the configuration globally
        MechConfiguration.setConfig(mechConfig);
        
        // Remove self from world and notify callback
        World world = getWorld();
        if (world != null) {
            world.removeObject(this);
        }
        
        if (callback != null) {
            callback.onSelectionComplete(mechConfig);
        }
    }
}
