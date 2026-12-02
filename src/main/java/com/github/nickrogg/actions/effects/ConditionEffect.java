package com.github.nickrogg.actions.effects;

/////////////////////////////////////////////////////////////////////////////////////
// script purpose: adds or removes condition state from action targets, including
//                  the linked Grappled and Prone states implied by Pinned
/////////////////////////////////////////////////////////////////////////////////////

import java.util.Locale;

import com.fasterxml.jackson.databind.JsonNode;
import com.github.nickrogg.actions.ActionContext;
import com.github.nickrogg.characters.Combatant;
import com.github.nickrogg.characters.Combatant.Condition;
import com.github.nickrogg.combat.ActionResult;

public class ConditionEffect implements ActionEffectDefinition
{
    @Override
    public void apply(ActionContext context, EffectDefinition definition)
    {
        // Read condition behavior from the effect data so actions can reuse this implementation.
        JsonNode parameters = definition.parameters();
        String conditionName = parameters.path("condition").asText();

        if (conditionName.isBlank())
        {
            throw new IllegalArgumentException("Condition effect must name a condition.");
        }

        Condition condition = Condition.valueOf(conditionName.toUpperCase(Locale.ROOT));
        // ADD is the default; REMOVE subtracts stacks or clears them all when removeAll is true.
        String operation = parameters.path("operation").asText("ADD").toUpperCase(Locale.ROOT);

        if (!operation.equals("ADD") && !operation.equals("REMOVE"))
        {
            throw new IllegalArgumentException("Condition operation must be ADD or REMOVE.");
        }

        int stacks = parameters.path("stacks").asInt(1);
        int dc = parameters.path("dc").asInt(0);
        int power = parameters.path("power").asInt(0);
        boolean removeAll = parameters.path("removeAll").asBoolean(false);
        // These flags limit application to targets whose roll reached the required result.
        boolean onHitOnly = parameters.path("onHitOnly").asBoolean(false);
        boolean onCriticalHitOnly = parameters.path("onCriticalHitOnly").asBoolean(false);

        if (stacks <= 0 || dc < 0 || power < 0)
        {
            throw new IllegalArgumentException("Condition effect values cannot be negative or zero stacks.");
        }

        if (condition == Condition.POISON)
        {
            // These are the Basic Poison values when no level-specific values are supplied.
            if (dc == 0)
            {
                dc = 1;
            }

            if (power == 0)
            {
                power = 2;
            }
        }

        for (Combatant target : context.targets())
        {
            // A condition effect can be restricted to targets that were hit or critically hit.
            ActionResult.TargetResult targetResult = findTargetResult(context, target);

            if (onHitOnly && (targetResult == null || !targetResult.hit()))
            {
                continue;
            }

            if (onCriticalHitOnly
                && (targetResult == null || targetResult.degree() != ActionResult.Degree.CRITICAL_SUCCESS))
            {
                continue;
            }

            if (operation.equals("ADD"))
            {
                addCondition(context.actor(), target, condition, stacks, dc, power);
            }
            else
            {
                removeCondition(target, condition, stacks, removeAll);
            }
        }
    }

    // Effects need the target's roll result to evaluate their optional hit filters.
    private static ActionResult.TargetResult findTargetResult(ActionContext context, Combatant target)
    {
        if (context.rollResult() == null)
        {
            return null;
        }

        return context.rollResult().targets().stream()
            .filter(result -> result.target() == target)
            .findFirst()
            .orElse(null);
    }

    // Apply ordinary conditions directly; Pinned and Grappled also update their related states.
    private static void addCondition(
        Combatant source,
        Combatant target,
        Condition condition,
        int stacks,
        int dc,
        int power
    )
    {
        if (condition == Condition.PINNED)
        {
            // Pinned also applies Grappled and Prone; removing Pinned later leaves Prone in place.
            target.addCondition(condition, stacks, source, dc, power);
            setGrappled(source, target);
            target.addCondition(Condition.PRONE, 1, source, 0, 0);
        }
        else if (condition == Condition.GRAPPLED)
        {
            setGrappled(source, target);
        }
        else
        {
            target.addCondition(condition, stacks, source, dc, power);
        }
    }

    // Track the grappler on both creatures, and clear the previous link if the source changes.
    private static void setGrappled(Combatant source, Combatant target)
    {
        Combatant previousSource = target.getConditionSource(Condition.GRAPPLED);

        if (previousSource != source)
        {
            if (previousSource != null)
            {
                previousSource.removeCondition(Condition.GRAPPLING, 1);
            }

            source.addCondition(Condition.GRAPPLING, 1, target, 0, 0);
        }

        target.addCondition(Condition.GRAPPLED, 1, source, 0, 0);
    }

    // Remove linked grapple states together while preserving Prone after a Pin ends.
    private static void removeCondition(Combatant target, Condition condition, int stacks, boolean removeAll)
    {
        if (condition == Condition.PINNED || condition == Condition.GRAPPLED)
        {
            // Escaping either state also ends Grappled and Pinned, but not Prone.
            Combatant source = target.getConditionSource(condition);

            if (source == null)
            {
                source = target.getConditionSource(Condition.PINNED);
            }

            target.clearCondition(Condition.PINNED);
            target.clearCondition(Condition.GRAPPLED);

            if (source != null)
            {
                source.removeCondition(Condition.GRAPPLING, 1);
            }

            return;
        }

        if (removeAll)
        {
            target.clearCondition(condition);
        }
        else
        {
            target.removeCondition(condition, stacks);
        }
    }
}
