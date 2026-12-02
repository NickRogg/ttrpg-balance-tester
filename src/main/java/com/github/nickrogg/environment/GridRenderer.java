
package com.github.nickrogg.environment;

/////////////////////////////////////////////////////////////////////////////////////
// script purpose: renders the battlefield grid as a readable console representation,
//                  displaying combatant positions and occupied spaces
/////////////////////////////////////////////////////////////////////////////////////

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.github.nickrogg.characters.Combatant;


public class GridRenderer
{
    public List<String> render(Grid grid, List<Combatant> combatants)
    {
        if (grid == null)
        {
            throw new IllegalArgumentException("Grid cannot be null.");
        }

        if (combatants == null)
        {
            throw new IllegalArgumentException("Combatants cannot be null.");
        }

        StringBuilder output = new StringBuilder();

        Map<Combatant, Character> symbols = assignSymbols(combatants);

        output.append("~~~ BATTLEFIELD ~~~\n\n");

        // column coordinates
        output.append("    ");

        for (int x = 0; x < grid.getWidth(); x++)
        {
            output.append(String.format("%2d ", x));
        }

        output.append("\n");

        // horizontal border
        output.append("  +");

        for (int x = 0; x < grid.getWidth(); x++)
        {
            output.append("---");
        }

        output.append("\n");

        // render each row
        for (int y = 0; y < grid.getHeight(); y++)
        {
            output.append(String.format("%2d |", y));

            for (int x = 0; x < grid.getWidth(); x++)
            {
                Position position = new Position(x, y);

                Combatant occupant = grid.getOccupant(position);

                if (occupant == null)
                {
                    output.append(" . ");
                }
                else if (!occupant.isAlive())
                {
                    output.append(" X ");
                }
                else
                {
                    Character symbol = symbols.get(occupant);

                    output.append(" ");
                    output.append(symbol);
                    output.append(" ");
                }
            }

            output.append("\n");
        }

        return List.of(output.toString().split("\n"));
    }

    private Map<Combatant, Character> assignSymbols(List<Combatant> combatants)
    {
        Map<Combatant, Character> symbols = new HashMap<>();

        String availableSymbols = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

        int index = 0;

        for (Combatant combatant : combatants)
        {
            if (combatant == null)
            {
                continue;
            }

            char symbol;

            if (index < availableSymbols.length())
            {
                symbol = availableSymbols.charAt(index);
            }
            else
            {
                symbol = '?';
            }

            symbols.put(combatant, symbol);

            index++;
        }

        return symbols;
    }
}
