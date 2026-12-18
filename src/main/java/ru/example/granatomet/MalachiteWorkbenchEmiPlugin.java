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

    @Override
    public void register(EmiRegistry registry) {
        registry.addCategory(CATEGORY);
        registry.addWorkstation(CATEGORY, WORKBENCH);
        add(registry, "malachite_glove", new String[]{"IMI", "LIL", " L "},
                Map.of('I', Items.IRON_INGOT, 'M', GranatometMod.MALACHITE_INGOT.get(), 'L', Items.LEATHER),
                GranatometMod.MALACHITE_GLOVE.get());
        add(registry, "delayed_damage_clock", new String[]{" M ", "ICI", " L "},
                Map.of('M', GranatometMod.MALACHITE_INGOT.get(), 'I', Items.IRON_INGOT,
                        'C', Items.CLOCK, 'L', Items.LAPIS_LAZULI), GranatometMod.DELAYED_DAMAGE_CLOCK.get());
        add(registry, "infused_leather", new String[]{"   ", " L ", "   "},
                Map.of('L', Items.LEATHER), GranatometMod.INFUSED_LEATHER.get());
        add(registry, "finskiy_ice", new String[]{"S  ", "NMG", " LV"},
                Map.of('S', Items.NETHER_STAR, 'N', Items.NETHERITE_SCRAP, 'M', GranatometMod.MALACHITE_INGOT.get(),
                        'G', Items.GLASS_PANE, 'L', Items.LEVER, 'V', GranatometMod.MALACHITE_INGOT.get()),
                GranatometMod.FINSKIY_ICE.get());
        add(registry, "dagon", new String[]{" NS", " BN", "B  "},
                Map.of('N', Items.NETHERITE_SCRAP, 'S', GranatometMod.DAGON_CORE.get(), 'B', Items.BLAZE_ROD),
                GranatometMod.DAGON.get());
        add(registry, "dagon_core", new String[]{" M ", "MFM", " M "},
                Map.of('M', GranatometMod.MALACHITE_INGOT.get(), 'F', Items.FIRE_CHARGE),
                GranatometMod.DAGON_CORE.get());
        add(registry, "meat_hook", new String[]{"  H", " CM", "C M"},
                Map.of('H', Items.TRIPWIRE_HOOK, 'C', Items.CHAIN, 'M', GranatometMod.MALACHITE_INGOT.get()),
                GranatometMod.MEAT_HOOK.get());
        add(registry, "psi_amulet", new String[]{"MGM", "GSG", "MGM"},
                Map.of('M', GranatometMod.MALACHITE_INGOT.get(), 'G', Items.GOLD_INGOT, 'S', GranatometMod.WARDEN_SOUL.get()),
                GranatometMod.PSI_AMULET.get());
        add(registry, "wither_staff", new String[]{"  S", " R ", "R  "},
                Map.of('S', Items.WITHER_SKELETON_SKULL, 'R', GranatometMod.WITHER_RIB.get()),
                GranatometMod.WITHER_STAFF.get());
        add(registry, "staff_of_extinction", new String[]{" MS", " BM", "B  "},
                Map.of('M', GranatometMod.ENRICHED_MALACHITE.get(), 'S', GranatometMod.SNIFFER_SOUL.get(), 'B', Items.STICK),
                GranatometMod.STAFF_OF_EXTINCTION.get());
        add(registry, "intelligent_blade", new String[]{" M ", " S ", " T "},
                Map.of('M', GranatometMod.ENRICHED_MALACHITE.get(), 'S', GranatometMod.DESERT_STEEL.get(), 'T', Items.STICK),
                GranatometMod.INTELLIGENT_BLADE.get());
        add(registry, "enriched_malachite", new String[]{"   ", " M ", "   "},
                Map.of('M', GranatometMod.MALACHITE_INGOT.get()), GranatometMod.ENRICHED_MALACHITE.get());
        add(registry, "managan", new String[]{"IMM", "DEE", "  L"},
                Map.of('I', Items.IRON_INGOT, 'M', Items.MILK_BUCKET, 'D', Items.DISPENSER,
                        'E', GranatometMod.ENRICHED_MALACHITE.get(), 'L', Items.LEVER), GranatometMod.MANAGAN.get());
        add(registry, "bastion", new String[]{" E ", "EME", " E "},
                Map.of('E', GranatometMod.ENRICHED_MALACHITE.get(), 'M', Items.PHANTOM_MEMBRANE),
                GranatometMod.BASTION.get());
        addMagicBook(registry, "suslyari", GranatometMod.STRANGE_LEAF_SUSLYARI.get(), GranatometMod.SUSLYARI.get());
        addMagicBook(registry, "susloemkost", GranatometMod.STRANGE_LEAF_SUSLOEMKOST.get(), GranatometMod.SUSLOEMKOST.get());
        addMagicBook(registry, "asuslan", GranatometMod.STRANGE_LEAF_ASUSLAN.get(), GranatometMod.ASUSLAN.get());
    }

    private static void add(EmiRegistry registry, String path, String[] pattern, Map<Character, Item> keys, Item output) {
        EmiIngredient[] grid = new EmiIngredient[9];
        List<EmiIngredient> inputs = new ArrayList<>();
        for (int row = 0; row < 3; row++) for (int col = 0; col < 3; col++) {
            char symbol = pattern[row].charAt(col);
            if (symbol == ' ') continue;
            EmiIngredient ingredient = EmiIngredient.of(Ingredient.of(keys.get(symbol)));
            grid[row * 3 + col] = ingredient;
            inputs.add(ingredient);
        }
        registry.addRecipe(new WorkbenchRecipe(new ResourceLocation(GranatometMod.MOD_ID,
                "malachite_workbench/" + path), grid, inputs, EmiStack.of(new ItemStack(output))));
    }

    private static void addMagicBook(EmiRegistry registry, String path, Item leaf, Enchantment enchantment) {
        for (int level = 1; level <= 3; level++) {
            EmiIngredient[] grid = new EmiIngredient[9];
            List<EmiIngredient> inputs = new ArrayList<>();
            grid[4] = EmiIngredient.of(Ingredient.of(GranatometMod.INFUSED_LEATHER.get()));
            inputs.add(grid[4]);
            for (int i = 0; i < level; i++) {
                grid[i] = EmiIngredient.of(Ingredient.of(leaf));
                inputs.add(grid[i]);
            }
            ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
            EnchantedBookItem.addEnchantment(book, new EnchantmentInstance(enchantment, level));
            registry.addRecipe(new WorkbenchRecipe(new ResourceLocation(GranatometMod.MOD_ID,
                    "malachite_workbench/" + path + "_level_" + level), grid, inputs, EmiStack.of(book)));
        }
    }

    private static final class WorkbenchRecipe implements EmiRecipe {
        private final ResourceLocation id;
        private final EmiIngredient[] grid;
        private final List<EmiIngredient> inputs;
        private final List<EmiStack> outputs;
        private WorkbenchRecipe(ResourceLocation id, EmiIngredient[] grid, List<EmiIngredient> inputs, EmiStack output) {
            this.id = id; this.grid = grid; this.inputs = List.copyOf(inputs); this.outputs = List.of(output);
        }
        @Override public EmiRecipeCategory getCategory() { return CATEGORY; }
        @Override public ResourceLocation getId() { return id; }
        @Override public List<EmiIngredient> getInputs() { return inputs; }
        @Override public List<EmiStack> getOutputs() { return outputs; }
        @Override public int getDisplayWidth() { return 150; }
        @Override public int getDisplayHeight() { return 82; }
        @Override public boolean supportsRecipeTree() { return false; }
        @Override public void addWidgets(WidgetHolder widgets) {
            widgets.addTexture(EmiTexture.EMPTY_ARROW, 68, 20);
            for (int i = 0; i < grid.length; i++) if (grid[i] != null)
                widgets.addSlot(grid[i], (i % 3) * 18, (i / 3) * 18);
            widgets.addSlot(outputs.get(0), 112, 20).recipeContext(this);
            String path = id.getPath();
            if (path.endsWith("delayed_damage_clock") || path.endsWith("managan"))
                widgets.addText(Component.literal("GAZ ≥ 15"), 73, 58, 0xFF20D8D0, false);
            else if (path.endsWith("bastion"))
                widgets.addText(Component.literal("GAZ ≥ 50"), 73, 58, 0xFF20D8D0, false);
            else if (path.endsWith("enriched_malachite"))
                widgets.addText(Component.literal("GAZ ≥ 75"), 73, 58, 0xFF20D8D0, false);
            else if (path.endsWith("infused_leather"))
                widgets.addText(Component.literal("GAZ ≥ 45"), 73, 58, 0xFF20D8D0, false);
            else if (path.endsWith("staff_of_extinction") || path.endsWith("intelligent_blade"))
                widgets.addText(Component.literal("GAZ ≥ 75"), 73, 58, 0xFF20D8D0, false);
            else if (path.contains("_level_")) {
                String level = path.substring(path.lastIndexOf("_level_") + 7);
                widgets.addText(Component.literal("Уровень " + level), 73, 58, 0xFF20D8D0, false);
            }
        }
    }
}
