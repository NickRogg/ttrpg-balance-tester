package com.github.nickrogg.characters;

///////////////////////////////////////////////////////////////////////////////
// script purpose: stores and manages a combatant's attribute scores,
//                  providing methods for retrieving scores and modifiers
///////////////////////////////////////////////////////////////////////////////

import java.util.EnumMap;
import java.util.Map;


public class AttributeSet
{
    private final Map<Attribute, Integer> scores;

    public AttributeSet()
    {
        scores = new EnumMap<>(Attribute.class);

        for (Attribute attribute : Attribute.values())
        {
            scores.put(attribute, 10);
        }
    }

    public int getScore(Attribute attribute)
    {
        return scores.get(attribute);
    }

    public int getModifier(Attribute attribute)
    {
        return Math.floorDiv(getScore(attribute) - 10, 2);
    }

    public void setScore(Attribute attribute, int score)
    {
        scores.put(attribute, score);
    }
}
