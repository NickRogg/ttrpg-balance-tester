package com.github.nickrogg.actions.loading;

///////////////////////////////////////////////////////////////////////////////////
// script purpose: stores a collection of loaded action definitions
///////////////////////////////////////////////////////////////////////////////////

import java.util.List;

import com.github.nickrogg.actions.ActionDefinition;


public record ActionLibrary(List<ActionDefinition> actions)
{
    public ActionLibrary
    {
        if (actions == null)
        {
            actions = List.of();
        }
        else
        {
            actions = List.copyOf(actions);
        }
    }
}