package com.example.glowberries;

/** The API glowberries publishes for other mods as {@code glowberries:api} (see {@code Mods.provide}). */
public final class GlowApi {
    /**
     * @param who caller name
     * @return a greeting
     */
    public String greet(String who) {
        GlowStats.API_CALLS.incrementAndGet();
        return "Glow Berries greets " + who;
    }

    /** @return pies a /glow command gives */
    public int pieCount() { return 1; }
}
