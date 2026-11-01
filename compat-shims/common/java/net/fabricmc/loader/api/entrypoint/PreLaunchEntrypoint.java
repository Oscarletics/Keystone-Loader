package net.fabricmc.loader.api.entrypoint;
/** Runs before the game starts (Keystone: right before the main entrypoints). */
@FunctionalInterface public interface PreLaunchEntrypoint { void onPreLaunch(); }
