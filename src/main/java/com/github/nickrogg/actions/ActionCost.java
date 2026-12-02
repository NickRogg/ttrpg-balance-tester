package com.github.nickrogg.actions;

///////////////////////////////////////////////////////////////////////////////
// script purpose: defines the resource costs required to use an ability,
//                  including actions, free actions, and innate mana
///////////////////////////////////////////////////////////////////////////////

public record ActionCost(int actions, int freeActions, int innateMana)
{
    public ActionCost
    {

    }

    public static ActionCost free()
    {
        return new ActionCost(0, 0, 0);
    }
}
