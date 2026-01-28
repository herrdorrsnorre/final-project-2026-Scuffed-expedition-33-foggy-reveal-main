import greenfoot.*;  // (World, Actor, GreenfootImage, Greenfoot and MouseInfo)

/**
 * Write a description of class a here.
 * Displays a small info window with unit name and HP near the target.
 * @author Adam Fung
 * @version (a version number or a date)
 */
public class InfoPopup extends Actor {
    private static final int FONT_SIZE = 14;
    private static final int PADDING = 6;
    private static final int GAP = 4;
    private static final int BORDER_THICKNESS = 1;
    private static final Color TEXT_COLOR = new Color(255, 255, 255);
    private static final Color BACKGROUND_COLOR = new Color(0, 0, 0, 200);
    private static final Color BORDER_COLOR = new Color(255, 255, 255, 180);

    private Unit target;
    private String lastName = "";
    private int lastHp = -1;
    private int lastMaxHp = -1;

    public InfoPopup(Unit target) {
        setTarget(target);
    }

    public void setTarget(Unit target) {
        this.target = target;
        refreshImage();
    }

    @Override
    public void act() {
        if (target == null || target.getWorld() == null) {
            World world = getWorld();
            if (world != null) {
                world.removeObject(this);
            }
            return;
        }

        String name = target.getDisplayName();
        int hp = target.getHealth();
        int maxHp = target.getMaxHealth();
        if (!name.equals(lastName) || hp != lastHp || maxHp != lastMaxHp) {
            refreshImage();
        }
        updatePosition();
    }

    private void refreshImage() {
        if (target == null) {
            return;
        }

        String name = target.getDisplayName();
        int hp = target.getHealth();
        int maxHp = target.getMaxHealth();

        GreenfootImage nameImage = new GreenfootImage(name, FONT_SIZE, TEXT_COLOR, new Color(0, 0, 0, 0));
        GreenfootImage hpImage = new GreenfootImage("HP: " + hp + "/" + maxHp, FONT_SIZE, TEXT_COLOR, new Color(0, 0, 0, 0));

        int width = Math.max(nameImage.getWidth(), hpImage.getWidth()) + PADDING * 2;
        int height = nameImage.getHeight() + hpImage.getHeight() + PADDING * 2 + GAP;

        GreenfootImage image = new GreenfootImage(width, height);
        image.setColor(BACKGROUND_COLOR);
        image.fillRect(0, 0, width, height);
        image.setColor(BORDER_COLOR);
        image.drawRect(0, 0, width - BORDER_THICKNESS, height - BORDER_THICKNESS);
        image.drawImage(nameImage, PADDING, PADDING);
        image.drawImage(hpImage, PADDING, PADDING + nameImage.getHeight() + GAP);
        setImage(image);

        lastName = name;
        lastHp = hp;
        lastMaxHp = maxHp;
    }

    private void updatePosition() {
        if (target == null || getWorld() == null || getImage() == null) {
            return;
        }

        GreenfootImage targetImage = target.getImage();
        int targetHalfWidth = targetImage != null ? targetImage.getWidth() / 2 : 0;
        int targetHalfHeight = targetImage != null ? targetImage.getHeight() / 2 : 0;

        int popupHalfWidth = getImage().getWidth() / 2;
        int popupHalfHeight = getImage().getHeight() / 2;

        int x = target.getX() + targetHalfWidth + popupHalfWidth + PADDING;
        int y = target.getY() - targetHalfHeight + popupHalfHeight;

        int worldWidth = getWorld().getWidth();
        int worldHeight = getWorld().getHeight();

        if (x + popupHalfWidth > worldWidth) {
            x = target.getX() - targetHalfWidth - popupHalfWidth - PADDING;
        }

        x = Math.max(popupHalfWidth, Math.min(worldWidth - popupHalfWidth, x));
        y = Math.max(popupHalfHeight, Math.min(worldHeight - popupHalfHeight, y));

        setLocation(x, y);
    }
}
