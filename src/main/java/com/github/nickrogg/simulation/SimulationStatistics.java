package com.github.nickrogg.simulation;

///////////////////////////////////////////////////////////////////////////////////
// script purpose: aggregates combat outcomes and weapon performance metrics
///////////////////////////////////////////////////////////////////////////////////

import java.util.Map;
import java.util.TreeMap;

public class SimulationStatistics
{
    private final Map<String, Integer> wins = new TreeMap<>();
    private final Map<String, EncounterResult.WeaponUsage> weaponUsage = new TreeMap<>();

    private long totalTurns;
    private long totalDamage;
    private long totalAttacks;
    private long totalHits;
    private long totalDeaths;

    private double meanTurns;
    private double turnSquaredDifferences;

    private int draws;
    private int simulations;

    public void record(EncounterResult result)
    {
        if (result == null)
        {
            throw new IllegalArgumentException("Encounter result cannot be null.");
        }

        simulations++;

        if (result.winner().equals("Draw"))
        {
            draws++;
        }
        else
        {
            wins.merge(result.winner(), 1, Integer::sum);
        }

        totalTurns += result.turns();
        totalDamage += result.totalDamage();
        totalAttacks += result.totalAttacks();
        totalHits += result.totalHits();
        totalDeaths += result.totalDeaths();

        for (Map.Entry<String, EncounterResult.WeaponUsage> entry : result.weaponUsage().entrySet())
        {
            recordWeaponUsage(entry.getKey(), entry.getValue());
        }

        // Update the mean and variance incrementally without storing every turn count.
        double difference = result.turns() - meanTurns;
        meanTurns += difference / simulations;
        turnSquaredDifferences += difference * (result.turns() - meanTurns);
    }

    public int getSimulations()
    {
        return simulations;
    }

    public int getDraws()
    {
        return draws;
    }

    public int getWins(String team)
    {
        return wins.getOrDefault(team, 0);
    }

    public void registerTeam(String team)
    {
        if (team == null || team.isBlank())
        {
            throw new IllegalArgumentException("Team name cannot be blank.");
        }

        wins.putIfAbsent(team, 0);
    }

    public double getWinRate(String team)
    {
        return percentage(getWins(team), simulations);
    }

    public double getDrawRate()
    {
        return percentage(draws, simulations);
    }

    public double getAverageTurns()
    {
        return average(totalTurns, simulations);
    }

    public double getStandardDeviationTurns()
    {
        if (simulations < 2)
        {
            return 0.0;
        }

        return Math.sqrt(turnSquaredDifferences / (simulations - 1));
    }

    public double getAverageDamage()
    {
        return average(totalDamage, simulations);
    }

    public double getAverageAttacks()
    {
        return average(totalAttacks, simulations);
    }

    public double getAverageHits()
    {
        return average(totalHits, simulations);
    }

    public double getAverageDamagePerAttack()
    {
        return average(totalDamage, totalAttacks);
    }

    public double getAverageDamagePerHit()
    {
        return average(totalDamage, totalHits);
    }

    public double getAverageDeaths()
    {
        return average(totalDeaths, simulations);
    }

    public double getHitRate()
    {
        return percentage(totalHits, totalAttacks);
    }

    public long getTotalDamage()
    {
        return totalDamage;
    }

    public long getTotalAttacks()
    {
        return totalAttacks;
    }

    public long getTotalHits()
    {
        return totalHits;
    }

    public long getTotalDeaths()
    {
        return totalDeaths;
    }

    public Map<String, Integer> getWins()
    {
        return Map.copyOf(wins);
    }

    public Map<String, EncounterResult.WeaponUsage> getWeaponUsage()
    {
        return Map.copyOf(weaponUsage);
    }

    public void printReport()
    {
        System.out.println("\n=== SIMULATION REPORT ===");
        System.out.println("Simulations: " + simulations);

        for (Map.Entry<String, Integer> entry : wins.entrySet())
        {
            System.out.printf(
                "%s wins: %d (%.2f%%)%n",
                entry.getKey(),
                entry.getValue(),
                getWinRate(entry.getKey())
            );
        }

        System.out.printf("Draws: %d (%.2f%%)%n", draws, getDrawRate());
        System.out.printf("Average rounds: %.2f%n", getAverageTurns());
        System.out.printf("Round standard deviation: %.2f%n", getStandardDeviationTurns());
        System.out.printf("Average damage: %.2f%n", getAverageDamage());
        System.out.printf("Average attacks: %.2f%n", getAverageAttacks());
        System.out.printf("Average hits: %.2f%n", getAverageHits());
        System.out.printf("Hit rate: %.2f%%%n", getHitRate());
        System.out.printf("Total attacks: %d%n", totalAttacks);
        System.out.printf("Total hits: %d%n", totalHits);
        System.out.printf("Total effective damage: %d%n", totalDamage);
        System.out.printf("Effective damage per attack: %.2f%n", getAverageDamagePerAttack());
        System.out.printf("Effective damage per hit: %.2f%n", getAverageDamagePerHit());
        System.out.printf("Average deaths: %.2f%n", getAverageDeaths());

        if (!weaponUsage.isEmpty())
        {
            System.out.println("\n=== WEAPON PERFORMANCE ===");

            for (Map.Entry<String, EncounterResult.WeaponUsage> entry : weaponUsage.entrySet())
            {
                EncounterResult.WeaponUsage usage = entry.getValue();
                System.out.printf(
                    "%s [%s]: attacks %d | hits %d (%.2f%%) | effective damage %d"
                    + " | damage/attack %.2f | damage/hit %.2f%n",
                    usage.name(),
                    entry.getKey(),
                    usage.attacks(),
                    usage.hits(),
                    percentage(usage.hits(), usage.attacks()),
                    usage.effectiveDamage(),
                    average(usage.effectiveDamage(), usage.attacks()),
                    average(usage.effectiveDamage(), usage.hits())
                );
            }
        }
    }

    private void recordWeaponUsage(String weaponId, EncounterResult.WeaponUsage added)
    {
        weaponUsage.merge(weaponId, added, (current, next) ->
        {
            if (!current.name().equals(next.name()))
            {
                throw new IllegalStateException("A weapon ID cannot have multiple display names.");
            }

            return new EncounterResult.WeaponUsage(
                current.name(),
                current.attacks() + next.attacks(),
                current.hits() + next.hits(),
                current.effectiveDamage() + next.effectiveDamage()
            );
        });
    }

    private double average(long total, long count)
    {
        if (count == 0)
        {
            return 0.0;
        }

        return (double) total / count;
    }

    private double percentage(long part, long whole)
    {
        if (whole == 0)
        {
            return 0.0;
        }

        return 100.0 * part / whole;
    }
}
