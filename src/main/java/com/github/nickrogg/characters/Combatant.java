package com.github.nickrogg.characters;

///////////////////////////////////////////////////////////////////////////////////
// script purpose: stores a creature's combat statistics, resources, and conditions
///////////////////////////////////////////////////////////////////////////////////

import java.util.EnumMap;
import java.util.Map;

import com.github.nickrogg.actions.ActionCost;
import com.github.nickrogg.environment.CreatureSize;
import com.github.nickrogg.environment.CreaturePhysicality;


public class Combatant
{
    public static final String DEFAULT_EQUIPPED_WEAPON_ID = "open_hand";

    private final AttributeSet attributes;
    private final ProficiencySet proficiencies;
    private final Map<Condition, ConditionState> conditions = new EnumMap<>(Condition.class);

    private TurnResources turnResources = new TurnResources();

    private String name;

    private CreaturePhysicality physicality = CreaturePhysicality.medium();
    private int lengthMultiplier;

    private String team;

    private int initiative;
    private int naturalRange = 5;
    private String equippedWeaponId = DEFAULT_EQUIPPED_WEAPON_ID;

    public int hp;
    public int maxHp;

    public int ac;

    public int currentMovement;

    public int innateMana;
    public int maxInnateMana;

    public Combatant(String name, int hp, int ac)
    {
        this.name = name;

        this.maxHp = hp;
        this.hp = hp;

        this.ac = ac;

        this.attributes = new AttributeSet();
        this.proficiencies = new ProficiencySet();
        this.lengthMultiplier = physicality.size().getWidthInSquares();
    }

    public String getName()
    {
        return name;
    }

    public AttributeSet getAttributes()
    {
        return attributes;
    }

    public ProficiencySet getProficiencies()
    {
        return proficiencies;
    }

    public int getModifier(Attribute attribute)
    {
        return attributes.getModifier(attribute);
    }

    public boolean isAlive()
    {
        return hp > 0;
    }

    public boolean hasCondition(Condition condition)
    {
        return getConditionStacks(condition) > 0;
    }

    public int getConditionStacks(Condition condition)
    {
        ConditionState state = getConditionState(condition);

        if (state == null)
        {
            return 0;
        }

        return state.stacks();
    }

    public Combatant getConditionSource(Condition condition)
    {
        ConditionState state = getConditionState(condition);

        if (state == null)
        {
            return null;
        }

        return state.source();
    }

    public int getConditionDc(Condition condition)
    {
        ConditionState state = getConditionState(condition);

        if (state == null)
        {
            return 0;
        }

        return state.dc();
    }

    public int getConditionPower(Condition condition)
    {
        ConditionState state = getConditionState(condition);

        if (state == null)
        {
            return 0;
        }

        return state.power();
    }

    public void addCondition(Condition condition, int stacks, Combatant source, int dc, int power)
    {
        if (condition == null || stacks <= 0 || dc < 0 || power < 0)
        {
            throw new IllegalArgumentException("Condition state values are invalid.");
        }

        ConditionState current = conditions.get(condition);
        int updatedStacks;

        if (!condition.isStackable())
        {
            updatedStacks = 1;
        }
        else if (current == null)
        {
            updatedStacks = stacks;
        }
        else
        {
            updatedStacks = current.stacks() + stacks;
        }

        Combatant effectiveSource = source;
        int effectiveDc = dc;
        int effectivePower = power;

        if (current != null)
        {
            // Keep existing condition details when a new application omits them.
            if (effectiveSource == null)
            {
                effectiveSource = current.source();
            }

            if (effectiveDc == 0)
            {
                effectiveDc = current.dc();
            }

            if (effectivePower == 0)
            {
                effectivePower = current.power();
            }
        }

        conditions.put(
            condition,
            new ConditionState(updatedStacks, effectiveSource, effectiveDc, effectivePower)
        );
    }

    public void removeCondition(Condition condition, int stacks)
    {
        if (condition == null || stacks <= 0)
        {
            throw new IllegalArgumentException("Condition and stack count are required.");
        }

        ConditionState current = conditions.get(condition);

        if (current == null)
        {
            return;
        }

        int remainingStacks = current.stacks() - stacks;

        if (remainingStacks <= 0)
        {
            conditions.remove(condition);
        }
        else
        {
            conditions.put(
                condition,
                new ConditionState(remainingStacks, current.source(), current.dc(), current.power())
            );
        }
    }

    public void clearCondition(Condition condition)
    {
        if (condition == null)
        {
            throw new IllegalArgumentException("Condition cannot be null.");
        }

        conditions.remove(condition);
    }

    private ConditionState getConditionState(Condition condition)
    {
        if (condition == null)
        {
            throw new IllegalArgumentException("Condition cannot be null.");
        }

        return conditions.get(condition);
    }

    public void modifyHp(int amount)
    {
        // positive numbers deal damage, negative numbers restore HP
        // HP cannot fall below zero or exceed maximum HP
        int previousHp = hp;
        hp = Math.min(Math.max(0, hp - amount), maxHp);

        if (amount < 0 && hp > previousHp)
        {
            clearCondition(Condition.BLEEDING);
        }
    }

    public int getCurrentMovement()
    {
        return currentMovement;
    }

    public void modifyCurrentMovement(int movement)
    {
        currentMovement = Math.max(0, currentMovement + movement);
    }

    public void restoreActions()
    {
        turnResources.resetTurn(physicality.getMoveActionsPerTurn());

        // Terror 5 costs one Action; Exhaust tiers 2 through 4 each cost one.
        int terrorStacks = getConditionStacks(Condition.TERROR);
        int exhaustionStacks = getConditionStacks(Condition.EXHAUST);
        int actionsLost = 0;

        if (terrorStacks >= 5)
        {
            actionsLost++;
        }

        if (exhaustionStacks > 1)
        {
            actionsLost += Math.min(exhaustionStacks - 1, 3);
        }

        turnResources.spendActions(Math.min(actionsLost, turnResources.getActions()));

        // Either condition removes the entire Free Action allowance.
        if (terrorStacks >= 4 || exhaustionStacks > 0)
        {
            turnResources.spendFreeActions(turnResources.getFreeActions());
        }
    }

    public void restoreMovement()
    {
        currentMovement = 0;
    }

    public int getInnateMana()
    {
        return innateMana;
    }

    public int getMaxInnateMana()
    {
        return maxInnateMana;
    }

    public boolean spendInnateMana(int amount)
    {
        if (amount < 0 || innateMana < amount)
        {
            return false;
        }

        innateMana -= amount;
        return true;
    }

    public void restoreInnateMana(int amount)
    {
        innateMana = Math.min(innateMana + amount, maxInnateMana);
    }

    public void increaseMaxInnateMana(int amount)
    {
        maxInnateMana = Math.max(0, maxInnateMana + amount);
    }

    public TurnResources getTurnResources()
    {
        return turnResources;
    }

    public boolean canAffordAbilityCost(ActionCost cost)
    {
        return turnResources.canSpendActions(cost.actions())
            && turnResources.canSpendFreeActions(cost.freeActions())
            && innateMana >= cost.innateMana();
    }

    public boolean spendAbilityCost(ActionCost cost)
    {
        if (!canAffordAbilityCost(cost))
        {
            return false;
        }

        turnResources.spendActions(cost.actions());
        turnResources.spendFreeActions(cost.freeActions());
        spendInnateMana(cost.innateMana());

        return true;
    }

    public int getLengthMultiplier()
    {
        return lengthMultiplier;
    }

    public CreatureSize getSize()
    {
        return physicality.size();
    }

    public void setSize(CreatureSize size)
    {
        if (size == null)
        {
            throw new IllegalArgumentException("Creature size cannot be null.");
        }

        physicality = new CreaturePhysicality(
            size,
            physicality.weight(),
            physicality.movementPerMoveAction()
        );
        lengthMultiplier = size.getWidthInSquares();
    }

    public CreaturePhysicality getPhysicality()
    {
        return physicality;
    }

    public void setPhysicality(CreaturePhysicality physicality)
    {
        if (physicality == null)
        {
            throw new IllegalArgumentException("Creature physicality cannot be null.");
        }

        this.physicality = physicality;
    }

    public boolean startMoveAction()
    {
        if (hasCondition(Condition.GRAPPLED))
        {
            return false;
        }

        if (currentMovement > 0)
        {
            return false;
        }

        if (!turnResources.spendMoveAction())
        {
            return false;
        }

        int movement = physicality.movementPerMoveAction();

        if (getConditionStacks(Condition.TERROR) >= 3)
        {
            movement = Math.max(0, movement - 5);
        }

        if (hasCondition(Condition.PRONE) || hasCondition(Condition.GRAPPLING))
        {
            movement /= 2;
        }

        currentMovement = movement;
        return true;
    }

    public String getTeam()
    {
        return team;
    }

    public void setTeam(String team)
    {
        this.team = team;
    }

    public int getInitiative()
    {
        return initiative;
    }

    public int getNaturalRange()
    {
        return naturalRange;
    }

    public void setNaturalRange(int naturalRange)
    {
        if (naturalRange < 0)
        {
            throw new IllegalArgumentException("Natural range cannot be negative.");
        }

        this.naturalRange = naturalRange;
    }

    public String getEquippedWeaponId()
    {
        return equippedWeaponId;
    }

    public void setEquippedWeaponId(String equippedWeaponId)
    {
        if (equippedWeaponId == null || equippedWeaponId.isBlank())
        {
            throw new IllegalArgumentException("Equipped weapon ID cannot be null or empty.");
        }

        this.equippedWeaponId = equippedWeaponId;
    }

    public void setInitiative(int initiative)
    {
        this.initiative = initiative;
    }

    public int getHp()
    {
        return hp;
    }

    public int getMaxHp()
    {
        return maxHp;
    }

    public int getArmorClass()
    {
        int armorClass = ac;

        if (getConditionStacks(Condition.TERROR) >= 6)
        {
            armorClass--;
        }

        return armorClass;
    }

    public enum Condition
    {
        BLEEDING(false),
        EXHAUST(true),
        GRAPPLED(false),
        GRAPPLING(true),
        PINNED(false),
        POISON(true),
        PRONE(false),
        TERROR(true),
        UNDER_THREAT(false);

        private final boolean stackable;

        Condition(boolean stackable)
        {
            this.stackable = stackable;
        }

        public boolean isStackable()
        {
            return stackable;
        }
    }

    private record ConditionState(int stacks, Combatant source, int dc, int power) {}
}
