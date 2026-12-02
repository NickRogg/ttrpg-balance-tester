package com.github.nickrogg.simulation;

///////////////////////////////////////////////////////////////////////////////////
// script purpose: records encounter outcomes, logs, and weapon usage statistics
///////////////////////////////////////////////////////////////////////////////////

import java.util.List;
import java.util.Map;

public record EncounterResult(
    String winner,
    int turns,
    long totalDamage,
    int totalAttacks,
    int totalHits,
    int totalDeaths,
    List<String> combatLog,
    Map<String, WeaponUsage> weaponUsage
)
{
    public EncounterResult
    {
        if (winner == null)
        {
            winner = "Draw";
        }

        if (combatLog == null)
        {
            combatLog = List.of();
        }
        else
        {
            combatLog = List.copyOf(combatLog);
        }

        if (weaponUsage == null)
        {
            weaponUsage = Map.of();
        }
        else
        {
            for (Map.Entry<String, WeaponUsage> entry : weaponUsage.entrySet())
            {
                if (entry.getKey() == null || entry.getKey().isBlank() || entry.getValue() == null)
                {
                    throw new IllegalArgumentException("Weapon usage entries must have an ID and statistics.");
                }
            }

            weaponUsage = Map.copyOf(weaponUsage);
        }

        if (turns < 0 || totalDamage < 0 || totalAttacks < 0
            || totalHits < 0 || totalDeaths < 0 || totalHits > totalAttacks)
        {
            throw new IllegalArgumentException("Encounter statistics cannot be negative or inconsistent.");
        }
    }

    public EncounterResult(
        String winner,
        int turns,
        long totalDamage,
        int totalAttacks,
        int totalHits,
        int totalDeaths,
        List<String> combatLog
    )
    {
        this(winner, turns, totalDamage, totalAttacks, totalHits, totalDeaths, combatLog, Map.of());
    }

    public EncounterResult(String winner, int turns, List<String> combatLog)
    {
        this(winner, turns, 0, 0, 0, 0, combatLog, Map.of());
    }

    public record WeaponUsage(String name, long attacks, long hits, long effectiveDamage)
    {
        public WeaponUsage
        {
            if (name == null || name.isBlank())
            {
                throw new IllegalArgumentException("Weapon name cannot be blank.");
            }

            if (attacks < 0 || hits < 0 || effectiveDamage < 0 || hits > attacks)
            {
                throw new IllegalArgumentException("Weapon usage statistics are invalid.");
            }
        }
    }
}