package com.github.nickrogg.simulation;

///////////////////////////////////////////////////////////////////////////////////
// script purpose: stores battlefield dimensions and the maximum round count
///////////////////////////////////////////////////////////////////////////////////

public class EncounterConfig
{
    private final int gridWidth;
    private final int gridHeight;
    private final int maxTurns;

    public EncounterConfig(int gridWidth, int gridHeight, int maxTurns)
    {
        if (gridWidth <= 0 || gridHeight <= 0 || maxTurns <= 0)
        {
            throw new IllegalArgumentException("Encounter dimensions and turn limit must be positive.");
        }

        this.gridWidth = gridWidth;
        this.gridHeight = gridHeight;
        this.maxTurns = maxTurns;
    }

    public int getGridWidth()
    {
        return gridWidth;
    }

    public int getGridHeight()
    {
        return gridHeight;
    }

    public int getMaxTurns()
    {
        return maxTurns;
    }

    public static EncounterConfig defaults()
    {
        return new EncounterConfig(30, 30, 1000);
    }
}