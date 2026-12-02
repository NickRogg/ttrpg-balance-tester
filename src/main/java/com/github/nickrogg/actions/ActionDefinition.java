
package com.github.nickrogg.actions;

///////////////////////////////////////////////////////////////////////////////////
// script purpose: defines action metadata, targeting, costs, keywords, and effects
//                  and determines when an action is available to a combatant
///////////////////////////////////////////////////////////////////////////////////

import java.util.List;
import java.util.Set;
import com.github.nickrogg.actions.effects.EffectDefinition;
import com.github.nickrogg.characters.Combatant;
import com.github.nickrogg.dice.RollContext;

public record ActionDefinition(
    String id,
    String name,
    String description,

    ActionType type,

    int range,

    TargetingDefinition targeting,

    ActionCost cost,

    List<String> keywords,

    List<EffectDefinition> effects,

    RollContext roll,

    Set<String> tags
)
{
    public ActionDefinition
    {
        // validation
        if (id == null || id.isBlank())
        {
            throw new IllegalArgumentException("Action ID cannot be null or empty.");
        }

        if (name == null || name.isBlank())
        {
            throw new IllegalArgumentException("Action name cannot be null or empty.");
        }

        if (type == null)
        {
            throw new IllegalArgumentException("Action type cannot be null.");
        }

        if (range < 0)
        {
            throw new IllegalArgumentException("Action range cannot be negative.");
        }

        if (targeting == null)
        {
            throw new IllegalArgumentException("Targeting definition cannot be null.");
        }

        if (cost == null)
        {
            throw new IllegalArgumentException("Action cost cannot be null.");
        }

        if (keywords == null)
        {
            keywords = List.of();
        }
        else
        {
            keywords = List.copyOf(keywords);
        }

        if (effects == null)
        {
            effects = List.of();
        }
        else
        {
            effects = List.copyOf(effects);
        }

        if (tags == null)
        {
            tags = Set.of();
        }
        else
        {
            tags = Set.copyOf(tags);
        }
    }

    public int getRangeFor(Combatant actor)
    {
        if (actor == null)
        {
            throw new IllegalArgumentException("Actor cannot be null.");
        }

        if (tags.contains("natural_range"))
        {
            // Natural-range actions add the combatant's reach to their defined range.
            return actor.getNaturalRange() + range;
        }

        return range;
    }

    public boolean isAvailableTo(Combatant actor)
    {
        if (actor == null)
        {
            throw new IllegalArgumentException("Actor cannot be null.");
        }

        if (tags.contains("weapon"))
        {
            // A weapon action is available only when that weapon is equipped.
            return id.equals(actor.getEquippedWeaponId());
        }

        return true;
    }

}
