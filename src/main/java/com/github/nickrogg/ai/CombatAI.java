
package com.github.nickrogg.ai;

/////////////////////////////////////////////////////////////////////////////////////
// script purpose: provides a basic combat AI that moves toward the nearest enemy
//                  and attacks whenever a valid attack action is available
/////////////////////////////////////////////////////////////////////////////////////

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import com.github.nickrogg.actions.ActionDefinition;
import com.github.nickrogg.actions.ActionExe;
import com.github.nickrogg.actions.ActionType;
import com.github.nickrogg.characters.Combatant;
import com.github.nickrogg.characters.Combatant.Condition;
import com.github.nickrogg.combat.ActionResult;
import com.github.nickrogg.environment.Grid;
import com.github.nickrogg.environment.Position;
import com.github.nickrogg.simulation.EncounterResult;


public class CombatAI implements BaseAI
{
    private static final int MOVEMENT_COST = 5;

    private final Grid grid;
    private final ActionExe actionExe;
    private final Random random;

    private long totalDamage;
    private int totalAttacks;
    private int totalHits;
    private final Map<String, EncounterResult.WeaponUsage> weaponUsage = new HashMap<>();

    public CombatAI(Grid grid, ActionExe actionExe)
    {
        this(grid, actionExe, new Random());
    }

    public CombatAI(Grid grid, ActionExe actionExe, long seed)
    {
        this(grid, actionExe, new Random(seed));
    }

    private CombatAI(Grid grid, ActionExe actionExe, Random random)
    {
        if (grid == null)
        {
            throw new IllegalArgumentException("Grid cannot be null.");
        }

        if (actionExe == null)
        {
            throw new IllegalArgumentException("Action executor cannot be null.");
        }

        this.grid = grid;
        this.actionExe = actionExe;
        this.random = random;
    }

    @Override
    public List<String> takeTurn(Combatant actor, List<Combatant> combatants, List<ActionDefinition> availableActions)
    {
        List<String> turnLog = new ArrayList<>();

        if (actor == null || !actor.isAlive())
        {
            return List.copyOf(turnLog);
        }

        if (combatants == null || availableActions == null)
        {
            return List.copyOf(turnLog);
        }

        // continue making decisions until no useful action is possible
        while (actor.isAlive())
        {
            Combatant target = findNearestEnemy(actor, combatants);

            if (target == null)
            {
                break;
            }

            if (actor.hasCondition(Condition.PRONE)
                && !actor.hasCondition(Condition.PINNED))
            {
                ActionDefinition stand = findAvailableStand(actor, availableActions);

                if (stand != null)
                {
                    actionExe.execute(actor, List.of(actor), stand);
                    turnLog.add(actor.getName() + " stands up from Prone.");
                    turnLog.add(getResourceLog(actor));

                    continue;
                }
            }

            ActionDefinition attack = findAvailableAttack(actor, target, availableActions);

            // attack if a valid attack is available
            if (attack != null)
            {
                executeAttack(actor, target, attack, turnLog);

                continue;
            }

            // determine whether the actor has an affordable attack
            if (!hasAffordableAttack(actor, availableActions))
            {
                break;
            }

            // move toward the nearest enemy if necessary
            if (!grid.isWithinRange(actor, target, getMaximumAttackRange(actor, availableActions)))
            {
                boolean moved = moveTowardTarget(actor, target);

                if (moved)
                {
                    turnLog.add(actor.getName() + " moves toward " + target.getName() + ".");

                    continue;
                }
            }

            break;
        }

        return List.copyOf(turnLog);
    }

    private ActionDefinition findAvailableStand(Combatant actor, List<ActionDefinition> availableActions)
    {
        for (ActionDefinition action : availableActions)
        {
            if (!action.tags().contains("stand"))
            {
                continue;
            }

            if (actionExe.canExecute(actor, List.of(actor), action))
            {
                return action;
            }
        }

        return null;
    }

    private String getResourceLog(Combatant actor)
    {
        return "Remaining resources: Actions: "
            + actor.getTurnResources().getActions()
            + " | Free actions: "
            + actor.getTurnResources().getFreeActions()
            + " | Movement: "
            + actor.getCurrentMovement();
    }

    private void executeAttack(Combatant actor, Combatant target, ActionDefinition attack, List<String> turnLog)
    {
        int previousHp = target.hp;

        ActionResult result = actionExe.execute(actor, List.of(target), attack);
        totalAttacks += result.targets().size();
        totalHits += result.getTotalHits();

        turnLog.add("");
        turnLog.add(actor.getName() + " uses " + attack.name() + " against " + target.getName() + ".");

        turnLog.add(getResourceLog(actor));

        // record the dice results for each target
        for (ActionResult.TargetResult targetResult : result.targets())
        {
            turnLog.add(
                "  Dice before advantage/disadvantage: "
                + formatRolls(targetResult.rollsBefore())
            );

            turnLog.add(
                "  Dice after advantage/disadvantage: "
                + formatRolls(targetResult.rolls())
            );

            turnLog.add(
                "  Successes: " + targetResult.successes()
                + " | Required: " + targetResult.requiredSuccesses()
            );

            if (targetResult.hit())
            {
                turnLog.add("  Result: HIT");
            }
            else
            {
                turnLog.add("  Result: MISS");
            }
        }

        int damageDealt = previousHp - target.hp;

        if (damageDealt < 0)
        {
            damageDealt = 0;
        }

        totalDamage += damageDealt;
        recordWeaponUsage(
            attack,
            result.targets().size(),
            result.getTotalHits(),
            damageDealt
        );

        turnLog.add("  Damage dealt: " + damageDealt);

        turnLog.add(
            "  " + target.getName() + " HP: "
            + target.hp + "/" + target.maxHp
        );
    }

    private void recordWeaponUsage(ActionDefinition attack, int attackCount, int hitCount, long effectiveDamage)
    {
        EncounterResult.WeaponUsage added = new EncounterResult.WeaponUsage(
            attack.name(),
            attackCount,
            hitCount,
            effectiveDamage
        );
        weaponUsage.merge(attack.id(), added, (current, next) ->
        {
            if (!current.name().equals(next.name()))
            {
                throw new IllegalStateException("A weapon ID cannot have multiple display names.");
            }

            return new EncounterResult.WeaponUsage(
                current.name(),
                current.attacks() + next.attacks(),
                current.hits() + next.hits(),
                current.effectiveDamage() + next.effectiveDamage()
            );
        });
    }

    private String formatRolls(List<int[]> rolls)
    {
        if (rolls == null || rolls.isEmpty())
        {
            return "None";
        }

        StringBuilder formattedRolls = new StringBuilder();

        formattedRolls.append("[");

        for (int i = 0; i < rolls.size(); i++)
        {
            int[] roll = rolls.get(i);

            if (i > 0)
            {
                formattedRolls.append(", ");
            }

            formattedRolls.append(roll[0]);
            formattedRolls.append("/");
            formattedRolls.append(roll[1]);
        }

        formattedRolls.append("]");

        return formattedRolls.toString();
    }

    private Combatant findNearestEnemy(Combatant actor, List<Combatant> combatants)
    {
        Combatant nearestEnemy = null;
        int nearestDistance = Integer.MAX_VALUE;

        if (actor.getTeam() == null)
        {
            return null;
        }

        for (Combatant combatant : combatants)
        {
            if (combatant == null || combatant == actor || !combatant.isAlive())
            {
                continue;
            }

            if (actor.getTeam().equals(combatant.getTeam()))
            {
                continue;
            }

            if (!grid.isPlaced(combatant))
            {
                continue;
            }

            int distance = grid.getDistance(actor, combatant);

            if (distance < nearestDistance)
            {
                nearestDistance = distance;
                nearestEnemy = combatant;
            }
        }

        return nearestEnemy;
    }

    private ActionDefinition findAvailableAttack(
        Combatant actor, Combatant target, List<ActionDefinition> availableActions
    )
    {
        List<ActionDefinition> validAttacks = new ArrayList<>();

        for (ActionDefinition action : availableActions)
        {
            if (action.type() != ActionType.ATTACK)
            {
                continue;
            }

            if (!action.isAvailableTo(actor))
            {
                continue;
            }

            if (!grid.isWithinRange(actor, target, action.getRangeFor(actor)))
            {
                continue;
            }

            if (!actionExe.canExecute(actor, List.of(target), action))
            {
                continue;
            }

            validAttacks.add(action);
        }

        if (validAttacks.isEmpty())
        {
            return null;
        }

        return validAttacks.get(random.nextInt(validAttacks.size()));
    }

    private boolean hasAffordableAttack(Combatant actor, List<ActionDefinition> availableActions)
    {
        for (ActionDefinition action : availableActions)
        {
            if (action.type() != ActionType.ATTACK)
            {
                continue;
            }

            if (!action.isAvailableTo(actor))
            {
                continue;
            }

            if (actor.canAffordAbilityCost(action.cost()))
            {
                return true;
            }
        }

        return false;
    }

    private int getMaximumAttackRange(Combatant actor, List<ActionDefinition> availableActions)
    {
        int maximumRange = 0;

        for (ActionDefinition action : availableActions)
        {
            if (action.type() != ActionType.ATTACK)
            {
                continue;
            }

            if (!action.isAvailableTo(actor))
            {
                continue;
            }

            int actionRange = action.getRangeFor(actor);

            if (actionRange > maximumRange)
            {
                maximumRange = actionRange;
            }
        }

        return maximumRange;
    }

    private boolean moveTowardTarget(Combatant actor, Combatant target)
    {
        if (actor.getCurrentMovement() < MOVEMENT_COST)
        {
            if (!actor.startMoveAction())
            {
                return false;
            }
        }

        Position currentPosition = grid.getPosition(actor);
        Position targetPosition = grid.getPosition(target);

        if (currentPosition == null || targetPosition == null)
        {
            return false;
        }

        Position bestPosition = null;
        int bestDistance = grid.getDistance(actor, target);

        // examine all eight neighboring squares
        for (int x = -1; x <= 1; x++)
        {
            for (int y = -1; y <= 1; y++)
            {
                if (x == 0 && y == 0)
                {
                    continue;
                }

                Position candidate = currentPosition.translate(x, y);

                if (!grid.canMoveCombatant(actor, candidate))
                {
                    continue;
                }

                int distance = calculateDistanceToTarget(actor, candidate, target);

                if (distance < bestDistance)
                {
                    bestDistance = distance;
                    bestPosition = candidate;
                }
            }
        }

        if (bestPosition == null)
        {
            return false;
        }

        if (!grid.moveCombatant(actor, bestPosition))
        {
            return false;
        }

        actor.modifyCurrentMovement(-MOVEMENT_COST);

        return true;
    }

    private int calculateDistanceToTarget(Combatant actor, Position candidate, Combatant target)
    {
        Position targetPosition = grid.getPosition(target);

        if (targetPosition == null)
        {
            return Integer.MAX_VALUE;
        }

        int actorWidth = actor.getSize().getWidthInSquares();
        int actorHeight = actor.getSize().getHeightInSquares();

        int targetWidth = target.getSize().getWidthInSquares();
        int targetHeight = target.getSize().getHeightInSquares();

        int dx = Math.max(0, Math.max(
            candidate.x() - (targetPosition.x() + targetWidth - 1),
            targetPosition.x() - (candidate.x() + actorWidth - 1)
        ));

        int dy = Math.max(0, Math.max(
            candidate.y() - (targetPosition.y() + targetHeight - 1),
            targetPosition.y() - (candidate.y() + actorHeight - 1)
        ));

        return Math.max(dx, dy) * MOVEMENT_COST;
    }

    public long getTotalDamage()
    {
        return totalDamage;
    }

    public int getTotalAttacks()
    {
        return totalAttacks;
    }

    public int getTotalHits()
    {
        return totalHits;
    }

    public Map<String, EncounterResult.WeaponUsage> getWeaponUsage()
    {
        return Map.copyOf(weaponUsage);
    }
}
