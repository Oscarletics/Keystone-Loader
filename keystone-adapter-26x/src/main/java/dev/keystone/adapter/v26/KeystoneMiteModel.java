package dev.keystone.adapter.v26;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** A small four-legged mite used for every Keystone mob on 26.x. */
public class KeystoneMiteModel extends EntityModel<LivingEntityRenderState> {
    private final ModelPart legFL, legFR, legBL, legBR;

    public KeystoneMiteModel(ModelPart root) {
        super(root);
        this.legFL = root.getChild("leg_fl");
        this.legFR = root.getChild("leg_fr");
        this.legBL = root.getChild("leg_bl");
        this.legBR = root.getChild("leg_br");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0f, 0.0f, -3.0f, 6.0f, 4.0f, 6.0f),
                PartPose.offset(0.0f, 20.0f, 0.0f));
        root.addOrReplaceChild("leg_fl", CubeListBuilder.create().texOffs(24, 0).addBox(-1.0f, 0.0f, -1.0f, 2.0f, 3.0f, 2.0f),
                PartPose.offset(-2.5f, 21.0f, -2.5f));
        root.addOrReplaceChild("leg_fr", CubeListBuilder.create().texOffs(24, 0).addBox(-1.0f, 0.0f, -1.0f, 2.0f, 3.0f, 2.0f),
                PartPose.offset(2.5f, 21.0f, -2.5f));
        root.addOrReplaceChild("leg_bl", CubeListBuilder.create().texOffs(24, 0).addBox(-1.0f, 0.0f, -1.0f, 2.0f, 3.0f, 2.0f),
                PartPose.offset(-2.5f, 21.0f, 2.5f));
        root.addOrReplaceChild("leg_br", CubeListBuilder.create().texOffs(24, 0).addBox(-1.0f, 0.0f, -1.0f, 2.0f, 3.0f, 2.0f),
                PartPose.offset(2.5f, 21.0f, 2.5f));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(LivingEntityRenderState state) {
        float swing = (float) Math.cos(state.walkAnimationPos * 0.6662f) * 1.4f * state.walkAnimationSpeed;
        legFL.xRot = swing;
        legBR.xRot = swing;
        legFR.xRot = -swing;
        legBL.xRot = -swing;
    }
}
