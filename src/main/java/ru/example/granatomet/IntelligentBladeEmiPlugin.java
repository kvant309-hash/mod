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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.Items;
import java.util.List;

@EmiEntrypoint
public class IntelligentBladeEmiPlugin implements EmiPlugin {
    private static final EmiStack ICON = EmiStack.of(GranatometMod.INTELLIGENT_BLADE.get());
    private static final EmiRecipeCategory CATEGORY = new EmiRecipeCategory(
            new ResourceLocation(GranatometMod.MOD_ID, "blade_transformations"), ICON, ICON);

    @Override public void register(EmiRegistry registry) {
        registry.addCategory(CATEGORY);
        registry.addRecipe(new TransformationRecipe("desert", Items.RABBIT_SPAWN_EGG, Items.SKELETON_SPAWN_EGG,
                GranatometMod.DUNE_SABRE.get(), "100 убийств: кадавр, кролик, скелет"));
        registry.addRecipe(new TransformationRecipe("royal", Items.PILLAGER_SPAWN_EGG, Items.RAVAGER_SPAWN_EGG,
                GranatometMod.SERENADE.get(), "100 убийств: разбойники и их союзники"));
        registry.addRecipe(new TransformationRecipe("pureblood", Items.VILLAGER_SPAWN_EGG, Items.IRON_GOLEM_SPAWN_EGG,
                GranatometMod.ARTER.get(), "100 убийств: жители, железные големы, игроки"));
        registry.addRecipe(new TransformationRecipe("sea", Items.GUARDIAN_SPAWN_EGG, Items.DROWNED_SPAWN_EGG,
                GranatometMod.MEGAGANDON.get(), "100 убийств: морская группа"));
        registry.addRecipe(new TransformationRecipe("zombified", Items.ZOMBIE_SPAWN_EGG, Items.ZOGLIN_SPAWN_EGG,
                GranatometMod.RADIANCE.get(), "100 убийств: группа нежити"));
        registry.addRecipe(new TransformationRecipe("ender", Items.ENDERMAN_SPAWN_EGG, Items.ENDERMITE_SPAWN_EGG,
                GranatometMod.END_DAGGER.get(), "100 убийств: эндермены, дракон, эндермиты, шалкеры, фантомы"));
        registry.addRecipe(new TransformationRecipe("infernal", Items.BLAZE_SPAWN_EGG, Items.HOGLIN_SPAWN_EGG,
                GranatometMod.INFERNO_BLADE.get(), "100 убийств: адская группа"));
    }

    private static final class TransformationRecipe implements EmiRecipe {
        private final ResourceLocation id;
        private final EmiIngredient[] grid = new EmiIngredient[9];
        private final List<EmiIngredient> inputs;
        private final EmiStack output;
        private final String requirement;
        private final int requirementColor;
        TransformationRecipe(String path, net.minecraft.world.item.Item first, net.minecraft.world.item.Item second,
                              net.minecraft.world.item.Item result, String requirement) {
            id = new ResourceLocation(GranatometMod.MOD_ID, "blade_transformations/" + path);
            grid[1] = EmiIngredient.of(Ingredient.of(GranatometMod.INTELLIGENT_BLADE.get()));
            grid[3] = EmiIngredient.of(Ingredient.of(first));
            grid[5] = EmiIngredient.of(Ingredient.of(second));
            inputs = List.of(grid[1], grid[3], grid[5]);
            output = EmiStack.of(new ItemStack(result));
            this.requirement = requirement;
            this.requirementColor = path.equals("pureblood") || path.equals("infernal") ? 0xFFFF3333
                    : path.equals("ender") ? 0xFFAA55FF : 0xFFAAAAAA;
        }
        @Override public EmiRecipeCategory getCategory() { return CATEGORY; }
        @Override public ResourceLocation getId() { return id; }
        @Override public List<EmiIngredient> getInputs() { return inputs; }
        @Override public List<EmiStack> getOutputs() { return List.of(output); }
        @Override public int getDisplayWidth() { return 150; }
        @Override public int getDisplayHeight() { return 62; }
        @Override public boolean supportsRecipeTree() { return false; }
        @Override public void addWidgets(WidgetHolder widgets) {
            widgets.addSlot(grid[1], 0, 8);
            widgets.addSlot(grid[3], 18, 8);
            widgets.addSlot(grid[5], 36, 8);
            widgets.addTexture(EmiTexture.EMPTY_ARROW, 66, 10);
            widgets.addSlot(output, 104, 8).recipeContext(this);
            widgets.addText(Component.literal("100 убийств"), 0, 38, 0xFFFFFFFF, false);
            widgets.addText(Component.literal(requirement), 0, 49, requirementColor, false);
        }
    }
}
