package com.github.nickrogg.actions;

////////////////////////////////////////////////////////////////////////////////////////
// script purpose: coordinates the execution of all actions, including validation,
//                  resource expenditure, targeting, dice resolution, and effects
////////////////////////////////////////////////////////////////////////////////////////

import java.util.ArrayList;
import java.util.List;

import com.github.nickrogg.characters.Combatant;
import com.github.nickrogg.characters.Combatant.Condition;
import com.github.nickrogg.combat.ActionResult;
import com.github.nickrogg.combat.CombatEngine;
import com.github.nickrogg.dice.RollContext;
import com.github.nickrogg.environment.Grid;
import com.github.nickrogg.actions.effects.EffectDefinition;
import com.github.nickrogg.actions.effects.ActionEffectDefinition;
import com.github.nickrogg.actions.effects.ActionEffectResolver;
import com.github.nickrogg.actions.effects.ActionModifiers;
import com.github.nickrogg.actions.effects.ResolvedKeywordEffects;
import com.github.nickrogg.actions.effects.WeaponKeywordLoader;
import com.github.nickrogg.actions.effects.WeaponKeywordResolver;
import com.github.nickrogg.environment.Position;


public class ActionExe
{
    private final CombatEngine combatEngine;
    private final ActionEffectResolver effectResolver;
    private final Grid grid;
    private final WeaponKeywordResolver keywordResolver;

    public ActionExe(CombatEngine combatEngine, ActionEffectResolver effectResolver, Grid grid)
    {
        this(
            combatEngine,
            effectResolver,
            grid,
            new WeaponKeywordResolver(new WeaponKeywordLoader().loadAll("/weaponKeywords.json"))
        );
    }

    public ActionExe(
        CombatEngine combatEngine,
        ActionEffectResolver effectResolver,
        Grid grid,
        WeaponKeywordResolver keywordResolver
    )
    {
        if (combatEngine == null)
        {
            throw new IllegalArgumentException("Combat engine cannot be null.");
        }

        if (effectResolver == null)
        {
            throw new IllegalArgumentException("Effect resolver cannot be null.");
        }

        if (grid == null)
        {
            throw new IllegalArgumentException("Grid cannot be null.");
        }

        if (keywordResolver == null)
        {
            throw new IllegalArgumentException("Weapon keyword resolver cannot be null.");
        }

        this.combatEngine = combatEngine;
        this.effectResolver = effectResolver;
        this.grid = grid;
        this.keywordResolver = keywordResolver;
    }

    public boolean canExecute(Combatant actor, List<Combatant> targets, ActionDefinition action)
    {
        if (actor == null || !actor.isAlive())
        {
            return false;
        }

        if (action == null || !action.isAvailableTo(actor))
        {
            return false;
        }

        if (actor.hasCondition(Condition.PINNED)
            && (action.type() == ActionType.ATTACK
                || action.type() == ActionType.SPELL && hasSomaticTag(action)))
        {
            return false;
        }

        if (actor.hasCondition(Condition.GRAPPLED) && action.type() == ActionType.MOVEMENT)
        {
            return false;
        }

        if (!actor.canAffordAbilityCost(action.cost()))
        {
            return false;
        }

        List<Combatant> validatedTargets = resolveTargets(actor, targets, action);

        if (validatedTargets == null)
        {
            return false;
        }

        return true;
    }

    public ActionResult execute(Combatant actor, List<Combatant> targets, ActionDefinition action)
    {
        if (!canExecute(actor, targets, action))
        {
            throw new IllegalArgumentException("Action cannot be executed by this actor against these targets.");
        }

        List<Combatant> validatedTargets = resolveTargets(actor, targets, action);

        // spend resources only after validation
        if (!actor.spendAbilityCost(action.cost()))
        {
            throw new IllegalStateException("Actor could not spend the required action resources.");
        }

        ResolvedKeywordEffects keywordEffects = keywordResolver.resolve(action.keywords(), actor);
        ActionModifiers modifiers = keywordEffects.rollModifiers();
        ActionResult rollResult = new ActionResult(List.of());

        // resolve dice only if the action requires a roll
        if (action.roll() != null)
        {
            RollContext actionRoll = modifiers.applyTo(
                addConditionAttackDisadvantage(actor, action, action.roll())
            );
            List<ActionResult.TargetResult> targetResults = new ArrayList<>();

            for (Combatant target : validatedTargets)
            {
                RollContext targetRoll = addTargetAttackAdvantage(actor, target, action, actionRoll);
                ActionResult targetResult = combatEngine.rollAttack(
                    actor,
                    List.of(target),
                    action,
                    targetRoll
                );
                targetResults.addAll(targetResult.targets());
            }

            rollResult = new ActionResult(targetResults);
        }

        ActionContext context = new ActionContext(
            actor,
            validatedTargets,
            action,
            rollResult,
            modifiers.damageModifier()
        );

        List<EffectDefinition> effects = new ArrayList<>(action.effects());
        effects.addAll(keywordEffects.effects());

        // resolve and apply every effect defined by the action and its keywords
        for (EffectDefinition effectDefinition : effects)
        {
            ActionEffectDefinition effect = effectResolver.resolve(effectDefinition);

            if (effect == null)
            {
                throw new IllegalStateException("No effect implementation found for: " + effectDefinition);
            }

            effect.apply(context, effectDefinition);
        }

        return rollResult;
    }

    private static boolean hasSomaticTag(ActionDefinition action)
    {
        return action.tags().stream().anyMatch(tag -> tag.equalsIgnoreCase("somatic"));
    }

    private static RollContext addConditionAttackDisadvantage(
        Combatant actor,
        ActionDefinition action,
        RollContext roll
    )
    {
        if (action.type() != ActionType.ATTACK && action.type() != ActionType.SPELL)
        {
            return roll;
        }

        // Apply these before weapon modifiers so Reliable can remove the Disadvantage.
        int conditionDisadvantage = Math.min(actor.getConditionStacks(Condition.TERROR), 2);

        if (actor.hasCondition(Condition.POISON))
        {
            conditionDisadvantage++;
        }

        if (actor.hasCondition(Condition.GRAPPLED) || actor.hasCondition(Condition.GRAPPLING))
        {
            conditionDisadvantage++;
        }

        return new RollContext(
            roll.dicePool(),
            roll.advantage(),
            roll.disadvantage() + conditionDisadvantage,
            roll.automaticMaxes(),
            roll.scalingStat()
        );
    }

    private RollContext addTargetAttackAdvantage(
        Combatant actor,
        Combatant target,
        ActionDefinition action,
        RollContext roll
    )
    {
        if (action.type() != ActionType.ATTACK && action.type() != ActionType.SPELL)
        {
            return roll;
        }

        int advantage = 0;
        boolean prone = target.hasCondition(Condition.PRONE);

        if (prone)
        {
            advantage++;
        }

        boolean underThreat = target.hasCondition(Condition.UNDER_THREAT)
            || target.hasCondition(Condition.PINNED)
            || target.hasCondition(Condition.GRAPPLED)
            || target.getConditionStacks(Condition.TERROR) >= 3
            || prone
            || isFlanked(actor, target);

        if (underThreat)
        {
            advantage += 2;
        }

        return new RollContext(
            roll.dicePool(),
            roll.advantage() + advantage,
            roll.disadvantage(),
            roll.automaticMaxes(),
            roll.scalingStat()
        );
    }

    private boolean isFlanked(Combatant attacker, Combatant target)
    {
        if (attacker == target
            || attacker.getTeam() == null
            || target.getTeam() == null
            || attacker.getTeam().equals(target.getTeam())
            || !grid.isWithinRange(attacker, target, 5))
        {
            return false;
        }

        Position targetPosition = grid.getPosition(target);
        Position attackerPosition = grid.getPosition(attacker);
        double targetX = targetPosition.x() + (target.getSize().getWidthInSquares() - 1) / 2.0;
        double targetY = targetPosition.y() + (target.getSize().getHeightInSquares() - 1) / 2.0;
        double attackerX = attackerPosition.x() + (attacker.getSize().getWidthInSquares() - 1) / 2.0;
        double attackerY = attackerPosition.y() + (attacker.getSize().getHeightInSquares() - 1) / 2.0;

        for (Combatant ally : grid.getCombatants())
        {
            if (ally == attacker
                || ally == target
                || ally.getTeam() == null
                || !ally.getTeam().equals(attacker.getTeam())
                || !grid.isWithinRange(ally, target, 5))
            {
                continue;
            }

            Position allyPosition = grid.getPosition(ally);
            double allyX = allyPosition.x() + (ally.getSize().getWidthInSquares() - 1) / 2.0;
            double allyY = allyPosition.y() + (ally.getSize().getHeightInSquares() - 1) / 2.0;
            double directionsDotProduct = (attackerX - targetX) * (allyX - targetX)
                + (attackerY - targetY) * (allyY - targetY);

            if (directionsDotProduct < 0)
            {
                return true;
            }
        }

        return false;
    }

    private List<Combatant> resolveTargets(Combatant actor, List<Combatant> targets, ActionDefinition action)
    {
        List<Combatant> resolvedTargets = new ArrayList<>();

        if (action.targeting().type() == TargetingType.SELF)
        {
            resolvedTargets.add(actor);
            return resolvedTargets;
        }

        if (targets == null || targets.isEmpty())
        {
            return null;
        }

        if (action.targeting().type() == TargetingType.SINGLE && targets.size() != 1)
        {
            return null;
        }

        int maximumTargets = action.targeting().maximumTargets();

        if (maximumTargets > 0 && targets.size() > maximumTargets)
        {
            return null;
        }

        for (Combatant target : targets)
        {
            if (target == null || !target.isAlive())
            {
                return null;
            }

            if (!grid.isPlaced(actor) || !grid.isPlaced(target))
            {
                return null;
            }

            if (!grid.isWithinRange(actor, target, action.getRangeFor(actor)))
            {
                return null;
            }

            resolvedTargets.add(target);
        }

        return List.copyOf(resolvedTargets);
    }
}