package dev.keystone.adapter.v1211;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;

/** Simple textured particle for Keystone-registered types. */
public final class KeystoneSpriteParticle extends TextureSheetParticle {
    public KeystoneSpriteParticle(ClientLevel level, double x, double y, double z,
                                  double vx, double vy, double vz) {
        super(level, x, y, z, vx, vy, vz);
        this.lifetime = 16 + this.random.nextInt(8);
        this.gravity = -0.05f;
        this.friction = 0.86f;
        this.quadSize = 0.18f;
        this.xd = vx;
        this.yd = vy + 0.05;
        this.zd = vz;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
