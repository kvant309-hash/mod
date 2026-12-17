package ru.example.granatomet;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.EntityModelLayers;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;

public class MalachiteDecoyRenderer extends MobRenderer<MalachiteDecoyEntity, PlayerModel<MalachiteDecoyEntity>> {
    public MalachiteDecoyRenderer(EntityRendererProvider.Context context){
        super(context,new PlayerModel<>(context.bakeLayer(EntityModelLayers.PLAYER),false),0.5F);
        addLayer(new ItemInHandLayer<>(this,context.getItemInHandRenderer()));
    }
    @Override public ResourceLocation getTextureLocation(MalachiteDecoyEntity entity){
        var connection=Minecraft.getInstance().getConnection();
        if(connection!=null){var info=connection.getPlayerInfo(entity.getOwnerUUID());if(info!=null)return info.getSkinLocation();}
        return DefaultPlayerSkin.getDefaultSkin(entity.getOwnerUUID());
    }
}