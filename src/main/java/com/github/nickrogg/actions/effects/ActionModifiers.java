package com.github.nickrogg.actions.effects;

///////////////////////////////////////////////////////////////////////////////////
// script purpose: collects roll and damage modifiers and applies them to a roll
///////////////////////////////////////////////////////////////////////////////////

import java.util.HashMap;
import java.util.Map;

import com.github.nickrogg.dice.RollContext;

public record ActionModifiers(
    Map<Integer, Integer> additionalDice,
    int advantage,
    int disadvantage,
    int damageModifier,
    boolean ignoresDisadvantage
)
{
    public ActionModifiers
    {
        if (additionalDice == null)
        {
            additionalDice = Map.of();
        }
        else
        {
            additionalDice = Map.copyOf(additionalDice);
        }

        if (advantage < 0 || disadvantage < 0)
        {
            throw new IllegalArgumentException("Action modifiers cannot be negative.");
        }
    }

    public static ActionModifiers empty()
    {
        return new ActionModifiers(Map.of(), 0, 0, 0, false);
    }

    public ActionModifiers addDice(int dieSize, int count)
    {
        Map<Integer, Integer> dice = new HashMap<>(additionalDice);
        dice.put(dieSize, dice.getOrDefault(dieSize, 0) + count);

        return new ActionModifiers(
            dice,
            advantage,
            disadvantage,
            damageModifier,
            ignoresDisadvantage
        );
    }

    public ActionModifiers addAttributeModifier(int modifier)
    {
        // Positive modifiers add advantage; negative modifiers add disadvantage.
        int additionalAdvantage = advantage;
        int additionalDisadvantage = disadvantage;

        if (modifier > 0)
        {
            additionalAdvantage += modifier;
        }
        else if (modifier < 0)
        {
            additionalDisadvantage -= modifier;
        }

        return new ActionModifiers(
            additionalDice,
            additionalAdvantage,
            additionalDisadvantage,
            damageModifier + modifier,
            ignoresDisadvantage
        );
    }

    public ActionModifiers ignoreDisadvantage()
    {
        return new ActionModifiers(
            additionalDice,
            advantage,
            disadvantage,
            damageModifier,
            true
        );
    }

    public RollContext applyTo(RollContext rollContext)
    {
        Map<Integer, Integer> dicePool = new HashMap<>(rollContext.dicePool());

        for (Map.Entry<Integer, Integer> die : additionalDice.entrySet())
        {
            dicePool.put(die.getKey(), dicePool.getOrDefault(die.getKey(), 0) + die.getValue());
        }

        int totalDisadvantage = disadvantage;

        if (!ignoresDisadvantage)
        {
            totalDisadvantage += rollContext.disadvantage();
        }

        return new RollContext(
            dicePool,
            rollContext.advantage() + advantage,
            totalDisadvantage,
            rollContext.automaticMaxes(),
            rollContext.scalingStat()
        );
    }
}
