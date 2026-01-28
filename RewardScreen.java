import greenfoot.*;
import java.util.*;
import java.lang.reflect.Field;

/**
 * Overlay for displaying and selecting mission rewards.
 * Shows 3 reward options with detailed information about their effects.
 * Displays on top of the game world without changing worlds.
 * 
 * Party-wide rewards appear every 5 floors and include:
 * - Replacement mechs for dead slots
 * - Full party heal
 * - Upgrade capacity increase
 * - Rare additional mech
 * - Temporary party buffs
 * - Rare permanent party buffs
 * 
 * @author Joshua Stevens & Adam Fung
 */
public class RewardScreen extends Actor {
    
    // Cache rewards per mech instance to prevent regeneration on reselect
    private Map<Mech, List<Reward>> rewardsCache = new HashMap<>();
    private List<Reward> rewards = new ArrayList<>();
    private GameWorld gameWorld;
    private Mech selectedMech = null;
    private boolean imageUpdated = false;
    private boolean awaitingSwapSelection = false;
    private Reward pendingReward = null;
    
    // Party-wide reward system
    private List<PartyReward> partyRewards = new ArrayList<>();
    private boolean showingPartyRewards = false;
    
    // Reward generation parameters - stored for regenerating rewards per mech
    private int baseRewardValue;
    private RewardConfig rewardConfig;
    
    // Scaled dimensions based on map size
    private int OVERLAY_WIDTH;
    private int OVERLAY_HEIGHT;
    private int BUTTON_WIDTH;
    private int BUTTON_HEIGHT;
    private int BUTTON_SPACING;
    private int MECH_SLOT_HEIGHT;
    private int TITLE_BASELINE_Y;
    private int MECH_SLOT_Y;
    private int BUTTON_START_Y;
    private int CANCEL_BUTTON_WIDTH;
    private int CANCEL_BUTTON_HEIGHT;
    private int CANCEL_BUTTON_Y;
    
    private static class ButtonArea {
        final int x;
        final int y;
        final int width;
        final int height;

        ButtonArea(int x, int y, int width, int height) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
        }
    }
    
    /**
     * Represents a party-wide reward that affects all mechs or the party state.
     */
    public enum PartyRewardType {
        REPLACEMENT_MECH,      // Replace a dead mech slot
        RESTORE_ALL_MECHS,     // Restore all fallen mechs at once
        FULL_HEAL,             // Full heal all mechs
        UPGRADE_CAPACITY,      // +1 upgrade slot for all mechs
        ADDITIONAL_MECH,       // Add a new mech to the party
        TEMPORARY_BUFF,        // Temporary buff for all mechs
        PERMANENT_BUFF         // Small permanent buff for all mechs
    }
    
    private static class PartyReward {
        final PartyRewardType type;
        final String title;
        final String description;
        final Object data; // Additional data (e.g., mech class for replacement, buff values)
        
        PartyReward(PartyRewardType type, String title, String description, Object data) {
            this.type = type;
            this.title = title;
            this.description = description;
            this.data = data;
        }
    }
    
    /**
     * Creates a reward selection overlay.
     * Rewards are generated when a mech is selected, tailored to that mech type.
     * 
     * @param baseRewardValue the base strength of rewards to generate
     * @param rewardConfig the reward configuration
     * @param gameWorld the game world reference
     */
    public RewardScreen(int baseRewardValue, RewardConfig rewardConfig, GameWorld gameWorld) {
        this.baseRewardValue = baseRewardValue;
        this.rewardConfig = rewardConfig;
        this.gameWorld = gameWorld;
        this.rewards = new ArrayList<>();  // Empty until mech is selected
        
        // Check if this is a party-wide reward floor (every 5 stages)
        int stage = gameWorld.getStageNumber();
        if (stage > 1 && stage % 5 == 0) {
            generatePartyRewards();
            showingPartyRewards = !partyRewards.isEmpty();
        }
        
        // Scale dimensions based on world size
        calculateScaledDimensions();
        updateImage();  // Update once on creation
    }
    
    /**
     * Calculates scaled dimensions based on the game world size
     * Ensures the overlay always fits on screen with reasonable margins
     */
    private void calculateScaledDimensions() {
        int gridPixelWidth = gameWorld.GRID_WIDTH * gameWorld.TILE_SIZE;
        int gridPixelHeight = gameWorld.GRID_HEIGHT * gameWorld.TILE_SIZE;
        
        // Scale overlay to cover most of the grid area for better readability
        int maxWidth = (int)(gridPixelWidth * 0.98);
        int maxHeight = (int)(gridPixelHeight * 0.95);
        
        // Calculate base dimensions - larger base for better text display
        int baseWidth = 900;
        int baseHeight = 500;
        
        // Scale to fit available space while maintaining aspect ratio
        double widthScale = (double)maxWidth / baseWidth;
        double heightScale = (double)maxHeight / baseHeight;
        double scale = Math.min(widthScale, heightScale);
        
        // Allow scaling up to 1.2x for larger grids
        scale = Math.min(scale, 1.2);
        
        OVERLAY_WIDTH = Math.min(maxWidth, (int)(baseWidth * scale));
        OVERLAY_HEIGHT = Math.min(maxHeight, (int)(baseHeight * scale));
        
        // Scale all child elements with larger base sizes
        BUTTON_WIDTH = (int)(270 * scale);
        BUTTON_HEIGHT = (int)(180 * scale);  // Taller buttons for more text
        BUTTON_SPACING = Math.max(12, (int)(25 * scale));
        MECH_SLOT_HEIGHT = Math.max(50, (int)(55 * scale));
        TITLE_BASELINE_Y = Math.max(22, (int)(32 * scale));
        MECH_SLOT_Y = Math.max(45, (int)(55 * scale));
        BUTTON_START_Y = MECH_SLOT_Y + MECH_SLOT_HEIGHT + Math.max(18, (int)(25 * scale));
        CANCEL_BUTTON_WIDTH = Math.max(130, (int)(170 * scale));
        CANCEL_BUTTON_HEIGHT = Math.max(22, (int)(28 * scale));
        CANCEL_BUTTON_Y = OVERLAY_HEIGHT - CANCEL_BUTTON_HEIGHT - Math.max(12, (int)(18 * scale));
    }
    
    /**
     * Called by the Greenfoot framework on each frame.
     * Handles mouse input for reward selection and applies rewards when selected.
     */
    @Override
    public void act() {
        MouseInfo mouse = Greenfoot.getMouseInfo();
        
        if (mouse != null && Greenfoot.mouseClicked(null)) {
            int worldX = mouse.getX();
            int worldY = mouse.getY();
            
            // Convert world coordinates to overlay-local coordinates
            int overlayX = gameWorld.getWidth() / 2 - OVERLAY_WIDTH / 2;
            int overlayY = gameWorld.getHeight() / 2 - OVERLAY_HEIGHT / 2;
            
            int localX = worldX - overlayX;
            int localY = worldY - overlayY;
            
            // Check if click is within overlay bounds
            if (localX >= 0 && localX < OVERLAY_WIDTH &&
                localY >= 0 && localY < OVERLAY_HEIGHT) {
                
                // Handle party-wide reward clicks first
                if (showingPartyRewards && !partyRewards.isEmpty()) {
                    List<ButtonArea> partyAreas = buildButtonAreas(Math.min(3, partyRewards.size()), false);
                    for (int i = 0; i < partyAreas.size(); i++) {
                        ButtonArea area = partyAreas.get(i);
                        if (localX >= area.x && localX < area.x + area.width &&
                            localY >= area.y && localY < area.y + area.height) {
                            applyPartyRewardAndClose(partyRewards.get(i));
                            return;
                        }
                    }
                    // Check for skip button to go to mech-specific rewards
                    ButtonArea skipArea = buildSkipButtonArea();
                    if (skipArea != null &&
                        localX >= skipArea.x && localX < skipArea.x + skipArea.width &&
                        localY >= skipArea.y && localY < skipArea.y + skipArea.height) {
                        showingPartyRewards = false;
                        partyRewards.clear();
                        updateImage();
                        return;
                    }
                    return; // Don't process other clicks while showing party rewards
                }
                
                // Check if a mech slot was clicked (upper area)
                if (!awaitingSwapSelection && localY >= MECH_SLOT_Y && localY < MECH_SLOT_Y + MECH_SLOT_HEIGHT) {
                    selectMechFromClick(localX);
                }
                
                // Check if a reward or swap button was clicked
                if (awaitingSwapSelection) {
                    List<Reward> upgrades = selectedMech != null ? selectedMech.getAppliedUpgrades() : Collections.emptyList();
                    List<ButtonArea> swapAreas = buildButtonAreas(upgrades.size(), true);
                    ButtonArea cancelArea = buildCancelButtonArea();
                    if (cancelArea != null &&
                        localX >= cancelArea.x && localX < cancelArea.x + cancelArea.width &&
                        localY >= cancelArea.y && localY < cancelArea.y + cancelArea.height) {
                        cancelUpgradeSwap();
                        return;
                    }
                    for (int i = 0; i < swapAreas.size(); i++) {
                        ButtonArea area = swapAreas.get(i);
                        if (localX >= area.x && localX < area.x + area.width &&
                            localY >= area.y && localY < area.y + area.height) {
                            applySwapAndClose(i);
                            return;
                        }
                    }
                } else {
                    List<ButtonArea> rewardAreas = buildButtonAreas(Math.min(3, rewards.size()), false);
                        for (int i = 0; i < rewardAreas.size(); i++) {
                            ButtonArea area = rewardAreas.get(i);

                            // Inventory button area (below reward)
                            int invBtnWidth = Math.max(90, area.width / 2);
                            int invBtnHeight = 28;
                            int invBtnX = area.x + (area.width - invBtnWidth) / 2;
                            int invBtnY = area.y + area.height - invBtnHeight - 8;

                            // If inventory button clicked, add to inventory regardless of mech selection
                            if (localX >= invBtnX && localX < invBtnX + invBtnWidth &&
                                localY >= invBtnY && localY < invBtnY + invBtnHeight) {
                                UpgradeInventory.addUpgrade(rewards.get(i));
                                finalizeTutorialIfNeeded();
                                gameWorld.removeObject(this);
                                gameWorld.regenerateHarder();
                                return;
                            }

                            // Main reward click (apply to mech) — exclude inventory button area
                            if (localX >= area.x && localX < area.x + area.width &&
                                localY >= area.y && localY < area.y + area.height) {
                                // If click falls inside the area but also inside the inv button we already handled it.
                                if (selectedMech != null) {
                                    applyRewardAndClose(rewards.get(i));
                                    return;
                                } else {
                                    //System.out.println("Please select a mech first!");
                                }
                            }
                        }
                }
            }
        }
    }
    
    /**
     * Builds the skip button area for party rewards screen.
     */
    private ButtonArea buildSkipButtonArea() {
        if (!showingPartyRewards) return null;
        int x = (OVERLAY_WIDTH - CANCEL_BUTTON_WIDTH) / 2;
        return new ButtonArea(x, CANCEL_BUTTON_Y, CANCEL_BUTTON_WIDTH, CANCEL_BUTTON_HEIGHT);
    }
    
    /**
     * Selects a mech based on click position and generates rewards specific to that mech type.
     */
    private void selectMechFromClick(int localX) {
        List<Mech> mechs = gameWorld.getObjects(Mech.class);
        if (mechs.isEmpty()) {
            //System.out.println("No mechs available!");
            return;
        }
        // Divide the clickable area into sections for each mech
        int slotWidth = OVERLAY_WIDTH / Math.max(1, mechs.size());
        int mechIndex = localX / slotWidth;
        if (mechIndex >= 0 && mechIndex < mechs.size()) {
            Mech newMech = mechs.get(mechIndex);
            if (selectedMech != newMech) {
                selectedMech = newMech;
                // Use cached rewards if available, otherwise generate and cache
                if (rewardsCache.containsKey(selectedMech)) {
                    rewards = rewardsCache.get(selectedMech);
                } else {
                    generateRewardsForMech(selectedMech);
                    rewardsCache.put(selectedMech, new ArrayList<>(rewards));
                }
            }
            updateImage();  // Update to show selection and new rewards
        }
    }
    
    /**
     * Generates rewards specifically tailored for the selected mech type.
     * Different mech types get different reward options.
     */
    private void generateRewardsForMech(Mech mech) {
        rewards.clear();
        java.util.Random rand = new java.util.Random();
        int attempts = 0;
        int stageNumber = gameWorld.getStageNumber();
        while (rewards.size() < 3 && attempts < 20) { // Try up to 20 times to find compatible rewards
            // Linear scaling: baseRewardValue plus a bonus per stage, capped to 100
            int linearBonus = stageNumber / 2; // +1 reward value every 2 stages
            double multiplier = 0.7 + (rand.nextDouble() * 0.6);
            int rewardValue = Math.max(1, Math.min(100, (int)((baseRewardValue + linearBonus) * multiplier)));
            Reward reward = RewardBuilder.createRandomRewardForMech(rewardValue, rewardConfig, mech);
            if (reward != null && reward.isCompatibleWith(mech)) {
                // Avoid duplicate rewards (by description)
                boolean duplicate = false;
                for (Reward r : rewards) {
                    if (r.description != null && r.description.equals(reward.description)) {
                        duplicate = true;
                        break;
                    }
                }
                if (!duplicate) {
                    rewards.add(reward);
                }
            }
            attempts++;
        }
        // Cache the generated rewards for this mech
        if (selectedMech != null) {
            rewardsCache.put(selectedMech, new ArrayList<>(rewards));
        }
    }
    
    /**
     * Generates party-wide rewards based on current game state.
     * Called on every 5th stage. Generates 3 random party rewards to choose from.
     * Ensures each reward is a different TYPE.
     */
    private void generatePartyRewards() {
        partyRewards.clear();
        java.util.Random rand = new java.util.Random();
        List<Mech> mechs = gameWorld.getObjects(Mech.class);
        int partySize = mechs.size();

        // Build pools for each reward TYPE
        Map<PartyRewardType, List<PartyReward>> rewardsByType = new HashMap<>();
        for (PartyRewardType type : PartyRewardType.values()) {
            rewardsByType.put(type, new ArrayList<>());
        }

        // If party size is 2 or less, offer a reward to bring back a Mech and an Artillery (if either died)
        if (partySize <= 2) {
            boolean mechDead = false;
            boolean artilleryDead = false;
            for (int i = 0; i < 5; i++) {
                if (MechHealthPersistence.isMechSlotDead(i)) {
                    // Try to infer type from MechConfiguration
                    int[] config = MechConfiguration.getConfig();
                    if (config != null && i < config.length) {
                        if (config[i] == 0) mechDead = true;
                        if (config[i] == 1) artilleryDead = true;
                    }
                }
            }
            List<Integer> reviveSlots = new ArrayList<>();
            if (mechDead) reviveSlots.add(0);
            if (artilleryDead) reviveSlots.add(1);
            if (!reviveSlots.isEmpty()) {
                rewardsByType.get(PartyRewardType.RESTORE_ALL_MECHS).add(new PartyReward(
                    PartyRewardType.RESTORE_ALL_MECHS,
                    "Reinforce: Mech & Artillery",
                    "Restore a Mech and an Artillery to your party (if either died)",
                    reviveSlots
                ));
            }
        }
        
        // Check for dead mech slots - add replacement options
        List<Integer> deadSlots = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            if (MechHealthPersistence.isMechSlotDead(i)) {
                deadSlots.add(i);
                Class<? extends Mech>[] mechTypes = new Class[] {Basic.class, Artillery.class, HealerMech.class, AoEHealerMech.class};
                Class<? extends Mech> mechClass = mechTypes[rand.nextInt(mechTypes.length)];
                String mechName = mechClass.getSimpleName();
                rewardsByType.get(PartyRewardType.REPLACEMENT_MECH).add(new PartyReward(
                    PartyRewardType.REPLACEMENT_MECH,
                    "Redeploy: " + mechName,
                    "Deploy a new " + mechName + " to slot #" + (i+1) + " with default stats",
                    new Object[]{i, mechClass}
                ));
            }
        }
        
        // Emergency Reinforcements: only appear when 2 or fewer mechs are alive
        int aliveCount = partySize;
        if (aliveCount <= 2 && deadSlots.size() > 0) {
            int[] config = MechConfiguration.getConfig();
            List<Object[]> reviveInfo = new ArrayList<>(); // Each entry: [slot, typeCode]
            for (int slot : deadSlots) {
                if (config != null && slot < config.length) {
                    reviveInfo.add(new Object[]{slot, config[slot]});
                }
            }
            rewardsByType.get(PartyRewardType.RESTORE_ALL_MECHS).add(new PartyReward(
                PartyRewardType.RESTORE_ALL_MECHS,
                "Emergency Reinforcements",
                "Restore up to 4 mechs of the same types as those lost.",
                reviveInfo
            ));
        }
        
        // Check if any mechs need healing - add heal options
        int totalDamage = 0;
        for (Mech m : mechs) {
            totalDamage += (m.getMaxHealth() - m.getHealth());
        }
        if (totalDamage > 0) {
            rewardsByType.get(PartyRewardType.FULL_HEAL).add(new PartyReward(
                PartyRewardType.FULL_HEAL,
                "Full Repairs",
                "Fully restore all mechs to maximum health",
                null
            ));
            rewardsByType.get(PartyRewardType.FULL_HEAL).add(new PartyReward(
                PartyRewardType.FULL_HEAL,
                "Field Repairs",
                "Restore 50% of each mech's missing health",
                0.5
            ));
        }
        
        // Temporary buffs that scale linearly with stage number
        int stageNumber = gameWorld.getStageNumber();
        // Linear scaling: each stage increases bonus by a fixed amount
        int buffDuration = Math.max(1, Math.min(100, 2 + rand.nextInt(2) + (stageNumber / 10)));

        int damageBonus = Math.max(1, Math.min(100, 3 + rand.nextInt(3) + (stageNumber / 2)));
        int attackBonus = Math.max(1, Math.min(100, 1 + rand.nextInt(2) + (stageNumber / 10)));
        int moveBonus = Math.max(1, Math.min(100, 1 + rand.nextInt(2) + (stageNumber / 5)));
        int healthBonus = Math.max(1, Math.min(100, 5 + rand.nextInt(6) + (stageNumber * 2 / 5)));
        
        String[][] tempBuffs = {
            {"Damage", String.valueOf(damageBonus), "All mechs deal +" + damageBonus + " bonus damage for " + buffDuration + " rounds"},
            {"Attacks", String.valueOf(attackBonus), "All mechs gain +" + attackBonus + " attacks per turn for " + buffDuration + " rounds"},
            {"Move Range", String.valueOf(moveBonus), "All mechs gain +" + moveBonus + " movement range for " + buffDuration + " rounds"},
            {"Max Health", String.valueOf(healthBonus), "All mechs gain +" + healthBonus + " temporary health for " + buffDuration + " rounds"},
        };
        String[] selectedTempBuff = tempBuffs[rand.nextInt(tempBuffs.length)];
        rewardsByType.get(PartyRewardType.TEMPORARY_BUFF).add(new PartyReward(
            PartyRewardType.TEMPORARY_BUFF,
            "Combat Stims: +" + selectedTempBuff[1] + " " + selectedTempBuff[0],
            selectedTempBuff[2],
            new Object[]{selectedTempBuff[0], Integer.parseInt(selectedTempBuff[1]), buffDuration}
        ));
        
        // Small permanent buffs (weak but permanent)
        String[][] permBuffs = {
            {"Max Health", "2", "All mechs permanently gain +2 max health"},
            {"Damage", "1", "All mechs permanently deal +1 damage"},
            {"Move Range", "1", "All mechs permanently gain +1 movement range"},
            {"Attacks", "1", "All mechs permanently gain +1 attack per turn"},
        };
        String[] selectedPermBuff = permBuffs[rand.nextInt(permBuffs.length)];
        rewardsByType.get(PartyRewardType.PERMANENT_BUFF).add(new PartyReward(
            PartyRewardType.PERMANENT_BUFF,
            "Core Upgrade: +" + selectedPermBuff[1] + " " + selectedPermBuff[0],
            selectedPermBuff[2],
            new Object[]{selectedPermBuff[0], Integer.parseInt(selectedPermBuff[1])}
        ));
        
        // Upgrade capacity (always useful)
        rewardsByType.get(PartyRewardType.UPGRADE_CAPACITY).add(new PartyReward(
            PartyRewardType.UPGRADE_CAPACITY,
            "Expanded Bays",
            "+1 upgrade slot capacity for all mechs",
            null
        ));

        // Only offer ADDITIONAL_MECH if party size < 5
        //int partySize = gameWorld.getObjects(Mech.class).size();
        if (partySize < 5) {
            Class<? extends Mech>[] mechTypes = new Class[] {Basic.class, Artillery.class, HealerMech.class, AoEHealerMech.class};
            Class<? extends Mech> mechClass = mechTypes[rand.nextInt(mechTypes.length)];
            rewardsByType.get(PartyRewardType.ADDITIONAL_MECH).add(new PartyReward(
                PartyRewardType.ADDITIONAL_MECH,
                "Add New Mech",
                "Add a new " + mechClass.getSimpleName() + " to your party.",
                mechClass
            ));
        }

        // Collect all types that have at least one reward
        List<PartyRewardType> availableTypes = new ArrayList<>();
        for (PartyRewardType type : PartyRewardType.values()) {
            if (!rewardsByType.get(type).isEmpty()) {
                availableTypes.add(type);
            }
        }

        // Always include UPGRADE_CAPACITY as one option if available
        if (availableTypes.contains(PartyRewardType.UPGRADE_CAPACITY)) {
            availableTypes.remove(PartyRewardType.UPGRADE_CAPACITY);
            List<PartyReward> upgradeRewards = rewardsByType.get(PartyRewardType.UPGRADE_CAPACITY);
            partyRewards.add(upgradeRewards.get(rand.nextInt(upgradeRewards.size())));
        }

        // Always include ADDITIONAL_MECH as one option if available (for testing)
        if (availableTypes.contains(PartyRewardType.ADDITIONAL_MECH)) {
            availableTypes.remove(PartyRewardType.ADDITIONAL_MECH);
            List<PartyReward> addMechRewards = rewardsByType.get(PartyRewardType.ADDITIONAL_MECH);
            partyRewards.add(addMechRewards.get(rand.nextInt(addMechRewards.size())));
        }

        // Shuffle remaining types and pick up to fill remaining slots
        Collections.shuffle(availableTypes, rand);
        int remaining = 3 - partyRewards.size();
        for (int i = 0; i < Math.min(remaining, availableTypes.size()); i++) {
            PartyRewardType type = availableTypes.get(i);
            List<PartyReward> typeRewards = rewardsByType.get(type);
            partyRewards.add(typeRewards.get(rand.nextInt(typeRewards.size())));
        }

        // Shuffle final rewards so order varies
        Collections.shuffle(partyRewards, rand);
        // Force Emergency Reinforcements to be first if present
        List<PartyReward> reviveAllRewards = rewardsByType.get(PartyRewardType.RESTORE_ALL_MECHS);
        PartyReward reviveAll = null;
        for (PartyReward r : reviveAllRewards) {
            if (r.title.equals("Emergency Reinforcements")) {
                reviveAll = r;
                break;
            }
        }
        if (reviveAll != null) {
            partyRewards.remove(reviveAll);
            partyRewards.add(0, reviveAll);
        }
    }
    
    /**
     * Applies reward to selected mech and closes overlay
     */
    private void applyRewardAndClose(Reward reward) {
        // Check if reward is compatible with selected mech
        if (!reward.isCompatibleWith(selectedMech)) {
            //System.out.println("\n>>> INCOMPATIBLE REWARD: " + reward.getIncompatibilityReason(selectedMech));
            //System.out.println(">>> Please select a different mech or reward");
            return;  // Don't apply, force user to pick again
        }
        
        if (selectedMech.hasFreeUpgradeSlot()) {
            selectedMech.applyUpgrade(reward, gameWorld);
            MechHealthPersistence.saveMechStats(selectedMech);  // Save stats immediately for rewarded mech
            // Save all other mechs' health before regenerating (except the rewarded one)
            for (Mech m : gameWorld.getObjects(Mech.class)) {
                if (m != selectedMech) {
                    MechHealthPersistence.saveMechStats(m);
                }
            }
            finalizeTutorialIfNeeded();
            gameWorld.removeObject(this);
            gameWorld.regenerateHarder();
        } else {
            pendingReward = reward;
            awaitingSwapSelection = true;
            updateImage();
        }
    }

    private void applySwapAndClose(int upgradeIndex) {
        if (selectedMech == null || pendingReward == null) return;
        Reward swappedOut = selectedMech.replaceUpgrade(upgradeIndex, pendingReward, gameWorld);
        // Return the replaced upgrade to the inventory
        if (swappedOut != null) {
            UpgradeInventory.addUpgrade(swappedOut);
        }
        MechHealthPersistence.saveMechStats(selectedMech);
        // Save all other mechs' health before regenerating (except the rewarded one)
        for (Mech m : gameWorld.getObjects(Mech.class)) {
            if (m != selectedMech) {
                MechHealthPersistence.saveMechStats(m);
            }
        }
        finalizeTutorialIfNeeded();
        gameWorld.removeObject(this);
        gameWorld.regenerateHarder();
    }
    
    /**
     * Applies a party-wide reward and closes the overlay.
     */
    private void applyPartyRewardAndClose(PartyReward reward) {
        List<Mech> mechs = gameWorld.getObjects(Mech.class);
        java.util.Random rand = new java.util.Random();
        
        switch (reward.type) {
            case REPLACEMENT_MECH:
                // Revive a dead mech slot with a new default mech
                Object[] replaceData = (Object[]) reward.data;
                int slotIndex = (Integer) replaceData[0];
                Class<? extends Mech> mechClass = (Class<? extends Mech>) replaceData[1];
                try {
                    Mech newMech = mechClass.getDeclaredConstructor().newInstance();
                    newMech.setSlotIndex(slotIndex);
                    MechHealthPersistence.reviveMechSlot(slotIndex);
                    // Place at deployment zone or default location
                    gameWorld.addObject(newMech, gameWorld.getWidth() / 2, gameWorld.getHeight() / 2);
                    MechHealthPersistence.saveMechStats(newMech);
                } catch (Exception e) {
                    // Failed to create mech
                }
                break;
            
            case RESTORE_ALL_MECHS:
                // Restore all fallen mechs at once, using correct types, up to 4 total
                List<Object[]> reviveInfo = (List<Object[]>) reward.data;
                // Build and fill newConfig array with revived types (up to 4)
                // Only revive dead slots, do not touch living mechs
                int[] currentConfig = MechConfiguration.getConfig();
                for (Object[] info : reviveInfo) {
                    int slot = (Integer) info[0];
                    int typeCode = (Integer) info[1];
                    Class<? extends Mech> reviveClass = Basic.class;
                    if (typeCode == 1) reviveClass = Artillery.class;
                    else if (typeCode == 2) reviveClass = HealerMech.class;
                    else if (typeCode == 3) reviveClass = AoEHealerMech.class;
                    try {
                        Mech newMech = reviveClass.getDeclaredConstructor().newInstance();
                        newMech.setSlotIndex(slot);
                        // Do NOT copy upgrades/buffs, just revive default
                        MechHealthPersistence.reviveMechSlot(slot);
                        gameWorld.addObject(newMech, gameWorld.getWidth() / 2, gameWorld.getHeight() / 2);
                        MechHealthPersistence.saveMechStats(newMech);
                        // Update config for revived slot
                        if (slot < currentConfig.length) currentConfig[slot] = typeCode;
                    } catch (Exception e) {
                        // Failed to create mech
                    }
                }
                // Save the updated party config (living mechs keep their upgrades)
                MechConfiguration.setConfig(currentConfig);
                break;
                
            case FULL_HEAL:
                // Heal mechs - full or partial based on data
                if (reward.data instanceof Double) {
                    double percentage = (Double) reward.data;
                    for (Mech m : mechs) {
                        int missingHealth = m.getMaxHealth() - m.getHealth();
                        int healAmount = (int)(missingHealth * percentage);
                        m.heal(healAmount);
                        MechHealthPersistence.saveMechStats(m);
                    }
                } else {
                    // Full heal
                    for (Mech m : mechs) {
                        m.heal(m.getMaxHealth());
                        MechHealthPersistence.saveMechStats(m);
                    }
                }
                break;
                
            case UPGRADE_CAPACITY:
                // Increase upgrade capacity for all mechs
                for (Mech m : mechs) {
                    m.increaseMaxUpgradeSlots(1);
                    MechHealthPersistence.saveMechStats(m);
                }
                break;
                
            case ADDITIONAL_MECH:
                // Add a new mech to the party
                Class<? extends Mech> addMechClass = (Class<? extends Mech>) reward.data;
                try {
                    Mech newMech = addMechClass.getDeclaredConstructor().newInstance();
                    int newSlotIndex = mechs.size();
                    newMech.setSlotIndex(newSlotIndex);
                    gameWorld.addObject(newMech, gameWorld.getWidth() / 2, gameWorld.getHeight() / 2);
                    MechHealthPersistence.saveMechStats(newMech);

                    // Update MechConfiguration to persist new party size
                    int[] oldConfig = MechConfiguration.getConfig();
                    int[] newConfig;
                    int typeCode = 0;
                    if (addMechClass == Artillery.class) typeCode = 1;
                    else if (addMechClass == HealerMech.class) typeCode = 2;
                    else if (addMechClass == AoEHealerMech.class) typeCode = 3;
                    // Basic is 0 by default
                    if (oldConfig != null) {
                        newConfig = Arrays.copyOf(oldConfig, oldConfig.length + 1);
                        newConfig[oldConfig.length] = typeCode;
                    } else {
                        newConfig = new int[] {typeCode};
                    }
                    MechConfiguration.setConfig(newConfig);
                } catch (Exception e) {
                    // Failed to create mech
                }
                break;
                
            case TEMPORARY_BUFF:
                // Apply temporary buff to all mechs
                Object[] buffData = (Object[]) reward.data;
                String buffType = (String) buffData[0];
                int buffValue = (Integer) buffData[1];
                int duration = (Integer) buffData[2];
                for (Mech m : mechs) {
                    applyTemporaryBuff(m, buffType, buffValue, duration);
                }
                break;
                
            case PERMANENT_BUFF:
                // Apply permanent buff to all mechs
                Object[] permData = (Object[]) reward.data;
                String permType = (String) permData[0];
                int permValue = (Integer) permData[1];
                for (Mech m : mechs) {
                    applyPermanentBuff(m, permType, permValue);
                    MechHealthPersistence.saveMechStats(m);
                }
                break;
        }
        
        // After applying party reward, transition to normal mech-specific rewards
        showingPartyRewards = false;
        partyRewards.clear();
        updateImage();
    }
    
    private void finalizeTutorialIfNeeded() {
        gameWorld.markTutorialPendingCompletion();
    }
    
    /**
     * Applies a temporary buff to a mech using status effects.
     */
    private void applyTemporaryBuff(Mech mech, String buffType, int value, int duration) {
        StatusEffect effect = null;
        // StatDebuffEffect constructor: duration, moveReduction, attackReduction, rangeReduction, damageChange, stackable, color, isBuff
        // When isBuff=true, values are applied as positive bonuses
        switch (buffType) {
            case "Damage":
                // damageChange is the 5th parameter (index 4)
                effect = new StatDebuffEffect(duration, 0, 0, 0, value, true, Color.CYAN, true);
                break;
            case "Attacks":
                // attackReduction is the 3rd parameter (index 2)
                effect = new StatDebuffEffect(duration, 0, value, 0, 0, true, Color.CYAN, true);
                break;
            case "Move Range":
                // moveReduction is the 2nd parameter (index 1)
                effect = new StatDebuffEffect(duration, value, 0, 0, 0, true, Color.CYAN, true);
                break;
            case "Max Health":
                // Temporary max health boost - heal up to new max
                mech.modifyMaxHealth(value);
                mech.heal(value);
                // Create a marker effect for visual feedback
                effect = new StatDebuffEffect(duration, 0, 0, 0, 0, true, Color.CYAN, true);
                break;
        }
        if (effect != null) {
            mech.addStatusEffect(effect, gameWorld);
        }
    }
    
    /**
     * Applies a permanent buff to a mech.
     */
    private void applyPermanentBuff(Mech mech, String buffType, int value) {
        switch (buffType) {
            case "Max Health":
                mech.modifyMaxHealth(value);
                mech.heal(value);
                break;
            case "Damage":
                mech.modifyFlatDamage(value);
                break;
            case "Move Range":
                mech.modifyMoveRange(value);
                break;
            case "Attacks":
                mech.modifyAttacksPerTurn(value);
                break;
        }
    }
    
    /**
     * Draws the overlay UI with detailed reward information
     */
    private void updateImage() {
        GreenfootImage image = new GreenfootImage(OVERLAY_WIDTH, OVERLAY_HEIGHT);
        
        // Semi-transparent dark background
        image.setColor(new Color(0, 0, 0, 220));
        image.fillRect(0, 0, OVERLAY_WIDTH, OVERLAY_HEIGHT);
        
        // Border
        image.setColor(new Color(100, 150, 255, 255));
        image.drawRect(0, 0, OVERLAY_WIDTH - 1, OVERLAY_HEIGHT - 1);
        image.drawRect(2, 2, OVERLAY_WIDTH - 5, OVERLAY_HEIGHT - 5);
        
        // Title - scale font size based on overlay width (made larger and bold)
        image.setColor(Color.WHITE);
        int titleFontSize = Math.max(18, (int)(28 * (OVERLAY_WIDTH / 800.0)));
        image.setFont(new Font("Arial", titleFontSize));
        String titleText = awaitingSwapSelection ? "Choose Upgrade to Replace" : 
                          (showingPartyRewards ? "Party-Wide Rewards (Stage " + gameWorld.getStageNumber() + ")" : "Choose a Reward");
        image.drawString(titleText, 30, TITLE_BASELINE_Y);
        if (awaitingSwapSelection && pendingReward != null) {
            int subtitleFontSize = Math.max(10, (int)(12 * (OVERLAY_WIDTH / 800.0)));
            image.setFont(new Font("Arial", subtitleFontSize));
            image.drawString("New Reward: " + pendingReward.description, 30, TITLE_BASELINE_Y + 12);
        }
        
        String tutorialRewardMessage = gameWorld.getTutorialRewardMessage();
        String tutorialCustomizationMessage = gameWorld.getTutorialCustomizationMessage();
        if (tutorialRewardMessage != null || tutorialCustomizationMessage != null) {
            int tutorialFontSize = Math.max(10, (int)(12 * (OVERLAY_WIDTH / 800.0)));
            image.setFont(new Font("Arial", tutorialFontSize));
            image.setColor(new Color(210, 210, 220));
            int tutorialY = TITLE_BASELINE_Y + 16;
            if (tutorialRewardMessage != null) {
                drawWrappedText(image, tutorialRewardMessage, 30, tutorialY, OVERLAY_WIDTH - 60);
                tutorialY += tutorialFontSize * 2 + 6;
            }
            if (tutorialCustomizationMessage != null) {
                drawWrappedText(image, tutorialCustomizationMessage, 30, tutorialY, OVERLAY_WIDTH - 60);
            }
        }
        
        // Draw party rewards if showing, otherwise show mech selection
        if (showingPartyRewards && !partyRewards.isEmpty()) {
            // Draw party reward buttons
            int buttonFontSize = Math.max(10, (int)(13 * (OVERLAY_WIDTH / 800.0)));
            image.setFont(new Font("Arial", buttonFontSize));
            
            List<ButtonArea> areas = buildButtonAreas(Math.min(3, partyRewards.size()), false);
            for (int i = 0; i < areas.size(); i++) {
                ButtonArea area = areas.get(i);
                PartyReward reward = partyRewards.get(i);
                
                // Gold/orange background for party rewards
                image.setColor(new Color(100, 80, 40));
                image.fillRect(area.x, area.y, area.width, area.height);
                
                // Gold border
                image.setColor(new Color(255, 200, 100));
                image.drawRect(area.x, area.y, area.width - 1, area.height - 1);
                image.drawRect(area.x + 2, area.y + 2, area.width - 5, area.height - 5);
                
                // Title
                image.setColor(Color.YELLOW);
                image.drawString(reward.title, area.x + 10, area.y + 15);
                
                // Description
                image.setColor(Color.WHITE);
                drawWrappedText(image, reward.description, area.x + 8, area.y + 30, area.width - 16);
            }
            
            // Draw "Skip to Mech Rewards" button
            drawSkipButton(image);
            
            setImage(image);
            imageUpdated = true;
            return;
        }
        
        // Mech selection area
        int mechFontSize = Math.max(11, (int)(14 * (OVERLAY_WIDTH / 800.0)));
        image.setFont(new Font("Arial", mechFontSize));
        List<Mech> mechs = gameWorld.getObjects(Mech.class);
        int slotWidth = OVERLAY_WIDTH / Math.max(1, mechs.size());
        int slotY = MECH_SLOT_Y;
        
        for (int i = 0; i < mechs.size(); i++) {
            int slotX = i * slotWidth;
            Mech mech = mechs.get(i);
            
            // Draw mech slot
            if (mech == selectedMech) {
                image.setColor(new Color(0, 200, 0, 100));  // Green for selected
                image.fillRect(slotX, slotY, slotWidth, MECH_SLOT_HEIGHT);
                image.setColor(Color.GREEN);
            } else {
                image.setColor(new Color(80, 80, 100, 100));  // Blue-gray for unselected
                image.fillRect(slotX, slotY, slotWidth, MECH_SLOT_HEIGHT);
                image.setColor(Color.WHITE);
            }
            image.drawRect(slotX, slotY, slotWidth - 1, MECH_SLOT_HEIGHT - 1);
            image.drawString(mech.getClass().getSimpleName(), slotX + 5, slotY + 12);
            image.drawString("HP: " + mech.getHealth() + "/" + mech.getMaxHealth(), slotX + 5, slotY + 24);
            image.drawString("Upgrades: " + mech.getUsedUpgradeSlots() + "/" + mech.getMaxUpgradeSlots(), slotX + 5, slotY + 36);
        }
        
        // Draw reward buttons with detailed info
        
        int buttonFontSize = Math.max(10, (int)(13 * (OVERLAY_WIDTH / 800.0)));
        image.setFont(new Font("Arial",  buttonFontSize));
        if (awaitingSwapSelection) {
            List<Reward> upgrades = selectedMech != null ? selectedMech.getAppliedUpgrades() : Collections.emptyList();
            List<ButtonArea> areas = buildButtonAreas(upgrades.size(), true);
            for (int i = 0; i < areas.size(); i++) {
                ButtonArea area = areas.get(i);
                Reward upgrade = upgrades.get(i);

                image.setColor(new Color(100, 50, 50));
                image.fillRect(area.x, area.y, area.width, area.height);

                image.setColor(new Color(255, 200, 150));
                image.drawRect(area.x, area.y, area.width - 1, area.height - 1);
                image.drawRect(area.x + 2, area.y + 2, area.width - 5, area.height - 5);

                image.setColor(Color.YELLOW);
                image.drawString("Upgrade " + (i + 1), area.x + 10, area.y + 15);

                image.setColor(Color.WHITE);
                drawRewardDetails(image, upgrade, area.x + 8, area.y + 28);
            }
            
            drawCancelButton(image);
        } else if (selectedMech == null || rewards.isEmpty()) {
            // No mech selected yet - show prompt message
            int promptFontSize = Math.max(14, (int)(18 * (OVERLAY_WIDTH / 800.0)));
            image.setFont(new Font("Arial", promptFontSize));
            image.setColor(Color.YELLOW);
            String promptText = "Click a mech above to see rewards tailored for that mech type";
            int textWidth = promptText.length() * (promptFontSize / 2);
            int textX = (OVERLAY_WIDTH - textWidth) / 2;
            image.drawString(promptText, Math.max(20, textX), BUTTON_START_Y + BUTTON_HEIGHT / 2);
        } else {
            List<ButtonArea> areas = buildButtonAreas(Math.min(3, rewards.size()), false);
            for (int i = 0; i < areas.size(); i++) {
                ButtonArea area = areas.get(i);

                image.setColor(new Color(40, 60, 100));
                image.fillRect(area.x, area.y, area.width, area.height);

                image.setColor(new Color(100, 150, 255));
                image.drawRect(area.x, area.y, area.width - 1, area.height - 1);
                image.drawRect(area.x + 2, area.y + 2, area.width - 5, area.height - 5);

                image.setColor(Color.YELLOW);
                image.drawString("Reward " + (i + 1), area.x + 10, area.y + 15);

                image.setColor(Color.WHITE);
                drawRewardDetails(image, rewards.get(i), area.x + 8, area.y + 28);

                // Draw 'Send to Inventory' button below each reward
                int invBtnWidth = Math.max(90, area.width / 2);
                int invBtnHeight = 28;
                int invBtnX = area.x + (area.width - invBtnWidth) / 2;
                int invBtnY = area.y + area.height - invBtnHeight - 8;
                image.setColor(new Color(60, 60, 60));
                image.fillRect(invBtnX, invBtnY, invBtnWidth, invBtnHeight);
                image.setColor(new Color(200, 200, 100));
                image.drawRect(invBtnX, invBtnY, invBtnWidth - 1, invBtnHeight - 1);
                int fontSize = Math.max(10, (int)(12 * (OVERLAY_WIDTH / 800.0)));
                image.setFont(new Font("Arial", fontSize));
                GreenfootImage labelImage = new GreenfootImage("Send to Inventory", fontSize, Color.WHITE, new Color(0, 0, 0, 0));
                int textX = invBtnX + (invBtnWidth - labelImage.getWidth()) / 2;
                int textY = invBtnY + (invBtnHeight - labelImage.getHeight()) / 2;
                image.drawImage(labelImage, textX, textY);
            }
        }
        
        setImage(image);
        imageUpdated = true;
    }
    
    private void cancelUpgradeSwap() {
        awaitingSwapSelection = false;
        pendingReward = null;
        updateImage();
    }

    private ButtonArea buildCancelButtonArea() {
        if (!awaitingSwapSelection) {
            return null;
        }
        int x = (OVERLAY_WIDTH - CANCEL_BUTTON_WIDTH) / 2;
        return new ButtonArea(x, CANCEL_BUTTON_Y, CANCEL_BUTTON_WIDTH, CANCEL_BUTTON_HEIGHT);
    }

    private void drawCancelButton(GreenfootImage image) {
        ButtonArea cancelArea = buildCancelButtonArea();
        if (cancelArea == null) {
            return;
        }

        image.setColor(new Color(70, 70, 70));
        image.fillRect(cancelArea.x, cancelArea.y, cancelArea.width, cancelArea.height);
        image.setColor(new Color(200, 200, 200));
        image.drawRect(cancelArea.x, cancelArea.y, cancelArea.width - 1, cancelArea.height - 1);
        image.drawRect(cancelArea.x + 2, cancelArea.y + 2, cancelArea.width - 5, cancelArea.height - 5);

        int fontSize = Math.max(10, (int)(12 * (OVERLAY_WIDTH / 800.0)));
        image.setFont(new Font("Arial", fontSize));
        GreenfootImage labelImage = new GreenfootImage("Cancel", fontSize, Color.WHITE, new Color(0, 0, 0, 0));
        int textX = cancelArea.x + (cancelArea.width - labelImage.getWidth()) / 2;
        int textY = cancelArea.y + (cancelArea.height - labelImage.getHeight()) / 2;
        image.drawImage(labelImage, textX, textY);
    }
    
    /**
     * Draws the skip button for party rewards screen.
     */
    private void drawSkipButton(GreenfootImage image) {
        ButtonArea skipArea = buildSkipButtonArea();
        if (skipArea == null) {
            return;
        }

        image.setColor(new Color(70, 70, 100));
        image.fillRect(skipArea.x, skipArea.y, skipArea.width, skipArea.height);
        image.setColor(new Color(150, 150, 255));
        image.drawRect(skipArea.x, skipArea.y, skipArea.width - 1, skipArea.height - 1);
        image.drawRect(skipArea.x + 2, skipArea.y + 2, skipArea.width - 5, skipArea.height - 5);

        int fontSize = Math.max(10, (int)(12 * (OVERLAY_WIDTH / 800.0)));
        image.setFont(new Font("Arial", fontSize));
        GreenfootImage labelImage = new GreenfootImage("Skip to Mech Rewards", fontSize, Color.WHITE, new Color(0, 0, 0, 0));
        int textX = skipArea.x + (skipArea.width - labelImage.getWidth()) / 2;
        int textY = skipArea.y + (skipArea.height - labelImage.getHeight()) / 2;
        image.drawImage(labelImage, textX, textY);
    }
    
    /**
     * Draws text wrapped to fit within a specified width.
     */
    private void drawWrappedText(GreenfootImage image, String text, int x, int y, int maxWidth) {
        int fontSize = Math.max(10, (int)(11 * (OVERLAY_WIDTH / 800.0)));
        image.setFont(new Font("Arial", fontSize));
        
        // Simple word wrapping
        String[] words = text.split(" ");
        StringBuilder line = new StringBuilder();
        int lineY = y;
        int lineHeight = fontSize + 2;
        
        for (String word : words) {
            String testLine = line.length() > 0 ? line + " " + word : word;
            int testWidth = testLine.length() * (fontSize / 2);
            
            if (testWidth > maxWidth && line.length() > 0) {
                image.drawString(line.toString(), x, lineY);
                line = new StringBuilder(word);
                lineY += lineHeight;
            } else {
                if (line.length() > 0) line.append(" ");
                line.append(word);
            }
        }
        if (line.length() > 0) {
            image.drawString(line.toString(), x, lineY);
        }
    }
    
    /**
     * Draws detailed reward information on the button
     */
    
    private List<ButtonArea> buildButtonAreas(int count, boolean swapMode) {
        List<ButtonArea> areas = new ArrayList<>();
        if (count <= 0) {
            return areas;
        }

        if (!swapMode) {
            // For regular reward selection (3 horizontal buttons)
            // Dynamically size buttons to fit within available width
            int availableWidth = OVERLAY_WIDTH - BUTTON_SPACING * 2;  // Margins on sides
            int maxButtonWidth = (availableWidth - BUTTON_SPACING * (count - 1)) / count;
            int buttonWidth = Math.min(BUTTON_WIDTH, maxButtonWidth);
            
            int centerX = OVERLAY_WIDTH / 2;
            int startY = BUTTON_START_Y;
            int totalButtonsWidth = buttonWidth * count + BUTTON_SPACING * (count - 1);
            int startX = centerX - totalButtonsWidth / 2;
            
            for (int i = 0; i < count; i++) {
                int x = startX + (i * (buttonWidth + BUTTON_SPACING));
                areas.add(new ButtonArea(x, startY, buttonWidth, BUTTON_HEIGHT));
            }
            return areas;
        }

        // For swap mode (upgrade slots) - use grid layout that fits all items
        // Dynamically calculate columns based on count to prevent overlap
        int columns;
        if (count <= 2) {
            columns = count;
        } else if (count <= 4) {
            columns = 2;
        } else {
            columns = 3;  // For 5+ items
        }
        
        int rows = (int) Math.ceil(count / (double) columns);
        
        // Calculate available space after accounting for margins and cancel button
        int horizontalMargin = BUTTON_SPACING * 2;
        int availableWidth = OVERLAY_WIDTH - horizontalMargin;
        int availableHeight = CANCEL_BUTTON_Y - BUTTON_START_Y - BUTTON_SPACING * 2;
        
        // Calculate button size to fit all buttons without overlap
        int buttonWidth = (availableWidth - BUTTON_SPACING * (columns - 1)) / columns;
        int buttonHeight = (availableHeight - BUTTON_SPACING * (rows - 1)) / rows;
        
        // Ensure minimum readable size
        buttonWidth = Math.max(buttonWidth, 120);
        buttonHeight = Math.max(buttonHeight, 100);
        
        // Cap at max size
        buttonWidth = Math.min(buttonWidth, BUTTON_WIDTH);
        buttonHeight = Math.min(buttonHeight, BUTTON_HEIGHT);
        
        int totalWidth = columns * buttonWidth + BUTTON_SPACING * (columns - 1);
        int totalHeight = rows * buttonHeight + BUTTON_SPACING * (rows - 1);
        int startX = (OVERLAY_WIDTH - totalWidth) / 2;
        int startY = BUTTON_START_Y + (availableHeight - totalHeight) / 2;  // Center vertically

        for (int i = 0; i < count; i++) {
            int row = i / columns;
            int col = i % columns;
            int x = startX + col * (buttonWidth + BUTTON_SPACING);
            int y = startY + row * (buttonHeight + BUTTON_SPACING);
            areas.add(new ButtonArea(x, y, buttonWidth, buttonHeight));
        }

        return areas;
    }
    
    private void drawRewardDetails(GreenfootImage image, Reward reward, int x, int y) {
        int lineHeight = Math.max(11, (int)(14 * (OVERLAY_WIDTH / 800.0)));
        int detailFontSize = Math.max(9, (int)(11 * (OVERLAY_WIDTH / 800.0)));
        image.setFont(new Font("Arial",  detailFontSize));
        int lineY = y;
        
        if (reward.rewardType == Reward.RewardType.STAT_BUFF) {
            image.setColor(new Color(150, 200, 255));
            image.drawString("STAT BUFF", x, lineY);
            lineY += lineHeight + 2;
            image.setColor(Color.WHITE);
            
            for (Map.Entry<Reward.StatType, Integer> entry : reward.statBonuses.entrySet()) {
                int value = entry.getValue();
                // Skip zero or negative values
                if (value <= 0) continue;
                String text = entry.getKey().displayName + ": +" + value;
                image.drawString(text, x + 5, lineY);
                lineY += lineHeight;
            }
        }
        else if (reward.rewardType == Reward.RewardType.ATTACK_BUFF) {
            image.setColor(new Color(255, 150, 100));
            image.drawString("ATTACK BUFF", x, lineY);
            lineY += lineHeight + 2;
            image.setColor(Color.WHITE);
            
            // Separate common and type-specific buffs
            List<String> commonBuffs = new ArrayList<>();
            List<String> typeSpecificBuffs = new ArrayList<>();
            
            for (Map.Entry<Reward.AttackBuffType, Integer> entry : reward.attackBufBonuses.entrySet()) {
                Reward.AttackBuffType type = entry.getKey();
                int value = entry.getValue();
                String text;
                
                if (type == Reward.AttackBuffType.TARGETED_LINE_OF_SIGHT) {
                    text = "Line-of-Sight: " + (value > 0 ? "ON" : "OFF");
                    typeSpecificBuffs.add(text);
                } else if (type == Reward.AttackBuffType.DAMAGE || 
                           type == Reward.AttackBuffType.RANGE || 
                           type == Reward.AttackBuffType.CRIT_RATE) {
                    // Skip zero or negative values
                    if (value <= 0) continue;
                    // Common buffs
                    if (type == Reward.AttackBuffType.CRIT_RATE) {
                        text = "Crit Rate: " + value + "%";
                    } else {
                        text = type.displayName + ": +" + value;
                    }
                    commonBuffs.add(text);
                } else {
                    // Type-specific buffs (radius, min_range, width)
                    // Skip zero values for type-specific too
                    if (value <= 0) continue;
                    text = type.displayName + ": " + (value > 0 ? "+" : "") + value;
                    typeSpecificBuffs.add(text);
                }
            }
            
            // Draw common buffs first
            for (String text : commonBuffs) {
                image.drawString(text, x + 5, lineY);
                lineY += lineHeight;
            }
            
            // Draw type-specific buffs
            if (!typeSpecificBuffs.isEmpty()) {
                image.setColor(new Color(180, 150, 200));
                for (String text : typeSpecificBuffs) {
                    image.drawString(text, x + 5, lineY);
                    lineY += lineHeight;
                }
            }
        }
        else if (reward.rewardType == Reward.RewardType.STATUS_EFFECT) {
            image.setColor(new Color(200, 150, 200));
            image.drawString("STATUS EFFECT", x, lineY);
            lineY += lineHeight + 2;
            image.setColor(Color.WHITE);
            
            // Should only ever have ONE status effect per reward
            if (!reward.statusEffects.isEmpty()) {
                StatusEffect effect = reward.statusEffects.get(0);
                // Draw effect name and parameters on separate lines
                List<String> effectLines = getEffectDescriptionLines(effect);
                for (String line : effectLines) {
                    image.drawString(line, x + 5, lineY);
                    lineY += lineHeight;
                }
            }
        }
    }
    
    /**
     * Gets a detailed description for a status effect with each parameter on its own line
     */
    private List<String> getEffectDescriptionLines(StatusEffect effect) {
        List<String> lines = new ArrayList<>();
        lines.add(effect.getClass().getSimpleName() + ":");
        
        // ForcedMovementEffect has no duration
        if (effect instanceof ForcedMovementEffect) {
            try {
                // Always display push/pull status
                ForcedMovementEffect fme = (ForcedMovementEffect) effect;
                Class<?> clazz = fme.getClass();
                
                int distance = 0;
                boolean isPull = false;
                
                // Extract relevant fields
                while (clazz != null && !clazz.equals(UnitEffect.class)) {
                    for (Field field : clazz.getDeclaredFields()) {
                        field.setAccessible(true);
                        Object value = field.get(fme);
                        String fieldName = field.getName();
                        
                        if (fieldName.equals("distance") && value instanceof Integer) {
                            distance = (Integer) value;
                        } else if (fieldName.equals("isPull") && value instanceof Boolean) {
                            isPull = (Boolean) value;
                        }
                    }
                    clazz = clazz.getSuperclass();
                }
                
                // Always show distance
                if (distance > 0) {
                    lines.add("  • Distance: " + distance);
                }
                // Always show push/pull status
                lines.add("  • Type: " + (isPull ? "PULL" : "PUSH"));
            } catch (Exception e) {
                // Silently fail
            }
            return lines;
        }
        
        // All other effects have duration
        int duration = effect.getDuration();
        lines.add("  • Duration: " + duration + " turns");
        
        // Use reflection to get all relevant fields
        try {
            Class<?> clazz = effect.getClass();
            while (clazz != null && !clazz.equals(StatusEffect.class)) {
                for (Field field : clazz.getDeclaredFields()) {
                    field.setAccessible(true);
                    Object value = field.get(effect);
                    String fieldName = field.getName();
                    
                    // Skip irrelevant fields
                    if (fieldName.equals("indicator") || fieldName.equals("gridX") || fieldName.equals("gridY") ||
                        fieldName.equals("color") || fieldName.equals("justApplied") ||
                        fieldName.equals("INFINITE_DURATION") || fieldName.equals("type") ||
                        fieldName.equals("applied") || fieldName.equals("appliedMove") ||
                        fieldName.equals("appliedAttack") || fieldName.equals("appliedRange") ||
                        fieldName.equals("unitsThatStepped") || fieldName.equals("unitsOnSpawn") ||
                        fieldName.equals("duration") || fieldName.equals("image")) {
                        continue;
                    }
                    
                    // Skip nulls and false booleans
                    if (value == null) continue;
                    if (value instanceof Boolean && !(Boolean) value) continue;
                    
                    // Skip zero integers (no point displaying 0 values)
                    if (value instanceof Integer && (Integer) value == 0) continue;
                    
                    // Add relevant parameters with proper formatting
                    lines.add("  • " + formatFieldName(fieldName) + ": " + value);
                }
                clazz = clazz.getSuperclass();
            }
        } catch (Exception e) {
            // Silently fail
        }
        
        return lines;
    }
    
    /**
     * Gets a detailed description for a status effect including all relevant parameters
     * Uses reflection to access private fields
     */
    private String getEffectDescription(StatusEffect effect) {
        StringBuilder desc = new StringBuilder();
        desc.append(effect.getClass().getSimpleName()).append(": ");
        
        // ForcedMovementEffect has no duration
        if (effect instanceof ForcedMovementEffect) {
            List<String> params = new ArrayList<>();
            try {
                Class<?> clazz = effect.getClass();
                while (clazz != null && !clazz.equals(UnitEffect.class)) {
                    for (Field field : clazz.getDeclaredFields()) {
                        field.setAccessible(true);
                        Object value = field.get(effect);
                        String fieldName = field.getName();
                        
                        // For ForcedMovementEffect, only show: distance, relative, isPull
                        if (!fieldName.equals("distance") && !fieldName.equals("relative") && 
                            !fieldName.equals("isPull") && !fieldName.equals("origin")) {
                            continue;
                        }
                        if (fieldName.equals("origin")) continue;  // Skip origin unit reference
                        
                        if (value == null) continue;
                        if (value instanceof Boolean && !(Boolean) value) continue;
                        
                        String paramStr = formatFieldName(fieldName) + ": " + value;
                        params.add(paramStr);
                    }
                    clazz = clazz.getSuperclass();
                }
            } catch (Exception e) {
                // Silently fail
            }
            
            if (!params.isEmpty()) {
                for (int i = 0; i < params.size(); i++) {
                    if (i > 0) desc.append(", ");
                    desc.append(params.get(i));
                }
            }
            return desc.toString();
        }
        
        // All other effects have duration
        int duration = effect.getDuration();
        desc.append("(").append(duration).append(" turns");
        
        // Use reflection to get all relevant fields
        List<String> params = new ArrayList<>();
        try {
            Class<?> clazz = effect.getClass();
            while (clazz != null && !clazz.equals(StatusEffect.class)) {
                for (Field field : clazz.getDeclaredFields()) {
                    field.setAccessible(true);
                    Object value = field.get(effect);
                    String fieldName = field.getName();
                    
                    // Skip irrelevant fields
                    if (fieldName.equals("indicator") || fieldName.equals("gridX") || fieldName.equals("gridY") ||
                        fieldName.equals("color") || fieldName.equals("justApplied") ||
                        fieldName.equals("INFINITE_DURATION") || fieldName.equals("type") ||
                        fieldName.equals("applied") || fieldName.equals("appliedMove") ||
                        fieldName.equals("appliedAttack") || fieldName.equals("appliedRange") ||
                        fieldName.equals("unitsThatStepped") || fieldName.equals("unitsOnSpawn") ||
                        fieldName.equals("duration")) {
                        continue;
                    }
                    
                    // Skip nulls and false booleans
                    if (value == null) continue;
                    if (value instanceof Boolean && !(Boolean) value) continue;
                    
                    // Add relevant parameters with proper formatting
                    String paramStr = formatFieldName(fieldName) + ": " + value;
                    params.add(paramStr);
                }
                clazz = clazz.getSuperclass();
            }
        } catch (Exception e) {
            // Silently fail
        }
        
        if (!params.isEmpty()) {
            desc.append(", ");
            for (int i = 0; i < params.size(); i++) {
                if (i > 0) desc.append(", ");
                desc.append(params.get(i));
            }
        }
        
        desc.append(")");
        return desc.toString();
    }
    
    /**
     * Converts camelCase field names to readable format
     */
    private String formatFieldName(String fieldName) {
        // Convert camelCase to Title Case with spaces
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < fieldName.length(); i++) {
            char c = fieldName.charAt(i);
            if (i > 0 && Character.isUpperCase(c)) {
                result.append(" ");
            }
            result.append(Character.toUpperCase(c));
        }
        return result.toString();
    }
}
