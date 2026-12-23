package ru.example.granatomet;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class ManaganStreamRenderer extends EntityRenderer<ManaganStreamEntity> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("minecraft", "textures/particle/white.png");

    public ManaganStreamRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(ManaganStreamEntity entity) {
        return TEXTURE;
    }
}
