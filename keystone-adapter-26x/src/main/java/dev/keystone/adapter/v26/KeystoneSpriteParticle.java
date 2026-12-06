package dev.keystone.adapter.v26;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/** Simple textured particle for Keystone-registered types on 26.x. */
public final class KeystoneSpriteParticle extends SingleQuadParticle {
    public KeystoneSpriteParticle(ClientLevel level, double x, double y, double z,
                                  double vx, double vy, double vz, TextureAtlasSprite sprite) {
        super(level, x, y, z, vx, vy, vz, sprite);
        this.lifetime = 16 + this.random.nextInt(8);
        this.gravity = -0.05f;
        this.friction = 0.86f;
        this.quadSize = 0.18f;
        this.xd = vx;
        this.yd = vy + 0.05;
        this.zd = vz;
    }

    @Override
    public Layer getLayer() {
        return this.sprite != null ? Layer.bySprite(this.sprite) : Layer.TRANSLUCENT;
    }
}
