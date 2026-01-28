import greenfoot.*;

/**
 * Coordinates the one-time tutorial flow and input gating.
 * 
 * @Author Adam Fung
 */
public class TutorialManager {
    public enum Step {
        INTRO,
        CHOOSE_SQUAD,
        DEPLOYMENT,
        OBJECTIVE,
        TURN_ORDER,
        SELECT_MECH,
        MOVEMENT,
        ATTACK,
        POST_ACTION,
        ENEMY_TURN,
        INSPECT,
        FREE_PLAY,
        REWARD,
        CUSTOMIZATION,
        COMPLETE,
        INACTIVE
    }

    private static final String PREF_TUTORIAL_COMPLETE = "TutorialCompleted";
    private static final String PREF_TUTORIAL_PENDING = "TutorialPendingCompletion";

    private final GameWorld world;
    private TutorialOverlay overlay;
    private Step step = Step.INACTIVE;
    private boolean active = false;
    private boolean tutorialObjectiveActive = false;

    public TutorialManager(GameWorld world) {
        this.world = world;
        boolean pendingCompletion = PlayerPrefs.getData(PREF_TUTORIAL_PENDING, false);
        boolean completed = PlayerPrefs.getData(PREF_TUTORIAL_COMPLETE, false);

        if (pendingCompletion) {
            active = true;
            tutorialObjectiveActive = false;
            step = Step.COMPLETE;
        } else if (!completed) {
            active = true;
            tutorialObjectiveActive = true;
            step = Step.INTRO;
        }

        if (active) {
            ensureOverlay();
            updateOverlay();
        }
    }

    public boolean isActive() {
        return active;
    }

    public boolean useTutorialObjective() {
        return active && tutorialObjectiveActive;
    }

    public Step getStep() {
        return step;
    }

    public boolean allowsSelectionScreen() {
        return !active || step == Step.CHOOSE_SQUAD;
    }

    public boolean blocksAllInput() {
        return active && (step == Step.INTRO || step == Step.OBJECTIVE || step == Step.TURN_ORDER || step == Step.COMPLETE);
    }

    public boolean allowMechSelection() {
        if (!active) return true;
        return step == Step.SELECT_MECH || step == Step.POST_ACTION || step == Step.INSPECT || step == Step.FREE_PLAY;
    }

    public boolean allowMovementAction() {
        if (!active) return true;
        return step == Step.MOVEMENT || step == Step.POST_ACTION || step == Step.FREE_PLAY;
    }

    public boolean allowAttackAction() {
        if (!active) return true;
        return step == Step.ATTACK || step == Step.POST_ACTION || step == Step.FREE_PLAY;
    }

    public boolean allowModeToggle() {
        if (!active) return true;
        return step == Step.POST_ACTION || step == Step.FREE_PLAY;
    }

    public boolean allowEndTurn() {
        if (!active) return true;
        return step == Step.POST_ACTION || step == Step.FREE_PLAY;
    }

    public ModeToggleButton.Mode getForcedMode() {
        if (!active) return null;
        if (step == Step.MOVEMENT) return ModeToggleButton.Mode.MOVEMENT;
        if (step == Step.ATTACK) return ModeToggleButton.Mode.ATTACK;
        return null;
    }
    
    public String getRewardMessage() {
        if (step == Step.REWARD) {
            return "You\u2019ll earn upgrades after each victory. Choose upgrades that match your strategy.";
        }
        return null;
    }

    public String getCustomizationMessage() {
        if (step == Step.CUSTOMIZATION || step == Step.REWARD) {
            return "Upgrades improve your mechs stats. You can edit your mechs upgrades between stages to refine your build.";
        }
        return null;
    }

    public void handleBlockingClick() {
        if (!blocksAllInput()) {
            return;
        }
        if (Greenfoot.mouseClicked(null)) {
            if (step == Step.INTRO) {
                setStep(Step.CHOOSE_SQUAD);
            } else if (step == Step.OBJECTIVE) {
                setStep(Step.TURN_ORDER);
            } else if (step == Step.TURN_ORDER) {
                setStep(Step.SELECT_MECH);
            } else if (step == Step.COMPLETE) {
                completeTutorial();
            }
        }
    }

    public void onSelectionComplete() {
        if (step == Step.CHOOSE_SQUAD) {
            setStep(Step.DEPLOYMENT);
        }
    }

    public void onDeploymentComplete() {
        if (step == Step.DEPLOYMENT) {
            setStep(Step.OBJECTIVE);
        }
    }

    public void onMechSelected() {
        if (step == Step.SELECT_MECH) {
            setStep(Step.MOVEMENT);
        }
    }

    public void onMovementCompleted() {
        if (step == Step.MOVEMENT) {
            setStep(Step.ATTACK);
        }
    }

    public void onAttackCompleted() {
        if (step == Step.ATTACK) {
            setStep(Step.POST_ACTION);
        }
    }

    public void onEnemyTurnStart() {
        if (step == Step.POST_ACTION || step == Step.FREE_PLAY) {
            setStep(Step.ENEMY_TURN);
        }
    }

    public void onPlayerTurnStart() {
        if (step == Step.ENEMY_TURN) {
            setStep(Step.INSPECT);
        }
    }

    public void onInfoInspected() {
        if (step == Step.INSPECT) {
            setStep(Step.FREE_PLAY);
        }
    }

    public void onRewardScreenShown() {
        if (step == Step.FREE_PLAY) {
            setStep(Step.REWARD);
        }
    }

    public void onUpgradeScreenShown() {
        if (step == Step.REWARD || step == Step.FREE_PLAY) {
            setStep(Step.CUSTOMIZATION);
        }
    }

    public void markPendingCompletion() {
        if (!active || !tutorialObjectiveActive) {
            return;
        }
        PlayerPrefs.setData(PREF_TUTORIAL_PENDING, true);
    }

    private void completeTutorial() {
        PlayerPrefs.setData(PREF_TUTORIAL_PENDING, false);
        PlayerPrefs.setData(PREF_TUTORIAL_COMPLETE, true);
        active = false;
        step = Step.INACTIVE;
        removeOverlay();
    }

    private void setStep(Step nextStep) {
        if (!active) {
            return;
        }
        step = nextStep;
        updateOverlay();
        ModeToggleButton.Mode forced = getForcedMode();
        if (forced != null) {
            if (forced == ModeToggleButton.Mode.MOVEMENT) {
                world.setModeToMovement();
            } else {
                world.setModeToAttack();
            }
        }
    }

    private void ensureOverlay() {
        if (overlay == null) {
            overlay = new TutorialOverlay();
            world.addObject(overlay, world.getWidth() / 2, world.getHeight() / 2);
        }
    }

    private void removeOverlay() {
        if (overlay != null && overlay.getWorld() != null) {
            overlay.getWorld().removeObject(overlay);
        }
        overlay = null;
    }

    private void updateOverlay() {
        if (!active) {
            removeOverlay();
            return;
        }

        String message = null;
        boolean showContinue = false;

        switch (step) {
            case INTRO:
                message = "Commander, your squad is dropping into a procedurally generated combat zone. Each stage is unique, and the objectives change every run. You\u2019ll need smart positioning, careful timing, and decisive strikes to survive!\n\nPress Start to begin your mission.";
                showContinue = true;
                break;
            case DEPLOYMENT:
                message = "Before the battle begins, place your mechs in the deployment zone. Good positioning wins fights before they start.";
                break;
            case OBJECTIVE:
                message = "Take a look at the top right corner. Every stage has a mission objective. Make sure to check the objective panel to stay on track.";
                showContinue = true;
                break;
            case TURN_ORDER:
                message = "Combat takes place on a tactical grid. You take your turn first, then enemies respond. Plan your turn carefully\u2014every action matters.";
                showContinue = true;
                break;
            case SELECT_MECH:
                message = "Click a mech you want to reposition and/or attack with.";
                break;
            case MOVEMENT:
                message = "Movement mode lets you reposition your unit. Hover tiles to preview movement paths and costs. Some tiles can slow or damage you.";
                break;
            case ATTACK:
                message = "Switch to attack mode to engage enemies. Each mech has a range and damage value. Use the preview arrow to line up your shot.";
                break;
            case POST_ACTION:
                message = "After you complete both the movement and attack phase of a mech you can either click on another mech to use their actions or you can end all turns by pressing the button in the button right corner!";
                break;
            case ENEMY_TURN:
                message = "After your turn, enemies move and attack. Watch their positions and anticipate their next action.";
                break;
            case INSPECT:
                message = "If you\u2019re curious about something then simply click on that object and take a look at their stats on the left side of your screen";
                break;
            case COMPLETE:
                message = "Congrats! you\u2019ve finished the tutorial! Now conquer this planet!";
                showContinue = true;
                break;
            default:
                break;
        }

        if (message == null) {
            removeOverlay();
            return;
        }

        ensureOverlay();
        overlay.setMessage(message, showContinue);
        overlay.setLocation(world.getWidth() / 2, world.getHeight() / 2);
    }
}
