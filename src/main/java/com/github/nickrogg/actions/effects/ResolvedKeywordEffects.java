package com.github.nickrogg.actions.effects;

///////////////////////////////////////////////////////////////////////////////////
// script purpose: stores resolved modifiers, effects, and unsupported keywords
///////////////////////////////////////////////////////////////////////////////////

import java.util.List;
import java.util.Set;

public record ResolvedKeywordEffects(
    ActionModifiers rollModifiers,
    List<EffectDefinition> effects,
    Set<String> unsupportedKeywords
)
{
    public ResolvedKeywordEffects
    {
        if (rollModifiers == null)
        {
            rollModifiers = ActionModifiers.empty();
        }

        if (effects == null)
        {
            effects = List.of();
        }
        else
        {
            effects = List.copyOf(effects);
        }

        if (unsupportedKeywords == null)
        {
            unsupportedKeywords = Set.of();
        }
        else
        {
            unsupportedKeywords = Set.copyOf(unsupportedKeywords);
        }
    }
}
