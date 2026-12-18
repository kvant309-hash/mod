package ru.example.granatomet;

import net.minecraft.world.item.Item;

public class MalachiteGranatometItem extends GranatometItem {
    public MalachiteGranatometItem(Item.Properties properties) { super(properties); }

    @Override protected float getLaunchSpeed() { return 3.0F; }
    @Override protected boolean usesHoming() { return true; }
}
