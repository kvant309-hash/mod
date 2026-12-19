package ru.example.granatomet;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.function.Consumer;

public class BioethanolStationItem extends BlockItem implements GeoItem {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public BioethanolStationItem(Block block, Properties properties) {
        super(block, properties);
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private BioethanolStationItemRenderer renderer;
            @Override
            public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new BioethanolStationItemRenderer();
                return renderer;
            }
        });
    }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }

    private static class BioethanolStationItemModel extends GeoModel<BioethanolStationItem> {
        @Override public ResourceLocation getModelResource(BioethanolStationItem item) {
            return new ResourceLocation(GranatometMod.MOD_ID, "geo/bioethanol_station.geo.json");
        }
        @Override public ResourceLocation getTextureResource(BioethanolStationItem item) {
            return new ResourceLocation(GranatometMod.MOD_ID, "textures/block/bioethanol.png");
        }
        @Override public ResourceLocation getAnimationResource(BioethanolStationItem item) {
            return null;
        }
    }

    private static class BioethanolStationItemRenderer extends GeoItemRenderer<BioethanolStationItem> {
        private BioethanolStationItemRenderer() { super(new BioethanolStationItemModel()); }
    }
}
