import java.util.List;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.Random;

/**
 * Represents an abstract attack performed by a {@link Unit}.
 * 
 * <p>An {@code Attack} defines a damage value, range, and a set of optional
 * {@link StatusEffect}s (such as {@link UnitEffect} or {@link TileEffect})
 * that are applied when the attack is executed. Subclasses may define
 * specialized targeting or area-of-effect behavior.</p>
 * 
 * <p>Attack execution respects tile blocking effects (see {@link TileEffect#blocksAttack})
 * and automatically prevents applying duplicate effects to the same unit
 * during a single attack instance.</p>
 * @author Joshua Stevens
 */
public abstract class Attack {
    /** The unit that originated the attack. */
    protected Unit source;
    /** The amount of damage this attack deals to affected units. */
    protected int damage;
    /** The maximum range (in tiles) that this attack can reach. */
    protected int range;
    protected double critRate;
    private static final Random RNG = new Random();
    
    /** If true, this attack heals instead of dealing damage. */
    protected boolean isHeal = false;

    /** List of optional status effects applied when this attack hits. */
    protected List<StatusEffect> effects;
    
    /**
     * Constructs a new {@code Attack}.
     * 
     * @param source the unit performing the attack
     * @param damage the damage value to deal
     * @param range  the maximum range (in tiles)
     * @param CritRate (0-100 chance) for a critical hit that doubles damage
     */
    public Attack(Unit source, int damage, int range, double critRate) {
        this.source = source;
        this.damage = damage;
        this.range = range;
        this.critRate = Math.max(0, Math.min(100, critRate));
        this.effects = new ArrayList<>();
    }
    /** @return the damage value of this attack */
    public int getDamage() { return damage; }
    
    /**
     * Sets the attack damage to a specific value.
     *
     * @param newDamage the new damage value
     */
    public void setDamage(int newDamage) {
        damage = Math.max(0, newDamage);
    }
    
    /**
     * Modifies the attack damage by a given delta.
     * 
     * @param delta the change to apply to the damage
     */
    public void modifyDamage(int delta) {
        damage += delta;
        if (damage < 0) damage = 0;
    }
    
    /** @return the attack range in tiles */
    public int getRange() { return range; }
    /** @return the unit that originated this attack */
    public Unit getSource() { return source; }
    /** Returns the critical hit chance. */
    public double getCritRate() { return critRate; }
    /**
     * Modifies the attack range by a given delta.
     * 
     * @param delta the change to apply to the range
     *              (can be negative to decrease range)
     */
    public void modifyRange(int delta) {
        range += delta;
        if (range < 0) range = 0;
    }
    
    /**
     * Sets the attack range to a specific value.
     *
     * @param newRange the new range value
     */
    public void setRange(int newRange) {
        range = Math.max(0, newRange);
    }
    
    /**
     * Sets the critical hit rate.
     * 
     * @param rate the critical hit chance (0-100)
     */
    public void setCritRate(double rate) {
        this.critRate = Math.max(0, Math.min(100, rate));
    }
    
    /**
     * Sets whether this attack heals instead of dealing damage.
     * 
     * @param heal true to heal affected units, false to deal damage
     */
    public void setIsHeal(boolean heal) {
        this.isHeal = heal;
    }
    
    /**
     * Returns whether this attack heals instead of dealing damage.
     * 
     * @return true if this attack heals, false if it deals damage
     */
    public boolean getIsHeal() {
        return isHeal;
    }
    
    /**
     * Adds a status effect that this attack will apply to affected tiles or units.
     * 
     * @param effect the status effect to add
     */
    public void addEffect(StatusEffect effect) {
        effects.add(effect);
    }
    /**
     * @return a list of all status effects applied by this attack
     */
    public List<StatusEffect> getEffects() {
        return effects;
    }
    
    /**
     * Removes all status effects applied by this attack.
     */
    public void clearEffects() {
        effects.clear();
    }

    /**
     * Returns a list of grid coordinates affected by this attack.
     * 
     * <p>By default, this returns a straight line of tiles of length {@link #range}
     * starting from the source position in the direction of (dx, dy).</p>
     * 
     * @param gx starting grid X coordinate
     * @param gy starting grid Y coordinate
     * @param dx direction X component
     * @param dy direction Y component
     * @return list of affected tile coordinates
     */
    public List<int[]> getAffectedTiles(int gx, int gy, int dx, int dy) {
        List<int[]> tiles = new ArrayList<>();
        if (dx == 0 && dy == 0) return tiles;

        for (int f = 1; f <= range; f++) {
            int tx = gx + dx * f;
            int ty = gy + dy * f;
            tiles.add(new int[]{tx, ty});
        }
        return tiles;
    }
    /**
     * Executes the attack logic, applying damage and effects to all affected tiles and units.
     * 
     * <p>This method automatically respects tile-blocking effects (e.g. {@link BlockedTileEffect})
     * and prevents multiple applications to the same unit during a single attack.</p>
     * 
     * @param world the {@link GameWorld} context
     * @param gx grid X position of the source
     * @param gy grid Y position of the source
     * @param dx attack direction X
     * @param dy attack direction Y
     */
    public void execute(GameWorld world, int gx, int gy, int dx, int dy) {
        if (source == null || source.isDead()) return;
        Set<Unit> affectedUnits = new HashSet<>(); // track all units hit during this attack
        List<int[]> tiles = getAffectedTiles(gx, gy, dx, dy);
    
        for (int[] t : tiles) {
            int tx = t[0], ty = t[1];
    
            // --- Check for attack-blocking tile effects ---
            boolean blocked = false;
            for (TileEffect effect : world.getTileEffectsAt(tx, ty)) {
                if (effect.blocksAttack(source, tx, ty, world)) {
                    blocked = true;
                    break;
                }
            }
    
            if (blocked) break;
    
            // Call existing method, but internally handle affectedUnits
            applyTileEffectOnce(world, tx, ty, affectedUnits);
            world.updateVisibility();

        }
    }
    
    /**
     * Helper method for applying tile and unit effects once per attack.
     * 
     * @param world          the current game world
     * @param tx             target grid X
     * @param ty             target grid Y
     * @param affectedUnits  set of units already affected by this attack
     */
    private void applyTileEffectOnce(GameWorld world, int tx, int ty, Set<Unit> affectedUnits) {
        if (!world.isInBounds(tx, ty)) return;
    
        // Deal damage or heal and apply unit effects only if not already affected
        for (Unit u : world.getUnitsAt(tx, ty)) {
            // Allow self-healing (source can heal itself), but not self-damage
            boolean canAffect = (isHeal || u != source) && !affectedUnits.contains(u);
            if (canAffect) {
                int damageOrHeal = calculateDamage();
                if (isHeal) {
                    int healthBefore = u.getHealth();
                    u.heal(damageOrHeal);
                    int healthAfter = u.getHealth();
                    //System.out.println("[HEAL] " + source.getClass().getSimpleName() + " healed " + 
                    //    u.getClass().getSimpleName() + (u == source ? " (self)" : "") + " for " + damageOrHeal + 
                    //    " (HP: " + healthBefore + " -> " + healthAfter + "/" + u.getMaxHealth() + ")");
                } else {
                    u.takeDamage(damageOrHeal);
                    if (u instanceof NPC && source instanceof Enemy) {
                        NPC npc = (NPC) u;
                        npc.registerAttacker((Enemy) source);
                    }
                    if (u instanceof NPC && source instanceof Mech) {
                        try {
                            ((NPC)u).registerAttacker((Mech) source);
                        } catch (ClassCastException ignored) {}
                    }
                }
                affectedUnits.add(u);
    
                for (StatusEffect effect : effects) {
                    StatusEffect copy = effect.copy();
                    if (copy instanceof UnitEffect) {
                        u.addStatusEffect(copy, world);
                    }
                }
            }
        }
    
        // Tile effects still apply every time
        for (StatusEffect effect : effects) {
            StatusEffect copy = effect.copy();
            if (copy instanceof TileEffect tileEffect) {
                tileEffect.setGridPosition(tx, ty);
                world.addTileEffect(tileEffect, tx, ty);
                tileEffect.onApply(null, world);
                tileEffect.spawnVisual(world);
            }
        }
    }
    /** Calculates final damage (handles critical hits). */
    protected int calculateDamage() {
        int finalDamage = damage;
        if (RNG.nextDouble() * 100 < critRate) {
            finalDamage *= 2;
            // Optional: visual or sound cue
            // Greenfoot.playSound("crit_hit.wav");
        }
        return finalDamage;
    }
    /**
     * Applies tile and unit effects to a specific tile.
     * 
     * <p>This method does not prevent duplicate applications across tiles,
     * unlike {@link #applyTileEffectOnce} which handles duplicate checks.</p>
     * 
     * @param world the game world
     * @param tx    grid X of the target tile
     * @param ty    grid Y of the target tile
     */
    protected void applyTileEffect(GameWorld world, int tx, int ty) {
        if (!world.isInBounds(tx, ty)) return;
    
        // Track affected units per attack
        Set<Unit> affectedUnits = new HashSet<>();
    
        // Deal damage or heal and apply unit effects
        for (Unit u : world.getUnitsAt(tx, ty)) {
            // Allow self-healing (source can heal itself), but not self-damage
            boolean canAffect = (isHeal || u != source) && !affectedUnits.contains(u);
            if (canAffect) {
                int damageOrHeal = calculateDamage();
                if (isHeal) {
                    int healthBefore = u.getHealth();
                    u.heal(damageOrHeal);
                    int healthAfter = u.getHealth();
                    //System.out.println("[HEAL] " + source.getClass().getSimpleName() + " healed " + 
                    //    u.getClass().getSimpleName() + (u == source ? " (self)" : "") + " for " + damageOrHeal + 
                    //    " (HP: " + healthBefore + " -> " + healthAfter + "/" + u.getMaxHealth() + ")");
                } else {
                    u.takeDamage(damageOrHeal);
                    // register attacker if target is NPC and source is a Mech (non-null check)
                    if (u instanceof NPC && source instanceof Enemy) {
                        NPC npc = (NPC) u;
                        npc.registerAttacker((Enemy) source);
                    }

                    if (u instanceof NPC && source instanceof Mech) {
                        try {
                            ((NPC)u).registerAttacker((Mech) source);
                        } catch (ClassCastException ignored) {}
                    }
                }
                affectedUnits.add(u);
    
                for (StatusEffect effect : effects) {
                    StatusEffect copy = effect.copy();
                    if (copy instanceof UnitEffect) {
                        u.addStatusEffect(copy);
                    }
                }
            }
        }
    
        // Apply tile effects
        for (StatusEffect effect : effects) {
            StatusEffect copy = effect.copy();
            if (copy instanceof TileEffect tileEffect) {
                tileEffect.setGridPosition(tx, ty);
                world.addTileEffect(tileEffect, tx, ty);
                tileEffect.onApply(null, world);
                tileEffect.spawnVisual(world);
            }
        }
    }

    /**
     * shows a preview of the attack range (e.g., for targeting visualization).
     * 
     * @param world the game world
     * @param gx    grid X of the source
     * @param gy    grid Y of the source
     * @param dx    direction X
     * @param dy    direction Y
     */    
    public void showPreview(GameWorld world, int gx, int gy, int dx, int dy) {
        List<int[]> tiles = getAffectedTiles(gx, gy, dx, dy);
        for (int[] t : tiles) {
            int tx = t[0], ty = t[1];
            ArrowIndicator ind = new ArrowIndicator(source, this);
            ind.setGridPosition(gx, gy, dx, dy);

            world.addObject(ind,
                world.gridToPixelX(tx),
                world.gridToPixelY(ty));
        }
    }
    
    /** @return the width (in tiles) of this attack’s area; default is 1 */
    public int getWidth() { return 1; } 
    
    /** @return the minimum range before the attack can begin; default is 0 */
    public int getMinRange() { return 0; }
}
