package ru.example.granatomet;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import dev.emi.emi.api.render.EmiTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@EmiEntrypoint
public class BioethanolStationEmiPlugin implements EmiPlugin {
    private static final EmiStack STATION = EmiStack.of(GranatometMod.BIOETHANOL_STATION_ITEM.get());
    private static final EmiRecipeCategory CATEGORY = new EmiRecipeCategory(
            new ResourceLocation(GranatometMod.MOD_ID, "bioethanol_station"), STATION, STATION);

    @Override public void register(EmiRegistry registry) {
        registry.addCategory(CATEGORY);
        registry.addWorkstation(CATEGORY, STATION);
        add(registry,"quick_sorcerer_ring",new String[]{" MI","M M"," M "},Map.of('M',GranatometMod.MALACHITE_INGOT.get(),'I',Items.SUGAR),GranatometMod.QUICK_SORCERER_RING.get());
        add(registry,"fat_sorcerer_ring",new String[]{" MI","M M"," M "},Map.of('M',GranatometMod.MALACHITE_INGOT.get(),'I',Items.GHAST_TEAR),GranatometMod.FAT_SORCERER_RING.get());
        add(registry,"poor_sorcerer_ring",new String[]{" MI","M M"," M "},Map.of('M',GranatometMod.MALACHITE_INGOT.get(),'I',Items.COAL),GranatometMod.POOR_SORCERER_RING.get());
        add(registry,"udav_ring",new String[]{" MI","M M"," M "},Map.of('M',GranatometMod.MALACHITE_INGOT.get(),'I',Items.SPIDER_EYE),GranatometMod.UDAV_RING.get());
        add(registry,"yosyp_ring",new String[]{" MI","M M"," M "},Map.of('M',GranatometMod.MALACHITE_INGOT.get(),'I',Items.BLAZE_POWDER),GranatometMod.YOSYP_RING.get());
        add(registry,"delayed_damage_clock",new String[]{" M ","ICI"," L "},Map.of('M',GranatometMod.MALACHITE_INGOT.get(),'I',Items.IRON_INGOT,'C',Items.CLOCK,'L',Items.LAPIS_LAZULI),GranatometMod.DELAYED_DAMAGE_CLOCK.get());
        add(registry,"malachite_glove",new String[]{"IMI","LIL"," L "},Map.of('I',Items.IRON_INGOT,'M',GranatometMod.MALACHITE_INGOT.get(),'L',Items.LEATHER),GranatometMod.MALACHITE_GLOVE.get());

        add(registry,"finskiy_ice",new String[]{"S  ","NMG"," LV"},Map.of('S',Items.NETHER_STAR,'N',Items.NETHERITE_SCRAP,'M',GranatometMod.MALACHITE_INGOT.get(),'G',Items.GLASS_PANE,'L',Items.LEVER,'V',GranatometMod.MALACHITE_INGOT.get()),GranatometMod.FINSKIY_ICE.get());
        add(registry,"dagon",new String[]{" NS"," BN","B  "},Map.of('N',Items.NETHERITE_SCRAP,'S',GranatometMod.DAGON_CORE.get(),'B',Items.BLAZE_ROD),GranatometMod.DAGON.get());
        add(registry,"dagon_core",new String[]{" M ","MFM"," M "},Map.of('M',GranatometMod.MALACHITE_INGOT.get(),'F',Items.FIRE_CHARGE),GranatometMod.DAGON_CORE.get());
        add(registry,"meat_hook",new String[]{"  H"," CM","C M"},Map.of('H',Items.TRIPWIRE_HOOK,'C',Items.CHAIN,'M',GranatometMod.MALACHITE_INGOT.get()),GranatometMod.MEAT_HOOK.get());
        add(registry,"psi_amulet",new String[]{"MGM","GSG","MGM"},Map.of('M',GranatometMod.MALACHITE_INGOT.get(),'G',Items.GOLD_INGOT,'S',GranatometMod.WARDEN_SOUL.get()),GranatometMod.PSI_AMULET.get());
        add(registry,"wither_staff",new String[]{"  S"," R ","R  "},Map.of('S',Items.WITHER_SKELETON_SKULL,'R',GranatometMod.WITHER_RIB.get()),GranatometMod.WITHER_STAFF.get());
        add(registry,"staff_of_extinction",new String[]{" MS"," BM","B  "},Map.of('M',GranatometMod.ENRICHED_MALACHITE.get(),'S',GranatometMod.SNIFFER_SOUL.get(),'B',Items.STICK),GranatometMod.STAFF_OF_EXTINCTION.get());
        add(registry,"intelligent_blade",new String[]{" M "," S "," T "},Map.of('M',GranatometMod.ENRICHED_MALACHITE.get(),'S',GranatometMod.DESERT_STEEL.get(),'T',Items.STICK),GranatometMod.INTELLIGENT_BLADE.get());
        add(registry,"managan",new String[]{"IBB","DMM","  L"},Map.of('I',Items.IRON_INGOT,'B',Items.MILK_BUCKET,'D',Items.DISPENSER,'M',GranatometMod.MALACHITE_INGOT.get(),'L',Items.LEVER),GranatometMod.MANAGAN.get());
        add(registry,"managawk",new String[]{"A  ","E  ","M  "},Map.of('A',GranatometMod.MALACHITE_AXE.get(),'E',GranatometMod.ENRICHED_MALACHITE.get(),'M',GranatometMod.MANAGAN.get()),GranatometMod.MANAGAWK.get());
    }

    private static void add(EmiRegistry registry,String path,String[] pattern,Map<Character,Item> keys,Item output) {
        EmiIngredient[] grid=new EmiIngredient[9]; List<EmiIngredient> inputs=new ArrayList<>();
        for(int row=0;row<3;row++) for(int col=0;col<3;col++) {
            char c=pattern[row].charAt(col); if(c==' ') continue;
            EmiIngredient ingredient=EmiIngredient.of(Ingredient.of(keys.get(c)));
            grid[row*3+col]=ingredient; inputs.add(ingredient);
        }
        EmiIngredient fuel = EmiIngredient.of(Ingredient.of(GranatometMod.BURMALDAN.get()));
        inputs.add(fuel);
        registry.addRecipe(new StationRecipe(new ResourceLocation(GranatometMod.MOD_ID,"bioethanol_station/"+path),grid,inputs,fuel,EmiStack.of(new ItemStack(output)),path.equals("managawk")));
    }

    private static final class StationRecipe implements EmiRecipe {
        private final ResourceLocation id; private final EmiIngredient[] grid; private final List<EmiIngredient> inputs; private final List<EmiStack> outputs; private final EmiIngredient fuel; private final boolean managawk;
        private StationRecipe(ResourceLocation id,EmiIngredient[] grid,List<EmiIngredient> inputs,EmiIngredient fuel,EmiStack output,boolean managawk) {
            this.id=id; this.grid=grid; this.inputs=List.copyOf(inputs); this.fuel=fuel; this.outputs=List.of(output); this.managawk=managawk;
        }
        @Override public EmiRecipeCategory getCategory(){return CATEGORY;}
        @Override public ResourceLocation getId(){return id;}
        @Override public List<EmiIngredient> getInputs(){return inputs;}
        @Override public List<EmiStack> getOutputs(){return outputs;}
        @Override public int getDisplayWidth(){return 150;}
        @Override public int getDisplayHeight(){return 94;}
        @Override public boolean supportsRecipeTree(){return false;}
        @Override public void addWidgets(WidgetHolder widgets) {
            widgets.addTexture(EmiTexture.EMPTY_ARROW,68,20);
            for(int i=0;i<grid.length;i++) if(grid[i]!=null) widgets.addSlot(grid[i],(i%3)*18,(i/3)*18);
            widgets.addSlot(outputs.get(0),112,20).recipeContext(this);
            widgets.addSlot(fuel,80,48);
            widgets.addText(net.minecraft.network.chat.Component.literal(managawk ? "QTE · 7 попаданий" : "QTE · 5 попаданий"),73,70,0xFFB73535,false);
            widgets.addText(net.minecraft.network.chat.Component.literal("Бурмальдан: 2/4 за клик"),73,82,0xFF8C2828,false);
        }
    }
}
