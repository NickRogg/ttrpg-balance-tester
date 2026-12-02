package com.github.nickrogg.environment;

///////////////////////////////////////////////////////////////////////////////////
// script purpose: represents grid coordinates and calculates grid distances
///////////////////////////////////////////////////////////////////////////////////

public record Position(int x, int y)
{
    public Position translate(int dx, int dy)
    {
        return new Position(x + dx, y + dy);
    }

    public int distanceTo(Position other)
    {
        // Diagonal squares count as one step for grid movement.
        return Math.max(Math.abs(x - other.x), Math.abs(y - other.y));
    }

    public int manhattanDistanceTo(Position other)
    {
        return Math.abs(x - other.x) + Math.abs(y - other.y);
    }
}
