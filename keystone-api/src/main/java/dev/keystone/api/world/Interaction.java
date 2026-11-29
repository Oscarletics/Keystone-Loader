package dev.keystone.api.world;

/** Result of a use/interact handler. */
public enum Interaction {
    /** Let vanilla / later listeners continue. */ PASS,
    /** The action succeeded; swing the hand. */ SUCCESS,
    /** The action failed; do not continue. */ FAIL,
    /** Consumed, no swing. */ CONSUME
}
