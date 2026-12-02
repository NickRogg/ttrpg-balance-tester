package com.github.nickrogg.actions.effects;

///////////////////////////////////////////////////////////////////////////////////
// script purpose: stores an effect type and its JSON parameter data
///////////////////////////////////////////////////////////////////////////////////

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;

public record EffectDefinition(String type, JsonNode parameters)
{
    public EffectDefinition
    {
        if (type == null || type.isBlank())
        {
            throw new IllegalArgumentException("Effect type cannot be null or empty.");
        }

        if (parameters == null)
        {
            parameters = JsonNodeFactory.instance.objectNode();
        }
        else
        {
            // Keep callers from mutating the stored effect parameters.
            parameters = parameters.deepCopy();
        }
    }

    @Override
    public JsonNode parameters()
    {
        return parameters.deepCopy();
    }
}
