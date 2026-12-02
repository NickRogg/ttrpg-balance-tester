package com.github.nickrogg.actions.effects;

///////////////////////////////////////////////////////////////////////////////////
// script purpose: loads weapon keyword definitions from a JSON resource
///////////////////////////////////////////////////////////////////////////////////

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import com.fasterxml.jackson.databind.ObjectMapper;

public class WeaponKeywordLoader
{
    private final ObjectMapper mapper = new ObjectMapper();

    public List<WeaponKeywordDefinition> loadAll(String resourcePath)
    {
        try (InputStream stream = getClass().getResourceAsStream(resourcePath))
        {
            if (stream == null)
            {
                throw new IllegalArgumentException("Keyword file not found: " + resourcePath);
            }

            WeaponKeywordLibrary library = mapper.readValue(stream, WeaponKeywordLibrary.class);
            return library.keywords();
        }
        catch (IOException exception)
        {
            throw new IllegalStateException("Failed to load keywords: " + resourcePath, exception);
        }
    }
}
