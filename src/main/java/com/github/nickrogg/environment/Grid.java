package com.github.nickrogg.environment;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import com.github.nickrogg.characters.Combatant;

/////////////////////////////////////////////////////////////////////////////////////
// script purpose: represents the encounter battlefield as a square grid,
//                  with each cell representing 5 feet of distance
/////////////////////////////////////////////////////////////////////////////////////


public class Grid
{
    private final int width;
    private final int height;

    private final Map<Position, Combatant> occupiedSpaces;
    private final Map<Combatant, Position> positions;

    public Grid(int width, int height)
    {
        if (width <= 0 || height <= 0)
        {
            throw new IllegalArgumentException("Grid dimensions must be positive.");
        }

        this.width = width;
        this.height = height;

        occupiedSpaces = new HashMap<>();
        positions = new HashMap<>();
    }

    public int getWidth()
    {
        return width;
    }

    public int getHeight()
    {
        return height;
    }

    public boolean isInsideGrid(Position position)
    {
        if (position == null)
        {
            return false;
        }

        return position.x() >= 0 && position.y() >= 0 && position.x() < width && position.y() < height;
    }

    public boolean isOccupied(Position position)
    {
        return occupiedSpaces.containsKey(position);
    }

    public Combatant getOccupant(Position position)
    {
        return occupiedSpaces.get(position);
    }

    public Position getPosition(Combatant combatant)
    {
        return positions.get(combatant);
    }

    public boolean isPlaced(Combatant combatant)
    {
        return positions.containsKey(combatant);
    }

    public boolean canPlace(Combatant combatant, Position position)
    {
        if (combatant == null || position == null)
        {
            return false;
        }

        if (positions.containsKey(combatant))
        {
            return false;
        }

        int creatureWidth = combatant.getSize().getWidthInSquares();
        int creatureHeight = combatant.getSize().getHeightInSquares();

        if (position.x() < 0 || position.y() < 0
            || position.x() + creatureWidth > width
            || position.y() + creatureHeight > height)
        {
            return false;
        }

        // Check the full footprint so large creatures cannot overlap occupied squares.
        for (int x = 0; x < creatureWidth; x++)
        {
            for (int y = 0; y < creatureHeight; y++)
            {
                Position square = position.translate(x, y);

                if (isOccupied(square))
                {
                    return false;
                }
            }
        }

        return true;
    }

    public boolean placeCombatant(Combatant combatant, Position position)
    {
        if (!canPlace(combatant, position))
        {
            return false;
        }

        positions.put(combatant, position);
        occupySpaces(combatant, position);

        return true;
    }

    public boolean canMoveCombatant(Combatant combatant, Position destination)
    {
        if (combatant == null || destination == null)
        {
            return false;
        }

        if (!positions.containsKey(combatant))
        {
            return false;
        }

        return canPlaceAfterRemoval(combatant, destination);
    }

    public boolean moveCombatant(Combatant combatant, Position destination)
    {
        if (combatant == null || destination == null)
        {
            return false;
        }

        Position previous = positions.get(combatant);

        if (previous == null)
        {
            return false;
        }

        // Validate before clearing the old footprint so a failed move leaves the grid unchanged.
        if (!canPlaceAfterRemoval(combatant, destination))
        {
            return false;
        }

        clearSpaces(combatant, previous);

        positions.put(combatant, destination);

        occupySpaces(combatant, destination);

        return true;
    }

    private boolean canPlaceAfterRemoval(Combatant combatant, Position position)
    {
        if (combatant == null || position == null)
        {
            return false;
        }

        int creatureWidth = combatant.getSize().getWidthInSquares();
        int creatureHeight = combatant.getSize().getHeightInSquares();

        if (position.x() < 0 || position.y() < 0
            || position.x() + creatureWidth > width
            || position.y() + creatureHeight > height)
        {
            return false;
        }

        for (int x = 0; x < creatureWidth; x++)
        {
            for (int y = 0; y < creatureHeight; y++)
            {
                Position square = position.translate(x, y);

                Combatant occupant = getOccupant(square);

                if (occupant != null && occupant != combatant)
                {
                    return false;
                }
            }
        }

        return true;
    }

    public void removeCombatant(Combatant combatant)
    {
        if (combatant == null)
        {
            return;
        }

        Position position = positions.remove(combatant);

        if (position != null)
        {
            clearSpaces(combatant, position);
        }
    }

    private void occupySpaces(Combatant combatant, Position position)
    {
        int creatureWidth = combatant.getSize().getWidthInSquares();
        int creatureHeight = combatant.getSize().getHeightInSquares();

        for (int x = 0; x < creatureWidth; x++)
        {
            for (int y = 0; y < creatureHeight; y++)
            {
                occupiedSpaces.put(position.translate(x, y), combatant);
            }
        }
    }

    private void clearSpaces(Combatant combatant, Position position)
    {
        int creatureWidth = combatant.getSize().getWidthInSquares();
        int creatureHeight = combatant.getSize().getHeightInSquares();

        for (int x = 0; x < creatureWidth; x++)
        {
            for (int y = 0; y < creatureHeight; y++)
            {
                Position square = position.translate(x, y);

                if (occupiedSpaces.get(square) == combatant)
                {
                    occupiedSpaces.remove(square);
                }
            }
        }
    }

    public Set<Combatant> getCombatants()
    {
        return Set.copyOf(positions.keySet());
    }

    public int getDistance(Combatant first, Combatant second)
    {
        Position a = positions.get(first);
        Position b = positions.get(second);

        if (a == null || b == null)
        {
            return Integer.MAX_VALUE;
        }

        int aWidth = first.getSize().getWidthInSquares();
        int aHeight = first.getSize().getHeightInSquares();

        int bWidth = second.getSize().getWidthInSquares();
        int bHeight = second.getSize().getHeightInSquares();

        // Measure the gap between each creature's full occupied footprint.
        int dx = Math.max(0, Math.max(
            a.x() - (b.x() + bWidth - 1),
            b.x() - (a.x() + aWidth - 1))
        );

        int dy = Math.max(0, Math.max(
            a.y() - (b.y() + bHeight - 1),
            b.y() - (a.y() + aHeight - 1))
        );

        return Math.max(dx, dy) * 5;
    }

    public boolean isWithinRange(Combatant first, Combatant second, int range)
    {
        if (first == null || second == null || range < 0)
        {
            return false;
        }

        int distance = getDistance(first, second);

        if (distance == Integer.MAX_VALUE)
        {
            return false;
        }

        return distance <= range;
    }
}