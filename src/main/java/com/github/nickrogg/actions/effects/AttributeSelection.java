package com.github.nickrogg.actions.effects;

///////////////////////////////////////////////////////////////////////////////////
// script purpose: selects one attribute from a configured list for an action
///////////////////////////////////////////////////////////////////////////////////

import java.util.Locale;

import com.fasterxml.jackson.databind.JsonNode;
import com.github.nickrogg.characters.Attribute;
import com.github.nickrogg.characters.Combatant;

public final class AttributeSelection
{
    private AttributeSelection()
    {
    }

    public static Attribute select(
        JsonNode parameters,
        Combatant actor,
        String singleAttributeField,
        String attributesField,
        String selectionField
    )
    {
        if (parameters.hasNonNull(singleAttributeField))
        {
            return parseAttribute(parameters.get(singleAttributeField).asText());
        }

        JsonNode attributes = parameters.get(attributesField);

        if (attributes == null || attributes.isNull())
        {
            return null;
        }

        if (!attributes.isArray() || attributes.isEmpty())
        {
            throw new IllegalArgumentException("Attribute choices must be a non-empty array.");
        }

        String selection = parameters.path(selectionField).asText("FIRST");

        if (selection.equalsIgnoreCase("FIRST"))
        {
            return parseAttribute(attributes.get(0).asText());
        }

        if (!selection.equalsIgnoreCase("HIGHEST_MODIFIER"))
        {
            throw new IllegalArgumentException("Unknown attribute selection: " + selection);
        }

        Attribute selectedAttribute = null;
        int highestModifier = Integer.MIN_VALUE;

        // Keep the first attribute when multiple choices have the same modifier.
        for (JsonNode attributeNode : attributes)
        {
            Attribute attribute = parseAttribute(attributeNode.asText());
            int modifier = actor.getModifier(attribute);

            if (modifier > highestModifier)
            {
                selectedAttribute = attribute;
                highestModifier = modifier;
            }
        }

        return selectedAttribute;
    }

    private static Attribute parseAttribute(String name)
    {
        return Attribute.valueOf(name.toUpperCase(Locale.ROOT));
    }
}
