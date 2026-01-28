import greenfoot.*;  // (World, Actor, GreenfootImage, Greenfoot and MouseInfo)
import java.util.ArrayList;
import java.util.List;

/**
 * Displays the current objective and progress in a semi-transparent panel.
 * Positioned in the top-right corner of the grid.
 *
 * @author Adam Fung, Joshua Stevens
 */
public class ObjectivePanel extends Actor {
    private static final int HEADER_FONT_SIZE = 16;
    private static final int BODY_FONT_SIZE = 14;
    private static final int PADDING = 8;
    private static final int GAP = 4;
    private static final int MARGIN = 12;
    private static final int BORDER_THICKNESS = 1;
    private static final Color HEADER_COLOR = new Color(255, 255, 255);
    private static final Color BODY_COLOR = new Color(220, 220, 220);
    private static final Color BACKGROUND_COLOR = new Color(0, 0, 0, 150);
    private static final Color BORDER_COLOR = new Color(255, 255, 255, 140);

    private List<String> lastLines = new ArrayList<>();

    /**
     * Called by the Greenfoot framework on each frame.
     * Updates the objective panel display and its position.
     */
    @Override
    public void act() {
        if (!(getWorld() instanceof GameWorld)) {
            return;
        }

        GameWorld world = (GameWorld) getWorld();
        List<String> lines = buildLines(world);

        if (!lines.equals(lastLines)) {
            refreshImage(lines);
            lastLines = lines;
        }

        updatePosition();
    }

    private List<String> buildLines(GameWorld world) {
        List<String> lines = new ArrayList<>();
        WinCondition condition = world.getWinCondition();

        lines.add("Objective");
        
        if (world.isTutorialObjectiveActive()) {
            lines.add("Defeat 1 enemy.");
            int defeated = world.countDefeatedEnemies();
            lines.add("Progress: " + Math.min(defeated, 1) + "/1 enemies defeated");
            return lines;
        }

        if (condition == null) {
            lines.add("Unknown objective");
            lines.add("Progress: --");
            return lines;
        }

        switch (condition.type) {
            case KILL_ALL_ENEMIES:
                    lines.add("Defeat all enemies.");
                    lines.add(buildEnemyProgress(world, "enemies killed"));
                    if (condition.hasTimeLimit) {
                        lines.add(buildRoundProgress(world.getTurnCount(), condition.maxTurns));
                    }
                    break;
            case PROTECT_CIVILIAN:
                lines.add("Protect the civilian.");
                lines.add(buildProtectionStatus("Civilian", world.isCivilianAlive()));
                lines.add(buildTimedOrKillProgress(world, condition));
                break;
            case PROTECT_BUILDING:
                lines.add("Protect the building.");
                lines.add(buildProtectionStatus("Building", world.isBuildingIntact()));
                lines.add(buildTimedOrKillProgress(world, condition));
                break;
            case SURVIVE_TURNS:
                lines.add("Survive the onslaught.");
                lines.add("Hold out for " + condition.turnsLimit + " rounds.");
                lines.add(buildRoundProgress(world.getTurnCount(), condition.turnsLimit));
                break;
            case DESTROY_BUILDING:
                    lines.add("Destroy the enemy building.");
                    lines.add(buildDestructionStatus("Building", world.isBuildingDestroyed()));
                    lines.add(buildSingleTargetProgress(world.isBuildingDestroyed(), "buildings destroyed"));
                    if (condition.hasTimeLimit) {
                        lines.add(buildRoundProgress(world.getTurnCount(), condition.maxTurns));
                    }
                    break;
            case KILL_BOSS:
                    lines.add("Defeat the boss.");
                    lines.add(buildDestructionStatus("Boss", world.isBossDefeated()));
                    lines.add(buildSingleTargetProgress(world.isBossDefeated(), "bosses defeated"));
                    if (condition.hasTimeLimit) {
                        lines.add(buildRoundProgress(world.getTurnCount(), condition.maxTurns));
                    }
                    break;
            default:
                lines.add("Unknown objective.");
                lines.add("Progress: --");
                break;
        }

        return lines;
    }

    private String buildEnemyProgress(GameWorld world, String label) {
        int total = world.countTotalEnemies();
        int defeated = world.countDefeatedEnemies();
        return "Progress: " + defeated + "/" + total + " " + label;
    }

    private String buildTimedOrKillProgress(GameWorld world, WinCondition condition) {
        if (condition.hasTimeLimit) {
            return buildRoundProgress(world.getTurnCount(), condition.maxTurns);
        }
        return buildEnemyProgress(world, "enemies killed");
    }

    private String buildRoundProgress(int current, int total) {
        int clamped = Math.min(current, total);
        return "Progress: " + clamped + "/" + total + " rounds survived";
    }

    private String buildSingleTargetProgress(boolean complete, String label) {
        return "Progress: " + (complete ? 1 : 0) + "/1 " + label;
    }

    private String buildProtectionStatus(String label, boolean alive) {
        return label + " status: " + (alive ? "Alive" : "Lost");
    }

    private String buildDestructionStatus(String label, boolean destroyed) {
        return label + " status: " + (destroyed ? "Destroyed" : "Intact");
    }

    private void refreshImage(List<String> lines) {
        List<GreenfootImage> rendered = new ArrayList<>();
        int width = 0;
        int height = 0;

        for (int i = 0; i < lines.size(); i++) {
            int fontSize = (i == 0) ? HEADER_FONT_SIZE : BODY_FONT_SIZE;
            Color color = (i == 0) ? HEADER_COLOR : BODY_COLOR;
            GreenfootImage lineImage = new GreenfootImage(lines.get(i), fontSize, color, new Color(0, 0, 0, 0));
            rendered.add(lineImage);
            width = Math.max(width, lineImage.getWidth());
            height += lineImage.getHeight();
            if (i < lines.size() - 1) {
                height += GAP;
            }
        }

        width += PADDING * 2;
        height += PADDING * 2;

        GreenfootImage image = new GreenfootImage(width, height);
        image.setColor(BACKGROUND_COLOR);
        image.fillRect(0, 0, width, height);
        image.setColor(BORDER_COLOR);
        image.drawRect(0, 0, width - BORDER_THICKNESS, height - BORDER_THICKNESS);

        int y = PADDING;
        for (GreenfootImage lineImage : rendered) {
            image.drawImage(lineImage, PADDING, y);
            y += lineImage.getHeight() + GAP;
        }

        setImage(image);
    }

    private void updatePosition() {
        if (getWorld() == null || getImage() == null) {
            return;
        }
        int x = getWorld().getWidth() - (getImage().getWidth() / 2) - MARGIN;
        int y = (getImage().getHeight() / 2) + MARGIN;
        setLocation(x, y);
    }
}

