package com.github.nickrogg.dice;

///////////////////////////////////////////////////////////////////////////////////////////////
// script purpose: stores everything relevant to a particular roll,
//                  including its dice, advantage, disadvantage, and automatic successes
///////////////////////////////////////////////////////////////////////////////////////////////

import java.util.Map;
import com.github.nickrogg.characters.Attribute;


public record RollContext(
    Map<Integer, Integer> dicePool,
    int advantage,
    int disadvantage,
    int automaticMaxes,
    Attribute scalingStat
)
{
    public RollContext
    {
        if (dicePool == null)
        {
            dicePool = Map.of();
        }
        else
        {
            dicePool = Map.copyOf(dicePool);
        }

        if (advantage < 0 || disadvantage < 0 || automaticMaxes < 0)
        {
            throw new IllegalArgumentException("Roll parameters cannot be negative.");
        }
    }
}
