package dev.keystone.api.entity;

/** Attribute values for a custom mob. Unset values keep the vanilla mob defaults. */
public final class EntityAttributes {
    private final Double health, movementSpeed, followRange, attackDamage, armor;

    private EntityAttributes(Builder b) {
        health = b.health; movementSpeed = b.movementSpeed; followRange = b.followRange;
        attackDamage = b.attackDamage; armor = b.armor;
    }

    /**
     * @return builder
     */
    public static Builder builder() { return new Builder(); }

    /** @return max health, or {@code null} to keep the default */ public Double health() { return health; }
    /** @return movement speed, or {@code null} */ public Double movementSpeed() { return movementSpeed; }
    /** @return follow range, or {@code null} */ public Double followRange() { return followRange; }
    /** @return attack damage, or {@code null} */ public Double attackDamage() { return attackDamage; }
    /** @return armour, or {@code null} */ public Double armor() { return armor; }

    /** Builder. */
    public static final class Builder {
        private Double health, movementSpeed, followRange, attackDamage, armor;
        private Builder() {}
        /** @param v max health @return this */ public Builder health(double v) { health = Double.valueOf(v); return this; }
        /** @param v movement speed @return this */ public Builder movementSpeed(double v) { movementSpeed = Double.valueOf(v); return this; }
        /** @param v follow range @return this */ public Builder followRange(double v) { followRange = Double.valueOf(v); return this; }
        /** @param v attack damage @return this */ public Builder attackDamage(double v) { attackDamage = Double.valueOf(v); return this; }
        /** @param v armour @return this */ public Builder armor(double v) { armor = Double.valueOf(v); return this; }
        /** @return an immutable attributes object */ public EntityAttributes build() { return new EntityAttributes(this); }
    }
}
