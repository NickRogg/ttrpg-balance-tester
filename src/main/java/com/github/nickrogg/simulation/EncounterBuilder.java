
package com.github.nickrogg.simulation;

//////////////////////////////////////////////////////////////////////////////////////////
// script purpose: manages an entire encounter, coordinating combatant turns,
//                  initiative, AI decisions, and encounter completion
//////////////////////////////////////////////////////////////////////////////////////////

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.HashSet;
import java.util.Set;

import com.github.nickrogg.ai.CombatAI;
import com.github.nickrogg.actions.ActionDefinition;
import com.github.nickrogg.characters.Combatant;
import com.github.nickrogg.environment.Grid;
import com.github.nickrogg.environment.Position;


public class EncounterBuilder
{
    private final List<Combatant> combatants;
    private final List<ActionDefinition> availableActions;

    private final CombatAI combatAI;
    private final Grid grid;

    private final int maxRounds;

    private final List<String> combatLog;
    private final Set<Combatant> livingAtStart;

    private int currentRound;

    public EncounterBuilder(
        List<Combatant> combatants,
        List<ActionDefinition> availableActions,
        CombatAI combatAI,
        Grid grid,
        int maxRounds
    )
    {
        if (combatants == null || combatants.isEmpty())
        {
            throw new IllegalArgumentException("Encounter must contain combatants.");
        }

        if (availableActions == null)
        {
            throw new IllegalArgumentException("Available actions cannot be null.");
        }

        if (combatAI == null)
        {
            throw new IllegalArgumentException("Combat AI cannot be null.");
        }

        if (grid == null)
        {
            throw new IllegalArgumentException("Grid cannot be null.");
        }

        if (maxRounds <= 0)
        {
            throw new IllegalArgumentException("Maximum rounds must be positive.");
        }

        this.combatants = new ArrayList<>(combatants);
        this.availableActions = List.copyOf(availableActions);

        this.combatAI = combatAI;
        this.grid = grid;

        this.maxRounds = maxRounds;

        this.combatLog = new ArrayList<>();

        this.currentRound = 0;

        validateCombatants();
        livingAtStart = new HashSet<>();

        for (Combatant combatant : combatants)
        {
            if (combatant.isAlive())
            {
                livingAtStart.add(combatant);
            }
        }
    }

    private void validateCombatants()
    {
        Set<String> teams = new HashSet<>();

        for (Combatant combatant : combatants)
        {
            if (combatant == null)
            {
                throw new IllegalArgumentException("Encounter cannot contain null combatants.");
            }

            if (!combatant.isAlive())
            {
                continue;
            }

            if (combatant.getTeam() == null || combatant.getTeam().isBlank())
            {
                throw new IllegalArgumentException("Every living combatant must belong to a team.");
            }

            if (!grid.isPlaced(combatant))
            {
                throw new IllegalArgumentException("Every living combatant must be placed on the grid.");
            }

            teams.add(combatant.getTeam());
        }

        if (teams.size() < 2)
        {
            throw new IllegalArgumentException("An encounter requires at least two opposing teams.");
        }
    }

    public EncounterResult run()
    {
        // sort combatants by initiative, highest first
        List<Combatant> initiativeOrder = new ArrayList<>(combatants);

        initiativeOrder.sort(Comparator.comparingInt(Combatant::getInitiative).reversed());

        combatLog.add("~~~ ENCOUNTER START ~~~");

        logInitialPositions();

        combatLog.add("");
        combatLog.add("~~~ INITIAL BATTLEFIELD ~~~");

        logBattlefield();

        // continue until the encounter ends or the round limit is reached
        while (currentRound < maxRounds && !isEncounterOver())
        {
            currentRound++;

            combatLog.add("");
            combatLog.add("~~~ ROUND " + currentRound + " ~~~");

            // each combatant takes its turn in initiative order
            for (Combatant actor : initiativeOrder)
            {
                if (isEncounterOver())
                {
                    break;
                }

                if (!actor.isAlive())
                {
                    continue;
                }

                executeTurn(actor);
            }
        }

        String winner = determineWinner();

        combatLog.add("");
        combatLog.add("~~~ ENCOUNTER END ~~~");

        if (winner.equals("Draw"))
        {
            combatLog.add("The encounter ended in a draw.");
        }
        else
        {
            combatLog.add(winner + " wins the encounter!");
        }

        int deaths = 0;

        for (Combatant combatant : livingAtStart)
        {
            if (!combatant.isAlive())
            {
                deaths++;
            }
        }

        return new EncounterResult(
            winner,
            currentRound,
            combatAI.getTotalDamage(),
            combatAI.getTotalAttacks(),
            combatAI.getTotalHits(),
            deaths,
            combatLog,
            combatAI.getWeaponUsage()
        );
    }

    private void executeTurn(Combatant actor)
    {
        combatLog.add("");
        combatLog.add("~~~ " + actor.getName() + "'s turn ~~~");

        // restore turn resources
        actor.restoreActions();
        actor.restoreMovement();

        combatLog.add(actor.getName() + " begins their turn.");

        combatLog.add(
            "Actions: " + actor.getTurnResources().getActions()
            + " | Free actions: " + actor.getTurnResources().getFreeActions()
            + " | Move actions: " + actor.getTurnResources().getMoveActions()
            + " | Movement: " + actor.getCurrentMovement()
        );

        // allow the AI to make decisions and execute actions
        List<String> turnLog = combatAI.takeTurn(actor, combatants, availableActions);

        combatLog.addAll(turnLog);

        combatLog.add(actor.getName() + " ends their turn.");

        logCombatantPositions();

        combatLog.add("");
        combatLog.add("~~~ BATTLEFIELD AFTER " + actor.getName().toUpperCase() + "'S TURN ~~~");

        logBattlefield();
    }

    private void logBattlefield()
    {
        int width = grid.getWidth();
        int height = grid.getHeight();

        // print column numbers
        StringBuilder header = new StringBuilder("    ");

        for (int x = 0; x < width; x++)
        {
            header.append(String.format("%2d ", x));
        }

        combatLog.add(header.toString());

        // print horizontal separator
        StringBuilder separator = new StringBuilder("   +");

        for (int x = 0; x < width; x++)
        {
            separator.append("---");
        }

        combatLog.add(separator.toString());

        // print each row
        for (int y = 0; y < height; y++)
        {
            StringBuilder row = new StringBuilder();

            row.append(String.format("%2d |", y));

            for (int x = 0; x < width; x++)
            {
                Position position = new Position(x, y);

                Combatant occupant = grid.getOccupant(position);

                if (occupant == null)
                {
                    row.append(" . ");
                }
                else
                {
                    row.append(" ").append(getCombatantSymbol(occupant)).append(" ");
                }
            }

            combatLog.add(row.toString());
        }
    }

    private String getCombatantSymbol(Combatant combatant)
    {
        int index = combatants.indexOf(combatant);

        if (index < 26)
        {
            return String.valueOf((char) ('A' + index));
        }

        return "*";
    }

    private boolean isEncounterOver()
    {
        Set<String> survivingTeams = new HashSet<>();

        for (Combatant combatant : combatants)
        {
            if (combatant.isAlive())
            {
                survivingTeams.add(combatant.getTeam());
            }
        }

        return survivingTeams.size() <= 1;
    }

    private String determineWinner()
    {
        Set<String> survivingTeams = new HashSet<>();

        for (Combatant combatant : combatants)
        {
            if (combatant.isAlive())
            {
                survivingTeams.add(combatant.getTeam());
            }
        }

        if (survivingTeams.size() == 1)
        {
            return survivingTeams.iterator().next();
        }

        return "Draw";
    }

    private void logInitialPositions()
    {
        combatLog.add("Initial combatant positions:");

        logCombatantPositions();
    }

    private void logCombatantPositions()
    {
        for (Combatant combatant : combatants)
        {
            if (!combatant.isAlive())
            {
                combatLog.add(combatant.getName() + " is defeated.");
                grid.removeCombatant(combatant);

                continue;
            }

            combatLog.add(
                combatant.getName()
                + " [" + combatant.getTeam() + "]"
                + " | Position: " + grid.getPosition(combatant)
                + " | HP: " + combatant.hp + "/" + combatant.maxHp
            );
        }
    }

    public int getCurrentRound()
    {
        return currentRound;
    }

    public List<Combatant> getCombatants()
    {
        return List.copyOf(combatants);
    }

    public List<String> getCombatLog()
    {
        return List.copyOf(combatLog);
    }
}
