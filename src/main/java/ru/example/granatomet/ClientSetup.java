package ru.example.granatomet;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.InputEvent;
import com.mojang.math.Axis;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class ClientSetup {
    private static int recoilTicks = 0;
    private static boolean jumpWasDown = false;
    private static boolean shiftWasDown = false;
    private static int malachiteAirJumps = 0;
    private static int ticksSinceGround = 0;
    private static boolean serenadeDashUsed = false;
    private static int serenadeDashCooldownTicks = 0;
    private static boolean serenadeDashAttackKeyHeld = false;
    private static boolean serumWasActive = false;
    private static int serumSyncTicks = 0;
    public static void resetSerenadeDash() { serenadeDashUsed = false; }
    private static final int RECOIL_DURATION = 10;
    private static final float DOWNWARD_OFFSET = -0.32F;

    public static void triggerRecoil() { recoilTicks = RECOIL_DURATION; }


    private static boolean isLauncher(net.minecraft.world.item.ItemStack stack) {
        return stack.is(GranatometMod.GRANATOMET.get()) || stack.is(GranatometMod.MALACHITE_GRANATOMET.get()) || stack.is(GranatometMod.FINSKIY_ICE.get());
    }

    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(GranatometMod.SNARYAD_PROJECTILE.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(GranatometMod.LIVING_FIRECRACKER.get(),
                context -> new FirecrackerEntityRenderer<>(context, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.FIREWORK_ROCKET)));
        event.registerEntityRenderer(GranatometMod.NUCLEAR_FIRECRACKER.get(),
                context -> new FirecrackerEntityRenderer<>(context, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TNT)));
        event.registerBlockEntityRenderer(GranatometMod.BIOETHANOL_STATION_BE.get(), BioethanolStationRenderer::new);
        event.registerEntityRenderer(GranatometMod.MEAT_HOOK_PROJECTILE.get(), MeatHookRenderer::new);
        event.registerEntityRenderer(GranatometMod.SOUR_RIBBONS_ENTITY.get(), SourRibbonsRenderer::new);
        event.registerEntityRenderer(GranatometMod.SOUR_RIBBONS_HITBOX.get(), SourRibbonsHitboxRenderer::new);
        event.registerEntityRenderer(GranatometMod.GNOME_BASTARD.get(), GnomeBastardRenderer::new);
        event.registerEntityRenderer(GranatometMod.MOZGOEB.get(), MozgoebRenderer::new);
        event.registerEntityRenderer(GranatometMod.SQUIDWARD.get(), SquidwardRenderer::new);
        event.registerEntityRenderer(GranatometMod.KOTLETA.get(), KotletaRenderer::new);
        event.registerEntityRenderer(GranatometMod.ARTER_PROJECTILE.get(), ArterProjectileRenderer::new);
        event.registerEntityRenderer(GranatometMod.FINSKIY_BULLET.get(), FinskiyBulletRenderer::new);
        event.registerEntityRenderer(GranatometMod.MANAGAN_STREAM.get(), ManaganStreamRenderer::new);
        event.registerEntityRenderer(GranatometMod.THROWN_WEAPON.get(), ThrownWeaponRenderer::new);
        event.registerEntityRenderer(GranatometMod.MALACHITE_DECOY.get(), MalachiteDecoyRenderer::new);
        event.registerEntityRenderer(GranatometMod.DAGON_BEAM.get(), DagonBeamRenderer::new);
    }

    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(GnomeBastardModel.LAYER_LOCATION, GnomeBastardModel::createBodyLayer);
        event.registerLayerDefinition(KotletaModel.LAYER_LOCATION, KotletaModel::createBodyLayer);
    }

    public static void addPlayerLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            var renderer = event.getSkin(skin);
            if (renderer instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer playerRenderer) {
                playerRenderer.addLayer(new AdidasJacketLayer(playerRenderer));
            }
        }
    }

    public static void registerScreens(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(GranatometMod.POUCH_MENU.get(), PouchScreen::new);
            MenuScreens.register(GranatometMod.POCKET_MENU.get(), PocketBilliardsScreen::new);
            MenuScreens.register(GranatometMod.MALACHITE_WORKBENCH_MENU.get(), MalachiteWorkbenchScreen::new);
            MenuScreens.register(GranatometMod.BIOETHANOL_STATION_MENU.get(), BioethanolStationScreen::new);
            if (net.minecraftforge.fml.ModList.get().isLoaded("plasmovoice")) {
                su.plo.voice.api.client.PlasmoVoiceClient.getAddonsLoader().load(new MicPlasmoVoiceAddon());
            }
            if (net.minecraftforge.fml.ModList.get().isLoaded("curios")) {
                top.theillusivec4.curios.api.client.CuriosRendererRegistry.register(
                        GranatometMod.FIRST_SORCERER_REGALIA.get(), EmptyCurioRenderer::new);
            }
        });
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (recoilTicks > 0) recoilTicks--;
        if (serenadeDashCooldownTicks > 0) serenadeDashCooldownTicks--;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof PocketBilliardsScreen pocketScreen) {
            pocketScreen.tickBilliards();
        }
        if (minecraft.player != null) {
            boolean serumHeld = minecraft.screen == null
                    && minecraft.player.getMainHandItem().getItem() instanceof SerumItem;
            boolean serumActive = serumHeld && minecraft.options.keyAttack.isDown();
            if (serumActive) {
                serumSyncTicks++;
                if (!serumWasActive || serumSyncTicks >= 5) {
                    serumSyncTicks = 0;
                    var serumStack = minecraft.player.getMainHandItem();
                    SusloNetwork.CHANNEL.sendToServer(new SusloNetwork.SerumControlPacket(true, InteractionHand.MAIN_HAND,
                            SerumItem.getWave(serumStack), SerumItem.getAmplitude(serumStack),
                            SerumItem.getOctave(serumStack), SerumItem.getUnison(serumStack),
                            SerumItem.isMuted(serumStack)));
                }
            } else if (serumWasActive) {
                var serumStack = minecraft.player.getMainHandItem();
                SusloNetwork.CHANNEL.sendToServer(new SusloNetwork.SerumControlPacket(false, InteractionHand.MAIN_HAND,
                        SerumItem.getWave(serumStack), SerumItem.getAmplitude(serumStack),
                        SerumItem.getOctave(serumStack), SerumItem.getUnison(serumStack),
                        SerumItem.isMuted(serumStack)));
                serumSyncTicks = 0;
            }
            serumWasActive = serumActive;
            if (!minecraft.options.keyAttack.isDown()) serenadeDashAttackKeyHeld = false;
            if (minecraft.player.onGround()) serenadeDashUsed = false;
            if (SerenadeItem.clientParryActive(minecraft.player)) {
                minecraft.player.swinging = false;
                minecraft.player.swingTime = 0;
                minecraft.player.attackAnim = 0.0F;
            }
            boolean wearingMalachiteJacket = minecraft.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST)
                    .is(GranatometMod.ADIDAS_JACKET_MALACHITE.get());
            boolean jumpDown = minecraft.options.keyJump.isDown();
            boolean shiftDown = minecraft.options.keyShift.isDown();
            if (shiftDown != shiftWasDown) {
                SusloNetwork.CHANNEL.sendToServer(new SusloNetwork.AdidasControlPacket(shiftDown, false));
                shiftWasDown = shiftDown;
            }
            if (minecraft.player.onGround() || !wearingMalachiteJacket) {
                malachiteAirJumps = 0;
                ticksSinceGround = 0;
            } else {
                ticksSinceGround++;
            }
            // Ignore the first two airborne ticks: the key edge from the ground jump
            // can otherwise be mistaken for an extra mid-air jump.
            if (wearingMalachiteJacket && jumpDown && !jumpWasDown && !minecraft.player.onGround()
                    && ticksSinceGround > 2 && malachiteAirJumps < 3) {
                malachiteAirJumps++;
                var motion = minecraft.player.getDeltaMovement();
                // 0.594 m/tick gives roughly twice the normal vanilla jump height.
                minecraft.player.setDeltaMovement(motion.x, 0.594D, motion.z);
                minecraft.player.fallDistance = 0.0F;
                SusloNetwork.CHANNEL.sendToServer(new SusloNetwork.AdidasControlPacket(shiftDown, true));
                for (int i = 0; i < 24; i++) {
                    double angle = Math.PI * 2.0D * i / 24.0D;
                    minecraft.player.level().addParticle(net.minecraft.core.particles.ParticleTypes.END_ROD,
                            minecraft.player.getX() + Math.cos(angle) * 0.65D,
                            minecraft.player.getY() + 0.05D,
                            minecraft.player.getZ() + Math.sin(angle) * 0.65D,
                            0.0D, 0.025D, 0.0D);
                }
            }
            jumpWasDown = jumpDown;
        }
        if (recoilTicks > 0 && minecraft.player != null
                && isLauncher(minecraft.player.getMainHandItem())) {
            minecraft.player.swinging = false;
            minecraft.player.swingTime = 0;
            minecraft.player.attackAnim = 0.0F;
        }
    }


    @SubscribeEvent
    public static void onSourRibbonsMouseButton(InputEvent.MouseButton.Pre event) {
        if (event.getButton() != org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT
                || event.getAction() != org.lwjgl.glfw.GLFW.GLFW_PRESS) return;

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.screen != null
                || !minecraft.player.getMainHandItem().is(GranatometMod.SOUR_RIBBONS.get())
                || !minecraft.options.keyUse.isDown()) return;

        // A real mouse-button event catches LMB even when the cursor is over empty air.
        // Shift+LMB on the weak point is deliberately passed to vanilla combat.
        if (minecraft.player.isShiftKeyDown()
                && minecraft.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit
                && hit.getEntity() instanceof SourRibbonsHitbox) return;

        // The server resolves the owner's active tether by its persistent UUID. Do not
        // gate the packet on the client entity tracker: a telekinetically thrown victim
        // can move outside the client's local search box.
        event.setCanceled(true);
        SusloNetwork.CHANNEL.sendToServer(new SusloNetwork.SourRibbonsControlPacket());
    }

    @SubscribeEvent
    public static void onSerumAttackInput(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isAttack()) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.screen != null
                || !(minecraft.player.getMainHandItem().getItem() instanceof SerumItem)) return;
        event.setCanceled(true);
        event.setSwingHand(false);
    }

    @SubscribeEvent
    public static void onFinskiyFireInput(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isAttack()) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || !(minecraft.player.getMainHandItem().getItem() instanceof FinskiyIceItem)) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        triggerRecoil();
        SusloNetwork.CHANNEL.sendToServer(new SusloNetwork.FinskiyFirePacket());
    }

    @SubscribeEvent
    public static void onSerenadeAttackInput(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isAttack()) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.player.onGround()) serenadeDashUsed = false;
        if (minecraft.player == null || serenadeDashAttackKeyHeld || serenadeDashUsed
                || serenadeDashCooldownTicks > 0 || minecraft.player.onGround()
                || !(minecraft.player.getMainHandItem().getItem() instanceof SerenadeItem)
                || minecraft.player.getXRot() < 30.0F) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        serenadeDashUsed = true;
        serenadeDashAttackKeyHeld = true;
        serenadeDashCooldownTicks = 5;
        // Predict the dash locally so vanilla client movement does not swallow
        // the server-side impulse before it is synchronized back.
        var look = minecraft.player.getLookAngle().normalize();
        minecraft.player.setDeltaMovement(look.scale(1.45D));
        minecraft.player.hasImpulse = true;
        minecraft.player.fallDistance = 0.0F;
        SusloNetwork.CHANNEL.sendToServer(new SusloNetwork.SerenadeDashPacket());
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return;
        if (event.getHand() == InteractionHand.MAIN_HAND
                && minecraft.player.getMainHandItem().getItem() instanceof SerenadeItem
                && SerenadeItem.clientParryActive(minecraft.player)) {
            event.getPoseStack().translate(-0.12F, -0.10F, 0.22F);
            event.getPoseStack().mulPose(Axis.XP.rotationDegrees(24.0F));
            return;
        }
        if (event.getHand() != InteractionHand.MAIN_HAND || recoilTicks <= 0) return;
        if (!isLauncher(minecraft.player.getMainHandItem())) return;
        float progress = 1.0F - recoilTicks / (float) RECOIL_DURATION;
        float eased = progress * progress * (3.0F - 2.0F * progress);
        float verticalOffset = DOWNWARD_OFFSET * (1.0F - eased);
        PoseStack pose = event.getPoseStack();
        pose.translate(0.0F, verticalOffset, 0.0F);
    }
}
