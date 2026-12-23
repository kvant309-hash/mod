package ru.example.granatomet;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(GranatometMod.MOD_ID)
public class GranatometMod {
    public static final String MOD_ID = "granatomet";
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, MOD_ID);
    public static final RegistryObject<SoundEvent> RESPAWN_PLACEHOLDER_SOUND = SOUND_EVENTS.register("respawn_placeholder",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MOD_ID, "respawn_placeholder")));
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MOD_ID);
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, MOD_ID);
    public static final DeferredRegister<Enchantment> ENCHANTMENTS = DeferredRegister.create(ForgeRegistries.ENCHANTMENTS, MOD_ID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    public static final RegistryObject<Block> MALACHITE_ORE = BLOCKS.register("malachite_ore",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(5.0F, 6.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> BURMALDAN_ORE = BLOCKS.register("burmaldan_ore",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(3.0F, 3.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> BIOETHANOL_STATION = BLOCKS.register("bioethanol_station",
            () -> new BioethanolStationBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(5.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> MALACHITE_WORKBENCH = BLOCKS.register("malachite_workbench",
            () -> new MalachiteWorkbenchBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(4.0F)));
    public static final RegistryObject<Item> BURMALDAN_ORE_ITEM = ITEMS.register("burmaldan_ore",
            () -> new net.minecraft.world.item.BlockItem(BURMALDAN_ORE.get(), new Item.Properties()));
    public static final RegistryObject<Item> BURMALDAN = ITEMS.register("burmaldan", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> BIOETHANOL_STATION_ITEM = ITEMS.register("bioethanol_station",
            () -> new BioethanolStationItem(BIOETHANOL_STATION.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<BioethanolStationBlockEntity>> BIOETHANOL_STATION_BE = BLOCK_ENTITIES.register("bioethanol_station",
            () -> BlockEntityType.Builder.of(BioethanolStationBlockEntity::new, BIOETHANOL_STATION.get()).build(null));
    public static final RegistryObject<Item> MALACHITE_WORKBENCH_ITEM = ITEMS.register("malachite_workbench",
            () -> new net.minecraft.world.item.BlockItem(MALACHITE_WORKBENCH.get(), new Item.Properties()));
    public static final RegistryObject<Item> MALACHITE_ORE_ITEM = ITEMS.register("malachite_ore",
            () -> new net.minecraft.world.item.BlockItem(MALACHITE_ORE.get(), new Item.Properties()));
    public static final RegistryObject<Item> RAW_MALACHITE = ITEMS.register("raw_malachite",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> MALACHITE_INGOT = ITEMS.register("malachite_ingot",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ENRICHED_MALACHITE = ITEMS.register("enriched_malachite",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> BIOETHANOL_PLATE = ITEMS.register("bioethanol_plate", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SHINY_THREAD = ITEMS.register("shiny_thread", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> HEMP_CLOTH = ITEMS.register("hemp_cloth", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> HEMP_HELMET = ITEMS.register("hemp_helmet", () -> new HempArmorItem(net.minecraft.world.item.ArmorItem.Type.HELMET, new Item.Properties()));
    public static final RegistryObject<Item> HEMP_CHESTPLATE = ITEMS.register("hemp_chestplate", () -> new HempArmorItem(net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    public static final RegistryObject<Item> HEMP_LEGGINGS = ITEMS.register("hemp_leggings", () -> new HempArmorItem(net.minecraft.world.item.ArmorItem.Type.LEGGINGS, new Item.Properties()));
    public static final RegistryObject<Item> HEMP_BOOTS = ITEMS.register("hemp_boots", () -> new HempArmorItem(net.minecraft.world.item.ArmorItem.Type.BOOTS, new Item.Properties()));
    public static final RegistryObject<Item> MALACHITE_AXE = ITEMS.register("malachite_axe", () -> new MalachiteAxeItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> MANAGAWK = ITEMS.register("managawk", () -> new ManagawkItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> MANAGAWK_THROWN_AXE = ITEMS.register("managawk_thrown_axe", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> MANAGAN = ITEMS.register("managan",
            () -> new ManaganItem(new Item.Properties().stacksTo(1).durability(1337)));
    public static final RegistryObject<Item> STRANGE_LEAF_SUSLYARI = ITEMS.register("strange_leaf_suslyari", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> STRANGE_LEAF_SUSLOEMKOST = ITEMS.register("strange_leaf_susloemkost", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> STRANGE_LEAF_ASUSLAN = ITEMS.register("strange_leaf_asuslan", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> INFUSED_LEATHER = ITEMS.register("infused_leather", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> BASTION = ITEMS.register("bastion", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> QUICK_SORCERER_RING = ITEMS.register("quick_sorcerer_ring", () -> new QuickSorcererRingItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> FAT_SORCERER_RING = ITEMS.register("fat_sorcerer_ring", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> POOR_SORCERER_RING = ITEMS.register("poor_sorcerer_ring", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> UDAV_RING = ITEMS.register("udav_ring", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> YOSYP_RING = ITEMS.register("yosyp_ring", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> FIRST_SORCERER_REGALIA = ITEMS.register("first_sorcerer_regalia", () -> new FirstSorcererRegaliaItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> DESERT_STEEL = ITEMS.register("desert_steel",
            () -> new AncientSteelItem(new Item.Properties()));
    public static final RegistryObject<Item> DUNE_SABRE = ITEMS.register("dune_sabre",
            () -> new DuneSabreItem(new Item.Properties()));
    public static final RegistryObject<Item> INTELLIGENT_BLADE = ITEMS.register("intelligent_blade",
            () -> new IntelligentBladeItem(new Item.Properties()));
    public static final RegistryObject<Item> INFERNO_BLADE = ITEMS.register("inferno_blade",
            () -> new InfernoBladeItem(new Item.Properties()));
    public static final RegistryObject<Item> SERENADE = ITEMS.register("serenade",
            () -> new SerenadeItem(new Item.Properties()));
    public static final RegistryObject<Item> LIVING_FIRECRACKERS = ITEMS.register("living_firecrackers", () -> new LivingFirecrackersItem(new Item.Properties()));
    public static final RegistryObject<EntityType<LivingFirecrackerProjectile>> LIVING_FIRECRACKER = ENTITIES.register("living_firecracker",
            () -> EntityType.Builder.<LivingFirecrackerProjectile>of(LivingFirecrackerProjectile::new, MobCategory.MISC).sized(0.22F, 0.22F).clientTrackingRange(12).updateInterval(1).build("living_firecracker"));
    public static final RegistryObject<EntityType<NuclearFirecrackerEntity>> NUCLEAR_FIRECRACKER = ENTITIES.register("nuclear_firecracker",
            () -> EntityType.Builder.<NuclearFirecrackerEntity>of(NuclearFirecrackerEntity::new, MobCategory.MISC).sized(1.0F, 1.0F).clientTrackingRange(16).updateInterval(1).build("nuclear_firecracker"));
    public static final RegistryObject<Item> MIC_ARMOUR_HEART = ITEMS.register("mic_armour_heart",
            () -> new MicArmourHeartItem(new Item.Properties().stacksTo(1).durability(1337)));
    public static final RegistryObject<Item> MALACHITE_GLOVE = ITEMS.register("malachite_glove",
            () -> new MalachiteGloveItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> DELAYED_DAMAGE_CLOCK = ITEMS.register("delayed_damage_clock",
            () -> new DelayedDamageClockItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> END_DAGGER = ITEMS.register("end_dagger",
            () -> new EndDaggerItem(new Item.Properties().stacksTo(1).durability(1561)));
    public static final RegistryObject<Item> MEGAGANDON = ITEMS.register("megagandon",
            () -> new MegagandonItem(new Item.Properties()));
    public static final RegistryObject<Item> RADIANCE = ITEMS.register("radiance",
            () -> new RadianceItem(new Item.Properties()));
    public static final RegistryObject<Item> FINSKIY_ICE = ITEMS.register("finskiy_ice",
            () -> new FinskiyIceItem(new Item.Properties()));
    public static final RegistryObject<Item> FINSKIY_ICE_GUI_ICON = ITEMS.register("finskiy_ice_gui_icon",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<EntityType<MalachiteDecoyEntity>> MALACHITE_DECOY = ENTITIES.register("malachite_decoy",
            () -> EntityType.Builder.<MalachiteDecoyEntity>of(MalachiteDecoyEntity::new, MobCategory.MISC).sized(0.6F, 1.8F).clientTrackingRange(12).updateInterval(2).build("malachite_decoy"));
    public static final RegistryObject<EntityType<FinskiyBulletEntity>> FINSKIY_BULLET = ENTITIES.register("finskiy_bullet",
            () -> EntityType.Builder.<FinskiyBulletEntity>of(FinskiyBulletEntity::new, MobCategory.MISC).sized(0.22F, 0.22F).clientTrackingRange(12).updateInterval(1).build("finskiy_bullet"));
    public static final RegistryObject<EntityType<ThrownWeaponProjectile>> THROWN_WEAPON = ENTITIES.register("thrown_weapon",
            () -> EntityType.Builder.<ThrownWeaponProjectile>of(ThrownWeaponProjectile::new, MobCategory.MISC).sized(0.35F,0.35F).clientTrackingRange(10).updateInterval(1).build("thrown_weapon"));
    public static final RegistryObject<EntityType<ManaganStreamEntity>> MANAGAN_STREAM = ENTITIES.register("managan_stream",
            () -> EntityType.Builder.<ManaganStreamEntity>of(ManaganStreamEntity::new, MobCategory.MISC)
                    .sized(0.18F, 0.18F).clientTrackingRange(8).updateInterval(1).build("managan_stream"));
    public static final RegistryObject<Item> MALACHITE_TEMPLATE = ITEMS.register("malachite_upgrade_smithing_template",
            () -> new Item(new Item.Properties().stacksTo(64)));
    public static final RegistryObject<Item> ADIDAS_JACKET = ITEMS.register("adidas_jacket", () -> new AdidasJacketItem(false));
    public static final RegistryObject<Item> ADIDAS_JACKET_MALACHITE = ITEMS.register("adidas_jacket_malachite", () -> new AdidasJacketItem(true));
    public static final RegistryObject<Item> SUSLO_BREW = ITEMS.register("suslo_brew", () -> new SusloBrewItem(new Item.Properties()));
    public static final RegistryObject<Item> WARDEN_SOUL = ITEMS.register("warden_soul", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> PSI_AMULET = ITEMS.register("psi_amulet", () -> new PsiAmuletItem(new Item.Properties()));
    public static final RegistryObject<Item> MEAT_HOOK = ITEMS.register("meat_hook", () -> new MeatHookItem(new Item.Properties().stacksTo(1).durability(375)));
    public static final RegistryObject<Item> SOUR_RIBBONS = ITEMS.register("sour_ribbons", () -> new SourRibbonsItem(new Item.Properties()));
    public static final RegistryObject<EntityType<SourRibbonsEntity>> SOUR_RIBBONS_ENTITY = ENTITIES.register("sour_ribbons_entity", () -> EntityType.Builder.<SourRibbonsEntity>of(SourRibbonsEntity::new, MobCategory.MISC).sized(0.25F,0.25F).clientTrackingRange(16).updateInterval(1).build("sour_ribbons_entity"));
    public static final RegistryObject<EntityType<SourRibbonsHitbox>> SOUR_RIBBONS_HITBOX = ENTITIES.register("sour_ribbons_hitbox", () -> EntityType.Builder.<SourRibbonsHitbox>of(SourRibbonsHitbox::new, MobCategory.MISC).sized(0.45F,0.45F).clientTrackingRange(8).updateInterval(1).build("sour_ribbons_hitbox"));
    public static final RegistryObject<Item> HOOK_CHAIN = ITEMS.register("hook_chain", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<EntityType<MeatHookProjectile>> MEAT_HOOK_PROJECTILE = ENTITIES.register("meat_hook_projectile",
            () -> EntityType.Builder.<MeatHookProjectile>of(MeatHookProjectile::new, MobCategory.MISC).sized(0.50F, 0.50F).clientTrackingRange(10).updateInterval(1).build("meat_hook_projectile"));
    public static final RegistryObject<EntityType<MozgoebEntity>> MOZGOEB = ENTITIES.register("mozgoeb",
            () -> EntityType.Builder.of(MozgoebEntity::new, MobCategory.WATER_CREATURE)
                    .sized(0.9F, 0.65F).clientTrackingRange(10).updateInterval(2).build("mozgoeb"));
    public static final RegistryObject<EntityType<SquidwardEntity>> SQUIDWARD = ENTITIES.register("squidward",
            () -> EntityType.Builder.of(SquidwardEntity::new, MobCategory.WATER_CREATURE)
                    .sized(1.6F, 1.2F).clientTrackingRange(12).updateInterval(1).build("squidward"));
    public static final RegistryObject<EntityType<GnomeBastardEntity>> GNOME_BASTARD = ENTITIES.register("gnome_bastard",
            () -> EntityType.Builder.of(GnomeBastardEntity::new, MobCategory.MONSTER)
                    .sized(0.55F, 0.9F).clientTrackingRange(8).updateInterval(2).build("gnome_bastard"));
    public static final RegistryObject<Item> WITHER_RIB = ITEMS.register("wither_rib", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> WITHER_STAFF = ITEMS.register("wither_staff", () -> new WitherStaffItem(new Item.Properties().stacksTo(1).durability(250)));
    public static final RegistryObject<Item> SNIFFER_SOUL = ITEMS.register("sniffer_soul", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> STAFF_OF_EXTINCTION = ITEMS.register("staff_of_extinction",
            () -> new StaffOfExtinctionItem(new Item.Properties()));
    public static final RegistryObject<Item> ARTER = ITEMS.register("arter", () -> new ArterItem(new Item.Properties()));
    public static final RegistryObject<EntityType<ArterProjectile>> ARTER_PROJECTILE = ENTITIES.register("arter_projectile",
            () -> EntityType.Builder.<ArterProjectile>of(ArterProjectile::new, MobCategory.MISC)
                    .sized(0.18F, 0.18F).clientTrackingRange(8).updateInterval(1).build("arter_projectile"));
    public static final RegistryObject<EntityType<KotletaEntity>> KOTLETA = ENTITIES.register("kotleta",
            () -> EntityType.Builder.<KotletaEntity>of(KotletaEntity::new, MobCategory.MISC)
                    .sized(2.5F, 2.5F).clientTrackingRange(12).updateInterval(1).build("kotleta"));
    public static final RegistryObject<EntityType<DagonBeamEntity>> DAGON_BEAM = ENTITIES.register("dagon_beam",
            () -> EntityType.Builder.<DagonBeamEntity>of(DagonBeamEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F).clientTrackingRange(64).updateInterval(1).build("dagon_beam"));
    public static final RegistryObject<Item> DAGON_CORE = ITEMS.register("dagon_core", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> DAGON = ITEMS.register("dagon", () -> new DagonItem(new Item.Properties(), 1));
    public static final RegistryObject<Item> DAGON_II = ITEMS.register("dagon_ii", () -> new DagonItem(new Item.Properties(), 2));
    public static final RegistryObject<Item> DAGON_III = ITEMS.register("dagon_iii", () -> new DagonItem(new Item.Properties(), 3));
    public static final RegistryObject<Item> DAGON_IV = ITEMS.register("dagon_iv", () -> new DagonItem(new Item.Properties(), 4));
    public static final RegistryObject<Item> DAGON_V = ITEMS.register("dagon_v", () -> new DagonItem(new Item.Properties(), 5));
    public static final RegistryObject<Item> MALACHITE_GRANATOMET = ITEMS.register("malachite_granatomet",
            () -> new MalachiteGranatometItem(new Item.Properties().stacksTo(1).durability(900)));

    public static final RegistryObject<Item> SNARYAD = ITEMS.register("snaryad",
            () -> new Item(new Item.Properties().stacksTo(2)));
    public static final RegistryObject<Item> POUCH = ITEMS.register("pouch",
            () -> new PouchItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> POCKET = ITEMS.register("pocket",
            () -> new PocketItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> QUEST_BOOK = ITEMS.register("quest_book",
            () -> new QuestBookItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> RED_BULL = ITEMS.register("red_bull", () -> new PocketFoodItem(true));
    public static final RegistryObject<Item> GABAGOOL = ITEMS.register("gabagool", () -> new PocketFoodItem(false));
    public static final RegistryObject<MenuType<PouchMenu>> POUCH_MENU = MENUS.register("pouch",
            () -> IForgeMenuType.create(PouchMenu::new));
    public static final RegistryObject<MenuType<PocketMenu>> POCKET_MENU = MENUS.register("pocket",
            () -> IForgeMenuType.create(PocketMenu::new));
    public static final RegistryObject<MenuType<MalachiteWorkbenchMenu>> MALACHITE_WORKBENCH_MENU = MENUS.register("malachite_workbench",
            () -> IForgeMenuType.create(MalachiteWorkbenchMenu::new));
    public static final RegistryObject<MenuType<BioethanolStationMenu>> BIOETHANOL_STATION_MENU = MENUS.register("bioethanol_station",
            () -> IForgeMenuType.create(BioethanolStationMenu::new));
    public static final RegistryObject<Item> SERUM = ITEMS.register("serum", () -> new SerumItem(new Item.Properties()));
    public static final RegistryObject<Item> GRANATOMET = ITEMS.register("granatomet",
            () -> new GranatometItem(new Item.Properties().stacksTo(1).durability(450)));
    public static final RegistryObject<EntityType<SnaryadProjectile>> SNARYAD_PROJECTILE = ENTITIES.register("snaryad_projectile",
            () -> EntityType.Builder.<SnaryadProjectile>of(SnaryadProjectile::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(8).updateInterval(10).build("snaryad_projectile"));
    public static final RegistryObject<MobEffect> PSY_TERROR = EFFECTS.register("psy_terror", PsyTerrorEffect::new);
    public static final RegistryObject<MobEffect> EUPHORIA = EFFECTS.register("euphoria", EuphoriaEffect::new);
    public static final RegistryObject<Enchantment> APEX = ENCHANTMENTS.register("apex", ApexEnchantment::new);
    public static final RegistryObject<Enchantment> ARCANE = ENCHANTMENTS.register("arcane", ArcaneEnchantment::new);
    public static final RegistryObject<Enchantment> VTORIACHOK = ENCHANTMENTS.register("vtoriachok", GranatometEnchantment::new);
    public static final RegistryObject<Enchantment> MEAT_MOUNTAIN = ENCHANTMENTS.register("meat_mountain", MeatMountainEnchantment::new);
    public static final RegistryObject<Enchantment> SUSLOVAR = ENCHANTMENTS.register("suslovar", SuslovarEnchantment::new);
    public static final RegistryObject<Enchantment> SUSLYARI = ENCHANTMENTS.register("suslyari", SuslyariEnchantment::new);
    public static final RegistryObject<Enchantment> SUSLOEMKOST = ENCHANTMENTS.register("susloemkost", SusloemkostEnchantment::new);
    public static final RegistryObject<Enchantment> ASUSLAN = ENCHANTMENTS.register("asuslan", AsuslanEnchantment::new);

    public static final RegistryObject<CreativeModeTab> MOD_TAB = CREATIVE_TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.granatomet"))
            .icon(() -> new ItemStack(MALACHITE_WORKBENCH_ITEM.get()))
            .displayItems((parameters, output) -> {
                output.accept(MALACHITE_ORE_ITEM.get());
                output.accept(BURMALDAN_ORE_ITEM.get());
                output.accept(BURMALDAN.get());
                output.accept(BIOETHANOL_STATION_ITEM.get());
                output.accept(MALACHITE_WORKBENCH_ITEM.get());
                output.accept(RAW_MALACHITE.get());
                output.accept(MALACHITE_INGOT.get());
                output.accept(ENRICHED_MALACHITE.get());
                output.accept(BIOETHANOL_PLATE.get());
                output.accept(SHINY_THREAD.get());
                output.accept(HEMP_CLOTH.get()); output.accept(HEMP_HELMET.get()); output.accept(HEMP_CHESTPLATE.get()); output.accept(HEMP_LEGGINGS.get()); output.accept(HEMP_BOOTS.get());
                output.accept(MALACHITE_AXE.get()); output.accept(MANAGAWK.get());
                output.accept(MANAGAN.get());
                output.accept(STRANGE_LEAF_SUSLYARI.get());
                output.accept(STRANGE_LEAF_SUSLOEMKOST.get());
                output.accept(STRANGE_LEAF_ASUSLAN.get());
                output.accept(INFUSED_LEATHER.get());
                output.accept(BASTION.get());
                output.accept(QUICK_SORCERER_RING.get());
                output.accept(FAT_SORCERER_RING.get());
                output.accept(POOR_SORCERER_RING.get());
                output.accept(UDAV_RING.get());
                output.accept(YOSYP_RING.get());
                output.accept(FIRST_SORCERER_REGALIA.get());
                output.accept(DESERT_STEEL.get());
                output.accept(DUNE_SABRE.get());
                output.accept(INTELLIGENT_BLADE.get());
                output.accept(INFERNO_BLADE.get());
                output.accept(SERENADE.get());
                output.accept(MIC_ARMOUR_HEART.get());
                output.accept(LIVING_FIRECRACKERS.get());
                output.accept(MEGAGANDON.get());
                output.accept(MALACHITE_GLOVE.get());
                output.accept(END_DAGGER.get());
                output.accept(DELAYED_DAMAGE_CLOCK.get());
                output.accept(RADIANCE.get());
                output.accept(FINSKIY_ICE.get());
                output.accept(MALACHITE_TEMPLATE.get());
                output.accept(MALACHITE_GRANATOMET.get());
                output.accept(SERUM.get());
                output.accept(GRANATOMET.get());
                output.accept(SNARYAD.get());
                output.accept(POUCH.get());
                output.accept(POCKET.get());
                output.accept(QUEST_BOOK.get());
                output.accept(RED_BULL.get());
                output.accept(GABAGOOL.get());
                output.accept(DAGON.get());
                output.accept(DAGON_II.get());
                output.accept(DAGON_III.get());
                output.accept(DAGON_IV.get());
                output.accept(DAGON_V.get());
                output.accept(DAGON_CORE.get());
                output.accept(MEAT_HOOK.get());
                output.accept(SOUR_RIBBONS.get());
                output.accept(HOOK_CHAIN.get());
                output.accept(PSI_AMULET.get());
                output.accept(WARDEN_SOUL.get());
                output.accept(WITHER_STAFF.get());
                output.accept(SNIFFER_SOUL.get());
                output.accept(STAFF_OF_EXTINCTION.get());
                output.accept(ARTER.get());
                output.accept(WITHER_RIB.get());
                output.accept(SUSLO_BREW.get());
                output.accept(ADIDAS_JACKET.get());
                output.accept(ADIDAS_JACKET_MALACHITE.get());
            }).build());

    public GranatometMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        SOUND_EVENTS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        ENCHANTMENTS.register(bus);
        EFFECTS.register(bus);
        MENUS.register(bus);
        BLOCK_ENTITIES.register(bus);
        SusloNetwork.register();
        // Force custom gamerule registration before any world is created.
        LenientDeathRule.register();
        if (net.minecraftforge.fml.ModList.get().isLoaded("curios")) CuriosDropRuleCompat.register();
        CREATIVE_TABS.register(bus);
        bus.addListener(ClientSetup::registerRenderers);
        bus.addListener(ClientSetup::registerLayerDefinitions);
        bus.addListener(GnomeBastardRegistration::registerAttributes);
        bus.addListener(AquaticMobRegistration::registerAttributes);
        bus.addListener(MalachiteDecoyEntity::registerAttributes);
        bus.addListener(SourRibbonsHitbox::registerAttributes);
        bus.addListener(AquaticMobRegistration::registerSpawnPlacements);
        bus.addListener(GnomeBastardRegistration::registerSpawnPlacements);
        bus.addListener(ClientSetup::addPlayerLayers);
        bus.addListener(ClientSetup::registerScreens);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            MinecraftForge.EVENT_BUS.register(ClientSetup.class);
            MinecraftForge.EVENT_BUS.register(FinskiyIceClient.class);
        });
    }
}
