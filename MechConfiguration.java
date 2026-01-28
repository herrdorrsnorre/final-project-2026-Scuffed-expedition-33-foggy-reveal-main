/**
 * Static class to store the player's mech configuration choices.
 * This persists between worlds to pass configuration from MechSelectionScreen to GameWorld.
 * 
 * @author Joshua Stevens
 */
public class MechConfiguration {
    
    // Mech type codes
    public static final int BASIC = 0;
    public static final int ARTILLERY = 1;
    public static final int HEALER_MECH = 2;
    public static final int AOE_HEALER_MECH = 3;
    
    // The configuration array - each element is a mech type code
    private static int[] mechConfig = null;
    
    /**
     * Sets the mech configuration.
     * @param config array of mech type codes (0=Basic, 1=Artillery, 2=HealerMech, 3=AoEHealerMech)
     */
    public static void setConfig(int[] config) {
        mechConfig = config != null ? config.clone() : null;
    }
    
    /**
     * Gets the mech configuration.
     * @return array of mech type codes, or null if not set
     */
    public static int[] getConfig() {
        return mechConfig != null ? mechConfig.clone() : null;
    }
    
    /**
     * Gets the mech type at a specific index.
     * @param index the mech slot index
     * @return the mech type code, or -1 if out of bounds or not configured
     */
    public static int getMechType(int index) {
        if (mechConfig == null || index < 0 || index >= mechConfig.length) {
            return -1;
        }
        return mechConfig[index];
    }
    
    /**
     * Gets the total number of mechs in the configuration.
     * @return number of mechs, or 0 if not configured
     */
    public static int getMechCount() {
        return mechConfig != null ? mechConfig.length : 0;
    }
    
    /**
     * Checks if a configuration has been set.
     * @return true if configuration exists
     */
    public static boolean hasConfig() {
        return mechConfig != null && mechConfig.length > 0;
    }
    
    /**
     * Clears the configuration (used when starting fresh).
     */
    public static void clear() {
        mechConfig = null;
    }
    
    /**
     * Creates a default configuration if none is set.
     * Default: 2 Basic, 2 Artillery (no healers)
     */
    public static void ensureDefaultConfig() {
        if (!hasConfig()) {
            mechConfig = new int[] { BASIC, ARTILLERY, BASIC, ARTILLERY };
        }
    }
}
