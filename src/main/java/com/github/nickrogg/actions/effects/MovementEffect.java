package com.github.nickrogg.actions.effects;

/////////////////////////////////////////////////////////////////////////////////////
// script purpose: handles movement effects, relocating the actor to a specified
//                  destination on the battlefield grid
/////////////////////////////////////////////////////////////////////////////////////

import com.fasterxml.jackson.databind.JsonNode;
import com.github.nickrogg.actions.ActionContext;
import com.github.nickrogg.environment.Grid;
import com.github.nickrogg.environment.Position;


public class MovementEffect implements ActionEffectDefinition
{
    private final Grid grid;

    public MovementEffect(Grid grid)
    {
        if (grid == null)
        {
            throw new IllegalArgumentException("Grid cannot be null.");
        }

        this.grid = grid;
    }

    @Override
    public void apply(ActionContext context, EffectDefinition definition)
    {
        JsonNode parameters = definition.parameters();

        int x = parameters.path("x").asInt(-1);
        int y = parameters.path("y").asInt(-1);

        if (x < 0 || y < 0)
        {
            throw new IllegalArgumentException("Movement destination is invalid.");
        }

        Position destination = new Position(x, y);

        boolean moved = grid.moveCombatant(context.actor(), destination);

        if (!moved)
        {
            throw new IllegalStateException("Combatant could not move to the specified destination.");
        }
    }
}