package com.github.nickrogg.characters;

////////////////////////////////////////////////////////////////////////////////////
// script purpose: represents a monster combatant, containing monster-specific
//                  properties and mechanics such as legendary actions
////////////////////////////////////////////////////////////////////////////////////


public class Monster extends Combatant
{
    public int legendaryActions;

    public Monster(String name, int hp, int ac)
    {
        super(name, hp, ac);
    }
}
