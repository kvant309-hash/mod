package ru.example.granatomet;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Jacket geometry/UVs from the latest supplied Blockbench model.
 * лр = left arm, пр = right arm. Model is raised 2 pixels from source placement. */
public final class AdidasJacketModel {
    private final ModelPart torso;
    private final ModelPart leftSleeve;
    private final ModelPart rightSleeve;

    public AdidasJacketModel(ModelPart root) {
        torso = root.getChild("puzo");
        leftSleeve = root.getChild("лр");
        rightSleeve = root.getChild("пр");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        var root = mesh.getRoot();
        CubeDeformation shell = new CubeDeformation(0.25F);

        // Source torso: 8x11x5, UV (0,0). Raised 2 px.
        root.addOrReplaceChild("puzo", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.0F, -0.75F, -2.75F, 8.0F, 11.0F, 5.0F, shell),
                PartPose.ZERO);

        // Source лр (left arm): 5x11x5, UV (0,16), converted to left-arm local coordinates.
        root.addOrReplaceChild("лр", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-1.0F, -0.75F, -2.75F, 5.0F, 11.0F, 5.0F, shell),
                PartPose.ZERO);

        // Source пр (right arm): 5x11x5, UV (20,16), converted to right-arm local coordinates.
        root.addOrReplaceChild("пр", CubeListBuilder.create()
                .texOffs(20, 16).addBox(-4.0F, -0.75F, -2.75F, 5.0F, 11.0F, 5.0F, shell),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 64, 64);
    }

    public void renderTorso(PoseStack poseStack, VertexConsumer consumer, int packedLight) {
        torso.render(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY);
    }

    public void renderSleeve(boolean leftArm, PoseStack poseStack, VertexConsumer consumer, int packedLight) {
        ModelPart sleeve = leftArm ? leftSleeve : rightSleeve;
        // The player arm pivot is at y=2; cancel it so model coordinates stay in body space.
        sleeve.x = 0.0F;
        sleeve.y = -2.0F;
        sleeve.z = 0.0F;
        sleeve.xRot = sleeve.yRot = sleeve.zRot = 0.0F;
        sleeve.render(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY);
    }
}
