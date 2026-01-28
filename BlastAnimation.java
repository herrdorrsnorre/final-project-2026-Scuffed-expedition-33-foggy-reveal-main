import greenfoot.Actor;
import greenfoot.GreenfootImage;
import greenfoot.World;

/**
 * Plays the basic mech blast animation and removes itself when complete.
 *
 * @author Adam Fung
 */
public class BlastAnimation extends Actor {
    private static final int FRAME_COUNT = 7;
    private static final int FRAME_DELAY = 3;
    private static final String FRAME_PATH = "images/Attacks/Blast";
    private static final GreenfootImage[] FRAMES = loadFrames();

    private final GreenfootImage[] frames;
    private int frameIndex = 0;
    private int frameTimer = 0;

    public BlastAnimation(int targetWidth, int targetHeight, double rotationDegrees) {
        frames = buildScaledFrames(targetWidth, targetHeight, rotationDegrees);
        if (frames.length > 0) {
            setImage(frames[0]);
        }
    }

    @Override
    public void act() {
        frameTimer++;
        if (frameTimer < FRAME_DELAY) {
            return;
        }
        frameTimer = 0;
        frameIndex++;
        if (frameIndex >= frames.length) {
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

    private GreenfootImage[] buildScaledFrames(int targetWidth, int targetHeight, double rotationDegrees) {
        GreenfootImage[] scaledFrames = new GreenfootImage[FRAMES.length];
        int width = Math.max(1, targetWidth);
        int height = Math.max(1, targetHeight);
        for (int i = 0; i < FRAMES.length; i++) {
            GreenfootImage frame = new GreenfootImage(FRAMES[i]);
            if (frame.getWidth() != width || frame.getHeight() != height) {
                frame.scale(width, height);
            }
            if (rotationDegrees != 0) {
                frame.rotate((int)Math.round(rotationDegrees));
            }
            scaledFrames[i] = frame;
        }
        return scaledFrames;
    }
}