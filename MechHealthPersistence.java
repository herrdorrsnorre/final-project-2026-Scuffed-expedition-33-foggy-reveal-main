import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

/**
 * Utility class for persisting mech stats across encounter regenerations.
 * Stores stats by mech INDEX (position in formation) to ensure each mech instance
 * gets its own unique reward buffs, not shared by all instances of the same class.
 * Also tracks which mech slots have been permanently eliminated.
 * 
 * @author Joshua Stevens
 */
public class MechHealthPersistence {
        /**
         * Returns a list of all persisted mechs (for dynamic party size regeneration).
         * Each mech is reconstructed with its saved class and stats.
         */
        public static List<Mech> getAllPersistedMechs() {
            List<Mech> mechs = new ArrayList<>();
            // Find all slot indices with saved stats
            Set<Integer> slotIndices = new HashSet<>();
            slotIndices.addAll(savedMaxHealth.keySet());
            slotIndices.addAll(savedHealth.keySet());
            slotIndices.addAll(savedUpgrades.keySet());
            slotIndices.removeAll(deadMechSlots);
            for (int slot : slotIndices) {
                // Try to reconstruct the correct mech class if possible
                Mech mech = createMechForSlot(slot);
                if (mech != null) {
                    mech.setSlotIndex(slot);
                    applySavedStats(mech);
                    mechs.add(mech);
                }
            }
            return mechs;
        }

        /**
         * Helper to reconstruct the correct mech class for a slot.
         * If class info is not available, defaults to Basic.
         */
        private static Mech createMechForSlot(int slot) {
            // TODO: If you have a way to persist mech class per slot, use it here.
            // For now, default to Basic. Extend this to persist and restore class type.
            return new Basic();
        }
    // Save by mech index (0, 1, 2, etc.) instead of class name
    // This ensures each mech slot gets its own specific buffs
    private static final Map<Integer, Integer> savedHealth = new HashMap<>();
    private static final Map<Integer, Integer> savedMaxHealth = new HashMap<>();
    private static final Map<Integer, Integer> savedDamageModifier = new HashMap<>();
    private static final Map<Integer, Integer> savedCritRate = new HashMap<>();
    private static final Map<Integer, Integer> savedAttackDamage = new HashMap<>();
    private static final Map<Integer, Integer> savedAttacksPerTurn = new HashMap<>();
    private static final Map<Integer, Integer> savedMoveRange = new HashMap<>();
    private static final Map<Integer, Integer> savedAttackRange = new HashMap<>();
    
    // Attack-specific parameters for Targeted attacks
    private static final Map<Integer, Integer> savedTargetedRadius = new HashMap<>();
    private static final Map<Integer, Integer> savedTargetedMinRange = new HashMap<>();
    private static final Map<Integer, Boolean> savedTargetedLineOfSight = new HashMap<>();
    
    // Attack-specific parameters for AoE attacks
    private static final Map<Integer, Integer> savedAoEWidth = new HashMap<>();
    
    // Attack effects (StatusEffects added to the attack)
    private static final Map<Integer, List<StatusEffect>> savedAttackEffects = new HashMap<>();
    
    // Reward upgrades applied to each mech (for slot tracking + swapping)
    private static final Map<Integer, List<Reward>> savedUpgrades = new HashMap<>();
    
    // Max upgrade slots for each mech
    private static final Map<Integer, Integer> savedMaxUpgradeSlots = new HashMap<>();
    
    // Track which mech slots have permanently died (never respawn)
    private static final Set<Integer> deadMechSlots = new HashSet<>();
    
    private static int winCount = 0;
    
    // Track if this is the first GameWorld initialization in this session
    private static boolean firstInitialization = true;
    // Track the last world instance we've seen (to detect world changes)
    private static GameWorld lastWorldInstance = null;

    /**
     * Initializes the persistence system on first game startup.
     * Detects whether this is a fresh game start or an encounter regeneration.
     */
    public static void initializeForGameStart(GameWorld currentWorld) {
        // Check if this is a fresh start (either first ever, or Greenfoot reset)
        boolean isFreshStart = false;
        
        if (lastWorldInstance == null) {
            // First time - definitely fresh start
            isFreshStart = true;
            //System.out.println("First GameWorld created - fresh game start");
        } else if (lastWorldInstance != currentWorld) {
            // World instance changed - check if it's from regeneration or a reset
            boolean isEncounterRegeneration = isCalledFromRegeneration();
            
            if (!isEncounterRegeneration) {
                // Different world instance, NOT called from regenerateHarder/Full Heal
                // This is a Greenfoot reset button press
                isFreshStart = true;
                //System.out.println("Greenfoot reset detected (new world instance, not from regeneration)");
            } else {
                // Called from regeneration - preserve stats
                //System.out.println("Encounter regeneration detected - preserving stats and dead mechs");
            }
        }
        
        if (isFreshStart) {
            clearAllStats();
            deadMechSlots.clear();
            winCount = 0;
            GameWorld.resetStageNumber();
            //System.out.println("MechHealthPersistence RESET - all stats and dead mechs cleared");
        }
        
        lastWorldInstance = currentWorld;
    }
    
    /**
     * Checks if the current constructor call came from a regeneration method
     * by examining the call stack.
     */
    private static boolean isCalledFromRegeneration() {
        StackTraceElement[] stack = Thread.currentThread().getStackTrace();
        for (StackTraceElement element : stack) {
            String methodName = element.getMethodName();
            if (methodName.equals("regenerateHarder") || 
                methodName.equals("regenerateWithFullHeal") ||
                methodName.equals("regenerateAfterObjectiveFailed") ||
                methodName.equals("regenerateNewEncounter") ||
                methodName.equals("regenerateWorld")) {
                //System.out.println("DEBUG: Found regeneration method in stack: " + methodName);
                return true;
            }
        }
        //System.out.println("DEBUG: No regeneration method found in stack (fresh start)");
        return false;
    }
    
    /**
     * Resets all stats and dead mechs for a completely fresh game start.
     * Called automatically when a fresh game is detected.
     */
    public static void resetForNewGame() {
        clearAllStats();
        deadMechSlots.clear();
        firstInitialization = true;
        lastWorldInstance = null;
        winCount = 0;
        //System.out.println("MechHealthPersistence reset for new game - all stats and dead mechs cleared");
    }
    
    /**
     * Marks a mech slot as permanently dead (will not respawn in future encounters)
     */
    public static void markMechSlotAsDead(int mechIndex) {
        deadMechSlots.add(mechIndex);
        //System.out.println("Mech #" + mechIndex + " permanently eliminated and will not respawn");
    }
    
    /**
     * Checks if a mech slot is permanently dead
     */
    public static boolean isMechSlotDead(int mechIndex) {
        return deadMechSlots.contains(mechIndex);
    }
    
    /**
     * Revives a dead mech slot, allowing a new mech to occupy it.
     */
    public static void reviveMechSlot(int mechIndex) {
        deadMechSlots.remove(mechIndex);
        // Clear all saved stats for this slot so the new mech starts fresh and will get full health
        savedHealth.remove(mechIndex);
        savedMaxHealth.remove(mechIndex);
        savedDamageModifier.remove(mechIndex);
        savedAttacksPerTurn.remove(mechIndex);
        savedMoveRange.remove(mechIndex);
        savedUpgrades.remove(mechIndex);
        savedMaxUpgradeSlots.remove(mechIndex);
        savedAttackDamage.remove(mechIndex);
        savedCritRate.remove(mechIndex);
        savedAttackRange.remove(mechIndex);
        savedAttackEffects.remove(mechIndex);
        savedTargetedRadius.remove(mechIndex);
        savedTargetedMinRange.remove(mechIndex);
        savedTargetedLineOfSight.remove(mechIndex);
        savedAoEWidth.remove(mechIndex);
        // On revive, ensure the next spawned mech for this slot will get full health
        // (handled by not having a savedHealth entry, so applySavedStats will skip and default constructor will set full health)
    }
    
    /**
     * Gets the mech's permanent slot index.
     * Uses the mech's stored slot index for reliable identification.
     */
    private static int getMechIndex(Mech mech) {
        // Use the mech's persistent slot index
        int slotIndex = mech.getSlotIndex();
        if (slotIndex >= 0) {
            return slotIndex;
        }
        // Fallback to list position (for backwards compatibility)
        if (mech.getWorld() == null) return -1;
        List<Mech> mechs = mech.getWorld().getObjects(Mech.class);
        for (int i = 0; i < mechs.size(); i++) {
            if (mechs.get(i) == mech) {
                return i;
            }
        }
        return -1;
    }
    
    /**
     * Saves all mech stat buffs by mech index (position in formation).
     * Each mech slot maintains its own independent stats.
     */
    public static void saveMechStats(Mech mech) {
        int mechIndex = getMechIndex(mech);
        if (mechIndex == -1) {
            // System.out.println("[MechHealthPersistence] WARNING: Could not find mech index for " + mech.getClass().getSimpleName());
            return;
        }
        // Save current stats by index
        savedHealth.put(mechIndex, mech.getHealth());
        savedMaxHealth.put(mechIndex, mech.getMaxHealth());
        savedDamageModifier.put(mechIndex, mech.getFlatDamageModifier());
        savedAttacksPerTurn.put(mechIndex, mech.getAttacksPerTurn());
        savedMoveRange.put(mechIndex, mech.getMoveRange());
        savedUpgrades.put(mechIndex, mech.getAppliedUpgrades());
        savedMaxUpgradeSlots.put(mechIndex, mech.getMaxUpgradeSlots());
        Attack attack = mech.getAttack();
        if (attack != null) {
            savedAttackDamage.put(mechIndex, attack.getDamage());
            savedCritRate.put(mechIndex, (int) attack.getCritRate());
            savedAttackRange.put(mechIndex, attack.getRange());
            // Save all effects attached to the attack
            List<StatusEffect> effects = attack.getEffects();
            if (effects != null && !effects.isEmpty()) {
                // Create a copy of the effects list to preserve them
                savedAttackEffects.put(mechIndex, new ArrayList<>(effects));
            }
            // Save attack-type specific parameters
            if (attack instanceof TargetedAttack) {
                TargetedAttack ta = (TargetedAttack) attack;
                savedTargetedRadius.put(mechIndex, ta.getRadius());
                savedTargetedMinRange.put(mechIndex, ta.getMinRange());
                savedTargetedLineOfSight.put(mechIndex, ta.getLineOfSight());
            } else if (attack instanceof AoEAttack) {
                AoEAttack aa = (AoEAttack) attack;
                savedAoEWidth.put(mechIndex, aa.getWidth());
            }
        }
        // Debug output for health persistence
        // System.out.println("[MechHealthPersistence] SAVED STATS for Mech #" + mechIndex + " (" + mech.getClass().getSimpleName() + "):");
        // System.out.println("  Health: " + mech.getHealth() + "/" + mech.getMaxHealth());
        // System.out.println("  Damage Modifier: " + mech.getFlatDamageModifier());
        // System.out.println("  Attacks/Turn: " + mech.getAttacksPerTurn());
        // System.out.println("  Move Range: " + mech.getMoveRange());
        // System.out.println("  Crit Rate: " + (attack != null ? attack.getCritRate() : "N/A"));
        // System.out.println("  Attack Range: " + (attack != null ? attack.getRange() : "N/A"));
        // Log attack effects
        if (attack != null && savedAttackEffects.containsKey(mechIndex)) {
            List<StatusEffect> effects = savedAttackEffects.get(mechIndex);
            //System.out.println("  Attack Effects: " + effects.size());
            for (StatusEffect effect : effects) {
                //System.out.println("    - " + effect.getClass().getSimpleName());
            }
        }
        
        // Log attack-specific params
        if (attack instanceof TargetedAttack) {
            TargetedAttack ta = (TargetedAttack) attack;
            //System.out.println("  Targeted Radius: " + ta.getRadius());
            //System.out.println("  Targeted Min Range: " + ta.getMinRange());
            //System.out.println("  Targeted Line of Sight: " + ta.getLineOfSight());
        } else if (attack instanceof AoEAttack) {
            AoEAttack aa = (AoEAttack) attack;
            //System.out.println("  AoE Width: " + aa.getWidth());
        }
    }
    
    /**
     * Applies only saved upgrades to a mech (not combat stats).
     * Use during deployment phase so upgrades are visible in the edit screen.
     */
    public static void applySavedUpgradesOnly(Mech mech) {
        int mechIndex = getMechIndex(mech);
        if (mechIndex == -1) {
            return;
        }
        
        // Load upgrades so they're visible during deployment
        if (savedUpgrades.containsKey(mechIndex)) {
            mech.loadAppliedUpgrades(savedUpgrades.get(mechIndex));
        }
        
        // Restore max upgrade slots
        if (savedMaxUpgradeSlots.containsKey(mechIndex)) {
            mech.setMaxUpgradeSlots(savedMaxUpgradeSlots.get(mechIndex));
        }
    }
    
    /**
     * Applies all saved stat buffs to a newly created mech at the same index.
     * Stats are applied ONCE and then cleared to prevent reapplication.
     */
    public static void applySavedStats(Mech mech) {
        int mechIndex = getMechIndex(mech);
        if (mechIndex == -1) {
            // System.out.println("[MechHealthPersistence] WARNING: Could not find mech index for " + mech.getClass().getSimpleName());
            return;
        }
        // If no saved stats for this index, don't apply anything (fresh mech)
        if (!savedMaxHealth.containsKey(mechIndex)) {
            // System.out.println("[MechHealthPersistence] No saved stats for Mech #" + mechIndex + " - using defaults");
            return;
        }
        // System.out.println("[MechHealthPersistence] APPLYING SAVED STATS for Mech #" + mechIndex + " (" + mech.getClass().getSimpleName() + "):");
        // Restore max health first
        if (savedMaxHealth.containsKey(mechIndex)) {
            int maxHp = savedMaxHealth.get(mechIndex);
            mech.setMaxHealth(maxHp);
            //System.out.println("  Set Max Health: " + maxHp);
        }
        
        // Restore current health
        if (savedHealth.containsKey(mechIndex)) {
            int hp = savedHealth.get(mechIndex);
            mech.setHealth(hp);
            //System.out.println("  Applied Health: " + hp + "/" + mech.getMaxHealth());
        }
        
        if (savedUpgrades.containsKey(mechIndex)) {
            mech.loadAppliedUpgrades(savedUpgrades.get(mechIndex));
        }
        
        // Restore max upgrade slots
        if (savedMaxUpgradeSlots.containsKey(mechIndex)) {
            mech.setMaxUpgradeSlots(savedMaxUpgradeSlots.get(mechIndex));
        }
        
        // Restore damage modifier
        if (savedDamageModifier.containsKey(mechIndex)) {
            int saved = savedDamageModifier.get(mechIndex);
            int current = mech.getFlatDamageModifier();
            if (saved != current) {
                int diff = saved - current;
                mech.modifyFlatDamageModifier(diff);
                //System.out.println("  Added Damage Modifier: " + (diff > 0 ? "+" : "") + diff + " (now " + saved + ")");
            }
        }
        
        // Restore attacks per turn
        if (savedAttacksPerTurn.containsKey(mechIndex)) {
            int saved = savedAttacksPerTurn.get(mechIndex);
            int current = mech.getAttacksPerTurn();
            int diff = saved - current;
            if (diff > 0) {
                mech.addAttacksPerTurn(diff);
                //System.out.println("  Added Attacks/Turn: +" + diff + " (now " + saved + ")");
            }
        }
        
        // Restore move range
        if (savedMoveRange.containsKey(mechIndex)) {
            int saved = savedMoveRange.get(mechIndex);
            int current = mech.getMoveRange();
            int diff = saved - current;
            if (diff > 0) {
                mech.modifyMoveRange(diff);
                //System.out.println("  Added Move Range: +" + diff + " (now " + saved + ")");
            }
        }
        
        // Restore attack range and crit rate
        Attack attack = mech.getAttack();
        if (attack != null) {
            // Restore attack damage
            if (savedAttackDamage.containsKey(mechIndex)) {
                int saved = savedAttackDamage.get(mechIndex);
                int current = attack.getDamage();
                int diff = saved - current;
                if (diff != 0) {
                    attack.modifyDamage(diff);
                    //System.out.println("  Applied Attack Damage: " + saved);
                }
            }
            
            // Restore crit rate
            if (savedCritRate.containsKey(mechIndex)) {
                int saved = savedCritRate.get(mechIndex);
                int current = (int) attack.getCritRate();
                int diff = saved - current;
                if (diff > 0) {
                    mech.addCritRate(diff);
                    //System.out.println("  Added Crit Rate: +" + diff + " (now " + saved + ")");
                }
            }
            
            // Restore attack range
            if (savedAttackRange.containsKey(mechIndex)) {
                int saved = savedAttackRange.get(mechIndex);
                int current = attack.getRange();
                int diff = saved - current;
                if (diff > 0) {
                    attack.modifyRange(diff);
                    //System.out.println("  Added Attack Range: +" + diff + " (now " + saved + ")");
                }
            }
            
            // Restore attack effects
            //System.out.println("  DEBUG: Checking for attack effects for mech #" + mechIndex);
            //System.out.println("  DEBUG: savedAttackEffects.containsKey(" + mechIndex + ") = " + savedAttackEffects.containsKey(mechIndex));
            //System.out.println("  DEBUG: savedAttackEffects.size() = " + savedAttackEffects.size());
            //System.out.println("  DEBUG: savedAttackEffects keys = " + savedAttackEffects.keySet());
            if (savedAttackEffects.containsKey(mechIndex)) {
                List<StatusEffect> effects = savedAttackEffects.get(mechIndex);
                //System.out.println("  DEBUG: Found " + effects.size() + " effects to restore");
                for (StatusEffect effect : effects) {
                    attack.addEffect(effect);
                    //System.out.println("  Added Attack Effect: " + effect.getClass().getSimpleName());
                }
            } else {
                //System.out.println("  DEBUG: No attack effects saved for mech #" + mechIndex);
            }
            
            // Restore attack-type specific parameters
            if (attack instanceof TargetedAttack) {
                TargetedAttack ta = (TargetedAttack) attack;
                
                // Restore radius
                if (savedTargetedRadius.containsKey(mechIndex)) {
                    int saved = savedTargetedRadius.get(mechIndex);
                    int current = ta.getRadius();
                    int diff = saved - current;
                    if (diff > 0) {
                        ta.modifyRadius(diff);
                        //System.out.println("  Added Targeted Radius: +" + diff + " (now " + saved + ")");
                    }
                }
                
                // Restore min range
                if (savedTargetedMinRange.containsKey(mechIndex)) {
                    int saved = savedTargetedMinRange.get(mechIndex);
                    int current = ta.getMinRange();
                    int diff = saved - current;
                    if (diff > 0) {
                        ta.modifyMinRange(diff);
                        //System.out.println("  Added Targeted Min Range: +" + diff + " (now " + saved + ")");
                    }
                }
                
                // Restore line of sight
                if (savedTargetedLineOfSight.containsKey(mechIndex)) {
                    boolean saved = savedTargetedLineOfSight.get(mechIndex);
                    if (saved != ta.getLineOfSight()) {
                        ta.setLineOfSight(saved);
                        //System.out.println("  Set Targeted Line of Sight: " + saved);
                    }
                }
            } else if (attack instanceof AoEAttack) {
                AoEAttack aa = (AoEAttack) attack;
                
                // Restore width
                if (savedAoEWidth.containsKey(mechIndex)) {
                    int saved = savedAoEWidth.get(mechIndex);
                    int current = aa.getWidth();
                    int diff = saved - current;
                    if (diff > 0) {
                        aa.modifyWidth(diff);
                        //System.out.println("  Added AoE Width: +" + diff + " (now " + saved + ")");
                    }
                }
            }
        }
        
        // Don't clear stats - they should persist across all encounters in the game run
        // They're only cleared at game start via initializeForGameStart()
    }
    
    /**
     * Clears saved stats for a specific mech index after they've been applied
     */
    private static void clearMechStats(int mechIndex) {
        savedHealth.remove(mechIndex);
        savedMaxHealth.remove(mechIndex);
        savedDamageModifier.remove(mechIndex);
        savedAttackDamage.remove(mechIndex);
        savedCritRate.remove(mechIndex);
        savedAttacksPerTurn.remove(mechIndex);
        savedMoveRange.remove(mechIndex);
        savedAttackRange.remove(mechIndex);
        savedUpgrades.remove(mechIndex);
        
        // Clear attack-specific params
        savedTargetedRadius.remove(mechIndex);
        savedTargetedMinRange.remove(mechIndex);
        savedTargetedLineOfSight.remove(mechIndex);
        savedAoEWidth.remove(mechIndex);
        
        // Clear attack effects
        savedAttackEffects.remove(mechIndex);
        savedUpgrades.remove(mechIndex);
    }

    /**
     * Clears all saved stats data (used for full reset between runs).
     */
    public static void clearAllStats() {
        savedHealth.clear();
        savedMaxHealth.clear();
        savedDamageModifier.clear();
        savedCritRate.clear();
        savedAttacksPerTurn.clear();
        savedMoveRange.clear();
        savedAttackRange.clear();
        savedAttackDamage.clear();
        
        // Clear attack-specific params
        savedTargetedRadius.clear();
        savedTargetedMinRange.clear();
        savedTargetedLineOfSight.clear();
        savedAoEWidth.clear();
        
        // Clear attack effects
        savedAttackEffects.clear();
        savedUpgrades.clear();
        savedMaxUpgradeSlots.clear();
    }

    /**
     * Increments win count and checks if it's time for a full heal (every 5 wins).
     * 
     * @return true if the player should get full heals (win count is multiple of 5)
     */
    public static boolean incrementWinCount() {
        winCount++;
        return winCount % 5 == 0;
    }

    /**
     * Gets the current win count.
     * 
     * @return number of encounters won
     */
    public static int getWinCount() {
        return winCount;
    }

    /**
     * Resets win count (call when starting a new campaign/run).
     */
    public static void resetWinCount() {
        winCount = 0;
    }
}
