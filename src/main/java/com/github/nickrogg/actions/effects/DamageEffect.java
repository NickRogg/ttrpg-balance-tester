package com.github.nickrogg.actions.effects;

/////////////////////////////////////////////////////////////////////////////////////
// script purpose: handles damage dealt by an ability, calculating damage using
//                  the ability's power, successes, and relevant stat modifier
/////////////////////////////////////////////////////////////////////////////////////

import com.fasterxml.jackson.databind.JsonNode;
import com.github.nickrogg.actions.ActionContext;
import com.github.nickrogg.characters.Attribute;
import com.github.nickrogg.characters.Combatant;
import com.github.nickrogg.combat.ActionResult;


public class DamageEffect implements ActionEffectDefinition
{
    @Override
    public void apply(ActionContext context, EffectDefinition definition)
    {
        if (context.rollResult() == null)
        {
            return;
        }

        JsonNode parameters = definition.parameters();

        int basePower = parameters.path("basePower").asInt(0);

        boolean scaleWithSuccesses = parameters.path("scaleWithSuccesses").asBoolean(false);

        Attribute scalingStat = null;

        if (parameters.hasNonNull("scalingStat"))
        {
            scalingStat = Attribute.valueOf(parameters.get("scalingStat").asText());
        }

        int modifier = context.keywordDamageModifier();

        if (scalingStat != null)
        {
            modifier += context.actor().getModifier(scalingStat);
        }

        for (ActionResult.TargetResult result : context.rollResult().targets())
        {
            if (!result.hit())
            {
                continue;
            }

            Combatant target = result.target();

            if (!target.isAlive())
            {
                continue;
            }

            int damage = basePower;

            if (scaleWithSuccesses)
            {
                damage *= result.successes();
            }

            damage += modifier;

            if (damage < 0)
            {
                damage = 0;
            }

            target.modifyHp(damage);
        }
    }
}