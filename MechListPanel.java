import greenfoot.*;
import java.util.ArrayList;
import java.util.List;

/**
 * A panel displaying all alive mechs with their stats.
 * Allows clicking on a mech entry to select it.
 * Shows: Health, Movement Left, Attacks Left for each mech.
 * 
 * @author Joshua Stevens 
 */
public class MechListPanel extends Actor {
    private static final int PANEL_WIDTH = 220;
    private static final int ENTRY_HEIGHT = 60;
    private static final int PADDING = 8;
    private static final int HEADER_HEIGHT = 24;
    private static final int INVENTORY_SLOT_HEIGHT = 50;
    private static final int INVENTORY_SLOT_GAP = 6;
    
    private static final Color BACKGROUND_COLOR = new Color(30, 30, 40, 230);
    private static final Color HEADER_COLOR = new Color(50, 50, 70);
    private static final Color ENTRY_COLOR = new Color(40, 40, 55);
    private static final Color SELECTED_COLOR = new Color(60, 80, 100);
    private static final Color HOVER_COLOR = new Color(50, 60, 75);
    private static final Color TEXT_COLOR = new Color(220, 220, 220);
    private static final Color STAT_COLOR = new Color(180, 180, 180);
    private static final Color HEALTH_COLOR = new Color(100, 200, 100);
    private static final Color HEALTH_LOW_COLOR = new Color(200, 100, 100);
    private static final Color MOVE_COLOR = new Color(100, 150, 255);
    private static final Color ATTACK_COLOR = new Color(255, 150, 100);
    private static final Color INVENTORY_SLOT_COLOR = new Color(45, 45, 60);
    private static final Color INVENTORY_BORDER_COLOR = new Color(90, 110, 140);
        
    private List<Mech> cachedMechs = new ArrayList<>();
    private int hoveredIndex = -1;
    private int panelHeight;
    
    public MechListPanel() {
        updatePanel();
    }
    
    /**
     * Called by the Greenfoot framework on each frame.
     * Updates the mech list panel and handles mouse input for selection.
     */
    @Override
    public void act() {
        if (getWorld() == null) return;
        
        GameWorld world = (GameWorld) getWorld();
        
        if (isInventoryMode()) {
            hoveredIndex = -1;
            updatePanel();
            return;
        }
        
        List<Mech> currentMechs = getAliveMechs(world);
        
        // Check if mechs changed
        boolean changed = currentMechs.size() != cachedMechs.size();
        if (!changed) {
            for (int i = 0; i < currentMechs.size(); i++) {
                Mech m = currentMechs.get(i);
                if (i >= cachedMechs.size() || cachedMechs.get(i) != m) {
                    changed = true;
                    break;
                }
            }
        }
        
        // Check for stat changes
        if (!changed) {
            for (Mech m : currentMechs) {
                // Stats may have changed - always refresh
                changed = true;
                break;
            }
        }
        
        handleMouseHover();
        handleMouseClick();
        
        // Always update to reflect current stats
        updatePanel();
    }
    
    private List<Mech> getAliveMechs(GameWorld world) {
        List<Mech> alive = new ArrayList<>();
        for (Mech m : world.getObjects(Mech.class)) {
            if (!m.isDead()) {
                alive.add(m);
            }
        }
        return alive;
    }
    
    private void handleMouseHover() {
        MouseInfo mouse = Greenfoot.getMouseInfo();
        if (mouse == null) return;
        
        int mx = mouse.getX();
        int my = mouse.getY();
        
        int panelLeft = getX() - PANEL_WIDTH / 2;
        int panelRight = getX() + PANEL_WIDTH / 2;
        int panelTop = getY() - panelHeight / 2;
        
        int newHover = -1;
        if (mx >= panelLeft && mx <= panelRight) {
            int relativeY = my - panelTop - HEADER_HEIGHT;
            if (relativeY >= 0) {
                int index = relativeY / ENTRY_HEIGHT;
                if (index >= 0 && index < cachedMechs.size()) {
                    newHover = index;
                }
            }
        }
        
        if (newHover != hoveredIndex) {
            hoveredIndex = newHover;
            updatePanel();
        }
    }
    
    private void handleMouseClick() {
        if (!Greenfoot.mouseClicked(null)) return;
        
        MouseInfo mouse = Greenfoot.getMouseInfo();
        if (mouse == null) return;
        
        int mx = mouse.getX();
        int my = mouse.getY();
        
        int panelLeft = getX() - PANEL_WIDTH / 2;
        int panelRight = getX() + PANEL_WIDTH / 2;
        int panelTop = getY() - panelHeight / 2;
        
        if (mx >= panelLeft && mx <= panelRight) {
            int relativeY = my - panelTop - HEADER_HEIGHT;
            if (relativeY >= 0) {
                int index = relativeY / ENTRY_HEIGHT;
                if (index >= 0 && index < cachedMechs.size()) {
                    GameWorld world = (GameWorld) getWorld();
                    Mech clicked = cachedMechs.get(index);
                    if (!clicked.hasEndedTurn()) {
                        // Select the mech (this handles all indicator updates)
                        world.selectMech(clicked);
                        // Also show the info popup for consistency
                        world.showMechInfo(clicked);
                        updatePanel();
                    }
                }
            }
        }
    }
    
    private void updatePanel() {
        if (getWorld() == null) return;
        
        GameWorld world = (GameWorld) getWorld();
        
        if (isInventoryMode()) {
            updateInventoryPanel();
            return;
        }
        
        cachedMechs = getAliveMechs(world);
        
        panelHeight = HEADER_HEIGHT + cachedMechs.size() * ENTRY_HEIGHT + PADDING * 2;
        if (panelHeight < 100) panelHeight = 100;
        
        GreenfootImage img = new GreenfootImage(PANEL_WIDTH, panelHeight);
        
        // Background
        img.setColor(BACKGROUND_COLOR);
        img.fill();
        
        // Header
        img.setColor(HEADER_COLOR);
        img.fillRect(0, 0, PANEL_WIDTH, HEADER_HEIGHT);
        
        img.setColor(TEXT_COLOR);
        img.setFont(new Font("SansSerif", true, false, 14));
        img.drawString("MECHS", PADDING, 17);
        
        // Draw each mech entry
        Mech selectedMech = world.getSelectedMech();
        int y = HEADER_HEIGHT;
        
        for (int i = 0; i < cachedMechs.size(); i++) {
            Mech mech = cachedMechs.get(i);
            
            // Entry background
            Color bgColor = ENTRY_COLOR;
            if (mech == selectedMech) {
                bgColor = SELECTED_COLOR;
            } else if (i == hoveredIndex) {
                bgColor = HOVER_COLOR;
            }
            
            img.setColor(bgColor);
            img.fillRect(PADDING / 2, y + 2, PANEL_WIDTH - PADDING, ENTRY_HEIGHT - 4);
            
            // Mech name
            img.setColor(TEXT_COLOR);
            img.setFont(new Font("SansSerif", true, false, 12));
            String name = mech.getDisplayName();
            if (mech.hasEndedTurn()) {
                name += " (Done)";
                img.setColor(new Color(120, 120, 120));
            }
            img.drawString(name, PADDING, y + 16);
            
            // Health bar
            int barY = y + 22;
            int barWidth = PANEL_WIDTH - PADDING * 3;
            int barHeight = 8;
            drawStatBar(img, PADDING, barY, barWidth, barHeight, 
                       mech.getHealth(), mech.getMaxHealth(), 
                       mech.getHealth() > mech.getMaxHealth() / 3 ? HEALTH_COLOR : HEALTH_LOW_COLOR,
                       "HP");
            
            // Movement bar
            barY += 12;
            drawStatBar(img, PADDING, barY, barWidth, barHeight,
                       (int) mech.getMovesLeft(), mech.getEffectiveMoveRange(),
                       MOVE_COLOR, "MV");
            
            // Attacks bar
            barY += 12;
            drawStatBar(img, PADDING, barY, barWidth, barHeight,
                       mech.getAttacksLeft(), mech.getAttacksPerTurn(),
                       ATTACK_COLOR, "ATK");
            
            y += ENTRY_HEIGHT;
        }
        
        // Border
        img.setColor(new Color(80, 80, 100));
        img.drawRect(0, 0, PANEL_WIDTH - 1, panelHeight - 1);
        
        setImage(img);
    }
    
    private void updateInventoryPanel() {
        List<Reward> upgrades = UpgradeInventory.getStoredUpgrades();
        int slots = upgrades.size();
        panelHeight = HEADER_HEIGHT + PADDING * 2;
        if (slots > 0) {
            panelHeight += slots * INVENTORY_SLOT_HEIGHT + Math.max(0, slots - 1) * INVENTORY_SLOT_GAP;
        } else {
            panelHeight += 48;
        }
        if (panelHeight < 120) {
            panelHeight = 120;
        }

        GreenfootImage img = new GreenfootImage(PANEL_WIDTH, panelHeight);
        img.setColor(BACKGROUND_COLOR);
        img.fill();

        img.setColor(HEADER_COLOR);
        img.fillRect(0, 0, PANEL_WIDTH, HEADER_HEIGHT);

        img.setColor(TEXT_COLOR);
        img.setFont(new Font("SansSerif", true, false, 14));
        img.drawString("INVENTORY", PADDING, 17);

        int y = HEADER_HEIGHT + PADDING;
        if (upgrades.isEmpty()) {
            img.setColor(TEXT_COLOR);
            img.setFont(new Font("SansSerif", false, false, 12));
            img.drawString("No stored upgrades.", PADDING, y + 20);
        } else {
            for (Reward reward : upgrades) {
                img.setColor(INVENTORY_SLOT_COLOR);
                img.fillRect(PADDING, y, PANEL_WIDTH - PADDING * 2, INVENTORY_SLOT_HEIGHT);
                img.setColor(INVENTORY_BORDER_COLOR);
                img.drawRect(PADDING, y, PANEL_WIDTH - PADDING * 2, INVENTORY_SLOT_HEIGHT);

                drawInventorySlotText(img, reward, PADDING + 6, y + 16);
                y += INVENTORY_SLOT_HEIGHT + INVENTORY_SLOT_GAP;
            }
        }

        img.setColor(new Color(80, 80, 100));
        img.drawRect(0, 0, PANEL_WIDTH - 1, panelHeight - 1);

        setImage(img);
    }

    private void drawInventorySlotText(GreenfootImage img, Reward reward, int x, int y) {
        List<String> lines = formatRewardSummary(reward);
        img.setFont(new Font("SansSerif", true, false, 11));
        img.setColor(TEXT_COLOR);
        if (!lines.isEmpty()) {
            img.drawString(lines.get(0), x, y);
        }

        img.setFont(new Font("SansSerif", false, false, 10));
        int lineY = y + 14;
        for (int i = 1; i < lines.size() && i < 3; i++) {
            img.setColor(STAT_COLOR);
            img.drawString(lines.get(i), x, lineY);
            lineY += 12;
        }
    }

    private List<String> formatRewardSummary(Reward reward) {
        List<String> lines = new ArrayList<>();
        if (reward == null) {
            lines.add("Unknown Upgrade");
            return lines;
        }

        lines.add(formatRewardTitle(reward));

        if (reward.rewardType == Reward.RewardType.STAT_BUFF) {
            for (Reward.StatType type : reward.statBonuses.keySet()) {
                int value = reward.statBonuses.getOrDefault(type, 0);
                if (value != 0) {
                    lines.add(type.displayName + " " + (value > 0 ? "+" : "") + value);
                }
            }
        } else if (reward.rewardType == Reward.RewardType.ATTACK_BUFF) {
            for (Reward.AttackBuffType type : reward.attackBufBonuses.keySet()) {
                int value = reward.attackBufBonuses.getOrDefault(type, 0);
                if (type == Reward.AttackBuffType.TARGETED_LINE_OF_SIGHT) {
                    lines.add("Line of Sight: " + (value > 0 ? "On" : "Off"));
                } else if (value != 0) {
                    String label = type.displayName;
                    String suffix = type == Reward.AttackBuffType.CRIT_RATE ? "%" : "";
                    lines.add(label + " " + (value > 0 ? "+" : "") + value + suffix);
                }
            }
        } else if (reward.rewardType == Reward.RewardType.STATUS_EFFECT) {
            if (reward.statusEffects.isEmpty()) {
                lines.add("Status Effect");
            } else {
                for (StatusEffect effect : reward.statusEffects) {
                    lines.add(toDisplayName(effect.getClass().getSimpleName()));
                }
            }
        }

        if (lines.size() == 1) {
            lines.add("No details");
        }

        return lines;
    }

    private String formatRewardTitle(Reward reward) {
        return switch (reward.rewardType) {
            case STAT_BUFF -> "Stat Buff";
            case ATTACK_BUFF -> "Attack Buff";
            case STATUS_EFFECT -> "Status Effect";
        };
    }

    private String toDisplayName(String name) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (i > 0 && Character.isUpperCase(c) && Character.isLowerCase(name.charAt(i - 1))) {
                builder.append(' ');
            }
            builder.append(c);
        }
        return builder.toString();
    }

    private boolean isInventoryMode() {
        return false;
    }
    
    private void drawStatBar(GreenfootImage img, int x, int y, int width, int height,
                             int current, int max, Color fillColor, String label) {
        // Label
        img.setColor(STAT_COLOR);
        img.setFont(new Font("SansSerif", false, false, 10));
        img.drawString(label, x, y + height - 1);
        
        int labelWidth = 28;
        int barX = x + labelWidth;
        int barW = width - labelWidth - 40;
        
        // Background bar
        img.setColor(new Color(20, 20, 30));
        img.fillRect(barX, y, barW, height);
        
        // Fill bar
        if (max > 0) {
            int fillW = (int)((double) current / max * barW);
            img.setColor(fillColor);
            img.fillRect(barX, y, fillW, height);
        }
        
        // Value text
        img.setColor(TEXT_COLOR);
        img.drawString(current + "/" + max, barX + barW + 4, y + height - 1);
    }
}
