package net.neoforged.fml.javafmlmod;

import net.neoforged.fml.ModContainer;
import net.neoforged.neoforgespi.language.IModInfo;
/** The container type of Java NeoForge mods. */
public abstract class FMLModContainer extends ModContainer {
    protected FMLModContainer(IModInfo info) { super(info); }
}
