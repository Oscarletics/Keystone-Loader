package dev.keystone.adapter.v26;

import dev.keystone.api.entity.MobModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

import java.util.ArrayList;
import java.util.List;

/** A box model built from a {@link MobModel}, with optional walk and look animation. */
public class KeystoneCustomModel extends EntityModel<LivingEntityRenderState> {
    private final List<ModelPart> legA = new ArrayList<>();
    private final List<ModelPart> legB = new ArrayList<>();
    private final List<ModelPart> heads = new ArrayList<>();

    public KeystoneCustomModel(ModelPart root, MobModel spec) {
        super(root);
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
    public void setupAnim(LivingEntityRenderState state) {
        float swing = (float) Math.cos(state.walkAnimationPos * 0.6662f) * 1.4f * state.walkAnimationSpeed;
        for (ModelPart p : legA) p.xRot = swing;
        for (ModelPart p : legB) p.xRot = -swing;
        float yaw = state.yRot * ((float) Math.PI / 180.0f);
        float pitch = state.xRot * ((float) Math.PI / 180.0f);
        for (ModelPart p : heads) { p.yRot = yaw; p.xRot = pitch; }
    }
}
