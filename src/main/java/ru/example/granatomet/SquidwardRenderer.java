package ru.example.granatomet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
public class SquidwardRenderer extends GeoEntityRenderer<SquidwardEntity>{
 public SquidwardRenderer(EntityRendererProvider.Context context){super(context,new SquidwardModel());}
}
