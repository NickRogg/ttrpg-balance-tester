package com.github.nickrogg.characters;

////////////////////////////////////////////////////////////////////////////////////
// script purpose: represents a player-controlled combatant, containing
//                  player-specific information such as level, race, and class
////////////////////////////////////////////////////////////////////////////////////


public class Player extends Combatant
{
    public int lvl;
    public String race;
    public String characterClass;
    public String archetype;

    public Player(String name, int hp, int ac)
    {
        // super means to use the parent's version of something, in this case, the constructor
        super(name, hp, ac);
    }
}
