package net.neoforged.neoforge.client.model.pipeline;

import com.mojang.blaze3d.platform.Transparency;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import dev.keystone.compat.neoforge.BakedQuadHooks;
import net.minecraft.util.ARGB;
import org.joml.Vector3f;

/**
 * Vertex consumer that builds a vanilla {@link BakedQuad} from four vertices, matching the official NeoForge 26.x
 * {@code QuadBakingVertexConsumer} API used by custom item/block models (e.g. Traveler's Backpack tank quads).
 */
public class QuadBakingVertexConsumer implements VertexConsumer {
    private final Vector3f[] positions = new Vector3f[4];
    private final long[] uvs = new long[4];
    private final int[] normals = new int[4];
    private final int[] colors = new int[4];
    private int vertexIndex;
    private boolean building;
    private int tintIndex;
    private Direction direction;
    private TextureAtlasSprite sprite;
    private ChunkSectionLayer chunkLayer;
    private RenderType itemRenderType;
    private RenderType itemGlintRenderType;
    private RenderType itemGlintSpecialRenderType;
    private Direction shadeOverride;
    private int lightEmission;
    private boolean ambientOcclusion;

    public QuadBakingVertexConsumer() {
        clear();
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        if (building) {
            if (++vertexIndex > 4) throw new IllegalStateException("Expected quad export after fourth vertex");
        }
        building = true;
        positions[vertexIndex].set(x, y, z);
        return this;
    }

    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        // Packed the same way vanilla packed vertex normals use (byte components in a 32-bit int).
        int xi = (int) (x * 127f) & 0xFF;
        int yi = (int) (y * 127f) & 0xFF;
        int zi = (int) (z * 127f) & 0xFF;
        normals[vertexIndex] = xi | (yi << 8) | (zi << 16);
        return this;
    }

    @Override
    public VertexConsumer setColor(int packedColor) {
        colors[vertexIndex] = packedColor;
        return this;
    }

    @Override
    public VertexConsumer setColor(int r, int g, int b, int a) {
        return setColor(ARGB.color(a, r, g, b));
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        uvs[vertexIndex] = UVPair.pack(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v) { return this; }

    @Override
    public VertexConsumer setUv2(int u, int v) { return this; }

    @Override
    public VertexConsumer setUv3(float u, float v) { return this; }

    @Override
    public VertexConsumer setLineWidth(float width) { return this; }

    public void setTintIndex(int tintIndex) { this.tintIndex = tintIndex; }

    public void setDirection(Direction direction) { this.direction = direction; }

    public void setSprite(Material.Baked material) {
        setSprite(material, material.forceTranslucent() ? Transparency.TRANSLUCENT : material.sprite().transparency());
    }

    public void setSprite(Material.Baked material, Transparency transparency) {
        RenderType item, glint, special;
        if (material.sprite().atlasLocation().equals(TextureAtlas.LOCATION_BLOCKS)) {
            boolean translucent = transparency.hasTranslucent();
            item = translucent ? Sheets.translucentBlockItemSheet() : Sheets.cutoutBlockItemSheet();
            glint = translucent ? Sheets.translucentBlockItemGlintSheet() : Sheets.cutoutBlockItemGlintSheet();
            special = translucent ? Sheets.translucentBlockItemGlintSpecialSheet() : Sheets.cutoutBlockItemGlintSpecialSheet();
        } else {
            boolean translucent = transparency.hasTranslucent();
            item = translucent ? Sheets.translucentItemSheet() : Sheets.cutoutItemSheet();
            glint = translucent ? Sheets.translucentItemGlintSheet() : Sheets.cutoutItemGlintSheet();
            special = translucent ? Sheets.translucentItemGlintSpecialSheet() : Sheets.cutoutItemGlintSpecialSheet();
        }
        setSprite(material.sprite(), ChunkSectionLayer.byTransparency(transparency), item, glint, special);
    }

    public void setSprite(TextureAtlasSprite sprite, ChunkSectionLayer chunkLayer, RenderType itemRenderType, RenderType itemGlintRenderType, RenderType itemGlintSpecialRenderType) {
        this.sprite = sprite;
        this.chunkLayer = chunkLayer;
        this.itemRenderType = itemRenderType;
        this.itemGlintRenderType = itemGlintRenderType;
        this.itemGlintSpecialRenderType = itemGlintSpecialRenderType;
    }

    public void setShadeOverride(Direction shadeOverride) { this.shadeOverride = shadeOverride; }

    public void setLightEmission(int lightEmission) { this.lightEmission = lightEmission; }

    public void setAmbientOcclusion(boolean ambientOcclusion) { this.ambientOcclusion = ambientOcclusion; }

    public BakedQuad bakeQuad() {
        return bakeQuad(null);
    }

    public BakedQuad bakeQuad(ModelBaker.Interner interner) {
        if (!building || ++vertexIndex != 4) {
            throw new IllegalStateException("Not enough vertices available. Vertices in buffer: " + vertexIndex);
        }
        if (sprite == null) throw new IllegalStateException("No sprite set");
        if (chunkLayer == null) throw new IllegalStateException("No ChunkSectionLayer set");
        if (itemRenderType == null) throw new IllegalStateException("No item RenderType set");
        if (itemGlintRenderType == null) throw new IllegalStateException("No item glint RenderType set");
        if (itemGlintSpecialRenderType == null) throw new IllegalStateException("No item glint special RenderType set");
        BakedQuad.MaterialInfo materialInfo = new BakedQuad.MaterialInfo(
                sprite, chunkLayer, itemRenderType, itemGlintRenderType, itemGlintSpecialRenderType,
                tintIndex, shadeOverride, lightEmission);
        BakedQuadHooks.ambientOcclusion(materialInfo, ambientOcclusion);
        if (interner != null) materialInfo = interner.materialInfo(materialInfo);
        if (interner != null) BakedQuadHooks.ambientOcclusion(materialInfo, ambientOcclusion);
        BakedQuad quad = new BakedQuad(
                positions[0], positions[1], positions[2], positions[3],
                uvs[0], uvs[1], uvs[2], uvs[3],
                direction, materialInfo);
        clear();
        return quad;
    }

    private void clear() {
        vertexIndex = 0;
        building = false;
        Arrays.setAll(positions, i -> new Vector3f());
        Arrays.fill(uvs, 0L);
        Arrays.fill(normals, 0);
        Arrays.fill(colors, 0xFFFFFFFF);
        direction = Direction.DOWN;
        sprite = null;
        chunkLayer = null;
        itemRenderType = null;
        itemGlintRenderType = null;
        itemGlintSpecialRenderType = null;
        shadeOverride = null;
        lightEmission = 0;
        ambientOcclusion = true;
        tintIndex = -1;
    }
}
