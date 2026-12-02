
package com.github.nickrogg.combat;

///////////////////////////////////////////////////////////////////////////////////
// script purpose: records roll results and success degrees for action targets
///////////////////////////////////////////////////////////////////////////////////

import java.util.ArrayList;
import java.util.List;

import com.github.nickrogg.characters.Combatant;

public record ActionResult(List<TargetResult> targets)
{
    public static Degree degreeFor(int successes, int requiredSuccesses)
    {
        if (successes < 0 || requiredSuccesses < 0)
        {
            throw new IllegalArgumentException("Success counts and targets cannot be negative.");
        }

        // Two successes beyond the target set a critical result in either direction.
        if (successes >= requiredSuccesses + 2)
        {
            return Degree.CRITICAL_SUCCESS;
        }

        if (successes >= requiredSuccesses)
        {
            return Degree.SUCCESS;
        }

        if (successes <= requiredSuccesses - 2)
        {
            return Degree.CRITICAL_FAILURE;
        }

        return Degree.FAILURE;
    }

    public ActionResult
    {
        if (targets == null)
        {
            targets = List.of();
        }
        else
        {
            targets = List.copyOf(targets);
        }
    }

    public int getTotalSuccesses()
    {
        return targets.stream().mapToInt(TargetResult::successes).sum();
    }

    public int getTotalHits()
    {
        return (int) targets.stream().filter(TargetResult::hit).count();
    }

    public List<Combatant> getHitTargets()
    {
        return targets.stream().filter(TargetResult::hit).map(TargetResult::target).toList();
    }

    public List<Combatant> getMissedTargets()
    {
        return targets.stream().filter(result -> !result.hit()).map(TargetResult::target).toList();
    }

    public boolean hasHits()
    {
        return targets.stream().anyMatch(TargetResult::hit);
    }

    public enum Degree
    {
        CRITICAL_FAILURE,
        FAILURE,
        SUCCESS,
        CRITICAL_SUCCESS
    }

    public record TargetResult(
        Combatant target,
        List<int[]> rollsBefore,
        List<int[]> rolls,
        int successes,
        int requiredSuccesses,
        Degree degree
    )
    {
        public TargetResult
        {
            if (target == null)
            {
                throw new IllegalArgumentException("Target cannot be null.");
            }

            if (degree == null)
            {
                throw new IllegalArgumentException("Result degree cannot be null.");
            }

            rollsBefore = copyRolls(rollsBefore);
            rolls = copyRolls(rolls);
        }

        public boolean hit()
        {
            return degree == Degree.SUCCESS || degree == Degree.CRITICAL_SUCCESS;
        }

        private static List<int[]> copyRolls(List<int[]> source)
        {
            if (source == null)
            {
                return List.of();
            }

            List<int[]> copy = new ArrayList<>();

            for (int[] roll : source)
            {
                copy.add(roll.clone());
            }

            return List.copyOf(copy);
        }

        @Override
        public List<int[]> rollsBefore()
        {
            return copyRolls(rollsBefore);
        }

        @Override
        public List<int[]> rolls()
        {
            return copyRolls(rolls);
        }
    }
}
