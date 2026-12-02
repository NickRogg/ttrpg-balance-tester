package com.github.nickrogg.actions.effects;

import com.github.nickrogg.actions.ActionContext;

/////////////////////////////////////////////////////////////////////////////////////
// script purpose: interface for all ability effects, allowing abilities to
//                  implement different mechanics through a shared apply method
/////////////////////////////////////////////////////////////////////////////////////


// interface allows this "class" to, one, serve as one of many possible classes a thing could belong to when you ordinarily can only do one
// and, two, means every ability written from now on promises to provide an "apply()" method, but can implement that method in any way. This allows freedom in what separate ability effects do
public interface ActionEffectDefinition
{
    void apply(ActionContext context, EffectDefinition definition);
}
