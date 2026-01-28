# Win Conditions Implementation - Entity Integration

## Changes Made

### 1. EncounterGenerator.java

**Added Fields:**
- `CivilianNPC spawnedCivilian` - Tracks spawned civilian for protect civilian condition
- `ImportantWall spawnedBuilding` - Tracks spawned building for protect/destroy building conditions  
- `Enemy bossEnemy` - Tracks the strongest enemy (highest point budget) for kill boss condition

**Added Getters:**
- `getSpawnedCivilian()` - Returns the spawned civilian
- `getSpawnedBuilding()` - Returns the spawned building
- `getBossEnemy()` - Returns the identified boss enemy

**Updated `spawnUnits()` Method:**
- Tracks the enemy with the highest budget as the "boss" enemy
- Spawns a `CivilianNPC` when the win condition is `PROTECT_CIVILIAN`
- Spawns an `ImportantWall` (health: 10) when the win condition is `PROTECT_BUILDING` or `DESTROY_BUILDING`
- Places all spawned entities on available free tiles

### 2. GameWorld.java

**Added Fields:**
- `CivilianNPC trackedCivilian` - Reference to the spawned civilian
- `ImportantWall trackedBuilding` - Reference to the spawned building
- `Enemy trackedBoss` - Reference to the identified boss enemy

**Constructor Update:**
- Retrieves and stores the civilian, building, and boss references from the generator

**Updated Win Condition Methods:**

- **`checkProtectCivilianCondition()`**
  - Now checks if the specific tracked civilian is alive
  - Also requires all enemies to be defeated
  - Returns false if no civilian was spawned

- **`checkCivilianAlive()`**
  - Checks the tracked civilian's death status
  - Returns false if civilian is null or dead

- **`checkProtectBuildingCondition()`**
  - Now checks if the specific tracked building is intact
  - Also requires all enemies to be defeated
  - Returns false if no building was spawned

- **`checkBuildingIntact()`**
  - Checks if tracked building is not dead
  - Returns false if building is null or dead

- **`checkDestroyBuildingCondition()`**
  - Returns true if the tracked building is destroyed
  - Returns false if no building was spawned

- **`checkKillBossCondition()`**
  - Returns true if the tracked boss enemy is dead
  - Returns false if no boss was identified

## Win Condition Behavior

### Protect Civilian
- Spawns a `CivilianNPC` on the map
- Win: Civilian survives AND all enemies defeated
- Lose: Civilian dies OR time limit exceeded

### Protect Building  
- Spawns an `ImportantWall` with 10 health
- Win: Building survives AND all enemies defeated
- Lose: Building destroyed OR time limit exceeded

### Destroy Building
- Spawns an `ImportantWall` with 10 health
- Win: Building destroyed (optional: AND time limit not exceeded)
- Lose: All mechs die OR time limit exceeded

### Kill Boss
- Identifies strongest enemy (highest point budget)
- Win: Boss enemy defeated AND all other enemies defeated
- Lose: All mechs die OR time limit exceeded

### Survive Turns
- No special entities spawned
- Win: Survive for N turns AND all enemies defeated
- Lose: All mechs die OR time limit exceeded

### Kill All Enemies (default)
- No special entities spawned
- Win: All enemies defeated
- Lose: All mechs die OR time limit exceeded

## Key Features

✅ **Proper Entity Tracking** - Uses actual game classes instead of placeholders
✅ **Boss Identification** - Automatically identifies strongest enemy  
✅ **Dynamic Spawning** - Entities only spawn when needed
✅ **Flexible Conditions** - Each condition type works independently
✅ **Time Limit Support** - All conditions can have optional time limits
