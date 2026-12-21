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
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.crafting.Ingredient;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@EmiEntrypoint
public class MalachiteWorkbenchEmiPlugin implements EmiPlugin {
    private static final EmiStack WORKBENCH = EmiStack.of(GranatometMod.MALACHITE_WORKBENCH.get());
    private static final EmiRecipeCategory CATEGORY = new EmiRecipeCategory(
            new ResourceLocation(GranatometMod.MOD_ID, "malachite_workbench"), WORKBENCH, WORKBENCH);

    @Override public void register(EmiRegistry registry) {
        registry.addCategory(CATEGORY);
        registry.addWorkstation(CATEGORY, WORKBENCH);
        add(registry,"enriched_malachite",new String[]{"   "," M ","   "},
                Map.of('M',GranatometMod.MALACHITE_INGOT.get()),GranatometMod.ENRICHED_MALACHITE.get(),"GAZ ≥ 75");
        add(registry,"malachite_axe",new String[]{"MM ","MS "," S "},Map.of('M',GranatometMod.MALACHITE_INGOT.get(),'S',Items.STICK),GranatometMod.MALACHITE_AXE.get(),"КД броска: 3 сек.");
        add(registry,"hemp_cloth",new String[]{"TT ","TT ","   "},Map.of('T',GranatometMod.SHINY_THREAD.get()),GranatometMod.HEMP_CLOTH.get(),"Без требования к GAZ");
        add(registry,"infused_leather",new String[]{"   "," L ","   "},
                Map.of('L',Items.LEATHER),GranatometMod.INFUSED_LEATHER.get(),"GAZ ≥ 45");
        add(registry,"pocket",new String[]{"LLL","LEL","LLL"},
                Map.of('L',GranatometMod.INFUSED_LEATHER.get(),'E',Items.ENDER_PEARL),
                GranatometMod.POCKET.get(),"Без требования к GAZ");
        addMagicBook(registry,"suslyari",GranatometMod.STRANGE_LEAF_SUSLYARI.get(),GranatometMod.SUSLYARI.get());
        addMagicBook(registry,"susloemkost",GranatometMod.STRANGE_LEAF_SUSLOEMKOST.get(),GranatometMod.SUSLOEMKOST.get());
        addMagicBook(registry,"asuslan",GranatometMod.STRANGE_LEAF_ASUSLAN.get(),GranatometMod.ASUSLAN.get());
    }

    private static void add(EmiRegistry registry,String path,String[] pattern,Map<Character,Item> keys,Item output,String note) {
        EmiIngredient[] grid=new EmiIngredient[9]; List<EmiIngredient> inputs=new ArrayList<>();
        for(int row=0;row<3;row++) for(int col=0;col<3;col++) {
            char symbol=pattern[row].charAt(col); if(symbol==' ') continue;
            EmiIngredient ingredient=EmiIngredient.of(Ingredient.of(keys.get(symbol)));
            grid[row*3+col]=ingredient; inputs.add(ingredient);
        }
        registry.addRecipe(new WorkbenchRecipe(new ResourceLocation(GranatometMod.MOD_ID,"malachite_workbench/"+path),grid,inputs,EmiStack.of(new ItemStack(output)),note));
    }

    private static void addMagicBook(EmiRegistry registry,String path,Item leaf,Enchantment enchantment) {
        for(int level=1;level<=3;level++) {
            EmiIngredient[] grid=new EmiIngredient[9]; List<EmiIngredient> inputs=new ArrayList<>();
            grid[4]=EmiIngredient.of(Ingredient.of(GranatometMod.INFUSED_LEATHER.get())); inputs.add(grid[4]);
            for(int i=0;i<level;i++){grid[i]=EmiIngredient.of(Ingredient.of(leaf));inputs.add(grid[i]);}
            ItemStack book=new ItemStack(Items.ENCHANTED_BOOK); EnchantedBookItem.addEnchantment(book,new EnchantmentInstance(enchantment,level));
            registry.addRecipe(new WorkbenchRecipe(new ResourceLocation(GranatometMod.MOD_ID,"malachite_workbench/"+path+"_level_"+level),grid,inputs,EmiStack.of(book),"Уровень "+level));
        }
    }

    private static final class WorkbenchRecipe implements EmiRecipe {
        private final ResourceLocation id; private final EmiIngredient[] grid; private final List<EmiIngredient> inputs; private final List<EmiStack> outputs; private final String note;
        private WorkbenchRecipe(ResourceLocation id,EmiIngredient[] grid,List<EmiIngredient> inputs,EmiStack output,String note){this.id=id;this.grid=grid;this.inputs=List.copyOf(inputs);this.outputs=List.of(output);this.note=note;}
        @Override public EmiRecipeCategory getCategory(){return CATEGORY;}
        @Override public ResourceLocation getId(){return id;}
        @Override public List<EmiIngredient> getInputs(){return inputs;}
        @Override public List<EmiStack> getOutputs(){return outputs;}
        @Override public int getDisplayWidth(){return 150;}
        @Override public int getDisplayHeight(){return 82;}
        @Override public boolean supportsRecipeTree(){return false;}
        @Override public void addWidgets(WidgetHolder widgets){
            widgets.addTexture(EmiTexture.EMPTY_ARROW,68,20);
            for(int i=0;i<grid.length;i++) if(grid[i]!=null) widgets.addSlot(grid[i],(i%3)*18,(i/3)*18);
            widgets.addSlot(outputs.get(0),112,20).recipeContext(this);
            widgets.addText(Component.literal(note),73,58,0xFF20D8D0,false);
        }
    }
}
