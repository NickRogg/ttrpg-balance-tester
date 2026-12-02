package com.github.nickrogg.characters;

////////////////////////////////////////////////////////////////////
// script purpose: manages a combatant's turn-based resources,
//                  four actions and two free actions per turn
////////////////////////////////////////////////////////////////////


public class TurnResources
{
    private int actions;
    private int freeActions;
    private int moveActions;

    private static final int MAX_ACTIONS = 4;
    private static final int MAX_FREE_ACTIONS = 2;

    public TurnResources()
    {
        resetTurn();
    }

    public void resetTurn()
    {
        actions = MAX_ACTIONS;
        freeActions = MAX_FREE_ACTIONS;
        moveActions = 0;
    }

    public void resetTurn(int moveActionsPerTurn)
    {
        resetTurn();
        moveActions = Math.max(0, moveActionsPerTurn);
    }

    public boolean canSpendActions(int amount)
    {
        return amount >= 0 && actions >= amount;
    }

    public boolean canSpendFreeActions(int amount)
    {
        return amount >= 0 && freeActions >= amount;
    }

    public boolean spendActions(int amount)
    {
        if (amount < 0 || actions < amount)
        {
            return false;
        }

        actions -= amount;
        return true;
    }

    public boolean canStartMoveAction()
    {
        return canSpendActions(1) && moveActions > 0;
    }

    public boolean spendMoveAction()
    {
        if (!canStartMoveAction())
        {
            return false;
        }

        moveActions--;
        actions--;
        return true;
    }

    public boolean spendFreeActions(int amount)
    {
        if (amount < 0 || freeActions < amount)
        {
            return false;
        }

        freeActions -= amount;
        return true;
    }

    public int getActions()
    {
        return actions;
    }

    public int getFreeActions()
    {
        return freeActions;
    }

    public int getMoveActions()
    {
        return moveActions;
    }
}