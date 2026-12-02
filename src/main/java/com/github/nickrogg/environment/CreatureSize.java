package com.github.nickrogg.environment;

/////////////////////////////////////////////////////////////////////////////////////
// script purpose: defines creature size categories and their standard grid
//                  footprint, measured in 5-foot squares
/////////////////////////////////////////////////////////////////////////////////////


public enum CreatureSize
{
    TINY(1, 1),
    SMALL(1, 1),
    MEDIUM(1, 1),
    LARGE(2, 2),
    HUGE(3, 3),
    GARGANTUAN(4, 4);

    private final int width;
    private final int height;

    CreatureSize(int width, int height)
    {
        this.width = width;
        this.height = height;
    }

    public int getOccupiedSquares()
    {
        return height * width;
    }

    public int getWidthInSquares()
    {
        return width;
    }

    public int getHeightInSquares()
    {
        return height;
    }
}