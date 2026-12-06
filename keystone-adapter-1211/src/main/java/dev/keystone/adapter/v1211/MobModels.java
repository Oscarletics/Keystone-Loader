package dev.keystone.adapter.v1211;

import dev.keystone.api.entity.EntityDefinition;
import dev.keystone.api.entity.MobModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Bakes a {@link MobModel} into a vanilla layer definition. */
public final class MobModels {
    private MobModels() {}

    public static MobModel resolve(EntityDefinition d) {
        return d != null && d.model() != null ? d.model() : MobModel.mite();
    }

    public static LayerDefinition layer(MobModel model) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        for (MobModel.Part p : model.parts()) {
            root.addOrReplaceChild(p.name(),
                    CubeListBuilder.create().texOffs(p.u(), p.v())
                            .addBox(p.originX(), p.originY(), p.originZ(), p.width(), p.height(), p.depth()),
                    PartPose.offset(p.pivotX(), p.pivotY(), p.pivotZ()));
        }
        return LayerDefinition.create(mesh, model.textureWidth(), model.textureHeight());
    }
}
