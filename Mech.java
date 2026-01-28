import greenfoot.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents a controllable player unit (Mech) that can move, attack,
 * and interact with the game world via both keyboard and mouse input.
 * <p>
 * A Mech inherits from {@link Unit} and adds player-specific input handling,
 * such as keyboard movement, drag-based targeting, and visual selection outlines.
 * It maintains facing direction, turn behavior, and attack drag logic using an
 * {@link ArrowIndicator}.
 * </p>
 * 
 * <h3>Controls:</h3>
 * <ul>
 *   <li><b>Arrow keys</b> — Move the mech (consumes movement points).</li>
 *   <li><b>Mouse drag</b> — Aim and execute attacks (shows arrow indicator).</li>
 *   <li><b>Space bar</b> — End the mech's turn.</li>
 * </ul>
 * 
 * <p>
 * Mechs are typically used only by the player side and obey turn-based sequencing
 * handled by {@link GameWorld}.
 * </p>
 * @author Joshua Stevens
 */
public abstract class Mech extends Unit {
    private static final int DEFAULT_MAX_UPGRADE_SLOTS = 4;
    private int maxUpgradeSlots = DEFAULT_MAX_UPGRADE_SLOTS;
    // === Direction & Visuals ===
    private int lastDX = 0, lastDY = -1; // Facing up by default
    private ArrowIndicator arrow;
    private boolean isSelected = false;
    private final String baseImagePath;

    // === Formation Slot Index ===
    // Persistent slot index in formation (0, 1, 2, 3, etc.)
    // This never changes once assigned, even if other mechs die
    private int slotIndex = -1;

    // === Drag State ===
    private boolean isDragging = false;
    private boolean wasMouseDown = false;
    private int dragStartX = 0;
    private int dragStartY = 0;
    private boolean mousePressStartedOnMech = false;
    private boolean readyToFire = false;

    /** Minimum distance before drag actions register as aiming (in pixels). */
    private static final int DRAG_DEADZONE = 5;
    private int tileSize;
    
    
    // === Upgrade Slots ===
    private final List<Reward> appliedUpgrades = new ArrayList<>();

    // === Base stats for upgrade resets ===
    private final int baseMaxHealth;
    private final int baseMoveRange;
    private final int baseAttacksPerTurn;

    private boolean baseAttackStatsCaptured = false;
    private int baseAttackDamage = 0;
    private int baseAttackRange = 0;
    private double baseAttackCritRate = 0;
    private int baseTargetedRadius = 0;
    private int baseTargetedMinRange = 0;
    private boolean baseTargetedLineOfSight = false;
    private int baseAoEWidth = 1;
    private final List<StatusEffect> baseAttackEffects = new ArrayList<>();
    
    /**
     * Constructs a new Mech with the given stats and base image.
     *
     * @param health initial health value
     * @param moveRange number of tiles the mech can move per turn
     * @param attacksPerTurn number of attacks the mech can perform per turn
     * @param imagePath path to the mech's base sprite image
     */
    public Mech(int health, int moveRange, int attacksPerTurn, String imagePath) {
        super(health, moveRange, attacksPerTurn);
        this.baseImagePath = imagePath;
        this.baseMaxHealth = maxHealth;
        this.baseMoveRange = moveRange;
        this.baseAttacksPerTurn = attacksPerTurn;
    }

    @Override
    public void setAttack(Attack atk) {
        super.setAttack(atk);
        captureBaseAttackStats(atk);
    }

    /**
     * Called every frame while the world is running.
     * Handles player turn logic and input updates.
     */
    @Override
    public void act() {
        if (getWorld() == null) return;
        GameWorld world = (GameWorld)getWorld();
        if (!world.isPlayerTurn()) return;
    
        // ❌ remove: handleSelection(world);
    
        if (world.getSelectedMech() == this && !hasEndedTurn) {
            handleKeyboard(world);
            // Check if still alive after movement (might die from tile effects)
            if (getWorld() == null) return;
            handleAttackDrag();
        }
    }
    
    public int getMaxUpgradeSlots() {
        return maxUpgradeSlots;
    }
    
    public void increaseMaxUpgradeSlots(int amount) {
        maxUpgradeSlots += amount;
    }
    
    public void setMaxUpgradeSlots(int slots) {
        maxUpgradeSlots = Math.max(1, slots);
    }

    public int getUsedUpgradeSlots() {
        return countEquippedUpgrades();
    }

    public boolean hasFreeUpgradeSlot() {
        return countEquippedUpgrades() < maxUpgradeSlots;
    }

    public List<Reward> getAppliedUpgrades() {
        ensureUpgradeSlots();
        return new ArrayList<>(appliedUpgrades);
    }

    public List<Reward> getEquippedUpgrades() {
        List<Reward> equipped = new ArrayList<>();
        for (Reward reward : appliedUpgrades) {
            if (reward != null) {
                equipped.add(reward);
            }
        }
        return equipped;
    }

    public Reward getUpgradeAtSlot(int index) {
        ensureUpgradeSlots();
        if (index < 0 || index >= appliedUpgrades.size()) {
            return null;
        }
        return appliedUpgrades.get(index);
    }

    public void loadAppliedUpgrades(List<Reward> upgrades) {
        appliedUpgrades.clear();
        if (upgrades != null) {
            appliedUpgrades.addAll(upgrades);
        }
        ensureUpgradeSlots();
        // Rebuild upgrades to apply the effects (uses null world since this is called during loading)
        // The actual stat values are restored separately by MechHealthPersistence
    }
    
    /**
     * Modifies the mech's maximum health by the given delta.
     * Also heals the mech if the delta is positive.
     */
    public void modifyMaxHealth(int delta) {
        maxHealth = Math.max(1, maxHealth + delta);
    }
    
    /**
     * Modifies the mech's flat damage modifier.
     */
    public void modifyFlatDamage(int delta) {
        modifyFlatDamageModifier(delta);
    }

    public void applyUpgrade(Reward reward, GameWorld world) {
        if (reward == null) return;
        ensureUpgradeSlots();
        int slotIndex = appliedUpgrades.indexOf(null);
        if (slotIndex >= 0) {
            appliedUpgrades.set(slotIndex, reward);
        } else if (appliedUpgrades.size() < maxUpgradeSlots) {
            appliedUpgrades.add(reward);
        } else {
            return;
        }
        appliedUpgrades.add(reward);
        reward.applyToMech(this, world, true);
    }

    public Reward replaceUpgrade(int index, Reward reward, GameWorld world) {
        if (reward == null) return null;
        ensureUpgradeSlots();
        if (index < 0 || index >= appliedUpgrades.size()) return null;
        Reward swappedOut = appliedUpgrades.set(index, reward);
        rebuildUpgrades(world);
        return swappedOut;
    }
    
    public Reward removeUpgradeAt(int index, GameWorld world) {
        ensureUpgradeSlots();
        if (index < 0 || index >= appliedUpgrades.size()) return null;
        Reward removed = appliedUpgrades.set(index, null);
        if (removed != null) {
            rebuildUpgrades(world);
        }
        return removed;
    }

    private void captureBaseAttackStats(Attack atk) {
        if (baseAttackStatsCaptured || atk == null) return;
        baseAttackDamage = atk.getDamage();
        baseAttackRange = atk.getRange();
        baseAttackCritRate = atk.getCritRate();
        baseAttackEffects.clear();
        for (StatusEffect effect : atk.getEffects()) {
            baseAttackEffects.add(effect.copy());
        }

        if (atk instanceof TargetedAttack) {
            TargetedAttack ta = (TargetedAttack) atk;
            baseTargetedRadius = ta.getRadius();
            baseTargetedMinRange = ta.getMinRange();
            baseTargetedLineOfSight = ta.getLineOfSight();
        } else if (atk instanceof AoEAttack) {
            AoEAttack aa = (AoEAttack) atk;
            baseAoEWidth = aa.getWidth();
        }

        baseAttackStatsCaptured = true;
    }

    private void rebuildUpgrades(GameWorld world) {
        int currentHealth = getHealth();
        resetToBaseStats();
        for (Reward reward : appliedUpgrades) {
            if (reward != null) {
                reward.applyToMech(this, world, false);
            }
        }
        setHealth(Math.min(currentHealth, getMaxHealth()));
    }
    
    private int countEquippedUpgrades() {
        int count = 0;
        for (Reward reward : appliedUpgrades) {
            if (reward != null) {
                count++;
            }
        }
        return count;
    }

    private void ensureUpgradeSlots() {
        while (appliedUpgrades.size() < maxUpgradeSlots) {
            appliedUpgrades.add(null);
        }
        while (appliedUpgrades.size() > maxUpgradeSlots) {
            appliedUpgrades.remove(appliedUpgrades.size() - 1);
        }
    }

    private void resetToBaseStats() {
        setMaxHealth(baseMaxHealth);
        moveRange = baseMoveRange;
        movesLeft = baseMoveRange;
        attacksPerTurn = baseAttacksPerTurn;
        attacksLeft = baseAttacksPerTurn;

        if (attack != null) {
            attack.setDamage(baseAttackDamage);
            attack.setRange(baseAttackRange);
            attack.setCritRate(baseAttackCritRate);
            attack.clearEffects();
            for (StatusEffect effect : baseAttackEffects) {
                attack.addEffect(effect.copy());
            }

            if (attack instanceof TargetedAttack) {
                TargetedAttack ta = (TargetedAttack) attack;
                ta.setRadius(baseTargetedRadius);
                ta.setMinRange(baseTargetedMinRange);
                ta.setLineOfSight(baseTargetedLineOfSight);
            } else if (attack instanceof AoEAttack) {
                AoEAttack aa = (AoEAttack) attack;
                aa.setWidth(baseAoEWidth);
            }
        }
    }
    
    // === Keyboard Movement ===

    /**
     * Handles keyboard input for tile-based movement and turn ending.
     * Supports movement in 4 or 8 directions using arrow keys.
     *
     * @param world the current {@link GameWorld} instance
     */
    private void handleKeyboard(GameWorld world) {
        boolean up = Greenfoot.isKeyDown("up");
        boolean down = Greenfoot.isKeyDown("down");
        boolean left = Greenfoot.isKeyDown("left");
        boolean right = Greenfoot.isKeyDown("right");
    
        int dx = 0;
        int dy = 0;
    
        // Determine combined direction
        if (up && !down) dy = -1;
        else if (down && !up) dy = 1;
    
        if (left && !right) dx = -1;
        else if (right && !left) dx = 1;
    
        // Move only if one or both keys pressed (diagonal included)
        if ((dx != 0 || dy != 0) && canMove()) {
            // Switch to movement mode when using keyboard
            world.setModeToMovement();
            
            int nx = gridX + dx;
            int ny = gridY + dy;
    
            if (world.isValidTile(nx, ny) && !world.isTileOccupied(nx, ny)) {
                // ✅ Use moveWithTileEffects so tile multipliers apply
                if (moveWithTileEffects(nx, ny)) {
                    lastDX = dx;
                    lastDY = dy;
                    // Refresh movement indicators after moving (only if still alive)
                    if (getWorld() != null) {
                        world.refreshModeIndicators();
                        world.notifyTutorialMovementCompleted();
                    }
                }
            }
    
            // Only wait for key release if still in world
            if (getWorld() != null) {
                // Wait until keys are released before moving again
                while (Greenfoot.isKeyDown("up") || Greenfoot.isKeyDown("down") ||
                       Greenfoot.isKeyDown("left") || Greenfoot.isKeyDown("right")) {
                    Greenfoot.delay(1);
                }
            }
        }
    
        // End turn (only if still in world)
        if (getWorld() != null && Greenfoot.isKeyDown("space")) {
            world.deselectAndClearIndicators();
            endTurnForUnit();
            setSelected(false);
        }
    }

    private boolean allMechsEnded() {
        for (Mech m : getWorld().getObjects(Mech.class)) {
            if (!m.hasEndedTurn()) return false;
        }
        return true;
    }

     // === Attack Handling (Drag + Arrow Indicator) ===

    /**
     * Manages mouse-based attack direction and drag interactions.
     * Begins when the player clicks and drags from a Mech and ends when released.
     */
    private void handleAttackDrag() {
        
        MouseInfo mouse = Greenfoot.getMouseInfo();
        GameWorld world = (GameWorld)getWorld();
        if (mouse == null || world == null || !isSelected) return;
    
        int gx = gridX;
        int gy = gridY;
    
        boolean isMouseDown = mouse.getButton() == 1;
    
        // --- Start drag if mouse pressed on this mech ---
        if (Greenfoot.mousePressed(this)) {
            mousePressStartedOnMech = true;
            isDragging = false;  // reset dragging
            dragStartX = mouse.getX();
            dragStartY = mouse.getY();
        }
    
        // --- Update drag while holding mouse ---
        if (isMouseDown && mousePressStartedOnMech) {
            int dragDistance = (int) Math.hypot(mouse.getX() - dragStartX, mouse.getY() - dragStartY);
    
            if (!isDragging && dragDistance > DRAG_DEADZONE) {
                isDragging = true;
                // Switch to attack mode when starting a drag attack
                world.setModeToAttack();
                if (arrow == null && canAttack()) {
                    arrow = new ArrowIndicator(this, attack);
                    world.addObject(arrow, getX(), getY());
                }
            }
    
            if (isDragging) {
                int mouseGX = world.screenToGridX(mouse.getX());
                int mouseGY = world.screenToGridY(mouse.getY());
    
                int dx = mouseGX - gx;
                int dy = mouseGY - gy;
    
                // --- Clamp distance for attacks ---
                if (attack instanceof TargetedAttack) {
                    int distance = Math.max(Math.abs(dx), Math.abs(dy));
                    int range = attack.getRange();
                    if (distance > range) {
                        if (dx != 0) dx = dx * range / Math.abs(dx);
                        if (dy != 0) dy = dy * range / Math.abs(dy);
                    }
                } else {
                    if (dx != 0) dx = (dx > 0) ? 1 : -1;
                    if (dy != 0) dy = (dy > 0) ? 1 : -1;
                }
    
                setLastDragPixel(mouse.getX(), mouse.getY());
                if (arrow != null) arrow.setGridPosition(gx, gy, dx, dy);
            }
        }
    
        if (Greenfoot.mouseDragEnded(this) && isDragging && mousePressStartedOnMech) {
            isDragging = false;
            mousePressStartedOnMech = false;

            // Prefer current mouse position; fall back to last drag pixel recorded
            int pixelX = (mouse != null) ? mouse.getX() : getLastDragPixelX();
            int pixelY = (mouse != null) ? mouse.getY() : getLastDragPixelY();

            int targetGX = world.screenToGridX(pixelX);
            int targetGY = world.screenToGridY(pixelY);
            
            Unit targetUnit = null;
            for (Unit u : world.getUnitsAt(targetGX, targetGY)) {
                if (u != this) {
                    targetUnit = u;
                    break;
                }
            }

            if (targetUnit != null) {
                targetGX = targetUnit.getGridX();
                targetGY = targetUnit.getGridY();
            }

            int releaseDX = targetGX - gx;
            int releaseDY = targetGY - gy;

            // --- Clamp release distance ---
            if (attack instanceof TargetedAttack) {
                int distance = Math.max(Math.abs(releaseDX), Math.abs(releaseDY));
                int range = attack.getRange();
                if (distance > range) {
                    if (releaseDX != 0) releaseDX = releaseDX * range / Math.abs(releaseDX);
                    if (releaseDY != 0) releaseDY = releaseDY * range / Math.abs(releaseDY);
                }
            } else {
                if (releaseDX != 0) releaseDX = (releaseDX > 0) ? 1 : -1;
                if (releaseDY != 0) releaseDY = (releaseDY > 0) ? 1 : -1;
            }

            // Only set default direction if there is no valid target in the release tile
            if (releaseDX == 0 && releaseDY == 0) {
                boolean hasValidTarget = false;
                for (Enemy en : world.getEnemiesAt(gx, gy)) {
                    if (!en.isDead()) {
                        hasValidTarget = true;
                        break;
                    }
                }
            
                if (!hasValidTarget) {
                    // No enemies under the mech, cancel the attack
                    isDragging = false;
                    mousePressStartedOnMech = false;
                    if (arrow != null) {
                        arrow.remove();
                        arrow = null;
                    }
                    return;
                }
            }


            // Validate attack before executing: ensure there's something meaningful to hit
            if (attack != null && canAttack()) {
                readyToFire = true;
                attack.execute(world, gx, gy, releaseDX, releaseDY);
                spendAttack();
                world.notifyTutorialAttackCompleted();
                // Refresh indicators after attacking
                world.refreshModeIndicators();
            }

            if (arrow != null) {
                arrow.remove();
                arrow = null;
            }
        }
    
        // --- Update last mouse state for next frame ---
        wasMouseDown = isMouseDown;
    }

    // === Selection Visuals ===

    /**
     * Updates selection state and visual outline of the Mech.
     *
     * @param selected true to highlight this mech as selected
     */    
public void setSelected(boolean selected) {
    if (this.isSelected == selected) return;
    this.isSelected = selected;
    updateImage(getBaseImagePath());

    // 🧹 Clear stale attack/drag state when deselecting
    if (!selected) {
        isDragging = false;
        mousePressStartedOnMech = false;
        readyToFire = false;
        wasMouseDown = false;
        dragStartX = dragStartY = 0;

        if (arrow != null) {
            arrow.remove();
            arrow = null;
        }
    }
}

    /** @return true if this mech is currently selected. */
    public boolean isSelected() { return isSelected; }

    // Validate whether an attack from (gx,gy) in direction (dx,dy) would hit
    // at least one enemy and is not fully blocked by tile effects.
    private boolean isValidAttack(GameWorld world, int gx, int gy, int dx, int dy) {
        if (attack == null || world == null) return false;

        List<int[]> tiles = attack.getAffectedTiles(gx, gy, dx, dy);
        for (int[] t : tiles) {
            int tx = t[0], ty = t[1];

            if (!world.isInBounds(tx, ty)) continue;

            // If any tile effect blocks attacks here, stop propagation (same as Attack.execute)
            boolean blocked = false;
            for (TileEffect e : world.getTileEffectsAt(tx, ty)) {
                if (e.blocksAttack(this, tx, ty, world)) { blocked = true; break; }
            }
            if (blocked) break;

            // If an enemy exists at this tile (and isn't dead), it's a valid attack
            for (Enemy en : world.getEnemiesAt(tx, ty)) {
                if (!en.isDead()) return true;
            }
        }

        return false;
    }
    @Override
    protected void addedToWorld(World w) {
        GameWorld gw = (GameWorld) w;
        tileSize = gw.getTileSize();
        GreenfootImage base = new GreenfootImage(baseImagePath);
        base.scale(tileSize*4/5, tileSize*4/5);
        if (isSelected) base = createOutlinedImage(base, Color.WHITE);
        setImage(base);
    }
    // === Utility / Visuals ===
    private void updateImage(String imagePath) {
        
        GreenfootImage base = new GreenfootImage(imagePath);
        base.scale(tileSize*4/5, tileSize*4/5);
        if (isSelected) base = createOutlinedImage(base, Color.WHITE);
        setImage(base);
    }
    /**
     * Creates a white outline version of the given image for highlighting.
     *
     * @param baseImg the original image
     * @param outlineColor the color of the outline
     * @return a new outlined image
     */
    private GreenfootImage createOutlinedImage(GreenfootImage baseImg, Color outlineColor) {
        int w = baseImg.getWidth();
        int h = baseImg.getHeight();
        GreenfootImage outline = new GreenfootImage(w + 2, h + 2);
        outline.clear();

        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx == 0 && dy == 0) continue;
                GreenfootImage copy = new GreenfootImage(baseImg);
                for (int x = 0; x < copy.getWidth(); x++)
                    for (int y = 0; y < copy.getHeight(); y++)
                        if (copy.getColorAt(x, y).getAlpha() > 0)
                            copy.setColorAt(x, y, outlineColor);
                outline.drawImage(copy, dx + 1, dy + 1);
            }
        }
        outline.drawImage(baseImg, 1, 1);
        return outline;
    }

    /** @return the file path of the base image for this Mech. */
    protected String getBaseImagePath() {
        return baseImagePath;
    }
    /** @return true if the mech is dead. */
    @Override
    public boolean isDead() {
        return health <= 0;
    }

    /**
     * Starts this Mech’s turn, resetting its movement and attacks,
     * and triggering any tile-based start-of-turn effects.
     */
    @Override
    public void startTurnForUnit() {
        super.startTurnForUnit(); // this calls Unit.startTurnForUnit()
    
        // Your Mech-specific code
        movesLeft = moveRange;
        attacksLeft = attacksPerTurn;
        hasEndedTurn = false;
    
        // Keep tile effects if needed
        GameWorld world = (GameWorld)getWorld();
        if (world != null) {
            for (TileEffect e : world.getTileEffectsAt(gridX, gridY)) {
                e.onTurnStart(this, world);
            }
        }
    }

    /** @return this mech’s facing X-direction (–1, 0, or 1). */
    public int getDirX() { return lastDX; }
    /** @return this mech’s facing Y-direction (–1, 0, or 1). */
    public int getDirY() { return lastDY; }

    /**
     * Overrides moveWithTileEffects to update visibility after movement.
     * This ensures that the fog of war updates when a mech moves.
     */
    @Override
    public boolean moveWithTileEffects(int gx, int gy) {
        boolean success = super.moveWithTileEffects(gx, gy);
        if (success) {
            GameWorld world = (GameWorld) getWorld();
            if (world != null) {
                world.onMechMoved();
            }
        }
        return success;
    }
    
    /**
     * Called when this mech dies. Marks the mech slot as permanently dead
     * so it never respawns in future encounters.
     */
    @Override
    protected void die() {
        // Mark this mech slot as permanently dead
        int mechIndex = getMechIndex();
        if (mechIndex >= 0) {
            MechHealthPersistence.markMechSlotAsDead(mechIndex);
        }
        
        // Call parent die() to handle removal from world
        super.die();
    }
    
    /**
     * Gets this mech's permanent slot index in the formation (0, 1, 2, 3)
     * This index is assigned at spawn and never changes.
     */
    public int getSlotIndex() {
        return slotIndex;
    }
    
    /**
     * Sets this mech's slot index in the formation.
     * Should only be called once when the mech is spawned.
     */
    public void setSlotIndex(int index) {
        if (this.slotIndex == -1) {
            this.slotIndex = index;
        }
    }
    
    /**
     * Gets this mech's index in the formation (0, 1, 2, 3)
     * Uses the persistent slot index if set, otherwise falls back to list position.
     */
    private int getMechIndex() {
        // Use persistent slot index if set
        if (slotIndex >= 0) {
            return slotIndex;
        }
        // Fallback to list position (shouldn't happen if setSlotIndex was called)
        if (getWorld() == null) return -1;
        java.util.List<Mech> mechs = getWorld().getObjects(Mech.class);
        for (int i = 0; i < mechs.size(); i++) {
            if (mechs.get(i) == this) {
                return i;
            }
        }
        return -1;
    }
}
