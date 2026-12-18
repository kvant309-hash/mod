package ru.example.granatomet;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
public class ArterProjectileRenderer extends EntityRenderer<ArterProjectile> {
    public ArterProjectileRenderer(EntityRendererProvider.Context context) { super(context); }
    @Override public void render(ArterProjectile entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int packedLight) { }
    @Override public ResourceLocation getTextureLocation(ArterProjectile entity) { return new ResourceLocation("minecraft", "textures/particle/redstone.png"); }
}
