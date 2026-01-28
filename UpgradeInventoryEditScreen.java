import greenfoot.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Full-screen overlay for editing upgrade inventory.
 * Shows all mechs with their current stats on the left side.
 * 
 * @author Adam Fung, Joshua Stevens
 */
public class UpgradeInventoryEditScreen extends Actor {
    private static final int PANEL_PADDING = 20;
    private static final int LEFT_PANEL_WIDTH = 300;
    private static final int HEADER_HEIGHT = 40;
    private static final int ENTRY_HEIGHT = 90;
    private static final int ENTRY_GAP = 10;
    private static final int BUTTON_WIDTH = 120;
    private static final int BUTTON_HEIGHT = 28;
    private static final int UNEQUIP_BUTTON_WIDTH = 90;
    private static final int UNEQUIP_BUTTON_HEIGHT = 26;
    private static final int SLOT_GAP = 12;
    private static final int SLOT_HEIGHT = 70;
    private static final int INVENTORY_ENTRY_HEIGHT = 72;
    private static final int INVENTORY_ENTRY_GAP = 8;
    private static final int INVENTORY_BUTTON_WIDTH = 84;
    private static final int INVENTORY_BUTTON_HEIGHT = 22;
    private static final int SCROLL_SPEED = 20;

    private static final Color OVERLAY_COLOR = new Color(10, 10, 15, 230);
    private static final Color PANEL_COLOR = new Color(25, 30, 40, 230);
    private static final Color PANEL_BORDER_COLOR = new Color(70, 90, 120);
    private static final Color HEADER_TEXT_COLOR = new Color(240, 240, 240);
    private static final Color ENTRY_COLOR = new Color(35, 40, 55);
    private static final Color ENTRY_BORDER_COLOR = new Color(80, 100, 130);
    private static final Color ENTRY_SELECTED_COLOR = new Color(60, 70, 90);
    private static final Color STAT_TEXT_COLOR = new Color(200, 200, 210);
    private static final Color BUTTON_COLOR = new Color(60, 90, 130);
    private static final Color BUTTON_HOVER_COLOR = new Color(80, 110, 150);
    private static final Color BUTTON_TEXT_COLOR = new Color(240, 240, 240);
    private static final Color SLOT_COLOR = new Color(45, 50, 65);
    private static final Color SLOT_BORDER_COLOR = new Color(120, 140, 170);
    private static final Color INVENTORY_COLOR = new Color(30, 35, 45);
    private static final Color UNEQUIP_BUTTON_COLOR = new Color(100, 70, 70);
    private static final Color UNEQUIP_BUTTON_HOVER_COLOR = new Color(130, 90, 90);
    private static final Color INCOMPATIBLE_COLOR = new Color(80, 60, 60);
    private static final Color INCOMPATIBLE_BORDER_COLOR = new Color(120, 80, 80);
    private static final Color INCOMPATIBLE_TEXT_COLOR = new Color(255, 100, 100);
    private static final Color DISABLED_BUTTON_COLOR = new Color(60, 60, 60);
    private static final Color DISABLED_BUTTON_TEXT_COLOR = new Color(120, 120, 120);
    private static final int ERROR_MESSAGE_DURATION = 120; // frames to show error message

    private final GameWorld gameWorld;
    private int overlayWidth;
    private int overlayHeight;
    private Mech selectedMech;
    private int selectedSlotIndex = -1;
    private final List<MechArea> mechAreas = new ArrayList<>();
    private final List<ClickArea> slotAreas = new ArrayList<>();
    private final List<ClickArea> unequipButtonAreas = new ArrayList<>();
    private final List<InventoryEntryArea> inventoryEntryAreas = new ArrayList<>();
    private String errorMessage = null;
    private int errorMessageTimer = 0;
    private int leftPanelScrollOffset = 0;
    private int rightPanelScrollOffset = 0;
    private int inventoryScrollOffset = 0;
    private int lastMouseX = -1;
    private int lastMouseY = -1;

    public UpgradeInventoryEditScreen(GameWorld gameWorld) {
        this.gameWorld = gameWorld;
        this.overlayWidth = gameWorld.getWidth();
        this.overlayHeight = gameWorld.getHeight();
        updateImage();
    }

    @Override
    public void act() {
        // Update error message timer
        if (errorMessageTimer > 0) {
            errorMessageTimer--;
            if (errorMessageTimer == 0) {
                errorMessage = null;
                updateImage();
            }
        }
        
        cacheMousePosition();

        if (handleScrollInput()) {
            return;
        }

        if (Greenfoot.mouseClicked(null)) {
            if (handleMechSelection()) {
                return;
            }
            if (selectedSlotIndex >= 0) {
                if (handleUnequipSelection()) {
                    return;
                }
                if (handleInventorySelection()) {
                    return;
                }
            } else if (handleSlotSelection()) {
                return;
            }
            if (isMouseOverBackButton()) {
                if (getWorld() != null) {
                    getWorld().removeObject(this);
                }
            }
        }
    }

    private void updateImage() {
        leftPanelScrollOffset = clampScroll(leftPanelScrollOffset, getLeftPanelMaxScroll());
        rightPanelScrollOffset = clampScroll(rightPanelScrollOffset, getRightPanelMaxScroll());
        inventoryScrollOffset = clampScroll(inventoryScrollOffset, getInventoryMaxScroll());
        GreenfootImage image = new GreenfootImage(overlayWidth, overlayHeight);
        image.setColor(OVERLAY_COLOR);
        image.fill();

        if (selectedSlotIndex >= 0) {
            drawInventoryOverlay(image);
        } else {
            drawLeftPanel(image);
            drawRightPanel(image);
        }
        String tutorialMessage = gameWorld.getTutorialCustomizationMessage();
        if (tutorialMessage != null) {
            drawTutorialMessage(image, tutorialMessage);
        }
        drawBackButton(image);

        setImage(image);
    }

    private void drawLeftPanel(GreenfootImage image) {
        int panelX = PANEL_PADDING;
        int panelY = PANEL_PADDING;
        int panelHeight = overlayHeight - PANEL_PADDING * 2;

        image.setColor(PANEL_COLOR);
        image.fillRect(panelX, panelY, LEFT_PANEL_WIDTH, panelHeight);
        image.setColor(PANEL_BORDER_COLOR);
        image.drawRect(panelX, panelY, LEFT_PANEL_WIDTH - 1, panelHeight - 1);

        image.setColor(HEADER_TEXT_COLOR);
        image.setFont(new Font("SansSerif", true, false, 18));
        image.drawString("Mech Stats", panelX + 12, panelY + 26);

        List<Mech> mechs = getMechs();
        mechAreas.clear();
        int y = panelY + HEADER_HEIGHT - leftPanelScrollOffset;
        int visibleTop = panelY + HEADER_HEIGHT;
        int visibleBottom = panelY + panelHeight;
        for (Mech mech : mechs) {
            if (y + ENTRY_HEIGHT < visibleTop) {
                y += ENTRY_HEIGHT + ENTRY_GAP;
                continue;
            }
            if (y > visibleBottom) {
                break;
            }
            drawMechEntry(image, mech, panelX + 10, y, LEFT_PANEL_WIDTH - 20, ENTRY_HEIGHT);
            mechAreas.add(new MechArea(mech, panelX + 10, y, LEFT_PANEL_WIDTH - 20, ENTRY_HEIGHT));
            y += ENTRY_HEIGHT + ENTRY_GAP;
        }
    }

    private void drawMechEntry(GreenfootImage image, Mech mech, int x, int y, int width, int height) {
        image.setColor(mech == selectedMech ? ENTRY_SELECTED_COLOR : ENTRY_COLOR);
        image.fillRect(x, y, width, height);
        image.setColor(ENTRY_BORDER_COLOR);
        image.drawRect(x, y, width - 1, height - 1);

        image.setColor(HEADER_TEXT_COLOR);
        image.setFont(new Font("SansSerif", true, false, 14));
        image.drawString(mech.getDisplayName(), x + 8, y + 18);

        image.setColor(STAT_TEXT_COLOR);
        image.setFont(new Font("SansSerif", false, false, 12));
        int lineY = y + 36;
        image.drawString("Health: " + mech.getHealth() + "/" + mech.getMaxHealth(), x + 8, lineY);
        lineY += 16;
        image.drawString("Move Range: " + mech.getEffectiveMoveRange(), x + 8, lineY);
        lineY += 16;
        image.drawString("Movement Left: " + mech.getMovesLeft(), x + 8, lineY);
        lineY += 16;
        image.drawString("Attacks Left: " + mech.getAttacksLeft(), x + 8, lineY);
    }
    
    private void drawTutorialMessage(GreenfootImage image, String message) {
        int maxWidth = overlayWidth - (PANEL_PADDING * 2);
        Font font = new Font("SansSerif", true, false, 14);
        image.setFont(font);
        image.setColor(new Color(220, 220, 230));
        String[] words = message.split(" ");
        StringBuilder line = new StringBuilder();
        int x = PANEL_PADDING;
        int y = PANEL_PADDING + 18;

        for (String word : words) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            GreenfootImage measure = new GreenfootImage(candidate, 14, Color.WHITE, new Color(0, 0, 0, 0));
            if (measure.getWidth() > maxWidth && line.length() > 0) {
                image.drawString(line.toString(), x, y);
                line = new StringBuilder(word);
                y += 18;
            } else {
                line = new StringBuilder(candidate);
            }
        }

        if (line.length() > 0) {
            image.drawString(line.toString(), x, y);
        }
    }

    private void drawRightPanel(GreenfootImage image) {
        int panelX = PANEL_PADDING * 2 + LEFT_PANEL_WIDTH;
        int panelY = PANEL_PADDING;
        int panelWidth = overlayWidth - panelX - PANEL_PADDING;
        int panelHeight = overlayHeight - PANEL_PADDING * 2;

        image.setColor(PANEL_COLOR);
        image.fillRect(panelX, panelY, panelWidth, panelHeight);
        image.setColor(PANEL_BORDER_COLOR);
        image.drawRect(panelX, panelY, panelWidth - 1, panelHeight - 1);

        image.setColor(HEADER_TEXT_COLOR);
        image.setFont(new Font("SansSerif", true, false, 18));
        image.drawString("Upgrade Slots", panelX + 12, panelY + 26);

        slotAreas.clear();
        unequipButtonAreas.clear();
        if (selectedMech == null) {
            image.setColor(STAT_TEXT_COLOR);
            image.setFont(new Font("SansSerif", false, false, 12));
            image.drawString("Select a mech to edit its upgrade slots.", panelX + 12, panelY + HEADER_HEIGHT + 20);
            return;
        }

        int slotCount = selectedMech.getMaxUpgradeSlots();
        int slotsTop = panelY + HEADER_HEIGHT;
        int slotWidth = (panelWidth - SLOT_GAP * 3) / 2;
        for (int i = 0; i < slotCount; i++) {
            int row = i / 2;
            int col = i % 2;
            int slotX = panelX + SLOT_GAP + col * (slotWidth + SLOT_GAP);
            int slotY = slotsTop + row * (SLOT_HEIGHT + SLOT_GAP) - rightPanelScrollOffset;
            drawUpgradeSlot(image, i, slotX, slotY, slotWidth, SLOT_HEIGHT);
            slotAreas.add(new ClickArea(slotX, slotY, slotWidth, SLOT_HEIGHT));
        }
    }

    private void drawUpgradeSlot(GreenfootImage image, int index, int x, int y, int width, int height) {
        boolean isSelected = index == selectedSlotIndex;
        image.setColor(isSelected ? ENTRY_SELECTED_COLOR : SLOT_COLOR);
        image.fillRect(x, y, width, height);
        image.setColor(SLOT_BORDER_COLOR);
        image.drawRect(x, y, width - 1, height - 1);

        image.setColor(HEADER_TEXT_COLOR);
        image.setFont(new Font("SansSerif", true, false, 12));
        image.drawString("Slot " + (index + 1), x + 8, y + 16);

        Reward reward = selectedMech != null ? selectedMech.getUpgradeAtSlot(index) : null;

        image.setColor(STAT_TEXT_COLOR);
        image.setFont(new Font("SansSerif", false, false, 12));
        if (reward == null) {
            image.drawString("Empty", x + 8, y + 36);
        } else {
            drawWrappedText(image, reward.description, x + 8, y + 32, width - 16, height - 32);
        }
    }

    private void drawInventoryOverlay(GreenfootImage image) {
        mechAreas.clear();
        slotAreas.clear();
        unequipButtonAreas.clear();
        inventoryEntryAreas.clear();
        int panelX = PANEL_PADDING;
        int panelY = PANEL_PADDING;
        int panelWidth = overlayWidth - PANEL_PADDING * 2;
        int panelHeight = overlayHeight - PANEL_PADDING * 2;

        image.setColor(PANEL_COLOR);
        image.fillRect(panelX, panelY, panelWidth, panelHeight);
        image.setColor(PANEL_BORDER_COLOR);
        image.drawRect(panelX, panelY, panelWidth - 1, panelHeight - 1);

        int slotWidth = 220;
        int slotHeight = SLOT_HEIGHT;
        int slotX = panelX + SLOT_GAP;
        int slotY = panelY + SLOT_GAP;
        drawUpgradeSlot(image, selectedSlotIndex, slotX, slotY, slotWidth, slotHeight);
        
        Reward slotReward = selectedMech != null ? selectedMech.getUpgradeAtSlot(selectedSlotIndex) : null;
        int unequipX = slotX + slotWidth + SLOT_GAP;
        int unequipY = slotY + (slotHeight - UNEQUIP_BUTTON_HEIGHT) / 2;
        drawUnequipButton(image, unequipX, unequipY, slotReward != null);
        unequipButtonAreas.add(new ClickArea(unequipX, unequipY, UNEQUIP_BUTTON_WIDTH, UNEQUIP_BUTTON_HEIGHT));

        int inventoryX = panelX + SLOT_GAP;
        int inventoryY = slotY + slotHeight + SLOT_GAP;
        int inventoryWidth = panelWidth - SLOT_GAP * 2;
        int inventoryHeight = panelHeight - (inventoryY - panelY) - SLOT_GAP;

        image.setColor(INVENTORY_COLOR);
        image.fillRect(inventoryX, inventoryY, inventoryWidth, inventoryHeight);
        image.setColor(PANEL_BORDER_COLOR);
        image.drawRect(inventoryX, inventoryY, inventoryWidth - 1, inventoryHeight - 1);

        image.setColor(HEADER_TEXT_COLOR);
        image.setFont(new Font("SansSerif", true, false, 16));
        image.drawString("Upgrade Inventory", inventoryX + 10, inventoryY + 22);

        List<Reward> storedUpgrades = UpgradeInventory.getStoredUpgrades();
        int entryY = inventoryY + 48 - inventoryScrollOffset;
        int visibleTop = inventoryY + 48;
        int visibleBottom = inventoryY + inventoryHeight;
        if (storedUpgrades.isEmpty()) {
            image.setColor(STAT_TEXT_COLOR);
            image.setFont(new Font("SansSerif", false, false, 12));
            image.drawString("No stored upgrades.", inventoryX + 10, entryY + 18);
            return;
        }

        image.setFont(new Font("SansSerif", false, false, 12));
        for (Reward reward : storedUpgrades) {
            if (entryY + INVENTORY_ENTRY_HEIGHT < visibleTop) {
                entryY += INVENTORY_ENTRY_HEIGHT + INVENTORY_ENTRY_GAP;
                continue;
            }
            if (entryY > visibleBottom) {
                break;
            }
            
            // Check compatibility with selected mech
            boolean isCompatible = selectedMech == null || reward.isCompatibleWith(selectedMech);
            
            // Draw entry background with appropriate color
            image.setColor(isCompatible ? ENTRY_COLOR : INCOMPATIBLE_COLOR);
            image.fillRect(inventoryX + 10, entryY, inventoryWidth - 20, INVENTORY_ENTRY_HEIGHT);
            image.setColor(isCompatible ? ENTRY_BORDER_COLOR : INCOMPATIBLE_BORDER_COLOR);
            image.drawRect(inventoryX + 10, entryY, inventoryWidth - 21, INVENTORY_ENTRY_HEIGHT - 1);

            image.setColor(HEADER_TEXT_COLOR);
            image.drawString("Stored Upgrade", inventoryX + 18, entryY + 16);
            
            // Show incompatibility warning if not compatible
            if (!isCompatible && selectedMech != null) {
                image.setColor(INCOMPATIBLE_TEXT_COLOR);
                image.setFont(new Font("SansSerif", false, false, 10));
                String reason = reward.getIncompatibilityReason(selectedMech);
                image.drawString(reason, inventoryX + 120, entryY + 16);
                image.setFont(new Font("SansSerif", false, false, 12));
            }
            
            image.setColor(STAT_TEXT_COLOR);
            drawWrappedText(image, reward.description, inventoryX + 18, entryY + 32, inventoryWidth - 36, INVENTORY_ENTRY_HEIGHT - 34);
            int buttonX = inventoryX + inventoryWidth - INVENTORY_BUTTON_WIDTH - 18;
            int buttonY = entryY + (INVENTORY_ENTRY_HEIGHT - INVENTORY_BUTTON_HEIGHT) / 2;
            boolean hovered = isMouseOver(buttonX, buttonY, INVENTORY_BUTTON_WIDTH, INVENTORY_BUTTON_HEIGHT);
            
            // Draw button with disabled style if incompatible
            if (isCompatible) {
                image.setColor(hovered ? BUTTON_HOVER_COLOR : BUTTON_COLOR);
            } else {
                image.setColor(DISABLED_BUTTON_COLOR);
            }
            image.fillRect(buttonX, buttonY, INVENTORY_BUTTON_WIDTH, INVENTORY_BUTTON_HEIGHT);
            image.setColor(PANEL_BORDER_COLOR);
            image.drawRect(buttonX, buttonY, INVENTORY_BUTTON_WIDTH - 1, INVENTORY_BUTTON_HEIGHT - 1);
            image.setColor(isCompatible ? BUTTON_TEXT_COLOR : DISABLED_BUTTON_TEXT_COLOR);
            image.drawString("Equip", buttonX + 18, buttonY + 15);
            inventoryEntryAreas.add(new InventoryEntryArea(reward, buttonX, buttonY, INVENTORY_BUTTON_WIDTH, INVENTORY_BUTTON_HEIGHT));
            entryY += INVENTORY_ENTRY_HEIGHT + INVENTORY_ENTRY_GAP;
        }
        
        // Draw error message if present
        if (errorMessage != null) {
            drawErrorMessage(image);
        }
    }
    
    private void drawUnequipButton(GreenfootImage image, int x, int y, boolean enabled) {
        boolean hovered = isMouseOver(x, y, UNEQUIP_BUTTON_WIDTH, UNEQUIP_BUTTON_HEIGHT);
        Color baseColor = enabled ? UNEQUIP_BUTTON_COLOR : ENTRY_BORDER_COLOR;
        Color hoverColor = enabled ? UNEQUIP_BUTTON_HOVER_COLOR : ENTRY_BORDER_COLOR;
        image.setColor(hovered ? hoverColor : baseColor);
        image.fillRect(x, y, UNEQUIP_BUTTON_WIDTH, UNEQUIP_BUTTON_HEIGHT);
        image.setColor(PANEL_BORDER_COLOR);
        image.drawRect(x, y, UNEQUIP_BUTTON_WIDTH - 1, UNEQUIP_BUTTON_HEIGHT - 1);
        image.setColor(BUTTON_TEXT_COLOR);
        image.setFont(new Font("SansSerif", true, false, 12));
        image.drawString("Unequip", x + 10, y + 17);
    }

    private void drawWrappedText(GreenfootImage image, String text, int x, int y, int width, int height) {
        if (text == null || text.isEmpty()) {
            return;
        }
        String[] words = text.split(" ");
        StringBuilder line = new StringBuilder();
        int fontSize = 12;
        int lineHeight = fontSize + 2;
        int currentY = y;
        for (String word : words) {
            String testLine = line.length() == 0 ? word : line + " " + word;
            int testWidth = testLine.length() * (fontSize / 2);
            if (testWidth > width && line.length() > 0) {
                image.drawString(line.toString(), x, currentY);
                line = new StringBuilder(word);
                currentY += lineHeight;
                if (currentY > y + height) {
                    return;
                }
            } else {
                line = new StringBuilder(testLine);
            }
        }
        if (currentY <= y + height) {
            image.drawString(line.toString(), x, currentY);
        }
    }

    private boolean handleMechSelection() {
        MouseInfo mouse = Greenfoot.getMouseInfo();
        if (mouse == null) {
            return false;
        }
        int mx = mouse.getX();
        int my = mouse.getY();
        for (MechArea area : mechAreas) {
            if (area.contains(mx, my)) {
                if (selectedMech != area.mech) {
                    selectedMech = area.mech;
                    selectedSlotIndex = -1;
                }
                updateImage();
                return true;
            }
        }
        return false;
    }

    private boolean handleSlotSelection() {
        if (selectedMech == null) {
            return false;
        }
        MouseInfo mouse = Greenfoot.getMouseInfo();
        if (mouse == null) {
            return false;
        }
        int mx = mouse.getX();
        int my = mouse.getY();
        for (int i = 0; i < slotAreas.size(); i++) {
            if (slotAreas.get(i).contains(mx, my)) {
                selectedSlotIndex = i;
                inventoryScrollOffset = 0;
                updateImage();
                return true;
            }
        }
        return false;
    }
    
    private boolean handleUnequipSelection() {
        MouseInfo mouse = Greenfoot.getMouseInfo();
        if (mouse == null || selectedMech == null) {
            return false;
        }
        int mx = mouse.getX();
        int my = mouse.getY();
        if (unequipButtonAreas.isEmpty()) {
            return false;
        }
        ClickArea unequipArea = unequipButtonAreas.get(0);
        if (!unequipArea.contains(mx, my)) {
            return false;
        }
        Reward removed = selectedMech.removeUpgradeAt(selectedSlotIndex, gameWorld);
        if (removed != null) {
            UpgradeInventory.addUpgrade(removed);
            MechHealthPersistence.saveMechStats(selectedMech);
        }
        updateImage();
        return true;
    }

    private boolean handleInventorySelection() {
        MouseInfo mouse = Greenfoot.getMouseInfo();
        if (mouse == null || selectedMech == null) {
            return false;
        }
        int mx = mouse.getX();
        int my = mouse.getY();
        for (InventoryEntryArea area : inventoryEntryAreas) {
            if (area.contains(mx, my)) {
                // Check compatibility before equipping
                if (!area.reward.isCompatibleWith(selectedMech)) {
                    // Show error message explaining why it can't be equipped
                    errorMessage = area.reward.getIncompatibilityReason(selectedMech);
                    errorMessageTimer = ERROR_MESSAGE_DURATION;
                    updateImage();
                    return true;
                }
                
                Reward previous = selectedMech.replaceUpgrade(selectedSlotIndex, area.reward, gameWorld);
                if (previous != null) {
                    UpgradeInventory.addUpgrade(previous);
                }
                UpgradeInventory.removeUpgrade(area.reward);
                MechHealthPersistence.saveMechStats(selectedMech);
                updateImage();
                return true;
            }
        }
        return false;
    }
    
    private boolean handleScrollInput() {
        int scrollDelta = getScrollDelta();
        if (scrollDelta == 0) {
            return false;
        }
        int mouseX = lastMouseX;
        int mouseY = lastMouseY;
        if (mouseX < 0 || mouseY < 0) {
            return false;
        }
        
        if (isMouseOverRightPanel(mouseX, mouseY)) {
            int maxScroll = getRightPanelMaxScroll();
            if (maxScroll == 0) {
                return false;
            }
            rightPanelScrollOffset = clampScroll(rightPanelScrollOffset + scrollDelta * SCROLL_SPEED, maxScroll);
            updateImage();
            return true;
        }
        
        if (selectedSlotIndex >= 0) {
            if (!isMouseOverInventoryList(mouseX, mouseY)) {
                return false;
            }
            int maxScroll = getInventoryMaxScroll();
            if (maxScroll == 0) {
                return false;
            }
            inventoryScrollOffset = clampScroll(inventoryScrollOffset + scrollDelta * SCROLL_SPEED, maxScroll);
            updateImage();
            return true;
        }
        
        if (!isMouseOverLeftPanel(mouseX, mouseY)) {
            return false;
        }
        
        int maxScroll = getLeftPanelMaxScroll();
        if (maxScroll == 0) {
            return false;
        }
        leftPanelScrollOffset = clampScroll(leftPanelScrollOffset + scrollDelta * SCROLL_SPEED, maxScroll);
        updateImage();
        return true;
    }


    private void drawErrorMessage(GreenfootImage image) {
        if (errorMessage == null) return;
        
        int msgWidth = 400;
        int msgHeight = 40;
        int msgX = (overlayWidth - msgWidth) / 2;
        int msgY = overlayHeight - PANEL_PADDING - msgHeight - 10;
        
        // Draw error background
        image.setColor(new Color(80, 30, 30, 230));
        image.fillRect(msgX, msgY, msgWidth, msgHeight);
        image.setColor(new Color(200, 80, 80));
        image.drawRect(msgX, msgY, msgWidth - 1, msgHeight - 1);
        
        // Draw error text
        image.setColor(new Color(255, 200, 200));
        image.setFont(new Font("SansSerif", true, false, 14));
        GreenfootImage label = new GreenfootImage(errorMessage, 14, new Color(255, 200, 200), new Color(0, 0, 0, 0));
        int textX = msgX + (msgWidth - label.getWidth()) / 2;
        int textY = msgY + (msgHeight - label.getHeight()) / 2;
        image.drawImage(label, textX, textY);
    }

    private void drawBackButton(GreenfootImage image) {
        int buttonX = overlayWidth - PANEL_PADDING - BUTTON_WIDTH;
        int buttonY = PANEL_PADDING;
        boolean hovered = isMouseOverBackButton();

        image.setColor(hovered ? BUTTON_HOVER_COLOR : BUTTON_COLOR);
        image.fillRect(buttonX, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT);
        image.setColor(PANEL_BORDER_COLOR);
        image.drawRect(buttonX, buttonY, BUTTON_WIDTH - 1, BUTTON_HEIGHT - 1);

        image.setColor(BUTTON_TEXT_COLOR);
        image.setFont(new Font("SansSerif", true, false, 13));
        GreenfootImage label = new GreenfootImage("Back", 13, BUTTON_TEXT_COLOR, new Color(0, 0, 0, 0));
        int textX = buttonX + (BUTTON_WIDTH - label.getWidth()) / 2;
        int textY = buttonY + (BUTTON_HEIGHT - label.getHeight()) / 2;
        image.drawImage(label, textX, textY);
    }

    private boolean isMouseOverBackButton() {
        MouseInfo mouse = Greenfoot.getMouseInfo();
        if (mouse == null) {
            return false;
        }
        int buttonX = overlayWidth - PANEL_PADDING - BUTTON_WIDTH;
        int buttonY = PANEL_PADDING;
        int mx = mouse.getX();
        int my = mouse.getY();
        return mx >= buttonX && mx <= buttonX + BUTTON_WIDTH
            && my >= buttonY && my <= buttonY + BUTTON_HEIGHT;
    }
    
    private boolean isMouseOver(int x, int y, int width, int height) {
        MouseInfo mouse = Greenfoot.getMouseInfo();
        if (mouse == null) {
            return false;
        }
        int mx = mouse.getX();
        int my = mouse.getY();
        return mx >= x && mx <= x + width && my >= y && my <= y + height;
    }
    
    private boolean isMouseOverLeftPanel(int mx, int my) {
        int panelX = PANEL_PADDING;
        int panelY = PANEL_PADDING;
        int panelHeight = overlayHeight - PANEL_PADDING * 2;
        return isMouseOver(panelX, panelY, LEFT_PANEL_WIDTH, panelHeight, mx, my);
    }

    private boolean isMouseOverInventoryList(int mx, int my) {
        int panelX = PANEL_PADDING;
        int panelY = PANEL_PADDING;
        int panelWidth = overlayWidth - PANEL_PADDING * 2;
        int panelHeight = overlayHeight - PANEL_PADDING * 2;
        int slotHeight = SLOT_HEIGHT;
        int inventoryX = panelX + SLOT_GAP;
        int inventoryY = panelY + SLOT_GAP + slotHeight + SLOT_GAP;
        int inventoryWidth = panelWidth - SLOT_GAP * 2;
        int inventoryHeight = panelHeight - (inventoryY - panelY) - SLOT_GAP;
        return isMouseOver(inventoryX, inventoryY, inventoryWidth, inventoryHeight, mx, my);
    }
    
    private boolean isMouseOverRightPanel(int mx, int my) {
        int panelX = PANEL_PADDING * 2 + LEFT_PANEL_WIDTH;
        int panelY = PANEL_PADDING;
        int panelWidth = overlayWidth - panelX - PANEL_PADDING;
        int panelHeight = overlayHeight - PANEL_PADDING * 2;
        return isMouseOver(panelX, panelY, panelWidth, panelHeight, mx, my);
    }

    private int getLeftPanelMaxScroll() {
        List<Mech> mechs = getMechs();
        int totalHeight = mechs.size() * (ENTRY_HEIGHT + ENTRY_GAP) - ENTRY_GAP;
        int panelHeight = overlayHeight - PANEL_PADDING * 2;
        int visibleHeight = panelHeight - HEADER_HEIGHT;
        return Math.max(0, totalHeight - visibleHeight);
    }
    
    private int getRightPanelMaxScroll() {
        if (selectedMech == null) {
            return 0;
        }
        int slotCount = selectedMech.getMaxUpgradeSlots();
        int rows = (int) Math.ceil(slotCount / 2.0);
        int totalHeight = rows * (SLOT_HEIGHT + SLOT_GAP) - SLOT_GAP;
        int panelHeight = overlayHeight - PANEL_PADDING * 2;
        int visibleHeight = panelHeight - HEADER_HEIGHT;
        return Math.max(0, totalHeight - visibleHeight);
    }

    private int getInventoryMaxScroll() {
        List<Reward> storedUpgrades = UpgradeInventory.getStoredUpgrades();
        int panelHeight = overlayHeight - PANEL_PADDING * 2;
        int slotHeight = SLOT_HEIGHT;
        int inventoryY = PANEL_PADDING + SLOT_GAP + slotHeight + SLOT_GAP;
        int inventoryHeight = panelHeight - (inventoryY - PANEL_PADDING) - SLOT_GAP;
        int headerOffset = 48;
        int visibleHeight = inventoryHeight - headerOffset;
        int totalHeight = storedUpgrades.size() * (INVENTORY_ENTRY_HEIGHT + INVENTORY_ENTRY_GAP) - INVENTORY_ENTRY_GAP;
        return Math.max(0, totalHeight - visibleHeight);
    }

    private int clampScroll(int value, int maxScroll) {
        if (value < 0) {
            return 0;
        }
        return Math.min(value, maxScroll);
    }

    private int getScrollDelta() {
        int keyDelta = getKeyScrollDelta();
        int wheelDelta = getMouseWheelScrollDelta();
        if (wheelDelta != 0) {
            return wheelDelta;
        }
        return keyDelta;
    }

    private int getKeyScrollDelta() {
        String key = Greenfoot.getKey();
        if (key == null) {
            return 0;
        }
        if (key.equals("up") || key.equals("w")) {
            return -1;
        }
        if (key.equals("down") || key.equals("s")) {
            return 1;
        }
        return 0;
    }

    private int getMouseWheelScrollDelta() {
        try {
            java.lang.reflect.Method wheelMethod = Greenfoot.class.getMethod("mouseWheelMoved", Actor.class);
            Object result = wheelMethod.invoke(null, new Object[] { null });
            if (result == null) {
                return 0;
            }
            if (result instanceof Integer) {
                return (Integer) result;
            }
            try {
                java.lang.reflect.Method rotationMethod = result.getClass().getMethod("getWheelRotation");
                Object rotation = rotationMethod.invoke(result);
                if (rotation instanceof Integer) {
                    return (Integer) rotation;
                }
            } catch (NoSuchMethodException ignored) {
                return 0;
            }
        } catch (ReflectiveOperationException ignored) {
            return 0;
        }
        return 0;
    }

    private boolean isMouseOver(int x, int y, int width, int height, int mx, int my) {
        return mx >= x && mx <= x + width && my >= y && my <= y + height;
    }

    private void cacheMousePosition() {
        MouseInfo mouse = Greenfoot.getMouseInfo();
        if (mouse == null) {
            return;
        }
        lastMouseX = mouse.getX();
        lastMouseY = mouse.getY();
    }


    private List<Mech> getMechs() {
        if (gameWorld == null) {
            return new ArrayList<>();
        }
        return gameWorld.getAllMechs();
    }

    private static class ClickArea {
        private final int x;
        private final int y;
        private final int width;
        private final int height;

        private ClickArea(int x, int y, int width, int height) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
        }

        protected boolean contains(int mx, int my) {
            return mx >= x && mx <= x + width && my >= y && my <= y + height;
        }
    }

    private static class MechArea extends ClickArea {
        private final Mech mech;

        private MechArea(Mech mech, int x, int y, int width, int height) {
            super(x, y, width, height);
            this.mech = mech;
        }
    }
    
    private static class InventoryEntryArea extends ClickArea {
        private final Reward reward;

        private InventoryEntryArea(Reward reward, int x, int y, int width, int height) {
            super(x, y, width, height);
            this.reward = reward;
        }
    }
}