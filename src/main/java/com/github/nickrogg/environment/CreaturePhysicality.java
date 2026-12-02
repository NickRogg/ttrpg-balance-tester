package com.github.nickrogg.environment;

///////////////////////////////////////////////////////////////////////////////////
// script purpose: stores a creature's size, weight, and movement capacity
///////////////////////////////////////////////////////////////////////////////////

public record CreaturePhysicality(CreatureSize size, CreatureWeight weight, int movementPerMoveAction)
{
    public CreaturePhysicality
    {
        if (size == null)
        {
            throw new IllegalArgumentException("Creature size cannot be null.");
        }

        if (weight == null)
        {
            throw new IllegalArgumentException("Creature weight cannot be null.");
        }

        if (movementPerMoveAction < 0)
        {
            throw new IllegalArgumentException("Movement per move action cannot be negative.");
        }
    }

    public CreaturePhysicality(CreatureSize size, CreatureWeight weight)
    {
        this(size, weight, 20);
    }

    public static CreaturePhysicality medium()
    {
        return new CreaturePhysicality(CreatureSize.MEDIUM, CreatureWeight.MEDIUM);
    }

    public int getMoveActionsPerTurn()
    {
        return weight.moveActionsPerTurn();
    }

    public enum CreatureWeight
    {
        TINY(4),
        SMALL(3),
        MEDIUM(2),
        LARGE(1);

        private final int moveActionsPerTurn;

        CreatureWeight(int moveActionsPerTurn)
        {
            this.moveActionsPerTurn = moveActionsPerTurn;
        }

        public int moveActionsPerTurn()
        {
            return moveActionsPerTurn;
        }
    }
}
