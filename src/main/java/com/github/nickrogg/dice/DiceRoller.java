package com.github.nickrogg.dice;

////////////////////////////////////////////////////////////////////////////////////
// script purpose: handles all dice rolling, including advantage,
//                  disadvantage, and automatically maximizing individual dice
////////////////////////////////////////////////////////////////////////////////////

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;


public class DiceRoller
{
    private final Random random;

    public DiceRoller()
    {
        random = new Random();
    }

    public DiceRoller(long seed)
    {
        random = new Random(seed);
    }

    public DiceResult roll(Map<Integer, Integer> dicePool, int advantage, int disadvantage, int automaticMaxes)
    {
        if (advantage < 0 || disadvantage < 0 || automaticMaxes < 0)
        {
            throw new IllegalArgumentException("Roll parameters cannot be negative.");
        }

        List<int[]> rolls = new ArrayList<>();

        // roll each die type the determined number of times, then store {current roll, die maximum}
        for (Map.Entry<Integer, Integer> entry : dicePool.entrySet())
        {
            int dieMax = entry.getKey();
            int quantity = entry.getValue();

            for (int i = 0; i < quantity; i++)
            {
                rolls.add(new int[] {random.nextInt(dieMax) + 1, dieMax});
            }
        }

        // automatically maximize dice with the greatest difference from their maximum
        rolls.sort((a, b) ->
        {
            int differenceA = a[1] - a[0];
            int differenceB = b[1] - b[0];

            return Integer.compare(differenceB, differenceA);
        });

        int maxesToApply = Math.min(automaticMaxes, rolls.size());

        for (int i = 0; i < maxesToApply; i++)
        {
            rolls.get(i)[0] = rolls.get(i)[1];
        }

        // store rolls before advantage/disadvantage
        List<int[]> rollsBefore = new ArrayList<>();

        for (int[] roll : rolls)
        {
            rollsBefore.add(roll.clone());
        }

        int netAdvantage = advantage - disadvantage;

        if (netAdvantage > 0)
        {
            // advantage: increase highest rolls first
            while (netAdvantage > 0)
            {
                // sort reverse
                rolls.sort((a, b) -> Integer.compare(b[0], a[0]));

                boolean changed = false;

                for (int[] roll : rolls)
                {
                    if (roll[0] < roll[1])
                    {
                        roll[0]++;
                        netAdvantage--;
                        changed = true;
                        break;
                    }
                }

                if (!changed)
                {
                    break;
                }
            }
        }
        else if (netAdvantage < 0)
        {
            int remainingDisadvantage = -netAdvantage;

            while (remainingDisadvantage > 0)
            {
                rolls.sort((a, b) -> Integer.compare(b[0], a[0]));

                int[] target = null;

                // target dice at their maximum...
                for (int[] roll : rolls)
                {
                    if (roll[0] == roll[1])
                    {
                        target = roll;
                        break;
                    }
                }

                // ...otherwise target highest rolls
                if (target == null)
                {
                    for (int[] roll : rolls)
                    {
                        if (roll[0] > 1)
                        {
                            target = roll;
                            break;
                        }
                    }
                }

                if (target == null)
                {
                    break;
                }

                target[0]--;
                remainingDisadvantage--;
            }
        }

        return new DiceResult(rollsBefore, rolls);
    }

    public int countSuccesses(List<int[]> rolls)
    {
        int successes = 0;

        for (int[] roll : rolls)
        {
            if (roll[0] == roll[1])
            {
                successes++;
            }
        }

        return successes;
    }


    // stores the results of an individual dice roll
    public record DiceResult(List<int[]> rollsBefore, List<int[]> rolls)
    {
        public DiceResult
        {
            rollsBefore = copyRolls(rollsBefore);
            rolls = copyRolls(rolls);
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
                if (roll == null || roll.length != 2)
                {
                    throw new IllegalArgumentException("Each roll must contain a result and a die maximum.");
                }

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