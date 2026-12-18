package ru.example.granatomet;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * Renders the player's skin on the two arm shapes authored in the original
 * Finskiy ICE Blockbench model. The authored RH/LH cuboids are 4x12x4; their
 * pivots and rotations below are taken from those cuboids, rather than guessed
 * from the vanilla player arm orientation.
 */
public final class FinskiyIceHandsLayer extends GeoRenderLayer<FinskiyIceItem> {
    private PlayerModel<AbstractClientPlayer> classicModel;
    private PlayerModel<AbstractClientPlayer> slimModel;

    // Original Blockbench RH cuboid: origin [-9.62393, 13.72324, 8.07687],
    // size [4, 12, 4], pivot [-7.75, 14, 10], rotation [85.61003, -22.29711, -3.09472].
    private static final ArmShape RIGHT_SHAPE = new ArmShape(
            -7.75F, 14.0F, 10.0F,
            -9.62393F, 13.72324F, 8.07687F,
            4.0F, 12.0F, 4.0F,
            85.61003F, -22.29711F, -3.09472F);

    // Original Blockbench LH cuboid: origin [1.12607, 10.12324, 2.07687],
    // size [4, 12, 4], pivot [3, 10.4, 4], rotation [80.79326, 15.1048, -5.86117].
    private static final ArmShape LEFT_SHAPE = new ArmShape(
            3.0F, 10.4F, 4.0F,
            1.12607F, 10.12324F, 2.07687F,
            4.0F, 12.0F, 4.0F,
            80.79326F, 15.1048F, -5.86117F);

    public FinskiyIceHandsLayer(GeoRenderer<FinskiyIceItem> renderer) {
        super(renderer);
    }

    @Override
    public void renderForBone(PoseStack poseStack, FinskiyIceItem animatable, GeoBone bone,
                              RenderType renderType, MultiBufferSource bufferSource,
                              VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
        String boneName = bone.getName();
        if (!"RH".equals(boneName) && !"LH".equals(boneName)) return;

        Minecraft minecraft = Minecraft.getInstance();
        AbstractClientPlayer player = minecraft.player;
        if (player == null || !minecraft.options.getCameraType().isFirstPerson()
                || minecraft.screen != null || FinskiyIceClient.isRenderingScreen() || minecraft.level == null
                || !player.getMainHandItem().is(GranatometMod.FINSKIY_ICE.get())) return;

        boolean slim = "slim".equals(player.getModelName());
        PlayerModel<AbstractClientPlayer> model = getPlayerModel(minecraft, slim);
        boolean right = "RH".equals(boneName);
        ArmShape shape = right ? RIGHT_SHAPE : LEFT_SHAPE;
        ModelPart arm = right ? model.rightArm : model.leftArm;
        ModelPart sleeve = right ? model.rightSleeve : model.leftSleeve;

        ResourceLocation skin = player.getSkinTextureLocation();
        VertexConsumer skinBuffer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(skin));

        poseStack.pushPose();
        try {
            // Convert vanilla player-model coordinates to GeckoLib/Bedrock coordinates.
            // RH/LH's complete animated bone matrix is already on this PoseStack.
            poseStack.scale(-1.0F, -1.0F, 1.0F);

            // Use the actual Blockbench cuboid pivot, origin, dimensions and Euler
            // rotation to place the vanilla skin-mapped arm cuboid into the same
            // local volume. This preserves the skin UVs while matching the authored
            // RH/LH bolvanka instead of imposing a generic 90-degree arm rotation.
            renderArmPart(arm, shape, poseStack, skinBuffer, packedLight, packedOverlay);
            renderArmPart(sleeve, shape, poseStack, skinBuffer, packedLight, packedOverlay);
        } finally {
            poseStack.popPose();
        }
    }

    private PlayerModel<AbstractClientPlayer> getPlayerModel(Minecraft minecraft, boolean slim) {
        if (slim) {
            if (slimModel == null)
                slimModel = new PlayerModel<>(minecraft.getEntityModels().bakeLayer(ModelLayers.PLAYER_SLIM), true);
            return slimModel;
        }
        if (classicModel == null)
            classicModel = new PlayerModel<>(minecraft.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
        return classicModel;
    }

    private static void renderArmPart(ModelPart part, ArmShape shape, PoseStack poseStack, VertexConsumer buffer,
                                      int packedLight, int packedOverlay) {
        float oldX = part.x, oldY = part.y, oldZ = part.z;
        float oldXRot = part.xRot, oldYRot = part.yRot, oldZRot = part.zRot;
        boolean oldVisible = part.visible;
        boolean oldSkipDraw = part.skipDraw;

        try {
            // Vanilla 1.20.1 PlayerModel arm cubes are centered at local
            // (0, 4, 0): classic arms span X [-2, 2], slim arms [-1.5, 1.5],
            // both span Y [-2, 10] and Z [-2, 2]. The cube list itself is
            // private in ModelPart, so use its stable vanilla geometry instead
            // of attempting to access the private field.
            Vector3f vanillaCenter = new Vector3f(0.0F, -4.0F, 0.0F);

            // GeoModel converts Blockbench coordinates to (-X, +Y, +Z), and
            // converts cube rotations to (-X, -Y, +Z). Conjugating through the
            // vanilla-to-Geo scale means ModelPart receives the original angles.
            float rotX = (float)Math.toRadians(shape.rotX);
            float rotY = (float)Math.toRadians(shape.rotY);
            float rotZ = (float)Math.toRadians(shape.rotZ);
            Quaternionf authoredRotation = new Quaternionf().rotationZYX(
                    (float)Math.toRadians(shape.rotZ),
                    (float)Math.toRadians(-shape.rotY),
                    (float)Math.toRadians(-shape.rotX));
            // The vanilla arm mesh runs shoulder-to-fist in the opposite
            // local-Y direction from the authored RH/LH bolvankas. Flip the
            // skin arm around its local X axis, while keeping the bolvanka
            // pivots and their transforms untouched.
            Quaternionf armDirectionFlip = new Quaternionf().rotationX((float)Math.PI);
            authoredRotation.mul(armDirectionFlip);

            Vector3f geoPivot = new Vector3f(-shape.pivotX, shape.pivotY, shape.pivotZ);

            // The authored RH/LH pivot is the shoulder anchor. Keep the arm
            // model-part pivot exactly there instead of aligning the arm's
            // center (which made the fist land on the anchor).
            Vector3f partPivotGeo = new Vector3f(geoPivot);

            // Undo the outer (-1,-1,+1) coordinate conversion for ModelPart's
            // position. The bone's own animated transform is not reapplied here.
            part.setPos(-partPivotGeo.x, -partPivotGeo.y, partPivotGeo.z);
            part.xRot = rotX + (float)Math.PI;
            part.yRot = rotY;
            part.zRot = rotZ;
            part.visible = true;
            part.skipDraw = false;
            part.render(poseStack, buffer, packedLight, packedOverlay);
        } finally {
            part.setPos(oldX, oldY, oldZ);
            part.xRot = oldXRot;
            part.yRot = oldYRot;
            part.zRot = oldZRot;
            part.visible = oldVisible;
            part.skipDraw = oldSkipDraw;
        }
    }

    private record ArmShape(float pivotX, float pivotY, float pivotZ,
                            float originX, float originY, float originZ,
                            float sizeX, float sizeY, float sizeZ,
                            float rotX, float rotY, float rotZ) {}
}
