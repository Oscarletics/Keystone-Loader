package net.minecraftforge.network;

public enum NetworkDirection { PLAY_TO_SERVER, PLAY_TO_CLIENT, LOGIN_TO_SERVER, LOGIN_TO_CLIENT; public net.minecraftforge.fml.LogicalSide getReceptionSide() { return this == PLAY_TO_SERVER || this == LOGIN_TO_SERVER ? net.minecraftforge.fml.LogicalSide.SERVER : net.minecraftforge.fml.LogicalSide.CLIENT; } }
