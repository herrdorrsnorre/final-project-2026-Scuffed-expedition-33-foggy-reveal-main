# Dynamic Win Conditions Implementation

## Overview
Implemented a flexible win condition system for encounters that generates different objectives procedurally with each encounter.

## Changes Made

### 1. New File: `WinCondition.java`
- Created a `WinCondition` class with an enum of 6 different condition types:
  - **KILL_ALL_ENEMIES** (default) - Defeat all enemies to win
  - **PROTECT_CIVILIAN** - Keep at least one civilian alive
  - **PROTECT_BUILDING** - Keep building structures intact
  - **SURVIVE_TURNS** - Survive for a specified number of turns
  - **DESTROY_BUILDING** - Destroy enemy building structures
  - **KILL_BOSS** - Defeat a specific boss enemy

- Features:
  - Factory methods for creating each condition type
  - Optional time limit that can be applied to any condition
  - Builder pattern for flexible construction
  - Human-readable `toString()` for displaying objectives

### 2. Updated: `EncounterConfig.java`
- Added new configuration options for win conditions:
  - `allowKillAllEnemies`, `allowProtectCivilian`, `allowProtectBuilding`, etc. (boolean flags)
  - `minSurvivalTurns`, `maxSurvivalTurns` - Range for survival turn objectives
  - `allowTimeLimits` - Enable/disable time limits on objectives
  - `minTimeLimit`, `maxTimeLimit` - Range for time limits
  
- New Builder methods for configuring win conditions:
  - `allowKillAllEnemies()`, `allowProtectCivilian()`, etc.
  - `survivalTurnsRange()`, `allowTimeLimits()`, `timeLimitRange()`

### 3. Updated: `EncounterGenerator.java`
- Added `winCondition` field to store generated condition for each encounter
- Implemented `generateWinCondition()` method that:
  - Collects available condition types based on config
  - Randomly selects one
  - Applies optional time limits (40% chance)
  - Returns fully configured WinCondition object
  
- Added `addTimeLimitToCondition()` helper method
- Added `getWinCondition()` getter

### 4. Updated: `GameWorld.java`
- Added `winCondition` and `turnCount` fields
- Constructor now retrieves win condition from EncounterGenerator
- Modified `startPlayerTurn()` to increment turn counter
- Completely rewrote `checkVictoryCondition()` to:
  - Check for time limit expiration
  - Evaluate the specific condition type
  - Handle win/loss scenarios
  - Print feedback messages
  
- Added helper methods:
  - `checkKillAllEnemiesCondition()` - Count non-NPC enemies
  - `checkProtectCivilianCondition()` - Verify civilians alive + enemies defeated
  - `checkCivilianAlive()` - Check CivilianNPC status
  - `checkProtectBuildingCondition()` - Verify building + enemies defeated
  - `checkBuildingIntact()` - Placeholder for building tracking
  - `checkDestroyBuildingCondition()` - Placeholder for building destruction
  - `checkKillBossCondition()` - Placeholder for boss tracking
  
- Added getters:
  - `getWinCondition()` - Access current objective
  - `getTurnCount()` - Get current turn number

## Configuration Example
```java
EncounterConfig config = new EncounterConfig.Builder()
    .allowKillAllEnemies(true)
    .allowProtectCivilian(true)
    .allowProtectBuilding(true)
    .allowSurviveTurns(true)
    .allowDestroyBuilding(false)      // Disabled for now
    .allowKillBoss(false)              // Disabled for now
    .survivalTurnsRange(3, 10)
    .allowTimeLimits(true)
    .timeLimitRange(5, 15)
    .build();
```

## Dynamic Behavior
- Each encounter randomly selects a win condition
- Time limits are added to 40% of encounters
- Time limits and survival ranges are configurable
- Survival time varies: 3-10 turns (configurable)
- Hard time limits vary: 5-15 turns (configurable)

## Future Implementation Needed
Several conditions currently have placeholder implementations:
- **PROTECT_BUILDING**: Needs building entity tracking
- **DESTROY_BUILDING**: Needs enemy building entity tracking  
- **KILL_BOSS**: Needs special boss unit identification system

These can be fully implemented when corresponding game entities are created.

## Testing
The system will:
1. Randomly select a condition type each encounter
2. Optionally add time pressure
3. Display the objective
4. Check conditions every frame
5. Trigger win/loss based on outcomes
