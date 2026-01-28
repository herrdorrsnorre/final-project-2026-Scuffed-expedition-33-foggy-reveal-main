# Win Conditions System - How It Works

## Objective Changes Between Encounters

Yes, the encounter generator IS currently changing objectives with each encounter. Here's how:

### **Regeneration Flow**

1. **Initial World Creation**
   - `GameWorld` constructor creates a new `EncounterGenerator`
   - Constructor passes `System.nanoTime()` as seed (different every time)
   - EncounterGenerator creates a new `WinCondition` based on that seed
   - `printObjective()` is called automatically in the constructor

2. **When Player Wins (regenerateHarder)**
   - GameWorld calls `regenerateHarder()`
   - This saves mech health
   - Creates a NEW GameWorld with `new GameWorld(newStrength, System.nanoTime(), config)`
   - New seed = new EncounterGenerator = new WinCondition
   - New GameWorld constructor automatically calls `printObjective()` to show new objective

3. **When Player Regenerates Manually (regenerateNewEncounter)**
   - Calls `EncounterGenerator.regenerateWorld(strength, config)`
   - This also uses `System.nanoTime()` for seed
   - Creates new GameWorld = new objective

### **Why Objectives Change**

- Each GameWorld creation uses `System.nanoTime()` which is unique
- EncounterGenerator stores this seed in its `rng` field
- `generateWinCondition()` uses this `rng` to randomly select objective type
- Different seed = different random values = different objectives

### **Example Flow**

```
Encounter 1: Seed = 12345678, Objective = Kill All Enemies, Time Limit = None
Player wins...

Encounter 2: Seed = 87654321, Objective = Protect Civilian, Time Limit = 8 turns
Player wins...

Encounter 3: Seed = 11111111, Objective = Survive 5 Turns, Time Limit = None
```

### **Objective Display**

The `printObjective()` method is automatically called:
- ✅ When the initial GameWorld is created
- ✅ When encounters are regenerated (due to new GameWorld constructor)
- ✅ After spawnUnits() completes (so all entities are spawned)

Console output shows:
- Current objective type and description
- Entity-specific details (civilian health/position, building status, etc.)
- Turn count and time limit info
- Current mech status

## Configuration

You can control which objectives are possible with `EncounterConfig`:
- `allowKillAllEnemies` - Enable/disable
- `allowProtectCivilian` - Enable/disable
- `allowProtectBuilding` - Enable/disable
- `allowSurviveTurns` - Enable/disable
- `allowDestroyBuilding` - Enable/disable
- `allowKillBoss` - Enable/disable

Each encounter will randomly select from the enabled objectives.
