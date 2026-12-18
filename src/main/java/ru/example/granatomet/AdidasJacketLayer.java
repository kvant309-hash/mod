package ru.example.granatomet;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.EquipmentSlot;

/** Renders the same Blockbench jacket geometry with the texture matching the equipped variant. */
public final class AdidasJacketLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation BLACK = new ResourceLocation(GranatometMod.MOD_ID,
            "textures/entity/adidas_black.png");
    private static final ResourceLocation WHITE = new ResourceLocation(GranatometMod.MOD_ID,
            "textures/entity/adidas_white.png");
    private final AdidasJacketModel jacket;

    public AdidasJacketLayer(PlayerRenderer parent) {
        super(parent);
        ModelPart root = AdidasJacketModel.createLayer().bakeRoot();
        this.jacket = new AdidasJacketModel(root);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        boolean normal = chest.is(GranatometMod.ADIDAS_JACKET.get());
        boolean upgraded = chest.is(GranatometMod.ADIDAS_JACKET_MALACHITE.get());
        if (!normal && !upgraded) return;

        ResourceLocation texture = upgraded ? WHITE : BLACK;
        var consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(texture));

        // Torso follows the body; sleeves follow the actual animated player arms.
        poseStack.pushPose();
        getParentModel().body.translateAndRotate(poseStack);
        jacket.renderTorso(poseStack, consumer, packedLight);
        poseStack.popPose();

        poseStack.pushPose();
        getParentModel().rightArm.translateAndRotate(poseStack);
        jacket.renderSleeve(false, poseStack, consumer, packedLight);
        poseStack.popPose();

        poseStack.pushPose();
        getParentModel().leftArm.translateAndRotate(poseStack);
        jacket.renderSleeve(true, poseStack, consumer, packedLight);
        poseStack.popPose();
    }
}
