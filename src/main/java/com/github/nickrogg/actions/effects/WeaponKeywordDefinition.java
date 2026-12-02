package com.github.nickrogg.actions.effects;

///////////////////////////////////////////////////////////////////////////////////
// script purpose: defines a weapon keyword's implementation status and effects
///////////////////////////////////////////////////////////////////////////////////

import java.util.List;

public record WeaponKeywordDefinition(
    String id,
    boolean implemented,
    List<EffectDefinition> rollModifiers,
    List<EffectDefinition> effects
)
{
    public WeaponKeywordDefinition
    {
        if (id == null || id.isBlank())
        {
            throw new IllegalArgumentException("Keyword ID cannot be null or empty.");
        }

        if (rollModifiers == null)
        {
            rollModifiers = List.of();
        }
        else
        {
            rollModifiers = List.copyOf(rollModifiers);
        }

        if (effects == null)
        {
            effects = List.of();
        }
        else
        {
            effects = List.copyOf(effects);
        }
    }
}
