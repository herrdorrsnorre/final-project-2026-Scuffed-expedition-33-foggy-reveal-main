import greenfoot.*;
import java.util.List;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
/**
 * Base abstract class representing any unit that can move, attack, and interact
 * with status and tile effects. Shared by both player Mechs and Enemies.
 * @author Joshua Stevens
 */

public abstract class Unit extends Actor {
    /** The current health of the unit. */
    protected int health;
    
    /** The maximum health of the unit. */
    protected int maxHealth;
    
    /** The maximum number of tiles this unit can move per turn. */
    protected int moveRange;    
    
    /** Remaining movement points for the current turn. */
    protected double movesLeft;     
    
    /** Number of attacks this unit can perform each turn. */
    protected int attacksPerTurn;    
    
    /** Number of attacks this unit can perform each turn. */
    protected int attacksLeft;       
    
    /** Current X position on the grid. */
    protected int gridX;

    /** Current Y position on the grid. */
    protected int gridY;

    /** The attack object associated with this unit, defining its attack behavior. */
    protected Attack attack;

    /** Whether this unit has ended its turn. */
    protected boolean hasEndedTurn = false;

    /** The last recorded pixel X coordinate during a drag operation. */
    protected int lastDragPixelX = -1;

    /** The last recorded pixel Y coordinate during a drag operation. */
    protected int lastDragPixelY = -1;

    /** List of currently active status effects applied to this unit. */
    protected List<StatusEffect> activeEffects;

    /** Map of active effects to their visual indicators. */
    protected Map<StatusEffect, UnitEffectIndicator> effectIndicators;

    /** Visual indicator currently displayed above this unit. */
    protected UnitEffectIndicator activeIndicator;

    /** Whether the unit has started its turn this round. */
    protected boolean hasStartedTurn = false;

    /** Temporary modifier applied to movement range (can be positive or negative). */
    protected int moveRangeModifier = 0;

    /** Temporary modifier applied to attack range (can be positive or negative). */
    protected int attackRangeModifier = 0;
    
    /** Reference to a currently active non-stackable debuff effect. */
    private StatDebuffEffect activeNonStackableDebuff = null;
    
    /** Modifier to the attack damage */

    protected int flatDamageModifier = 0;

    /** Whether this unit blocks line of sight for the fog of war system. */
    protected boolean blocksLineOfSight = false;
    
    protected boolean blocksAttack = false;
    
    /**
     * Constructs a new Unit.
     *
     * @param health the starting health of the unit
     * @param moveRange the number of tiles the unit can move per turn
     * @param attacksPerTurn the number of attacks the unit can perform per turn
     */
    public Unit(int health, int moveRange, int attacksPerTurn) {
        this.health = health;
        this.maxHealth = health;
        this.moveRange = moveRange;
        this.movesLeft = moveRange;
        this.attacksPerTurn = attacksPerTurn;
        this.attacksLeft = attacksPerTurn;
        this.activeEffects = new ArrayList<>();
        this.effectIndicators = new HashMap<>();
    }
    //=== Health / Death ===
    /**
     * Reduces the unit's health by a specified amount.
     * If health reaches zero or below, triggers {@link #die()}.
     *
     * @param amount the amount of damage to apply
     */
    public void takeDamage(int amount) {
        health -= amount;
        if (health <= 0) {
            health = 0;
            die();
        }
    }
    /**
     * Checks whether this unit is dead.
     *
     * @return {@code true} if health is zero or less, {@code false} otherwise
     */
    public boolean isDead() {
        return health <= 0;
    }

    /**
     * Checks whether this unit blocks line of sight for the fog of war system.
     * By default, all units block line of sight, but this can be toggled.
     *
     * @return {@code true} if this unit blocks line of sight, {@code false} otherwise
     */
    public boolean blocksLineOfSight() {
        return blocksLineOfSight;
    }

    /**
     * Sets whether this unit blocks line of sight for the fog of war system.
     * Set to false to make this unit "transparent" to vision (e.g., for stealth units,
     * ghosts, or units that shouldn't obstruct player vision).
     *
     * @param blocks {@code true} to block line of sight, {@code false} to allow vision through
     */
    public void setBlocksLineOfSight(boolean blocks) {
        this.blocksLineOfSight = blocks;
    }
    /**
     * Sets whether this unit blocks attacks.
     * Set to false to make this unit pierceable
     * ghosts, or units that shouldn't obstruct player attacks).
     *
     * @param blocks {@code true} to block attacks, {@code false} to allow attacks through
     */
    public void setBlocksAttack(boolean blocks) {
        this.blocksAttack = blocks;
    }
    /**
     * Checks whether this unit blocks attacks.
     * By default, all units block attacks, but this can be toggled.
     *
     * @return {@code true} if this unit blocks attacks, {@code false} otherwise
     */
    public boolean blocksAttack() 
    {
        return blocksAttack;
    }

    /**
     * Handles cleanup when this unit dies.
     * Removes all effects, visual indicators, and the unit from the world.
     */
    protected void die() {
        // Clean up status effects
        for (StatusEffect effect : new ArrayList<>(activeEffects)) {
            removeStatusEffect(effect);
        }

        // Remove visual indicator
        if (activeIndicator != null) {
            World w = getWorld();
            if (w != null) w.removeObject(activeIndicator);
            activeIndicator = null;
        }

        // Remove unit safely
        World w = getWorld();
        if (w != null) w.removeObject(this);
    }

      // === Turn control ===

    /**
     * Called at the start of this unit’s turn.
     * Resets movement and attack counters and processes tile effects.
     */
    public void startTurnForUnit() { 
        hasEndedTurn = false; 
        hasStartedTurn = true;
        resetMoves(); 
        resetAttacks();
        processTurnStart(); 

        GameWorld world = (GameWorld)getWorld();
        if (world != null) world.processTileEffectsTurnStart(this);
    }
    /**
     * Called when this unit’s turn ends.
     * Processes turn-end effects and updates world state.
     */
    public void endTurnForUnit() { 
        processTurnEnd();  
        hasEndedTurn = true; 
        hasStartedTurn = false;

        GameWorld world = (GameWorld)getWorld();
        if (world != null) world.processTileEffectsTurnEnd(this);
    }
    /**
     * Adds a status effect to this unit and applies it visually.
     * 
     * @param effect the effect to apply
     * @param world the game world context
     */
    public void addStatusEffect(StatusEffect effect, GameWorld world) {
        if (effect == null) return;
        activeEffects.add(effect);
        effect.onApply(this, world);
        GameWorld gw = (GameWorld) getWorld();
        if (gw == null) return;
        // If the effect has a visual, attach it directly to the effect
        if (effect instanceof UnitEffect ue) {
            World w = getWorld();
            if (w != null) {
                UnitEffectIndicator ind = new UnitEffectIndicator(this, ue.getVisualColor());
                w.addObject(ind, gw.gridToPixelX(getGridX()), gw.gridToPixelY(getGridY()));
    
                // store the reference *inside the effect* so we can remove it later
                ue.setIndicator(ind);
                effectIndicators.put(effect, ind);

            }
        }
    }
    /**
     * Adds a status effect to this unit without explicit world parameter.
     * 
     * @param effect the status effect to add
     */
    public void addStatusEffect(StatusEffect effect) {
        if (effect == null) return;
    
        activeEffects.add(effect);
        GameWorld world = (GameWorld) getWorld();
        if (world == null) return;
        effect.onApply(this, world);
        

        // If the effect has a visual, attach it directly to the effect
        if (effect instanceof UnitEffect ue) {
            World w = getWorld();
            if (w != null) {
                UnitEffectIndicator ind = new UnitEffectIndicator(this, ue.getVisualColor());
                w.addObject(ind, world.gridToPixelX(getGridX()), world.gridToPixelY(getGridY()));    
                // store the reference *inside the effect* so we can remove it later
                ue.setIndicator(ind);
                effectIndicators.put(effect, ind);

            }
        }
    }
    /**
     * Removes a status effect from this unit and cleans up visuals.
     * 
     * @param effect the effect to remove
     */
    public void removeStatusEffect(StatusEffect effect) {
        if (effect == null) return;
    
        effect.onExpire(this, (GameWorld)getWorld());
        activeEffects.remove(effect);
    
        // remove the indicator if one was created
        if (effect instanceof UnitEffect ue) {
            UnitEffectIndicator ind = ue.getIndicator();
            if (ind != null && ind.getWorld() != null) {
                ind.getWorld().removeObject(ind);
            }
        }
    }

    /**
     * Updates all visual indicators to follow this unit’s current position.
     */
    public void updateIndicator() {
        GameWorld world = (GameWorld) getWorld();
        if (world == null) return;
        for (UnitEffectIndicator ind : effectIndicators.values()) {
            ind.setLocation(world.gridToPixelX(getGridX()), world.gridToPixelY(getGridY()));
        }
    }

    // === Movement / Attack ===
    /**
     * Moves the unit to the given grid coordinates if not blocked.
     *
     * @param gx target grid X
     * @param gy target grid Y
     * @return {@code true} if movement succeeded, {@code false} otherwise
     */
    public boolean setGridLocation(int gx, int gy) {
        GameWorld world = (GameWorld)getWorld();
        if (world == null) return false;

        List<TileEffect> tileEffects = world.getTileEffectsAt(gx, gy);
        for (TileEffect effect : tileEffects) {
            if (effect.blocksMovement(this, gx, gy, world)) return false;
        }

        gridX = gx;
        gridY = gy;
        setLocation(world.gridToPixelX(gx), world.gridToPixelY(gy));

        for (TileEffect effect : tileEffects) {
            effect.onStep(this, gx, gy, world);
        }
        if (effectIndicators != null) updateIndicator();

        return true;
    }
    
    /** @return The current grid X position of this unit. */
    public int getGridX() { return gridX; }
    
    /** @return The current grid Y position of this unit. */
    public int getGridY() { return gridY; }
    
    /**
     * Spends a specified amount of movement points.
     *
     * @param cost the amount of movement to deduct
     */
    public void spendMove(double cost) {
        movesLeft -= cost;
        if (movesLeft < 0) movesLeft = 0;
    }
    
    /** @return {@code true} if the unit has enough movement points for the given cost. */
    public boolean canMove(double cost) {
        return movesLeft >= cost;
    }
    
    /** @return {@code true} if the unit can move at all. */
    public boolean canMove() {
        return movesLeft > 0;
    }
    
    /** Resets the unit's remaining movement points to full. */
    public void resetMoves() {
        movesLeft = moveRange;
    }
    
    /** @return {@code true} if the unit has remaining attacks available. */
    public boolean canAttack() { 
        return attacksLeft > 0 && attack != null;
    }
    
    /** @return the number of attacks remaining this turn. */
    public int getAttacksLeft() { return attacksLeft; }
    
    /** Deducts one attack use from the remaining attacks. */
    public void spendAttack() { if (attacksLeft > 0) attacksLeft--; }
    
    /** Deducts one attack use from the remaining attacks. */
    public void resetAttacks() { attacksLeft = attacksPerTurn; }

    /** Sets the attack behavior of this unit. */
    public void setAttack(Attack atk) { this.attack = atk; }
    
    /** @return The attack object assigned to this unit. */
    public Attack getAttack() { return attack; }

    /**
     * Executes an attack in a given direction if the unit can attack.
     *
     * @param dx X-direction offset relative to the unit
     * @param dy Y-direction offset relative to the unit
     */
    public void doAttack(int dx, int dy) {
        if (canAttack()) {
            attack.execute((GameWorld)getWorld(), gridX, gridY, dx, dy);
            spendAttack();
        }
    }
    
    /**
     * Modifies the unit's movement range by a specified delta.
     *
     * @param delta change in movement range (positive or negative)
     */
    public void modifyMoveRange(int delta) {
        moveRange += delta;
        if (moveRange < 0) moveRange = 0;
    
        // If movesLeft is currently full, keep it full
        if (movesLeft == moveRange - delta) {
            movesLeft = moveRange;
        } else {
            movesLeft += delta;
            if (movesLeft > moveRange) movesLeft = moveRange;
            if (movesLeft < 0) movesLeft = 0;
        }
    }
    
    /**
     * Modifies the number of attacks per turn.
     *
     * @param delta change in attacks per turn (positive or negative)
     */
    public void modifyAttacksPerTurn(int delta) {
        attacksPerTurn += delta;
        if (attacksPerTurn < 0) attacksPerTurn = 0;
    
        // If attacksLeft is currently full, keep it full
        if (attacksLeft == attacksPerTurn - delta) {
            attacksLeft = attacksPerTurn;
        } else {
            attacksLeft += delta;
            if (attacksLeft > attacksPerTurn) attacksLeft = attacksPerTurn;
            if (attacksLeft < 0) attacksLeft = 0;
        }
    }

    /** Sets the last drag position in pixels. */
    public void setLastDragPixel(int px, int py) { lastDragPixelX = px; lastDragPixelY = py; }

    /** @return The last recorded drag pixel X coordinate. */
    public int getLastDragPixelX() { return lastDragPixelX; }

    /** @return The last recorded drag pixel Y coordinate. */
    public int getLastDragPixelY() { return lastDragPixelY; }

    /** @return {@code true} if this unit has ended its turn. */
    public boolean hasEndedTurn() { return hasEndedTurn; }

    /** @return {@code true} if this unit has started its turn. */
    public boolean hasStartedTurn() { return hasStartedTurn; }

    /** Clears the turn-ended flag for this unit. */
    public void clearTurnFlag() { hasEndedTurn = false; }

    /** @return The unit’s current health. */
    public int getHealth() { return health; }
    
    /** @return Display name for UI elements. */
    public String getDisplayName() { return getClass().getSimpleName(); }
    
    /** @return The base movement range of this unit. */
    public int getMoveRange() { return moveRange; }

    /** @return The base number of attacks this unit can perform per turn. */
    public int getAttacksPerTurn() { return attacksPerTurn; }

    /**
     * Called at the start of the turn to process start-of-turn effects.
     */
    public void processTurnStart() {
        for (StatusEffect effect : new ArrayList<>(activeEffects)) {
            effect.onTurnStart(this, (GameWorld) getWorld());
            if (effect.isExpired()) removeStatusEffect(effect);
        }
        updateIndicator();
    }

    /**
     * Called at the end of the turn to process end-of-turn effects.
     */
    public void processTurnEnd() {
        for (StatusEffect effect : new ArrayList<>(activeEffects)) {
            effect.onTurnEnd(this, (GameWorld) getWorld());
            if (effect.isExpired()) removeStatusEffect(effect);
        }
        updateIndicator();
    }

    /** @return The effective movement range including modifiers. */
    public int getEffectiveMoveRange() {
        return Math.max(0, moveRange + moveRangeModifier);
    }

    /** @return The effective attack range including modifiers. */
    public int getEffectiveAttackRange() {
        if (attack == null) return 0;
        return Math.max(0, attack.getRange() + attackRangeModifier);
    }

    /** @return The effective minimum attack range. */
    public int getEffectiveMinAttackRange() {
        if (attack == null) return 0;
        return Math.max(0, attack.getMinRange());
    }

    /**
     * Checks whether this unit currently has a status effect of a given type.
     *
     * @param type the class type of the status effect
     * @return {@code true} if an effect of that type is active, {@code false} otherwise
     */
    public boolean hasEffectOfType(Class<? extends StatusEffect> type) {
        for (StatusEffect eff : activeEffects) {
            if (type.isInstance(eff)) return true;
        }
        return false;
    }

    /** @return The currently active non-stackable debuff, if any. */
    public StatDebuffEffect getActiveNonStackableDebuff() { return activeNonStackableDebuff; }

    /** Sets the currently active non-stackable debuff. */
    public void setActiveNonStackableDebuff(StatDebuffEffect debuff) { activeNonStackableDebuff = debuff; }

    /**
     * Moves the unit to the given tile, applying all relevant tile effects
     * and deducting movement cost accordingly.
     *
     * @param gx target grid X coordinate
     * @param gy target grid Y coordinate
     * @return {@code true} if movement succeeded, {@code false} otherwise
     */
    public boolean moveWithTileEffects(int gx, int gy) {
        GameWorld world = (GameWorld) getWorld();
        if (world == null) return false;

        List<TileEffect> tileEffects = world.getTileEffectsAt(gx, gy);

        for (TileEffect effect : tileEffects) {
            if (effect.blocksMovement(this, gx, gy, world)) return false;
        }

        double moveCost = 1.0;
        for (TileEffect effect : tileEffects) {
            moveCost *= effect.getMoveCost(this, gx, gy, world);
        }

        if (!canMove(moveCost)) return false;
        spendMove(moveCost);

        gridX = gx;
        gridY = gy;
        setLocation(world.gridToPixelX(gx), world.gridToPixelY(gy));

        for (TileEffect effect : tileEffects) {
            effect.onStep(this, gx, gy, world);
        }
        if (effectIndicators != null) updateIndicator();

        return true;
    }

    /**
     * Applies a movement multiplier for fractional movement costs.
     *
     * @param multiplier movement multiplier (>1 increases movement cost)
     */
    public void applyMovementMultiplier(double multiplier) {
        if (multiplier <= 1.0) return;
        int extraMoves = (int) Math.ceil(multiplier) - 1;
        for (int i = 0; i < extraMoves; i++) spendMove(1);
    }

    /**
     * Calculates the total movement cost to enter a specific tile.
     *
     * @param gx grid X coordinate of the target tile
     * @param gy grid Y coordinate of the target tile
     * @return the total movement cost (never below 0.1)
     */
    public double getTileMoveCost(int gx, int gy) {
        GameWorld world = (GameWorld) getWorld();
        if (world == null) return 1.0;

        double cost = 1.0;
        for (TileEffect effect : world.getTileEffectsAt(gx, gy)) {
            cost *= effect.getMoveCost(this, gx, gy, world);
        }
        return Math.max(0.1, cost);
    }
    /**
     * Directly places this unit on a grid coordinate without triggering movement effects
     * or checking force-move immunity. Intended for setup and spawning only.
     */
    public final void placeAt(int gx, int gy) {
        this.gridX = gx;
        this.gridY = gy;
        GameWorld gw = (GameWorld) getWorld();
        if (getWorld() != null) {
            setLocation(gw.gridToPixelX(gx), gw.gridToPixelY(gy));
        }
    }
    
    public double getMovesLeft() {
        return movesLeft;
    }
    protected boolean isAlly(Unit u) {
        // Example logic — adjust as needed
        return (this instanceof Enemy && u instanceof Enemy) ||
               (this instanceof Mech && u instanceof Mech) ||
               (this instanceof NPC && u instanceof NPC);
    }
    
    public int getFlatDamageModifier() { return flatDamageModifier; }
    
    public void setFlatDamageModifier(int value) {
        flatDamageModifier = value;
    }
    
    public void modifyFlatDamageModifier(int delta) {
        flatDamageModifier += delta;
    }
    
    /**
     * Returns the modified damage after applying flat bonuses/penalties.
     */
    public int getModifiedDamage(int baseDamage) {
        return baseDamage + flatDamageModifier;
    }
    
    /**
     * Gets the list of active status effects on this unit.
     * Returns a copy to prevent external modification.
     */
    public List<StatusEffect> getActiveEffects() {
        return new ArrayList<>(activeEffects);
    }
    
    /**
     * Heals the unit by the given amount.
     * Does not exceed the unit's maximum health.
     */
    public void heal(int amount) {
        health = Math.min(health + amount, maxHealth);
    }
    
    /**
     * Sets the unit's health to a specific value.
     * Clamped between 0 and maxHealth.
     */
    public void setHealth(int newHealth) {
        health = Math.max(0, Math.min(newHealth, maxHealth));
    }
    
    /**
     * Gets the maximum health of the unit.
     */
    public int getMaxHealth() {
        return maxHealth;
    }
    
    /**
     * Sets the maximum health of the unit (for permanent stat increases).
     */
    public void setMaxHealth(int newMaxHealth) {
        maxHealth = Math.max(1, newMaxHealth);
        // Ensure current health doesn't exceed new max
        if (health > maxHealth) {
            health = maxHealth;
        }
    }
    
    /**
     * Adds a damage modifier (permanent increase to attack damage).
     */
    public void addDamageModifier(int amount) {
        flatDamageModifier += amount;
    }
    
    /**
     * Modifies the attack range by the given delta.
     */
    public void modifyAttackRange(int delta) {
        attackRangeModifier += delta;
    }
    
    /**
     * Increases the number of attacks per turn.
     */
    public void addAttacksPerTurn(int amount) {
        attacksPerTurn = Math.max(1, attacksPerTurn + amount);
        attacksLeft = attacksPerTurn;
    }
    
    /**
     * Increases the critical hit rate (0-100%).
     */
    public void addCritRate(int amount) {
        if (attack != null) {
            attack.setCritRate(Math.min(100, attack.getCritRate() + amount));
        }
    }
}
