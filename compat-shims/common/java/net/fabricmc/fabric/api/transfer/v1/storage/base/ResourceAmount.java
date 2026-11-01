package net.fabricmc.fabric.api.transfer.v1.storage.base;

/** A resource with an amount. */
public record ResourceAmount<T>(T resource, long amount) {}
