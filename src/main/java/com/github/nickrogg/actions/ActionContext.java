package com.github.nickrogg.actions;

///////////////////////////////////////////////////////////////////////////////////
// script purpose: provides ability effects with access to the actor, target,
//                  ability being used, and the result of its roll
///////////////////////////////////////////////////////////////////////////////////

import java.util.List;
import com.github.nickrogg.characters.Combatant;
import com.github.nickrogg.combat.ActionResult;


public record ActionContext(
    Combatant actor,
    List<Combatant> targets,
    ActionDefinition definition,
    ActionResult rollResult,
    int keywordDamageModifier
)
{
    public ActionContext
    {
        if (actor == null)
        {
            throw new IllegalArgumentException("Actor cannot be null.");
        }

        if (definition == null)
        {
            throw new IllegalArgumentException("Action definition cannot be null.");
        }

        if (targets == null)
        {
            targets = List.of();
        }
        else
        {
            targets = List.copyOf(targets);
        }
    }
}