package dev.keystone.adapter.v1211;

import dev.keystone.api.entity.MobModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;

import java.util.ArrayList;
import java.util.List;

/** A box model built from a {@link MobModel}, with optional walk and look animation. */
public class KeystoneCustomModel extends HierarchicalModel<KeystoneMob> {
    private final ModelPart root;
    private final List<ModelPart> legA = new ArrayList<>();
    private final List<ModelPart> legB = new ArrayList<>();
    private final List<ModelPart> heads = new ArrayList<>();

    public KeystoneCustomModel(ModelPart root, MobModel spec) {
        this.root = root;
        for (MobModel.Part p : spec.parts()) {
            ModelPart part = child(root, p.name());
            if (part == null) continue;
            if (p.swing() == MobModel.Swing.LEG_A) legA.add(part);
            else if (p.swing() == MobModel.Swing.LEG_B) legB.add(part);
            else if (p.swing() == MobModel.Swing.HEAD) heads.add(part);
        }
    }

    private static ModelPart child(ModelPart root, String name) {
        try { return root.getChild(name); }
        catch (Throwable t) { return null; }
    }

    @Override
    public ModelPart root() { return root; }

    @Override
    public void setupAnim(KeystoneMob entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        float swing = (float) Math.cos(limbSwing * 0.6662f) * 1.4f * limbSwingAmount;
        for (ModelPart p : legA) p.xRot = swing;
        for (ModelPart p : legB) p.xRot = -swing;
        float yaw = netHeadYaw * ((float) Math.PI / 180.0f);
        float pitch = headPitch * ((float) Math.PI / 180.0f);
        for (ModelPart p : heads) { p.yRot = yaw; p.xRot = pitch; }
    }
}
