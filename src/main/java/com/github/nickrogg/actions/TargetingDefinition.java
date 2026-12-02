package com.github.nickrogg.actions;

///////////////////////////////////////////////////////////////////////////////////
// script purpose: describes target selection, line of sight, and area limits
///////////////////////////////////////////////////////////////////////////////////

public record TargetingDefinition(TargetingType type, boolean requiresLineOfSight, int maximumTargets, int areaRadius)
{
    public TargetingDefinition
    {
        if (type == null)
        {
            throw new IllegalArgumentException("Targeting type cannot be null.");
        }

        if (maximumTargets < 0)
        {
            throw new IllegalArgumentException("Maximum targets cannot be negative.");
        }

        if (areaRadius < 0)
        {
            throw new IllegalArgumentException("Area radius cannot be negative.");
        }
    }

    public static TargetingDefinition self()
    {
        return new TargetingDefinition(TargetingType.SELF, false, 1, 0);
    }

    public static TargetingDefinition singleTarget()
    {
        return new TargetingDefinition(TargetingType.SINGLE, true, 1, 0);
    }
}
