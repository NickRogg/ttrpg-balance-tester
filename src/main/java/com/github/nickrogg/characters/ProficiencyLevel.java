package com.github.nickrogg.characters;

///////////////////////////////////////////////////////////////////////////////
// script purpose: defines the available proficiency levels, ranging from
//                  base proficiency through master proficiency
///////////////////////////////////////////////////////////////////////////////


public enum ProficiencyLevel
{
    BASE, // add advantage equal to modifier
    NOVICE, // +2 challenge dice
    TRAINED, // +2 challenge dice
    PROFICIENT, // +2 challenge dice
    EXPERT, // +2 challenge dice
    MASTER // automatically place a die as maximum before rolling
}
