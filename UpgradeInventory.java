import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Stores upgrades that were swapped out when mechs hit max upgrade capacity.
 * 
 * @author Adam Fung, Joshua Stevens
 */
public class UpgradeInventory {
    private static final List<Reward> storedUpgrades = new ArrayList<>();

    public static void addUpgrade(Reward reward) {
        if (reward == null) {
            return;
        }
        storedUpgrades.add(reward);
    }

    public static void removeUpgrade(Reward reward) {
        if (reward == null) {
            return;
        }
        storedUpgrades.remove(reward);
    }

    public static List<Reward> getStoredUpgrades() {
        return Collections.unmodifiableList(storedUpgrades);
    }

    public static void clear() {
        storedUpgrades.clear();
    }
}