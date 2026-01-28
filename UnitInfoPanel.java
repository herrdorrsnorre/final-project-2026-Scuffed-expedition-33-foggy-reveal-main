import greenfoot.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Displays detailed stats for the currently selected unit on the left sidebar.
 * 
 * @author Adam Fung, Joshua Stevens
 */
public class UnitInfoPanel extends Actor {
    private static final int HEADER_FONT_SIZE = 18;
    private static final int BODY_FONT_SIZE = 16;
    private static final int PADDING = 10;
    private static final int GAP = 4;
    private static final int TOGGLE_HEIGHT = 18;
    private static final int TOGGLE_GAP = 6;
    private static final int EDIT_BUTTON_HEIGHT = 24;
    private static final int BORDER_THICKNESS = 1;
    private static final Color HEADER_COLOR = new Color(255, 255, 255);
    private static final Color BODY_COLOR = new Color(210, 210, 210);
    private static final Color BORDER_COLOR = new Color(60, 60, 80);
    private static final Color TOGGLE_ACTIVE_COLOR = new Color(80, 120, 160);
    private static final Color TOGGLE_INACTIVE_COLOR = new Color(40, 50, 65);
    private static final Color TOGGLE_TEXT_COLOR = new Color(230, 230, 230);
    private static final Color EDIT_BUTTON_COLOR = new Color(70, 90, 120);
    private static final Color EDIT_BUTTON_HOVER_COLOR = new Color(90, 110, 140);
    private static final Color EDIT_BUTTON_TEXT_COLOR = new Color(230, 230, 230);

    private final int panelWidth;
    private final int panelHeight;
    private Unit target;
    private boolean hasTileTarget;
    private int tileTargetX;
    private int tileTargetY;
    private List<String> lastLines = new ArrayList<>();
    private InfoMode infoMode = InfoMode.STATS;
    private boolean editHovered = false;

    private enum InfoMode {
        STATS,
        UPGRADES
    }

    // Scrolling state
    private int scrollOffset = 0;
    private int maxScrollOffset = 0;
    private int totalContentHeight = 0;
    private static final int SCROLL_SPEED = 20;
    private static final int SCROLLBAR_WIDTH = 6;
    private static final Color SCROLLBAR_BG_COLOR = new Color(30, 30, 40);
    private static final Color SCROLLBAR_THUMB_COLOR = new Color(100, 100, 120);

    public UnitInfoPanel(int width, int height) {
        this.panelWidth = width;
        this.panelHeight = height;
        refreshImage(buildLines());
    }

    public void setTarget(Unit target) {
        this.target = target;
        this.infoMode = InfoMode.STATS;
        this.scrollOffset = 0; // Reset scroll when target changes
        refreshImage(buildLines());
        this.hasTileTarget = false;
        refreshImage(buildLines());
    }

    public void setTileTarget(int gx, int gy) {
        this.target = null;
        this.hasTileTarget = true;
        this.tileTargetX = gx;
        this.tileTargetY = gy;
        this.infoMode = InfoMode.STATS;
        this.scrollOffset = 0; // Reset scroll when target changes
    }

    @Override
    public void act() {
        if (target != null && target.getWorld() == null) {
            target = null;
            scrollOffset = 0;
        }

        updateEditHoverState();
        handleEditClick();
        handleToggleClick();
        handleScrolling();

        List<String> lines = buildLines();
        if (!lines.equals(lastLines)) {
            refreshImage(lines);
        }
    }

    private void handleScrolling() {
        // Check if mouse is over this panel
        MouseInfo mouse = Greenfoot.getMouseInfo();
        if (mouse == null) return;
        
        int panelLeft = getX() - panelWidth / 2;
        int panelRight = panelLeft + panelWidth;
        int panelTop = getY() - panelHeight / 2;
        int panelBottom = panelTop + panelHeight;
        
        int mx = mouse.getX();
        int my = mouse.getY();
        
        // Only handle scroll if mouse is over the panel
        if (mx >= panelLeft && mx <= panelRight && my >= panelTop && my <= panelBottom) {
            // Handle mouse wheel scrolling
            // In Greenfoot, we can use key presses as alternative since mouse wheel isn't directly supported
            if (Greenfoot.isKeyDown("up") || Greenfoot.isKeyDown("w")) {
                scrollUp();
            }
            if (Greenfoot.isKeyDown("down") || Greenfoot.isKeyDown("s")) {
                scrollDown();
            }
        }
        
        // Also handle click-and-drag on scrollbar or scroll buttons
        if (Greenfoot.mouseClicked(this)) {
            // Check if clicked on scroll up/down areas
            int scrollAreaTop = panelTop + PADDING + 20; // After header
            int scrollAreaBottom = panelBottom - PADDING - 20;
            int scrollbarX = panelRight - SCROLLBAR_WIDTH - 2;
            
            if (mx >= scrollbarX && mx <= panelRight - 2) {
                if (my < (scrollAreaTop + scrollAreaBottom) / 2) {
                    scrollUp();
                    scrollUp();
                    scrollUp();
                } else {
                    scrollDown();
                    scrollDown();
                    scrollDown();
                }
            }
        }
    }

    private void scrollUp() {
        if (scrollOffset > 0) {
            scrollOffset = Math.max(0, scrollOffset - SCROLL_SPEED);
            refreshImage(buildLines());
        }
    }

    private void scrollDown() {
        if (scrollOffset < maxScrollOffset) {
            scrollOffset = Math.min(maxScrollOffset, scrollOffset + SCROLL_SPEED);
            refreshImage(buildLines());
        }
    }

    private List<String> buildLines() {
        List<String> lines = new ArrayList<>();
        
        if (hasTileTarget) {
            lines.addAll(buildTileEffectLines());
            return lines;
        }

        if (target == null) {
            lines.addAll(buildInventoryLines());
            return lines;
        }

        if (!shouldShowToggle()) {
            infoMode = InfoMode.STATS;
        }

        if (infoMode == InfoMode.UPGRADES && target instanceof Mech mech) {
            lines.addAll(buildUpgradeLines(mech));
            return lines;
        }

        lines.add(target.getDisplayName());
        lines.add("Health: " + target.getHealth() + "/" + target.getMaxHealth());
        lines.add("Move Range: " + target.getEffectiveMoveRange());
        lines.add("Movement Left: " + target.getMovesLeft());
        lines.add("Attacks Per Turn: " + target.getAttacksPerTurn());
        lines.add("Attacks Left: " + target.getAttacksLeft());

        Attack attack = target.getAttack();
        if (attack != null) {
            lines.add("Attack Power: " + target.getModifiedDamage(attack.getDamage()));
            int damageMod = target.getFlatDamageModifier();
            if (damageMod != 0) {
                lines.add("Damage Mod: " + (damageMod > 0 ? "+" : "") + damageMod);
            }
            // Display if this unit heals instead of damages
            if (attack.getIsHeal()) {
                lines.add("Heals: Yes");
            }
            lines.add("Crit Rate: " + formatCritRate(attack.getCritRate()));
            lines.add("Range: " + formatRange(target));
            // Only show min range for non-AoE attacks (AoE attacks don't have min range)
            if (!(attack instanceof AoEAttack)) {
                lines.add("Min Range: " + target.getEffectiveMinAttackRange());
            }
            lines.add("Attack Type: " + formatAttackType(attack));
            lines.addAll(formatAttackDetails(attack));
            
            // Display status effects that this unit's attack can apply
            appendAppliedEffects(lines, attack.getEffects());
        } else {
            lines.add("Attack Power: --");
        }

        appendEffects(lines, target.getActiveEffects());

        return lines;
    }
    
    private List<String> buildInventoryLines() {
        List<String> lines = new ArrayList<>();
        lines.add("Upgrade Inventory");

        List<Reward> upgrades = UpgradeInventory.getStoredUpgrades();
        if (upgrades.isEmpty()) {
            lines.add("No stored upgrades.");
            return lines;
        }

        int index = 1;
        for (Reward reward : upgrades) {
            lines.add("Upgrade " + index + ": " + formatRewardTitle(reward));
            lines.addAll(formatRewardDetails(reward));
            index++;
        }

        return lines;
    }

    private List<String> buildUpgradeLines(Mech mech) {
        List<String> lines = new ArrayList<>();
        lines.add(mech.getDisplayName());
        lines.add("Upgrades: " + mech.getUsedUpgradeSlots() + "/" + mech.getMaxUpgradeSlots());

        List<Reward> upgrades = mech.getEquippedUpgrades();
        if (upgrades.isEmpty()) {
            lines.add("  None");
            return lines;
        }

        int index = 1;
        for (Reward reward : upgrades) {
            lines.add("Upgrade " + index + ": " + formatRewardTitle(reward));
            lines.addAll(formatRewardDetails(reward));
            index++;
        }

        return lines;
    }
    
    private List<String> buildTileEffectLines() {
        List<String> lines = new ArrayList<>();
        GameWorld world = (getWorld() instanceof GameWorld)
            ? (GameWorld) getWorld()
            : null;
        if (world == null) {
            lines.add("Tile Details");
            lines.add("No tile data available.");
            return lines;
        }

        List<TileEffect> effects = world.getTileEffectsAt(tileTargetX, tileTargetY);
        lines.add("Tile Details");
        lines.add("Position: (" + tileTargetX + ", " + tileTargetY + ")");

        if (effects.isEmpty()) {
            lines.add("No active tile effects.");
            return lines;
        }

        for (TileEffect effect : effects) {
            lines.add(formatTileEffectHeader(effect));
            lines.addAll(formatTileEffectDetails(effect));
        }

        return lines;
    }

    private String formatTileEffectHeader(TileEffect effect) {
        String name = toDisplayName(effect.getClass().getSimpleName());
        String duration = formatDuration(effect.getDuration());
        return name + duration;
    }

    private List<String> formatTileEffectDetails(TileEffect effect) {
        List<String> details = new ArrayList<>();
        if (effect instanceof DamageFloorEffect damage) {
            String verb = damage.isHeal() ? "Heals" : "Deals";
            if (damage.getStepDamage() > 0) {
                details.add("  " + verb + " " + damage.getStepDamage() + " on step.");
            }
            if (damage.getTurnStartDamage() > 0) {
                details.add("  " + verb + " " + damage.getTurnStartDamage() + " at turn start.");
            }
            if (damage.getTurnEndDamage() > 0) {
                details.add("  " + verb + " " + damage.getTurnEndDamage() + " at turn end.");
            }
            if (details.isEmpty()) {
                details.add("  " + verb + " 0 damage.");
            }
        } else if (effect instanceof SlowingTileEffect slow) {
            if (slow.isSpeedup()) {
                details.add("  Movement cost: x" + formatMoveCost(1.0 / slow.getValue()) + ".");
                details.add("  Speed boost: " + slow.getValue() + "x.");
            } else {
                details.add("  Movement cost: x" + slow.getValue() + ".");
                details.add("  Movement slow: " + slow.getValue() + "x.");
            }
        } else if (effect instanceof BlockedTileEffect blocked) {
            details.add("  Blocks movement: " + (blocked.getBlocksMovement() ? "Yes" : "No"));
            details.add("  Blocks attacks: " + (blocked.getBlocksAttack() ? "Yes" : "No"));
            details.add("  Blocks sight: " + (blocked.getBlocksSight() ? "Yes" : "No"));
        } else {
            details.add("  Active tile effect.");
        }

        return details;
    }
    
    private String formatRewardTitle(Reward reward) {
        if (reward == null) {
            return "Unknown";
        }
        return switch (reward.rewardType) {
            case STAT_BUFF -> "Stat Buff";
            case ATTACK_BUFF -> "Attack Buff";
            case STATUS_EFFECT -> "Status Effect";
        };
    }

    private List<String> formatRewardDetails(Reward reward) {
        List<String> lines = new ArrayList<>();
        if (reward == null) {
            lines.add("  (no data)");
            return lines;
        }

        if (reward.rewardType == Reward.RewardType.STAT_BUFF) {
            for (java.util.Map.Entry<Reward.StatType, Integer> entry : reward.statBonuses.entrySet()) {
                int value = entry.getValue();
                if (value == 0) {
                    continue;
                }
                String sign = value > 0 ? "+" : "";
                lines.add("  " + entry.getKey().displayName + " " + sign + value);
            }
        } else if (reward.rewardType == Reward.RewardType.ATTACK_BUFF) {
            for (java.util.Map.Entry<Reward.AttackBuffType, Integer> entry : reward.attackBufBonuses.entrySet()) {
                Reward.AttackBuffType type = entry.getKey();
                int value = entry.getValue();
                if (type == Reward.AttackBuffType.TARGETED_LINE_OF_SIGHT) {
                    lines.add("  Line of Sight: " + (value > 0 ? "On" : "Off"));
                } else if (value != 0) {
                    String sign = value > 0 ? "+" : "";
                    String label = type.displayName;
                    if (type == Reward.AttackBuffType.CRIT_RATE) {
                        lines.add("  " + label + " " + sign + value + "%");
                    } else {
                        lines.add("  " + label + " " + sign + value);
                    }
                }
            }
        } else if (reward.rewardType == Reward.RewardType.STATUS_EFFECT) {
            if (reward.statusEffects.isEmpty()) {
                lines.add("  None");
            } else {
                for (StatusEffect effect : reward.statusEffects) {
                    lines.add("  " + toDisplayName(effect.getClass().getSimpleName()));
                    for (String detail : getEffectDetails(effect)) {
                        lines.add("    " + detail);
                    }
                }
            }
        }

        if (lines.isEmpty()) {
            lines.add("  None");
        }

        return lines;
    }

    private String formatMoveCost(double cost) {
        if (cost % 1 == 0) {
            return String.format("%.0f", cost);
        }
        return String.format("%.2f", cost);
    }

    private String formatRange(Unit unit) {
        int minRange = unit.getEffectiveMinAttackRange();
        int maxRange = unit.getEffectiveAttackRange();
        return minRange + "-" + maxRange;
    }

    private String formatCritRate(double critRate) {
        if (critRate % 1 == 0) {
            return String.format("%.0f%%", critRate);
        }
        return String.format("%.1f%%", critRate);
    }

    private String formatAttackType(Attack attack) {
        if (attack instanceof TargetedAttack) {
            return "Targeted";
        }
        if (attack instanceof AoEAttack) {
            return "AoE";
        }
        return "Standard";
    }

    private List<String> formatAttackDetails(Attack attack) {
        List<String> details = new ArrayList<>();
        if (attack instanceof TargetedAttack targeted) {
            details.add("Target Radius: " + targeted.getRadius());
            details.add("Line of Sight: " + (targeted.getLineOfSight() ? "Yes" : "No"));
        } else if (attack instanceof AoEAttack aoe) {
            details.add("AoE Width: " + aoe.getWidth());
        } else {
            int width = attack.getWidth();
            details.add(width > 1 ? "Attack Width: " + width : "Attack Width: 1");
        }
        return details;
    }

    private String formatAttackSize(Attack attack) {
        if (attack instanceof TargetedAttack targeted) {
            return "Radius " + targeted.getRadius();
        }
        int width = attack.getWidth();
        if (width > 1) {
            return "Width " + width;
        }
        return "Single Tile";
    }

    /**
     * Appends a section showing status effects that the unit's attack can apply.
     * Uses reflection to get effect details similar to EnemyBuilder.printEffectDetailsWithReflection().
     */
    private void appendAppliedEffects(List<String> lines, List<StatusEffect> effects) {
        lines.add("Applies Effects:");
        if (effects.isEmpty()) {
            lines.add("  None");
            return;
        }
        for (StatusEffect effect : effects) {
            String effectName = toDisplayName(effect.getClass().getSimpleName());
            lines.add("  " + effectName);
            // Get effect details using reflection
            List<String> details = getEffectDetails(effect);
            for (String detail : details) {
                lines.add("    " + detail);
            }
        }
    }

    /**
     * Uses reflection to extract meaningful details from a status effect.
     */
    private List<String> getEffectDetails(StatusEffect effect) {
        List<String> details = new ArrayList<>();
        try {
            Class<?> clazz = effect.getClass();
            while (clazz != null && clazz != Object.class) {
                for (java.lang.reflect.Field field : clazz.getDeclaredFields()) {
                    field.setAccessible(true);
                    Object value = field.get(effect);
                    String fieldName = field.getName();

                    // Skip internal / irrelevant fields
                    if (fieldName.equals("indicator") || fieldName.equals("gridX") || fieldName.equals("gridY") ||
                        fieldName.equals("color") || fieldName.equals("justApplied") ||
                        fieldName.equals("INFINITE_DURATION") || fieldName.equals("type") ||
                        fieldName.equals("origin") || fieldName.equals("dx") || fieldName.equals("dy") ||
                        fieldName.equals("applied") || fieldName.equals("appliedMove") ||
                        fieldName.equals("appliedAttack") || fieldName.equals("appliedRange") ||
                        fieldName.equals("unitsThatStepped") || fieldName.equals("unitsOnSpawn") ||
                        fieldName.equals("relative")) {
                        continue;
                    }
                    
                    // Skip duration if it's 0 (instant effect)
                    if (fieldName.equals("duration") && value instanceof Integer && (Integer)value == 0) {
                        continue;
                    }

                    // Skip nulls, false flags, or empty collections
                    if (value == null) continue;
                    if (value instanceof Boolean && !(Boolean) value) continue;
                    if (value instanceof java.util.Collection && ((java.util.Collection<?>) value).isEmpty()) continue;

                    // Format field name nicely
                    String displayName = formatFieldName(fieldName);
                    details.add(displayName + ": " + value);
                }
                clazz = clazz.getSuperclass();
            }
        } catch (Exception e) {
            details.add("(details unavailable)");
        }
        return details;
    }

    /**
     * Converts a camelCase field name to a readable format.
     */
    private String formatFieldName(String fieldName) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < fieldName.length(); i++) {
            char c = fieldName.charAt(i);
            if (i == 0) {
                builder.append(Character.toUpperCase(c));
            } else if (Character.isUpperCase(c)) {
                builder.append(' ');
                builder.append(c);
            } else {
                builder.append(c);
            }
        }
        return builder.toString();
    }

    private void appendEffects(List<String> lines, List<StatusEffect> effects) {
        List<StatusEffect> buffs = new ArrayList<>();
        List<StatusEffect> debuffs = new ArrayList<>();

        for (StatusEffect effect : effects) {
            if (effect instanceof StatDebuffEffect debuffEffect) {
                if (debuffEffect.isBuff()) {
                    buffs.add(effect);
                } else {
                    debuffs.add(effect);
                }
            } else if (effect instanceof DamageOverTimeEffect dotEffect) {
                if (dotEffect.isHeal()) {
                    buffs.add(effect);
                } else {
                    debuffs.add(effect);
                }
            }
            // Skip other effects like ForcedMovementEffect
        }

        appendEffectSectionWithDetails(lines, "Buffs", buffs);
        appendEffectSectionWithDetails(lines, "Debuffs", debuffs);
    }

    private void appendEffectSectionWithDetails(List<String> lines, String title, List<StatusEffect> effects) {
        lines.add(title + ":");
        if (effects.isEmpty()) {
            lines.add("  None");
            return;
        }
        for (StatusEffect effect : effects) {
            String label = formatEffectLabel(effect);
            lines.add("  " + label);
            // Add effect details using reflection
            List<String> details = getEffectDetails(effect);
            for (String detail : details) {
                lines.add("    " + detail);
            }
        }
    }

    private void appendEffectSection(List<String> lines, String title, List<String> entries) {
        lines.add(title + ":");
        if (entries.isEmpty()) {
            lines.add("  None");
            return;
        }
        for (String entry : entries) {
            lines.add("  - " + entry);
        }
    }

    private String formatEffectLabel(StatusEffect effect) {
        String name = toDisplayName(effect.getClass().getSimpleName());
        String duration = formatDuration(effect.getDuration());
        return name + duration;
    }

    private String formatDuration(int duration) {
        if (duration < 0) {
            return " (∞)";
        }
        if (duration == 0) {
            return " (Instant)";
        }
        return " (" + duration + "t)";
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

    private void refreshImage(List<String> lines) {
        GreenfootImage image = new GreenfootImage(panelWidth, panelHeight);
        image.setColor(new Color(0, 0, 0, 0));
        image.fill();

        image.setColor(BORDER_COLOR);
        image.drawRect(0, 0, panelWidth - BORDER_THICKNESS, panelHeight - BORDER_THICKNESS);

        int bottomReserved = 0;
        if (shouldShowToggle()) {
            bottomReserved = TOGGLE_HEIGHT + PADDING;
        } else if (shouldShowEditButton()) {
            bottomReserved = EDIT_BUTTON_HEIGHT + PADDING;
        }
        
        // Calculate total content height first
        totalContentHeight = PADDING;
        for (int i = 0; i < lines.size(); i++) {
            int fontSize = (i == 0) ? HEADER_FONT_SIZE : BODY_FONT_SIZE;
            GreenfootImage lineImage = new GreenfootImage(lines.get(i), fontSize, BODY_COLOR, new Color(0, 0, 0, 0));
            totalContentHeight += lineImage.getHeight() + GAP;
        }
        
        int availableHeight = panelHeight - PADDING - bottomReserved;
        maxScrollOffset = Math.max(0, totalContentHeight - availableHeight);
        
        // Clamp scroll offset
        if (scrollOffset > maxScrollOffset) {
            scrollOffset = maxScrollOffset;
        }
        if (scrollOffset < 0) {
            scrollOffset = 0;
        }
        
        // Draw content with scroll offset
        int y = PADDING - scrollOffset;
        int contentAreaWidth = panelWidth - PADDING * 2;
        if (maxScrollOffset > 0) {
            contentAreaWidth -= SCROLLBAR_WIDTH + 4; // Reserve space for scrollbar
        }
        
        for (int i = 0; i < lines.size(); i++) {
            int fontSize = (i == 0) ? HEADER_FONT_SIZE : BODY_FONT_SIZE;
            Color color = (i == 0) ? HEADER_COLOR : BODY_COLOR;
            GreenfootImage lineImage = new GreenfootImage(lines.get(i), fontSize, color, new Color(0, 0, 0, 0));
            
            // Only draw if within visible area
            int lineBottom = y + lineImage.getHeight();
            int visibleTop = PADDING;
            int visibleBottom = panelHeight - PADDING - bottomReserved;
            
            if (lineBottom > visibleTop && y < visibleBottom) {
                // Clip to visible area
                int drawY = Math.max(y, visibleTop);
                int srcY = drawY - y;
                int drawHeight = Math.min(lineBottom, visibleBottom) - drawY;
                
                if (drawHeight > 0 && srcY < lineImage.getHeight()) {
                    // Create clipped version if needed
                    if (srcY > 0 || drawHeight < lineImage.getHeight()) {
                        GreenfootImage clipped = new GreenfootImage(lineImage.getWidth(), drawHeight);
                        clipped.drawImage(lineImage, 0, -srcY);
                        image.drawImage(clipped, PADDING, drawY);
                    } else {
                        image.drawImage(lineImage, PADDING, drawY);
                    }
                }
            }
            y += lineImage.getHeight() + GAP;
        }
        
        // Draw scrollbar if content overflows
        if (maxScrollOffset > 0) {
            drawScrollbar(image, bottomReserved);
        }

        if (shouldShowToggle()) {
            drawToggleButtons(image);
        } else if (shouldShowEditButton()) {
            drawEditButton(image);
        }

        setImage(image);
        lastLines = lines;
    }

    private void drawScrollbar(GreenfootImage image, int bottomReserved) {
        int scrollbarX = panelWidth - SCROLLBAR_WIDTH - 3;
        int scrollbarTop = PADDING;
        int scrollbarHeight = panelHeight - PADDING * 2 - bottomReserved;
        
        // Draw scrollbar background
        image.setColor(SCROLLBAR_BG_COLOR);
        image.fillRect(scrollbarX, scrollbarTop, SCROLLBAR_WIDTH, scrollbarHeight);
        
        // Calculate thumb size and position
        int viewportHeight = panelHeight - PADDING * 2 - bottomReserved;
        double thumbRatio = (double) viewportHeight / totalContentHeight;
        int thumbHeight = Math.max(20, (int) (scrollbarHeight * thumbRatio));
        
        double scrollRatio = maxScrollOffset > 0 ? (double) scrollOffset / maxScrollOffset : 0;
        int thumbY = scrollbarTop + (int) ((scrollbarHeight - thumbHeight) * scrollRatio);
        
        // Draw thumb
        image.setColor(SCROLLBAR_THUMB_COLOR);
        image.fillRect(scrollbarX, thumbY, SCROLLBAR_WIDTH, thumbHeight);
        
        // Draw scroll indicators (arrows)
        image.setColor(BODY_COLOR);
        if (scrollOffset > 0) {
            // Up arrow indicator
            image.drawString("▲", scrollbarX - 2, scrollbarTop + 10);
        }
        if (scrollOffset < maxScrollOffset) {
            // Down arrow indicator
            image.drawString("▼", scrollbarX - 2, scrollbarTop + scrollbarHeight - 2);
        }
    }

    private boolean shouldShowToggle() {
        return !hasTileTarget && target instanceof Mech;
    }
    
    private boolean shouldShowEditButton() {
        return !hasTileTarget && target == null;
    }

    private void updateEditHoverState() {
        if (!shouldShowEditButton()) {
            if (editHovered) {
                editHovered = false;
                refreshImage(buildLines());
            }
            return;
        }
        boolean hovering = isMouseOverEditButton();
        if (hovering != editHovered) {
            editHovered = hovering;
            refreshImage(buildLines());
        }
    }

    private void drawToggleButtons(GreenfootImage image) {
        int buttonWidth = (panelWidth - (PADDING * 2) - TOGGLE_GAP) / 2;
        int x = PADDING;
        int y = panelHeight - PADDING - TOGGLE_HEIGHT;

        drawToggleButton(image, x, y, buttonWidth, "Stats", infoMode == InfoMode.STATS);
        drawToggleButton(image, x + buttonWidth + TOGGLE_GAP, y, buttonWidth, "Upgrades", infoMode == InfoMode.UPGRADES);
    }

    private void drawToggleButton(GreenfootImage image, int x, int y, int width, String label, boolean isActive) {
        image.setColor(isActive ? TOGGLE_ACTIVE_COLOR : TOGGLE_INACTIVE_COLOR);
        image.fillRect(x, y, width, TOGGLE_HEIGHT);
        image.setColor(BORDER_COLOR);
        image.drawRect(x, y, width - 1, TOGGLE_HEIGHT - 1);

        image.setColor(TOGGLE_TEXT_COLOR);
        Font font = new Font("SansSerif", false, false, 12);
        image.setFont(font);
        GreenfootImage labelImage = new GreenfootImage(label, 12, TOGGLE_TEXT_COLOR, new Color(0, 0, 0, 0));
        int textX = x + (width - labelImage.getWidth()) / 2;
        int textY = y + (TOGGLE_HEIGHT - labelImage.getHeight()) / 2;
        image.drawImage(labelImage, textX, textY);
    }

    private void handleToggleClick() {
        if (!shouldShowToggle()) {
            return;
        }
        if (!Greenfoot.mouseClicked(null)) {
            return;
        }

        MouseInfo mouse = Greenfoot.getMouseInfo();
        if (mouse == null) {
            return;
        }

        int panelLeft = getX() - panelWidth / 2;
        int panelTop = getY() - panelHeight / 2;
        int buttonWidth = (panelWidth - (PADDING * 2) - TOGGLE_GAP) / 2;
        int buttonY = panelTop + panelHeight - PADDING - TOGGLE_HEIGHT;
        int statsX = panelLeft + PADDING;
        int upgradesX = statsX + buttonWidth + TOGGLE_GAP;

        int mx = mouse.getX();
        int my = mouse.getY();

        if (mx >= statsX && mx <= statsX + buttonWidth && my >= buttonY && my <= buttonY + TOGGLE_HEIGHT) {
            if (infoMode != InfoMode.STATS) {
                infoMode = InfoMode.STATS;
                scrollOffset = 0; // Reset scroll when switching modes
                refreshImage(buildLines());
            }
        } else if (mx >= upgradesX && mx <= upgradesX + buttonWidth && my >= buttonY && my <= buttonY + TOGGLE_HEIGHT) {
            if (infoMode != InfoMode.UPGRADES) {
                infoMode = InfoMode.UPGRADES;
                scrollOffset = 0; // Reset scroll when switching modes
                refreshImage(buildLines());
            }
        }
    }
private void drawEditButton(GreenfootImage image) {
        int buttonWidth = panelWidth - (PADDING * 2);
        int x = PADDING;
        int y = panelHeight - PADDING - EDIT_BUTTON_HEIGHT;
        boolean isHovered = editHovered;

        image.setColor(isHovered ? EDIT_BUTTON_HOVER_COLOR : EDIT_BUTTON_COLOR);
        image.fillRect(x, y, buttonWidth, EDIT_BUTTON_HEIGHT);
        image.setColor(BORDER_COLOR);
        image.drawRect(x, y, buttonWidth - 1, EDIT_BUTTON_HEIGHT - 1);

        image.setColor(EDIT_BUTTON_TEXT_COLOR);
        Font font = new Font("SansSerif", true, false, 12);
        image.setFont(font);
        GreenfootImage labelImage = new GreenfootImage("Edit", 12, EDIT_BUTTON_TEXT_COLOR, new Color(0, 0, 0, 0));
        int textX = x + (buttonWidth - labelImage.getWidth()) / 2;
        int textY = y + (EDIT_BUTTON_HEIGHT - labelImage.getHeight()) / 2;
        image.drawImage(labelImage, textX, textY);
    }

    private boolean isMouseOverEditButton() {
        if (!shouldShowEditButton()) {
            return false;
        }
        MouseInfo mouse = Greenfoot.getMouseInfo();
        if (mouse == null) {
            return false;
        }
        int panelLeft = getX() - panelWidth / 2;
        int panelTop = getY() - panelHeight / 2;
        int buttonX = panelLeft + PADDING;
        int buttonY = panelTop + panelHeight - PADDING - EDIT_BUTTON_HEIGHT;
        int buttonWidth = panelWidth - (PADDING * 2);
        int mx = mouse.getX();
        int my = mouse.getY();
        return mx >= buttonX && mx <= buttonX + buttonWidth
            && my >= buttonY && my <= buttonY + EDIT_BUTTON_HEIGHT;
    }

    private void handleEditClick() {
        if (!shouldShowEditButton()) {
            return;
        }
        if (!Greenfoot.mouseClicked(this)) {
            return;
        }
        if (!isMouseOverEditButton()) {
            return;
        }
        if (getWorld() instanceof GameWorld world) {
            if (world.getObjects(UpgradeInventoryEditScreen.class).isEmpty()) {
                UpgradeInventoryEditScreen screen = new UpgradeInventoryEditScreen(world);
                world.notifyUpgradeScreenOpened();
                world.addObject(screen, world.getWidth() / 2, world.getHeight() / 2);
            }
        }
    }
}

