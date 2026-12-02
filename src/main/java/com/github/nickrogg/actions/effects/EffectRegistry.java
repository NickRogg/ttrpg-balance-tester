package com.github.nickrogg.actions.effects;

///////////////////////////////////////////////////////////////////////////////////
// script purpose: registers and retrieves action effect handlers by type
///////////////////////////////////////////////////////////////////////////////////

import java.util.HashMap;
import java.util.Map;

public class EffectRegistry
{
    private final Map<String, ActionEffectDefinition> handlers = new HashMap<>();

    public EffectRegistry()
    {

    }

    public void register(String type, ActionEffectDefinition handler)
    {
        if (type == null || type.isBlank() || handler == null)
        {
            throw new IllegalArgumentException("Invalid effect registration.");
        }

        if (handlers.putIfAbsent(type.toLowerCase(), handler) != null)
        {
            throw new IllegalArgumentException("Effect already registered: " + type);
        }
    }

    public ActionEffectDefinition getHandler(String type)
    {
        ActionEffectDefinition handler = handlers.get(type.toLowerCase());

        if (handler == null)
        {
            throw new IllegalArgumentException("Unknown effect type: " + type);
        }

        return handler;
    }
}