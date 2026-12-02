package com.github.nickrogg.actions.effects;

/////////////////////////////////////////////////////////////////////////////////////
// script purpose: resolves effect definitions into their corresponding
//                  effect implementations
/////////////////////////////////////////////////////////////////////////////////////

import com.github.nickrogg.environment.Grid;
import java.util.Locale;
import java.util.Map;


public class DefaultActionEffectResolver implements ActionEffectResolver
{
    private final Map<String, ActionEffectDefinition> effects;

    public DefaultActionEffectResolver(Grid grid)
    {
        if (grid == null)
        {
            throw new IllegalArgumentException("Grid cannot be null.");
        }

        effects = Map.of(
            "movement", new MovementEffect(grid),
            "damage", new DamageEffect(),
            "condition", new ConditionEffect()
        );
    }

    @Override
    public ActionEffectDefinition resolve(EffectDefinition definition)
    {
        if (definition == null)
        {
            throw new IllegalArgumentException("Effect definition cannot be null.");
        }

        String type = definition.type().toLowerCase(Locale.ROOT);
        ActionEffectDefinition effect = effects.get(type);

        if (effect == null)
        {
            throw new IllegalArgumentException("Unknown effect type: " + definition.type());
        }

        return effect;
    }
}