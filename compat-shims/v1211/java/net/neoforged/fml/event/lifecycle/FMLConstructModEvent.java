package net.neoforged.fml.event.lifecycle;

/** Fired on each mod's bus once every mod is constructed, before registration. */
public class FMLConstructModEvent extends ParallelDispatchEvent { public FMLConstructModEvent(net.neoforged.fml.ModContainer c) { super(c); } }
