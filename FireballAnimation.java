import greenfoot.*;

/**
 * Plays the artillery fireball animation and removes itself when complete.
 *
 * @author Adam Fung
 */
public class FireballAnimation extends Actor {
    private static final int FRAME_COUNT = 4;
    private static final int FRAME_DELAY = 4;
    private static final String FRAME_PATH = "images/Attacks/FireBall";
    private static final GreenfootImage[] FRAMES = loadFrames();

    private final GreenfootImage[] frames;
    private int frameIndex = 0;
    private int frameTimer = 0;

    public FireballAnimation(int tileSize, int radius) {
        frames = buildScaledFrames(tileSize, radius);
        if (frames.length > 0) {
            setImage(frames[0]);
        }
    }

    public FireballAnimation() {
        this(0, 0);
    }

    private GreenfootImage[] buildScaledFrames(int tileSize, int radius) {
        GreenfootImage[] scaledFrames = new GreenfootImage[FRAMES.length];
        int targetSize = calculateTargetSize(tileSize, radius);
        for (int i = 0; i < FRAMES.length; i++) {
            GreenfootImage frame = new GreenfootImage(FRAMES[i]);
            if (targetSize > 0 && (frame.getWidth() != targetSize || frame.getHeight() != targetSize)) {
                frame.scale(targetSize, targetSize);
            }
            scaledFrames[i] = frame;
        }
        return scaledFrames;
    }

    @Override
    public void act() {
        frameTimer++;
        if (frameTimer < FRAME_DELAY) {
            return;
        }
        frameTimer = 0;
        frameIndex++;
        if (frameIndex >= FRAMES.length) {
            World world = getWorld();
            if (world != null) {
                world.removeObject(this);
            }
            return;
        }
        setImage(frames[frameIndex]);
    }

    private static GreenfootImage[] loadFrames() {
        GreenfootImage[] frames = new GreenfootImage[FRAME_COUNT];
        for (int i = 0; i < FRAME_COUNT; i++) {
            frames[i] = new GreenfootImage(FRAME_PATH + i + ".png");
        }
        return frames;
    }
    
    private int calculateTargetSize(int tileSize, int radius) {
        int baseSize = tileSize > 0 ? tileSize : (FRAMES.length > 0 ? FRAMES[0].getWidth() : 0);
        if (baseSize <= 0) {
            return 0;
        }
        int tiles = Math.max(1, radius * 2 + 1);
        return baseSize * tiles;
    }
}
