/**
 * Configuration for reward generation.
 * Similar to EncounterConfig, defines parameters for creating rewards.
 * 
 * @author Joshua Stevens
 */
public class RewardConfig {
    
    // Reward generation parameters
    public int minRewardValue;
    public int maxRewardValue;
    
    // Stat buff parameters
    public boolean allowHealthBuffs;
    public boolean allowAttackBuffs;
    public boolean allowDefenseBuffs;
    public boolean allowMoveRangeBuffs;
    public boolean allowAttackRangeBuffs;
    
    // Status effect parameters
    public boolean allowStatusEffectRewards;
    public int maxEffectsPerReward;
    
    // Weights for reward type selection (0-100)
    public int statBuffWeight;      // % chance of stat buff
    public int statusEffectWeight;  // % chance of status effect
    
    public RewardConfig() {
        this.minRewardValue = 30;
        this.maxRewardValue = 80;
        
        this.allowHealthBuffs = true;
        this.allowAttackBuffs = true;
        this.allowDefenseBuffs = true;
        this.allowMoveRangeBuffs = true;
        this.allowAttackRangeBuffs = true;
        
        this.allowStatusEffectRewards = true;
        this.maxEffectsPerReward = 2;
        
        this.statBuffWeight = 60;
        this.statusEffectWeight = 40;
    }
    
    /**
     * Builder for RewardConfig
     */
    public static class Builder {
        private RewardConfig config = new RewardConfig();
        
        public Builder minValue(int value) {
            config.minRewardValue = value;
            return this;
        }
        
        public Builder maxValue(int value) {
            config.maxRewardValue = value;
            return this;
        }
        
        public Builder allowHealthBuffs(boolean allow) {
            config.allowHealthBuffs = allow;
            return this;
        }
        
        public Builder allowAttackBuffs(boolean allow) {
            config.allowAttackBuffs = allow;
            return this;
        }
        
        public Builder allowDefenseBuffs(boolean allow) {
            config.allowDefenseBuffs = allow;
            return this;
        }
        
        public Builder allowMoveRangeBuffs(boolean allow) {
            config.allowMoveRangeBuffs = allow;
            return this;
        }
        
        public Builder allowAttackRangeBuffs(boolean allow) {
            config.allowAttackRangeBuffs = allow;
            return this;
        }
        
        public Builder allowStatusEffects(boolean allow) {
            config.allowStatusEffectRewards = allow;
            return this;
        }
        
        public Builder statBuffWeight(int weight) {
            config.statBuffWeight = weight;
            return this;
        }
        
        public Builder statusEffectWeight(int weight) {
            config.statusEffectWeight = weight;
            return this;
        }
        
        public RewardConfig build() {
            return config;
        }
    }
    
    public static RewardConfig defaultConfig() {
        return new RewardConfig();
    }
}
