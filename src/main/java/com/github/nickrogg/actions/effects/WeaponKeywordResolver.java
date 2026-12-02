package com.github.nickrogg.actions.effects;

///////////////////////////////////////////////////////////////////////////////////
// script purpose: resolves weapon keywords into roll modifiers and effects
///////////////////////////////////////////////////////////////////////////////////

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.github.nickrogg.actions.ActionDefinition;
import com.github.nickrogg.characters.Combatant;

public class WeaponKeywordResolver
{
    private final Map<String, WeaponKeywordDefinition> definitions;
    private final ActionRollModifierResolver modifierResolver;

    public WeaponKeywordResolver(List<WeaponKeywordDefinition> definitions)
    {
        this(definitions, new DefaultActionRollModifierResolver());
    }

    public WeaponKeywordResolver(List<WeaponKeywordDefinition> definitions, ActionRollModifierResolver modifierResolver)
    {
        if (definitions == null)
        {
            throw new IllegalArgumentException("Keyword definitions cannot be null.");
        }

        if (modifierResolver == null)
        {
            throw new IllegalArgumentException("Roll modifier resolver cannot be null.");
        }

        Map<String, WeaponKeywordDefinition> indexedDefinitions = new HashMap<>();

        for (WeaponKeywordDefinition definition : definitions)
        {
            if (definition == null)
            {
                throw new IllegalArgumentException("Keyword definitions cannot contain null entries.");
            }

            String id = definition.id().toLowerCase(Locale.ROOT);

            if (indexedDefinitions.putIfAbsent(id, definition) != null)
            {
                throw new IllegalArgumentException("Duplicate keyword definition: " + definition.id());
            }
        }

        this.definitions = Map.copyOf(indexedDefinitions);
        this.modifierResolver = modifierResolver;
    }

    public ResolvedKeywordEffects resolve(List<String> keywords, Combatant actor)
    {
        if (keywords == null)
        {
            throw new IllegalArgumentException("Action keywords cannot be null.");
        }

        if (actor == null)
        {
            throw new IllegalArgumentException("Actor cannot be null.");
        }

        ActionModifiers modifiers = ActionModifiers.empty();
        List<EffectDefinition> effects = new ArrayList<>();
        Set<String> unsupportedKeywords = new HashSet<>();

        for (String keyword : keywords)
        {
            if (keyword == null || keyword.isBlank())
            {
                throw new IllegalArgumentException("Action keywords cannot be null or empty.");
            }

            WeaponKeywordDefinition definition = definitions.get(keyword.toLowerCase(Locale.ROOT));

            if (definition == null)
            {
                throw new IllegalArgumentException("Unknown weapon keyword: " + keyword);
            }

            if (!definition.implemented())
            {
                // Preserve unsupported keyword names so reports can flag them.
                unsupportedKeywords.add(definition.id());
                continue;
            }

            for (EffectDefinition modifierDefinition : definition.rollModifiers())
            {
                ActionRollModifier modifier = modifierResolver.resolve(modifierDefinition);
                modifiers = modifier.apply(actor, modifiers, modifierDefinition);
            }

            effects.addAll(definition.effects());
        }

        return new ResolvedKeywordEffects(modifiers, effects, unsupportedKeywords);
    }

    public Set<String> getUnimplementedKeywords(List<ActionDefinition> actions)
    {
        if (actions == null)
        {
            throw new IllegalArgumentException("Actions cannot be null.");
        }

        Set<String> unimplemented = new HashSet<>();

        for (ActionDefinition action : actions)
        {
            for (String keyword : action.keywords())
            {
                WeaponKeywordDefinition definition = definitions.get(keyword.toLowerCase(Locale.ROOT));

                if (definition == null)
                {
                    throw new IllegalArgumentException("Unknown weapon keyword: " + keyword);
                }

                if (!definition.implemented())
                {
                    unimplemented.add(definition.id());
                }
            }
        }

        return Set.copyOf(unimplemented);
    }
}
