package com.github.nickrogg.simulation;

///////////////////////////////////////////////////////////////////////////////////
// script purpose: bundles encounter outcomes with aggregate simulation statistics
///////////////////////////////////////////////////////////////////////////////////

import java.util.List;

public record SimulationResult(List<EncounterResult> encounters, SimulationStatistics statistics)
{
    public SimulationResult
    {
        if (encounters == null)
        {
            throw new IllegalArgumentException("Encounter results cannot be null.");
        }

        if (statistics == null)
        {
            throw new IllegalArgumentException("Simulation statistics cannot be null.");
        }

        encounters = List.copyOf(encounters);
    }
}