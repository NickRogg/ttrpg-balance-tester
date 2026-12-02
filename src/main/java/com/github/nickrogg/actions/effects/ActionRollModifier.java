package com.github.nickrogg.actions.effects;

///////////////////////////////////////////////////////////////////////////////////
// script purpose: defines the interface for changes applied to an action roll
///////////////////////////////////////////////////////////////////////////////////

import com.github.nickrogg.characters.Combatant;

public interface ActionRollModifier
{
    ActionModifiers apply(Combatant actor, ActionModifiers modifiers, EffectDefinition definition);
}
