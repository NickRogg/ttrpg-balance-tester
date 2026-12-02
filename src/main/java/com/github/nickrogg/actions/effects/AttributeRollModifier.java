package com.github.nickrogg.actions.effects;

///////////////////////////////////////////////////////////////////////////////////
// script purpose: adds a combatant's selected attribute modifier to an action roll
///////////////////////////////////////////////////////////////////////////////////

import com.fasterxml.jackson.databind.JsonNode;
import com.github.nickrogg.characters.Attribute;
import com.github.nickrogg.characters.Combatant;

public class AttributeRollModifier implements ActionRollModifier
{
    @Override
    public ActionModifiers apply(Combatant actor, ActionModifiers modifiers, EffectDefinition definition)
    {
        JsonNode parameters = definition.parameters();
        // Resolve a single attribute or a configured choice from the effect data.
        Attribute attribute = AttributeSelection.select(
            parameters,
            actor,
            "attribute",
            "attributes",
            "selection"
        );

        if (attribute == null)
        {
            throw new IllegalArgumentException("Attribute roll modifier requires an attribute.");
        }

        int modifier = actor.getModifier(attribute);
        return modifiers.addAttributeModifier(modifier);
    }
}
