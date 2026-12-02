package com.github.nickrogg.actions.loading;

/////////////////////////////////////////////////////////////////////////////////////
// script purpose: loads action definitions from JSON resources,
//                  converting them into usable ActionDefinition objects
/////////////////////////////////////////////////////////////////////////////////////

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.nickrogg.actions.ActionDefinition;


public class ActionLoader
{
    private final ObjectMapper mapper;

    public ActionLoader()
    {
        mapper = new ObjectMapper();
    }

    public List<ActionDefinition> loadAll(String resourcePath)
    {
        try (InputStream stream = getClass().getResourceAsStream(resourcePath))
        {
            if (stream == null)
            {
                throw new IllegalArgumentException("Action file not found: " + resourcePath);
            }

            ActionLibrary library = mapper.readValue(stream, ActionLibrary.class);

            return library.actions();
        }
        catch (IOException exception)
        {
            throw new IllegalStateException("Failed to load actions: " + resourcePath, exception);
        }
    }
}