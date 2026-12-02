package com.github.nickrogg.combat;

//////////////////////////////////////////////////////////////////////////////////////////
// script purpose: manages combat mechanics and ability execution,
//                  coordinating attacks, rolls, and interactions between combatants
//////////////////////////////////////////////////////////////////////////////////////////

import java.util.ArrayList;
import java.util.List;

import com.github.nickrogg.actions.ActionDefinition;
import com.github.nickrogg.characters.Combatant;
import com.github.nickrogg.dice.DiceRoller;
import com.github.nickrogg.dice.RollContext;
import com.github.nickrogg.dice.DiceRoller.DiceResult;

public class CombatEngine
{
    private final DiceRoller diceRoller;

    public CombatEngine()
    {
        diceRoller = new DiceRoller();
    }

    public CombatEngine(long seed)
    {
        diceRoller = new DiceRoller(seed);
    }

    public ActionResult rollAttack(Combatant actor, List<Combatant> targets, ActionDefinition action)
    {
        if (action == null)
        {
            throw new IllegalArgumentException("Action cannot be null.");
        }

        return rollAttack(actor, targets, action, action.roll());
    }

    public ActionResult rollAttack(
        Combatant actor,
        List<Combatant> targets,
        ActionDefinition action,
        RollContext rollContext
    )
    {
        if (actor == null || !actor.isAlive())
        {
            return new ActionResult(List.of());
        }

        if (action == null || rollContext == null)
        {
            throw new IllegalArgumentException(
                "Action must have a roll definition."
            );
        }

        if (targets == null)
        {
            targets = List.of();
        }

        List<ActionResult.TargetResult> results =
            new ArrayList<>();

        for (Combatant target : targets)
        {
            if (target == null || !target.isAlive())
            {
                continue;
            }

            DiceResult diceResult = diceRoller.roll(
                rollContext.dicePool(),
                rollContext.advantage(),
                rollContext.disadvantage(),
                rollContext.automaticMaxes()
            );

            List<int[]> rolls = diceResult.rolls();

            int successes = (int) rolls.stream().filter(roll -> roll[0] == roll[1]).count();

            int requiredSuccesses = target.getArmorClass();

            ActionResult.Degree degree = ActionResult.degreeFor(successes, requiredSuccesses);

            results.add(
                new ActionResult.TargetResult(
                    target,
                    diceResult.rollsBefore(),
                    rolls,
                    successes,
                    requiredSuccesses,
                    degree
                )
            );
        }

        return new ActionResult(results);
    }
}