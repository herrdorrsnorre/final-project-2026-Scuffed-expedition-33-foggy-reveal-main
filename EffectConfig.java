import greenfoot.Color;
import greenfoot.GreenfootImage;
/**
 * Configuration classes for creating status effects with specific parameters.
 * Used by EnemyBuilder to construct effects with point-allocated stats.
 * 
 * @author Joshua Stevens
 */

/**
 * Base interface for all effect configurations.
 */
interface EffectConfig {
    /**
     * Creates a StatusEffect instance based on this configuration.
     * 
     * @param source the unit that will be the source of the effect
     * @return a new StatusEffect instance
     */
    StatusEffect create(Unit source);
    
    /**
     * Calculates the total point cost of this effect configuration.
     * 
     * @return the point cost
     */
    int getPointCost();
    int getDuration();
}
interface TileEffectConfig {
    TileEffect createTileEffect();
    int getPointCost();
    int getDuration();
}


/**
 * Configuration for ForcedMovementEffect.
 */
class ForcedMovementConfig implements EffectConfig {
    private int distance;
    private boolean isPull;
    
    public ForcedMovementConfig(int distance, boolean isPull) {
        this.distance = distance;
        this.isPull = isPull;
    }
    
    @Override
    public StatusEffect create(Unit source) {
        return new ForcedMovementEffect(source, distance, isPull);
    }
    
    @Override
    public int getPointCost() {
        int cost = 3; // Base cost
        if (isPull) {
            cost += distance * 3; // Pull is 3 pts per tile
        } else {
            cost += distance * 2; // Push is 2 pts per tile
        }
        return cost;
    }
    void extendDistance(int extra) { this.distance += extra; }
    void setPull(boolean pull) { this.isPull = this.isPull || pull; }
    @Override
    public int getDuration() {
        return 0;
    }
}

/**
 * Configuration for BlockedTileEffect.
 */
class BlockedTileConfig implements EffectConfig {
    public int duration;
    public boolean blocksMovement;
    public boolean blocksAttack;
    public boolean blocksSight;
    private GreenfootImage image;

    public BlockedTileConfig(int duration, boolean blocksMovement, boolean blocksAttack, boolean blocksSight) {
        this.duration = duration;
        this.blocksMovement = blocksMovement;
        this.blocksAttack = blocksAttack;
        this.blocksSight = blocksSight;
        this.image = null; 

    }
    public BlockedTileConfig(int duration, boolean blocksMovement, boolean blocksAttack, boolean blocksSight, GreenfootImage img ) {
        this.duration = duration;
        this.blocksMovement = blocksMovement;
        this.blocksAttack = blocksAttack;
        this.blocksSight = blocksSight;
        this.image = img;
    }

    public GreenfootImage getImage() {
        return image;
    }
    
    @Override
    public StatusEffect create(Unit source) {
        // if image == null → use color constructor
        if (image == null) {
            return new BlockedTileEffect(
                duration, blocksMovement, blocksAttack, blocksSight, Color.BLACK
            );
        }

        // if image != null → use the image constructor
        return new BlockedTileEffect(
            duration, blocksMovement, blocksAttack, blocksSight, image
        );
    }
    @Override
    public int getPointCost() {
        int cost = 1; // Base cost
        if (blocksMovement) cost += 4;
        if (blocksAttack) cost += 3;
        if (blocksSight) cost += 4;
        
            cost += duration * 1; // Per turn
            if (duration <= 2) cost -= 1; // Short duration penalty
            if (duration >= 6) duration = 6;
        
        return cost;
    }
    
    // Add to duration of the effect
    void extendDuration(int extra) {
        if (extra > 0) this.duration += extra;
    }
    
    // Upgrade movement blocking
    void setBlocksMovement(boolean v) {
        this.blocksMovement = v;
    }
    
    // Upgrade attack blocking
    void setBlocksAttack(boolean v) {
        this.blocksAttack = v;
    }
    
    void setBlocksSight(boolean v) {
        this.blocksSight = v;
    }
    @Override
    public int getDuration() {
        return duration;
    }
}

/**
 * Configuration for StatDebuffEffect.
 */
class StatDebuffConfig implements EffectConfig {
    private int duration;
    private int moveReduction;
    private int attackReduction;
    private int rangeReduction;
    private int damageReduction;
    private boolean stackable;
    private boolean isBuff;
    
    public StatDebuffConfig(int duration, int moveReduction, int attackReduction, 
                           int rangeReduction, int damageReduction, boolean stackable, boolean isBuff) {
        this.duration = duration;
        this.moveReduction = moveReduction;
        this.attackReduction = attackReduction;
        this.rangeReduction = rangeReduction;
        this.damageReduction = damageReduction;
        this.stackable = stackable;
        this.isBuff = isBuff;
    }
    
    @Override
    public StatusEffect create(Unit source) {
        return new StatDebuffEffect(duration, moveReduction, attackReduction, 
                                    rangeReduction, damageReduction, stackable, Color.RED, isBuff);
    }
    
    @Override
    public int getPointCost() {
        int cost = 2; // Base cost
        cost += moveReduction * 3;
        cost += attackReduction * 4;
        cost += rangeReduction * 2;
        cost += damageReduction * 2;
        cost += duration * 1;
        
        if (stackable) {
            cost += 3;
        } else {
            cost -= 1; // Non-stackable gives points back
        }
        
        return cost;
    }
    // --- Helper upgrade methods ---
    
    void extendDuration(int extra) {
        if (extra > 0) this.duration += extra;
    }
    
    int getMoveReduction() { return moveReduction; }
    int getAttackReduction() { return attackReduction; }
    int getRangeReduction() { return rangeReduction; }
    int getDamageReduction() { return damageReduction; }
    
    void setMoveReduction(int v) { this.moveReduction = v; }
    void setAttackReduction(int v) { this.attackReduction = v; }
    void setRangeReduction(int v) { this.rangeReduction = v; }
    void setDamageReduction(int v) { this.damageReduction = v; }
    
    void setStackable(boolean v) { this.stackable = v; }
    @Override
    public int getDuration() {
        return duration;
    }
}

/**
 * Configuration for DamageOverTimeEffect.
 */
class DamageOverTimeConfig implements EffectConfig {
    private int duration;
    private int startTurnDamage;
    private int endTurnDamage;
    private boolean isHeal;
    
    public DamageOverTimeConfig(int duration, int startTurnDamage, int endTurnDamage, boolean isHeal) {
        this.duration = duration;
        this.startTurnDamage = startTurnDamage;
        this.endTurnDamage = endTurnDamage;
        this.isHeal = isHeal;
    }
    
    @Override
    public StatusEffect create(Unit source) {
        return new DamageOverTimeEffect(duration, startTurnDamage, endTurnDamage, Color.GREEN, isHeal);
    }
    
    @Override
    public int getPointCost() {
        int cost = 2; // Base cost
        cost += startTurnDamage * 2;
        cost += endTurnDamage * 2;
        cost += duration * 1;
        
        if (duration == 1) cost -= 1; // Short duration penalty
        
        return cost;
    }
    // --- Helper upgrade methods ---
    
    void extendDuration(int extra) {
        if (extra > 0) this.duration += extra;
    }
    
    int getStartDamage() { return startTurnDamage; }
    int getEndDamage() { return endTurnDamage; }
    
    void setStartDamage(int v) { this.startTurnDamage = v; }
    void setEndDamage(int v) { this.endTurnDamage = v; }
    @Override
    public int getDuration() {
        return duration;
    }
}


/**
 * Configuration for DamageFloorEffect.
 */
class DamageFloorConfig implements EffectConfig {
    private int duration;
    private int stepDamage;
    private int turnStartDamage;
    private int turnEndDamage;
    private boolean isHeal;
    
    public DamageFloorConfig(int duration, int stepDamage, int turnStartDamage, int turnEndDamage, boolean isHeal) {
        this.duration = duration;
        this.stepDamage = stepDamage;
        this.turnStartDamage = turnStartDamage;
        this.turnEndDamage = turnEndDamage;
        this.isHeal = isHeal;
    }
    
    @Override
    public StatusEffect create(Unit source) {
        return new DamageFloorEffect(duration, stepDamage, turnStartDamage, turnEndDamage, new GreenfootImage("DamageTile.png"), isHeal);
    }
    
    @Override
    public int getPointCost() {
        int cost = 2; // Base cost
        cost += stepDamage * 3;
        cost += turnStartDamage * 2;
        cost += turnEndDamage * 2;
        
       
            cost += duration * 1;
            if (duration <= 2) cost -= 1; // Short duration penalty
        
        
        return cost;
    }
    // --- Helper upgrade methods ---
    
    void extendDuration(int extra) {
        if (extra > 0) this.duration += extra;
    }

    int getStepDamage() { return stepDamage; }
    int getStartDamage() { return turnStartDamage; }
    int getEndDamage() { return turnEndDamage; }
    
    void setStepDamage(int v) { this.stepDamage = v; }
    void setStartDamage(int v) { this.turnStartDamage = v; }
    void setEndDamage(int v) { this.turnEndDamage = v; }
    @Override
    public int getDuration() {
        return duration;
    }
}

/**
 * Configuration for SlowingTileEffect.
 */
class SlowingTileConfig implements EffectConfig {
    private int duration;
    private int value;
    private boolean isSpeedup;
    
    public SlowingTileConfig(int duration, int value, boolean isSpeedup) {
        this.duration = duration;
        this.value = Math.max(1, value);
        this.isSpeedup = isSpeedup;
    }
    
    @Override
    public StatusEffect create(Unit source) {
        return new SlowingTileEffect(duration, value, new GreenfootImage("SlowTile.png"), isSpeedup);   
    }
    
    @Override
    public int getPointCost() {
        int cost = 2; // Base cost
        
        // Cost based on value (2 pts per value point)
        cost += value * 2;
        
        cost += duration * 1;
        
        // Speedup costs more than slowdown
        if (isSpeedup) {
            cost += 3;
        } else {
            cost -= 1; // Slowdown gives points back
        }
        
        return cost;
    }
    // --- Helper upgrade methods ---
    
    void extendDuration(int extra) {
        if (extra > 0) this.duration += extra;
    }
    
    int getValue() { return value; }
    boolean getIsSpeedup() { return isSpeedup; }
    
    void setValue(int v) { this.value = Math.max(1, v); }
    void setIsSpeedup(boolean v) { this.isSpeedup = v; }
    @Override
    public int getDuration() {
        return duration;
    }
}

