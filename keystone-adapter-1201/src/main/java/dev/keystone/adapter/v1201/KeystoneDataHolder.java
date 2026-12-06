package dev.keystone.adapter.v1201;

import dev.keystone.api.block.PersistentData;

/** Implemented by the entity mixin that stores Keystone persistent data. */
public interface KeystoneDataHolder {
    /** @return the persistent store, created on first use */
    PersistentData keystone$data();
}
