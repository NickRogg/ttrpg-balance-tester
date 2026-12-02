package com.github.nickrogg.actions.effects;

///////////////////////////////////////////////////////////////////////////////////
// script purpose: stores weapon keyword definitions loaded from a resource
///////////////////////////////////////////////////////////////////////////////////

import java.util.List;

public record WeaponKeywordLibrary(List<WeaponKeywordDefinition> keywords)
{
    public WeaponKeywordLibrary
    {
        if (keywords == null)
        {
            keywords = List.of();
        }
        else
        {
            keywords = List.copyOf(keywords);
        }
    }
}
