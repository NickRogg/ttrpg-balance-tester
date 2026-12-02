package com.github.nickrogg.characters;

////////////////////////////////////////////////////////////////////////////////////////
// script purpose: stores and manages a combatant's proficiencies,
//                  allowing individual proficiencies to be retrieved and modified
////////////////////////////////////////////////////////////////////////////////////////

import java.util.HashMap;
import java.util.Map;


public class ProficiencySet
{
    // Store proficiencies by name so each character can use the skills relevant to its build.
    private final Map<String, Proficiency> proficiencies;

    public ProficiencySet()
    {
        proficiencies = new HashMap<>();
    }

    public void setProficiency(String proficiencyName, ProficiencyLevel level, boolean expertise)
    {
        proficiencies.put(proficiencyName.toLowerCase(), new Proficiency(level, expertise));
    }

    public Proficiency getProficiency(String proficiencyName)
    {
        return proficiencies.getOrDefault(proficiencyName.toLowerCase(), new Proficiency(ProficiencyLevel.BASE, false));
    }

    public boolean hasExpertise(String proficiencyName)
    {
        return getProficiency(proficiencyName).hasExpertise();
    }
}
