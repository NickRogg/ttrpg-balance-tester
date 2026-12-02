package com.github.nickrogg.actions.effects;

///////////////////////////////////////////////////////////////////////////////////
// script purpose: maps supported roll modifier types to their implementations
///////////////////////////////////////////////////////////////////////////////////

import java.util.Locale;
import java.util.Map;

public class DefaultActionRollModifierResolver implements ActionRollModifierResolver
{
    private final Map<String, ActionRollModifier> modifiers = Map.of(
        "attribute_modifier", new AttributeRollModifier(),
        "add_dice", new AddDiceRollModifier(),
        "clear_disadvantage", new ClearDisadvantageRollModifier()
    );

    @Override
    public ActionRollModifier resolve(EffectDefinition definition)
    {
        if (definition == null)
        {
            throw new IllegalArgumentException("Roll modifier definition cannot be null.");
        }

        String type = definition.type().toLowerCase(Locale.ROOT);
        ActionRollModifier modifier = modifiers.get(type);

        if (modifier == null)
        {
            throw new IllegalArgumentException("Unknown roll modifier type: " + definition.type());
        }

        return modifier;
    }
}
