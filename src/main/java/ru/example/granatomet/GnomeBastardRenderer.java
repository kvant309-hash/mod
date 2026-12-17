package ru.example.granatomet;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class GnomeBastardRenderer extends MobRenderer<GnomeBastardEntity, GnomeBastardModel> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(GranatometMod.MOD_ID, "textures/entity/gnome_bastard.png");

    public GnomeBastardRenderer(EntityRendererProvider.Context context) {
        super(context, new GnomeBastardModel(context.bakeLayer(GnomeBastardModel.LAYER_LOCATION)), 0.25F);
    }

    @Override
    public ResourceLocation getTextureLocation(GnomeBastardEntity entity) {
        return TEXTURE;
    }

    @Override
    protected void scale(GnomeBastardEntity entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(1.0F, 1.0F, 1.0F);
    }
}
