package ru.example.granatomet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
public class MozgoebRenderer extends GeoEntityRenderer<MozgoebEntity>{
 public MozgoebRenderer(EntityRendererProvider.Context context){super(context,new MozgoebModel());}
}
