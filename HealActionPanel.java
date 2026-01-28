import greenfoot.*;  // (World, Actor, GreenfootImage, Greenfoot and MouseInfo)

/**
 * Small action panel that allows healing the selected mech.
 * 
 * @author Adam Fung
 */
public class HealActionPanel extends Actor {
    private static final int PANEL_WIDTH = 220;
    private static final int PANEL_HEIGHT = 36;
    private static final int VERTICAL_GAP = 8;

    private static final Color ENABLED_BG = new Color(50, 140, 90);
    private static final Color DISABLED_BG = new Color(45, 45, 55);
    private static final Color ENABLED_BORDER = new Color(120, 200, 150);
    private static final Color DISABLED_BORDER = new Color(80, 80, 90);
    private static final Color TEXT_COLOR = new Color(240, 240, 240);

    private boolean enabledState;

    public HealActionPanel() {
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

        alignUnderMechPanel(world);

        Mech selected = world.getSelectedMech();
        boolean enabled = selected != null
            && selected.getAttacksLeft() > 0
            && selected.getHealth() < selected.getMaxHealth();

        if (enabled != enabledState) {
            updateImage(enabled);
        }

        if (enabled && Greenfoot.mouseClicked(this)) {
            int healAmount = Math.max(1, (int) Math.ceil(selected.getMaxHealth() * 0.1f));
            selected.heal(healAmount);
            selected.spendAttack();
            updateImage(enabled);
        }
    }

    private void alignUnderMechPanel(GameWorld world) {
        java.util.List<MechListPanel> panels = world.getObjects(MechListPanel.class);
        if (panels.isEmpty()) {
            return;
        }
        MechListPanel panel = panels.get(0);
        GreenfootImage panelImage = panel.getImage();
        if (panelImage == null) {
            return;
        }
        int targetX = panel.getX();
        int targetY = panel.getY() + panelImage.getHeight() / 2 + VERTICAL_GAP + PANEL_HEIGHT / 2;
        if (getX() != targetX || getY() != targetY) {
            setLocation(targetX, targetY);
        }
    }

    private void updateImage(boolean enabled) {
        enabledState = enabled;
        GreenfootImage image = new GreenfootImage(PANEL_WIDTH, PANEL_HEIGHT);
        image.setColor(enabled ? ENABLED_BG : DISABLED_BG);
        image.fill();
        image.setColor(enabled ? ENABLED_BORDER : DISABLED_BORDER);
        image.drawRect(0, 0, PANEL_WIDTH - 1, PANEL_HEIGHT - 1);
        image.drawRect(2, 2, PANEL_WIDTH - 5, PANEL_HEIGHT - 5);
        image.setColor(TEXT_COLOR);
        image.setFont(new Font("Arial", 14));
        image.drawString("Heal", 12, PANEL_HEIGHT / 2 + 5);
        setImage(image);
    }
}
