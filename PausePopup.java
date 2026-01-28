import greenfoot.*;

/**
 * Pause popup UI with animated slide-in and fade effects.
 * Shows Resume, Main Menu buttons, and volume sliders.
 * Uses phase system for smooth animations.
 * 
 * @author Denny Ung
 * @version 1.1.0
 */
public class PausePopup extends UI {
    
    // Animation timing
    private static final int FADE_IN_DURATION = 400;  // ms
    private static final int SLIDE_DURATION = 500;    // ms
    
    // Animation state
    private int phase = 0;
    private long phaseStartTime;
    private boolean lockedIn = false;
    
    // UI elements
    private GreenfootImage popupImage;
    private ImageActor darkOverlay;
    private Button resumeButton;
    private Button mainMenuButton;
    private CustomLabel titleLabel;
    private CustomLabel stageLabel;
    
    // Volume sliders
    private Slider volumeMusicSlider;
    private Slider volumeSFXSlider;
    private Slider volumeSpecialSFXSlider;
    private CustomLabel musicLabel;
    private CustomLabel sfxLabel;
    private CustomLabel specialSFXLabel;
    
    // Position tracking
    private int startY;
    private int targetY;
    private int worldWidth;
    private int worldHeight;
    
    // Button dimensions
    private static final int BUTTON_WIDTH = 160;
    private static final int BUTTON_HEIGHT = 45;
    private static final int POPUP_WIDTH = 450;
    private static final int POPUP_HEIGHT = 420;
    
    // Slider dimensions
    private static final int SLIDER_WIDTH = 180;
    private static final int SLIDER_HEIGHT = 24;
    
    // Callback for when popup is closed
    private boolean shouldResume = false;
    private boolean shouldGoToMainMenu = false;
    
    /**
     * Creates a new PausePopup.
     * 
     * @param worldWidth  the width of the game world
     * @param worldHeight the height of the game world
     * @param stageNumber the current stage number to display
     */
    public PausePopup(int worldWidth, int worldHeight, int stageNumber) {
        this.worldWidth = worldWidth;
        this.worldHeight = worldHeight;
        
        // Create the popup panel image
        popupImage = createPopupImage();
        popupImage.setTransparency(0);
        setImage(popupImage);
        
        // Create labels
        titleLabel = new CustomLabel("PAUSED", 32);
        titleLabel.setFillColor(Color.WHITE);
        titleLabel.setTransparency(0);
        
        stageLabel = new CustomLabel("Stage " + stageNumber, 18);
        stageLabel.setFillColor(new Color(180, 180, 180));
        stageLabel.setTransparency(0);
        
        // Create volume slider labels
        musicLabel = new CustomLabel("Music", 14);
        musicLabel.setFillColor(new Color(200, 200, 200));
        musicLabel.setTransparency(0);
        
        sfxLabel = new CustomLabel("SFX", 14);
        sfxLabel.setFillColor(new Color(200, 200, 200));
        sfxLabel.setTransparency(0);
        
        specialSFXLabel = new CustomLabel("Special SFX", 14);
        specialSFXLabel.setFillColor(new Color(200, 200, 200));
        specialSFXLabel.setTransparency(0);
        
        volumeMusicSlider = new Slider(SLIDER_WIDTH, SLIDER_HEIGHT);
        volumeSFXSlider = new Slider(SLIDER_WIDTH, SLIDER_HEIGHT);
        volumeSpecialSFXSlider = new Slider(SLIDER_WIDTH, SLIDER_HEIGHT);
        
        volumeMusicSlider.setTransparency(0);
        volumeSFXSlider.setTransparency(0);
        volumeSpecialSFXSlider.setTransparency(0);
        
        // Load saved volume values
        volumeMusicSlider.setValue((int)PlayerPrefs.getData("VolumeMusic", 30));
        volumeSFXSlider.setValue((int)PlayerPrefs.getData("VolumeSFX", 30));
        volumeSpecialSFXSlider.setValue((int)PlayerPrefs.getData("VolumeSpecialSFX", 45));
        
        // Create buttons
        GreenfootImage[] resumeImages = createButtonImages("Resume", new Color(60, 140, 80), new Color(80, 180, 100));
        GreenfootImage[] menuImages = createButtonImages("Main Menu", new Color(140, 60, 60), new Color(180, 80, 80));
        
        resumeButton = new Button(false, resumeImages, BUTTON_WIDTH, BUTTON_HEIGHT);
        resumeButton.setTransparency(0);
        
        mainMenuButton = new Button(false, menuImages, BUTTON_WIDTH, BUTTON_HEIGHT);
        mainMenuButton.setTransparency(0);
        
        phaseStartTime = System.currentTimeMillis();
    }
    
    /**
     * Creates the popup background image with a semi-transparent panel.
     */
    private GreenfootImage createPopupImage() {
        GreenfootImage img = new GreenfootImage(POPUP_WIDTH, POPUP_HEIGHT);
        
        // Dark semi-transparent background
        img.setColor(new Color(20, 25, 35, 235));
        img.fill();
        
        // Border
        img.setColor(new Color(80, 120, 180));
        for (int i = 0; i < 3; i++) {
            img.drawRect(i, i, POPUP_WIDTH - 1 - 2*i, POPUP_HEIGHT - 1 - 2*i);
        }
        
        // Inner panel effect
        img.setColor(new Color(35, 45, 60, 200));
        img.fillRect(10, 10, POPUP_WIDTH - 20, POPUP_HEIGHT - 20);
        
        // Section divider for volume controls (positioned relative to center at 210)
        // Divider at y=100 from top (center - 110)
        img.setColor(new Color(60, 80, 110));
        img.drawLine(30, 100, POPUP_WIDTH - 30, 100);
        
        // Volume section header area - from y=110 to y=290 (180px tall)
        img.setColor(new Color(45, 55, 75, 180));
        img.fillRect(20, 110, POPUP_WIDTH - 40, 180);
        
        // "VOLUME" text header
        img.setColor(new Color(150, 170, 200));
        img.setFont(new Font("Arial", true, false, 12));
        img.drawString("VOLUME SETTINGS", 160, 130);
        
        return img;
    }
    
    /**
     * Creates button images with text.
     */
    private GreenfootImage[] createButtonImages(String text, Color normalColor, Color pressedColor) {
        GreenfootImage[] images = new GreenfootImage[2];
        
        // Normal state
        images[0] = new GreenfootImage(BUTTON_WIDTH, BUTTON_HEIGHT);
        images[0].setColor(normalColor);
        images[0].fill();
        images[0].setColor(new Color(255, 255, 255, 80));
        images[0].drawRect(0, 0, BUTTON_WIDTH - 1, BUTTON_HEIGHT - 1);
        images[0].setColor(Color.WHITE);
        images[0].setFont(new Font("Arial", true, false, 16));
        int textWidth = text.length() * 9;
        images[0].drawString(text, (BUTTON_WIDTH - textWidth) / 2, BUTTON_HEIGHT / 2 + 5);
        
        // Pressed state
        images[1] = new GreenfootImage(BUTTON_WIDTH, BUTTON_HEIGHT);
        images[1].setColor(pressedColor);
        images[1].fill();
        images[1].setColor(new Color(255, 255, 255, 120));
        images[1].drawRect(0, 0, BUTTON_WIDTH - 1, BUTTON_HEIGHT - 1);
        images[1].setColor(Color.WHITE);
        images[1].setFont(new Font("Arial", true, false, 16));
        images[1].drawString(text, (BUTTON_WIDTH - textWidth) / 2, BUTTON_HEIGHT / 2 + 5);
        
        return images;
    }
    
    @Override
    protected void addedToWorld(World w) {
        // Set paint order so popup appears on top
        w.setPaintOrder(
            Slider.class,
            CustomLabel.class,
            Button.class,
            PausePopup.class,
            ImageActor.class
        );
        
        // Create dark overlay
        darkOverlay = new ImageActor(worldWidth, worldHeight);
        darkOverlay.setColor(new Color(0, 0, 0));
        darkOverlay.fill();
        darkOverlay.setTransparency(0);
        w.addObject(darkOverlay, worldWidth / 2, worldHeight / 2);
        
        // Position popup - start above screen, slide down to center
        startY = -POPUP_HEIGHT;
        targetY = worldHeight / 2;
        setLocation(worldWidth / 2, startY);
        
        // Add labels (positioned relative to popup center)
        w.addObject(titleLabel, getX(), getY() - 165);      // Near top
        w.addObject(stageLabel, getX(), getY() - 130);      // Below title
        
        // Add volume labels (left side, within volume section)
        w.addObject(musicLabel, getX() - 115, getY() - 55);
        w.addObject(sfxLabel, getX() - 115, getY() - 10);
        w.addObject(specialSFXLabel, getX() - 115, getY() + 35);
        
       
        
        // Add buttons at bottom
        w.addObject(resumeButton, getX() - 90, getY() + 150);
        w.addObject(mainMenuButton, getX() + 90, getY() + 150);
        
        // Start animation
        phase = 0;
        phaseStartTime = System.currentTimeMillis();
        
         // Add volume sliders (right side, aligned with labels)
        w.addObject(volumeMusicSlider, getX() + 60, getY() - 55);
        w.addObject(volumeSFXSlider, getX() + 60, getY() - 10);
        w.addObject(volumeSpecialSFXSlider, getX() + 60, getY() + 35);
    }
    
    /**
     * Handles animation phases and button interactions.
     */
    public void act() {
        long elapsed = System.currentTimeMillis() - phaseStartTime;
        
        switch (phase) {
            case 0: // Fade in overlay
                handleOverlayFadeIn(elapsed);
                break;
                
            case 1: // Slide in popup
                handlePopupSlideIn(elapsed);
                break;
                
            case 2: // Active - waiting for input
                handleActiveState();
                handleSliders(); // Update volume continuously
                break;
                
            case 3: // Fade out (resume)
                handleFadeOut(elapsed, false);
                break;
                
            case 4: // Fade out (main menu)
                handleFadeOut(elapsed, true);
                break;
        }
    }
    
    /**
     * Handles saving slider values and applying volume changes.
     */
    private void handleSliders() {
        PlayerPrefs.setData("VolumeMusic", volumeMusicSlider.getValue());
        PlayerPrefs.setData("VolumeSFX", volumeSFXSlider.getValue());
        PlayerPrefs.setData("VolumeSpecialSFX", volumeSpecialSFXSlider.getValue());
        
        AudioManager.setMusicVolume(volumeMusicSlider.getValue());
    }
    
    /**
     * Phase 0: Fade in the dark overlay.
     */
    private void handleOverlayFadeIn(long elapsed) {
        if (elapsed < FADE_IN_DURATION) {
            double progress = elapsed / (double) FADE_IN_DURATION;
            int alpha = (int) (progress * 150); // Max 150 for semi-transparency
            darkOverlay.setTransparency(alpha);
        } else {
            darkOverlay.setTransparency(150);
            enterPhase(1);
        }
    }
    
    /**
     * Phase 1: Slide in the popup from top.
     */
    private void handlePopupSlideIn(long elapsed) {
        if (elapsed < SLIDE_DURATION) {
            // Ease-out cubic for smooth deceleration
            double progress = elapsed / (double) SLIDE_DURATION;
            double ease = 1 - Math.pow(1 - progress, 3);
            
            int currentY = startY + (int) (ease * (targetY - startY));
            int alpha = (int) (ease * 255);
            
            // Update popup position
            setLocation(getX(), currentY);
            
            // Update label positions
            titleLabel.setLocation(getX(), currentY - 165);
            stageLabel.setLocation(getX(), currentY - 130);
            
            // Update volume label positions
            musicLabel.setLocation(getX() - 115, currentY - 55);
            sfxLabel.setLocation(getX() - 115, currentY - 10);
            specialSFXLabel.setLocation(getX() - 115, currentY + 35);
            
            // Update slider positions
            volumeMusicSlider.setLocation(getX() + 60, currentY - 55);
            volumeSFXSlider.setLocation(getX() + 60, currentY - 10);
            volumeSpecialSFXSlider.setLocation(getX() + 60, currentY + 35);
            
            // Update button positions
            resumeButton.setLocation(getX() - 90, currentY + 150);
            mainMenuButton.setLocation(getX() + 90, currentY + 150);
            
            // Update transparencies
            popupImage.setTransparency(alpha);
            setImage(popupImage);
            titleLabel.setTransparency(alpha);
            stageLabel.setTransparency(alpha);
            musicLabel.setTransparency(alpha);
            sfxLabel.setTransparency(alpha);
            specialSFXLabel.setTransparency(alpha);
            volumeMusicSlider.setTransparency(alpha);
            volumeSFXSlider.setTransparency(alpha);
            volumeSpecialSFXSlider.setTransparency(alpha);
            resumeButton.setTransparency(alpha);
            mainMenuButton.setTransparency(alpha);
        } else {
            // Lock in final positions
            setLocation(getX(), targetY);
            titleLabel.setLocation(getX(), targetY - 165);
            stageLabel.setLocation(getX(), targetY - 130);
            musicLabel.setLocation(getX() - 115, targetY - 55);
            sfxLabel.setLocation(getX() - 115, targetY - 10);
            specialSFXLabel.setLocation(getX() - 115, targetY + 35);
            volumeMusicSlider.setLocation(getX() + 60, targetY - 55);
            volumeSFXSlider.setLocation(getX() + 60, targetY - 10);
            volumeSpecialSFXSlider.setLocation(getX() + 60, targetY + 35);
            resumeButton.setLocation(getX() - 90, targetY + 150);
            mainMenuButton.setLocation(getX() + 90, targetY + 150);
            
            // Set full opacity
            popupImage.setTransparency(255);
            setImage(popupImage);
            titleLabel.setTransparency(255);
            stageLabel.setTransparency(255);
            musicLabel.setTransparency(255);
            sfxLabel.setTransparency(255);
            specialSFXLabel.setTransparency(255);
            volumeMusicSlider.setTransparency(255);
            volumeSFXSlider.setTransparency(255);
            volumeSpecialSFXSlider.setTransparency(255);
            resumeButton.setTransparency(255);
            mainMenuButton.setTransparency(255);
            
            // Activate buttons
            resumeButton.setActive(true);
            mainMenuButton.setActive(true);
            
            lockedIn = true;
            enterPhase(2);
        }
    }
    
    /**
     * Phase 2: Active state - handle button clicks.
     */
    private void handleActiveState() {
        // Check for Escape key to resume
        if (Greenfoot.isKeyDown("escape")) {
            // Wait for key release to avoid toggling
            while (Greenfoot.isKeyDown("escape")) {
                Greenfoot.delay(1);
            }
            enterPhase(3); // Resume
            return;
        }
        
        if (resumeButton.isPressed()) {
            resumeButton.resetPressedState();
            enterPhase(3); // Resume
        }
        
        if (mainMenuButton.isPressed()) {
            mainMenuButton.resetPressedState();
            enterPhase(4); // Main menu
        }
    }
    
    /**
     * Phase 3/4: Fade out everything.
     */
    private void handleFadeOut(long elapsed, boolean goToMainMenu) {
        int fadeDuration = 300;
        
        if (elapsed < fadeDuration) {
            double progress = elapsed / (double) fadeDuration;
            int alpha = (int) ((1 - progress) * 255);
            int overlayAlpha = (int) ((1 - progress) * 150);
            
            popupImage.setTransparency(alpha);
            setImage(popupImage);
            titleLabel.setTransparency(alpha);
            stageLabel.setTransparency(alpha);
            musicLabel.setTransparency(alpha);
            sfxLabel.setTransparency(alpha);
            specialSFXLabel.setTransparency(alpha);
            volumeMusicSlider.setTransparency(alpha);
            volumeSFXSlider.setTransparency(alpha);
            volumeSpecialSFXSlider.setTransparency(alpha);
            resumeButton.setTransparency(alpha);
            mainMenuButton.setTransparency(alpha);
            darkOverlay.setTransparency(overlayAlpha);
        } else {
            // Clean up and signal completion
            if (goToMainMenu) {
                shouldGoToMainMenu = true;
            } else {
                shouldResume = true;
            }
            cleanup();
        }
    }
    
    /**
     * Transitions to a new animation phase.
     */
    private void enterPhase(int newPhase) {
        phase = newPhase;
        phaseStartTime = System.currentTimeMillis();
    }
    
    /**
     * Removes all popup elements from the world.
     */
    private void cleanup() {
        World w = getWorld();
        if (w != null) {
            w.removeObject(darkOverlay);
            w.removeObject(titleLabel);
            w.removeObject(stageLabel);
            w.removeObject(musicLabel);
            w.removeObject(sfxLabel);
            w.removeObject(specialSFXLabel);
            w.removeObject(volumeMusicSlider);
            w.removeObject(volumeSFXSlider);
            w.removeObject(volumeSpecialSFXSlider);
            w.removeObject(resumeButton);
            w.removeObject(mainMenuButton);
            w.removeObject(this);
        }
    }
    
    /**
     * @return true if the popup has been dismissed and game should resume
     */
    public boolean shouldResume() {
        return shouldResume;
    }
    
    /**
     * @return true if the popup has been dismissed and should go to main menu
     */
    public boolean shouldGoToMainMenu() {
        return shouldGoToMainMenu;
    }
    
    /**
     * @return true if the popup animation is complete and ready for input
     */
    public boolean isActive() {
        return lockedIn && phase == 2;
    }
    
    /**
     * Force close the popup (for external resume triggers).
     */
    public void forceResume() {
        if (phase == 2) {
            enterPhase(3);
        }
    }
}
