package net.neoforged.neoforge.client.extensions.common;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.level.block.Block;

public interface IClientBlockExtensions {
    IClientBlockExtensions DEFAULT = new IClientBlockExtensions() {};
    Map<Block, IClientBlockExtensions> KEYSTONE$BY_BLOCK = new ConcurrentHashMap<>();
    static IClientBlockExtensions of(Block block) { return KEYSTONE$BY_BLOCK.getOrDefault(block, DEFAULT); }
}
