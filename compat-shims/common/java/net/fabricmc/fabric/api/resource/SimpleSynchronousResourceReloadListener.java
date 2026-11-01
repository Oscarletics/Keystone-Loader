package net.fabricmc.fabric.api.resource;

import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

/** Synchronous reload listener. */
public interface SimpleSynchronousResourceReloadListener extends IdentifiableResourceReloadListener, ResourceManagerReloadListener {}
