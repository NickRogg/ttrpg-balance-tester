package com.github.nickrogg.simulation;

///////////////////////////////////////////////////////////////////////////////////
// script purpose: runs seeded encounters and aggregates their results
///////////////////////////////////////////////////////////////////////////////////

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.LongFunction;

public class SimulationRunner
{
    public SimulationResult run(SimulationConfig config, LongFunction<EncounterResult> encounterFactory)
    {
        if (config == null)
        {
            throw new IllegalArgumentException("Simulation config cannot be null.");
        }

        if (encounterFactory == null)
        {
            throw new IllegalArgumentException("Encounter factory cannot be null.");
        }

        int threadCount = Math.min(config.threads(), config.simulations());
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);

        try
        {
            List<Callable<EncounterResult>> tasks = new ArrayList<>();

            for (int i = 0; i < config.simulations(); i++)
            {
                long seed = config.baseSeed() + i;
                // Use a distinct seed per encounter while retaining result order.
                tasks.add(() -> encounterFactory.apply(seed));
            }

            List<Future<EncounterResult>> futures = executor.invokeAll(tasks);

            List<EncounterResult> results = new ArrayList<>();

            SimulationStatistics statistics = new SimulationStatistics();

            for (Future<EncounterResult> future : futures)
            {
                EncounterResult result = future.get();

                if (result == null)
                {
                    throw new IllegalStateException("Encounter factory returned a null result.");
                }

                results.add(result);
                statistics.record(result);
            }

            return new SimulationResult(List.copyOf(results), statistics);
        }
        catch (InterruptedException exception)
        {
            Thread.currentThread().interrupt();

            throw new RuntimeException("Simulation interrupted.", exception);
        }
        catch (ExecutionException exception)
        {
            throw new RuntimeException("Simulation failed.", exception.getCause());
        }
        finally
        {
            executor.shutdown();
        }
    }
}