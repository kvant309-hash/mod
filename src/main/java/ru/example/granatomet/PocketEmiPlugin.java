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
import java.util.List;

@EmiEntrypoint
public class PocketEmiPlugin implements EmiPlugin {
    private static final EmiStack POCKET = EmiStack.of(GranatometMod.POCKET.get());
    private static final EmiRecipeCategory CATEGORY = new EmiRecipeCategory(
            new ResourceLocation(GranatometMod.MOD_ID, "pocket"), POCKET, POCKET);

    @Override
    public void register(EmiRegistry registry) {
        registry.addCategory(CATEGORY);
        registry.addWorkstation(CATEGORY, POCKET);
        registry.addRecipe(new PocketRecipe("red_bull", GranatometMod.RED_BULL.get(),
                "Открой Карман → «Из кармана» → Забрать."));
        registry.addRecipe(new PocketRecipe("gabagool", GranatometMod.GABAGOOL.get(),
                "Открой Карман → «Из кармана» → Забрать."));
    }

    private static final class PocketRecipe implements EmiRecipe {
        private final ResourceLocation id;
        private final EmiStack output;
        private final String instruction;

        private PocketRecipe(String name, net.minecraft.world.item.Item item, String instruction) {
            this.id = new ResourceLocation(GranatometMod.MOD_ID, "pocket/" + name);
            this.output = EmiStack.of(item);
            this.instruction = instruction;
        }

        @Override public EmiRecipeCategory getCategory() { return CATEGORY; }
        @Override public ResourceLocation getId() { return id; }

        @Override
        public List<EmiIngredient> getInputs() {
            return List.of(EmiIngredient.of(net.minecraft.world.item.crafting.Ingredient.of(GranatometMod.POCKET.get())));
        }

        @Override public List<EmiStack> getOutputs() { return List.of(output); }
        @Override public int getDisplayWidth() { return 150; }
        @Override public int getDisplayHeight() { return 62; }
        @Override public boolean supportsRecipeTree() { return false; }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            widgets.addSlot(POCKET, 8, 18).drawBack(true);
            widgets.addTexture(EmiTexture.EMPTY_ARROW, 55, 20);
            widgets.addSlot(output, 112, 18).recipeContext(this);
            widgets.addText(Component.literal(instruction), 3, 45, 0xFFE0D4F5, false);
        }
    }
}
