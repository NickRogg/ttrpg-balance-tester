package com.github.nickrogg.actions.effects;

///////////////////////////////////////////////////////////////////////////////////
// script purpose: adds dice specified by an action roll modifier definition
///////////////////////////////////////////////////////////////////////////////////

import com.fasterxml.jackson.databind.JsonNode;
import com.github.nickrogg.characters.Combatant;

public class AddDiceRollModifier implements ActionRollModifier
{
    @Override
    public ActionModifiers apply(Combatant actor, ActionModifiers modifiers, EffectDefinition definition)
    {
        JsonNode parameters = definition.parameters();
        int dieSize = parameters.path("dieSize").asInt();
        int count = parameters.path("count").asInt();

        if (dieSize <= 1 || count <= 0)
        {
            throw new IllegalArgumentException("Added dice require a die size greater than one and a positive count.");
        }

        return modifiers.addDice(dieSize, count);
    }
}
