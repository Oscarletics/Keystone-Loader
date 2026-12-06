package com.example.starloom;

/** The API Starloom publishes for other mods as {@code starloom:api} (see {@code Mods.provide}). */
public final class StarloomApi {
    /**
     * @param who caller name
     * @return a greeting
     */
    public String greet(String who) {
        StarloomStats.API_CALLS.incrementAndGet();
        return "Starloom greets " + who;
    }

    /** @return how many times the loft has been woven since the game started */
    public int weaves() { return StarloomStats.WEAVE.get(); }
}
