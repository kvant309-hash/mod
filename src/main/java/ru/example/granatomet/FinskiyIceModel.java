package ru.example.granatomet;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class FinskiyIceModel extends GeoModel<FinskiyIceItem> {
    @Override
    public ResourceLocation getModelResource(FinskiyIceItem item) {
        return new ResourceLocation(GranatometMod.MOD_ID, "geo/finskiy_ice.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(FinskiyIceItem item) {
        return new ResourceLocation(GranatometMod.MOD_ID, "textures/item/finskiy_ice.png");
    }

    @Override
    public ResourceLocation getAnimationResource(FinskiyIceItem item) {
        return new ResourceLocation(GranatometMod.MOD_ID, "animations/finskiy_ice.animation.json");
    }

    /**
     * Triggered GeckoLib animations are synchronized independently of the base
     * controller predicate. Reset every animated bone after animation evaluation
     * when the item is rendered from third person, so scope/unscope/shot/idle can
     * never leak into the world model.
     */
    @Override
    public void setCustomAnimations(FinskiyIceItem animatable, long instanceId,
                                    AnimationState<FinskiyIceItem> animationState) {
        super.setCustomAnimations(animatable, instanceId, animationState);
        if (Minecraft.getInstance().options.getCameraType().isFirstPerson()
                && Minecraft.getInstance().screen == null
                && !FinskiyIceClient.isRenderingScreen()) return;

        resetBone("vashevse", false);
        resetBone("obshak", true);
        resetBone("RH", false);
        resetBone("LH", false);
    }

    private void resetBone(String name, boolean resetScale) {
        getBone(name).ifPresent(bone -> {
            bone.setPosX(0);
            bone.setPosY(0);
            bone.setPosZ(0);
            bone.setRotX(0);
            bone.setRotY(0);
            bone.setRotZ(0);
            if (resetScale) {
                bone.setScaleX(1);
                bone.setScaleY(1);
                bone.setScaleZ(1);
            }
        });
    }
}
