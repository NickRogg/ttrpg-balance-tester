package com.github.nickrogg.actions.loading;

///////////////////////////////////////////////////////////////////////////////////
// script purpose: indexes action definitions by their unique IDs
///////////////////////////////////////////////////////////////////////////////////

import java.util.HashMap;
import java.util.Map;

import com.github.nickrogg.actions.ActionDefinition;

public class ActionRepository
{
    private final Map<String, ActionDefinition> actions = new HashMap<>();

    public void register(ActionDefinition definition)
    {
        if (definition == null)
        {
            throw new IllegalArgumentException("Action cannot be null.");
        }

        if (actions.putIfAbsent(definition.id(), definition) != null)
        {
            throw new IllegalArgumentException("Duplicate action ID: " + definition.id());
        }
    }

    public ActionDefinition get(String id)
    {
        ActionDefinition definition = actions.get(id);

        if (definition == null)
        {
            throw new IllegalArgumentException("Unknown action: " + id);
        }

        return definition;
    }

    public boolean contains(String id)
    {
        return actions.containsKey(id);
    }

    public Map<String, ActionDefinition> getAll()
    {
        return Map.copyOf(actions);
    }
}