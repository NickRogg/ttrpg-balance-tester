package com.github.nickrogg.characters;

//////////////////////////////////////////////////////////////////////////////////
// script purpose: represents an individual proficiency, managing its level,
//                  expertise, additional dice, and automatic sixes
//////////////////////////////////////////////////////////////////////////////////


public class Proficiency
{
    private final ProficiencyLevel level;
    private final boolean expertise;

    public Proficiency(ProficiencyLevel level, boolean expertise)
    {
        this.level = level;
        this.expertise = expertise;
    }

    public ProficiencyLevel getLevel()
    {
        return level;
    }

    public boolean hasExpertise()
    {
        return expertise;
    }

    public int getAdditionalDice()
    {
        // ordinal is essentially index of enum, min makes it unable to go higher than 4, multiplies by 2 since proficiency adds 2 dice per level
        return Math.min(level.ordinal(), 4) * 2;
    }

    public int getAutomaticSixes()
    {
        int sixes;

        if (level == ProficiencyLevel.MASTER)
        {
            sixes = 1;
        }
        else
        {
            sixes = 0;
        }

        if (expertise)
        {
            sixes++;
        }

        return sixes;
    }
}
