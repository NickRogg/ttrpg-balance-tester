package com.github.nickrogg.simulation;

///////////////////////////////////////////////////////////////////////////////////
// script purpose: stores simulation count, thread count, and base random seed
///////////////////////////////////////////////////////////////////////////////////

public record SimulationConfig(int simulations, int threads, long baseSeed)
{
    public SimulationConfig
    {
        if (simulations <= 0)
        {
            throw new IllegalArgumentException("Simulation count must be positive.");
        }

        if (threads <= 0)
        {
            throw new IllegalArgumentException("Thread count must be positive.");
        }
    }
}