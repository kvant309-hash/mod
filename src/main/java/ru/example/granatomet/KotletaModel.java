package ru.example.granatomet;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

public class KotletaModel<T extends Entity> extends EntityModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(new ResourceLocation(GranatometMod.MOD_ID, "kotleta"), "main");
    private final ModelPart kotleta;

    public KotletaModel(ModelPart root) { this.kotleta = root.getChild("котлета"); }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition kotleta = root.addOrReplaceChild("котлета", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-20.0F, -19.0F, -19.0F, 39.0F, 39.0F, 39.0F)
                .texOffs(156, 0).addBox(19.0F, -19.0F, -19.0F, 5.0F, 39.0F, 39.0F)
                .texOffs(0, 166).addBox(-25.0F, -19.0F, -19.0F, 5.0F, 39.0F, 39.0F)
                .texOffs(0, 78).addBox(-20.0F, -24.0F, -19.0F, 39.0F, 5.0F, 39.0F)
                .texOffs(0, 122).addBox(-20.0F, 20.0F, -19.0F, 39.0F, 5.0F, 39.0F),
                PartPose.offset(0.0F, -1.0F, 0.0F));
        kotleta.addOrReplaceChild("cube_r1", CubeListBuilder.create().texOffs(156, 156)
                .addBox(1.0F, -15.0F, -18.0F, 5.0F, 39.0F, 39.0F),
                PartPose.offsetAndRotation(-2.0F, -4.0F, 26.0F, 0.0F, 1.5708F, 0.0F));
        kotleta.addOrReplaceChild("cube_r2", CubeListBuilder.create().texOffs(156, 78)
                .addBox(1.0F, -15.0F, -18.0F, 5.0F, 39.0F, 39.0F),
                PartPose.offsetAndRotation(-2.0F, -4.0F, -18.0F, 0.0F, 1.5708F, 0.0F));
        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        if (entity instanceof KotletaEntity meteor && meteor.getPhase() == 2)
            kotleta.xRot = ageInTicks * (float)(Math.PI * 2.0 / 100.0);
        else kotleta.xRot = 0.0F;
    }

    @Override public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay,
                                         float red, float green, float blue, float alpha) {
        kotleta.render(pose, buffer, light, overlay, red, green, blue, alpha);
    }
}
