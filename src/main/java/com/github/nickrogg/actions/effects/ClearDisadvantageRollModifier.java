package com.github.nickrogg.actions.effects;

///////////////////////////////////////////////////////////////////////////////////
// script purpose: removes disadvantage from the action roll modifiers
///////////////////////////////////////////////////////////////////////////////////

import com.github.nickrogg.characters.Combatant;

public class ClearDisadvantageRollModifier implements ActionRollModifier
{
    @Override
    public ActionModifiers apply(Combatant actor, ActionModifiers modifiers, EffectDefinition definition)
    {
        return modifiers.ignoreDisadvantage();
    }
}
