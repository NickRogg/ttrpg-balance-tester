package com.github.nickrogg.ai;

///////////////////////////////////////////////////////////////////////////////////
// script purpose: defines how an AI selects actions during a combatant's turn
///////////////////////////////////////////////////////////////////////////////////

import java.util.List;

import com.github.nickrogg.actions.ActionDefinition;
import com.github.nickrogg.characters.Combatant;

public interface BaseAI
{
    List<String> takeTurn(Combatant actor, List<Combatant> combatants, List<ActionDefinition> availableActions);
}
