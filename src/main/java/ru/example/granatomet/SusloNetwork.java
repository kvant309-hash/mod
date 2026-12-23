package ru.example.granatomet;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class SusloNetwork {
    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(GranatometMod.MOD_ID, "main"),
            () -> VERSION, VERSION::equals, VERSION::equals);

    private SusloNetwork() {}

    public static void register() {
        CHANNEL.registerMessage(0, SusloSyncPacket.class,
                (msg, buffer) -> { buffer.writeDouble(msg.value); buffer.writeBoolean(msg.show); buffer.writeBoolean(msg.insufficient); },
                buffer -> new SusloSyncPacket(buffer.readDouble(), buffer.readBoolean(), buffer.readBoolean()),
                (msg, context) -> {
                    context.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                            net.minecraftforge.api.distmarker.Dist.CLIENT,
                            () -> () -> SusloHud.update(msg.value, msg.show, msg.insufficient)));
                    context.get().setPacketHandled(true);
                });
        CHANNEL.registerMessage(1, AdidasControlPacket.class,
                (msg, buffer) -> { buffer.writeBoolean(msg.shiftDown); buffer.writeBoolean(msg.jump); },
                buffer -> new AdidasControlPacket(buffer.readBoolean(), buffer.readBoolean()),
                (msg, context) -> {
                    context.get().enqueueWork(() -> {
                        net.minecraft.server.level.ServerPlayer player = context.get().getSender();
                        if (player == null) return;
                        player.getPersistentData().putBoolean("granatomet_adidas_shift", msg.shiftDown);
                        if (msg.jump && player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST)
                                .is(GranatometMod.ADIDAS_JACKET_MALACHITE.get()) && !player.onGround()
                                && player.getPersistentData().getInt("granatomet_adidas_air_ticks") > 2) {
                            int used = player.getPersistentData().getInt("granatomet_adidas_jumps");
                            if (used < 3) {
                                var motion = player.getDeltaMovement();
                                player.setDeltaMovement(motion.x, 0.594D, motion.z);
                                player.fallDistance = 0.0F;
                                player.hasImpulse = true;
                                player.getPersistentData().putInt("granatomet_adidas_jumps", used + 1);
                            }
                        }
                    });
                    context.get().setPacketHandled(true);
                });
        CHANNEL.registerMessage(2, SerenadeDashPacket.class,
                (msg, buffer) -> { }, buffer -> new SerenadeDashPacket(),
                (msg, context) -> {
                    context.get().enqueueWork(() -> {
                        ServerPlayer player = context.get().getSender();
                        if (player != null) SerenadeEvents.dash(player);
                    });
                    context.get().setPacketHandled(true);
                });
        CHANNEL.registerMessage(3, SerenadeDashReadyPacket.class,
                (msg, buffer) -> { }, buffer -> new SerenadeDashReadyPacket(),
                (msg, context) -> {
                    context.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                            net.minecraftforge.api.distmarker.Dist.CLIENT,
                            () -> () -> ClientSetup.resetSerenadeDash()));
                    context.get().setPacketHandled(true);
                });
        CHANNEL.registerMessage(4, FinskiyScopeOffPacket.class,
                (msg, buffer) -> { }, buffer -> new FinskiyScopeOffPacket(),
                (msg, context) -> { context.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT, () -> () -> FinskiyIceClient.setScoped(false))); context.get().setPacketHandled(true); });
        CHANNEL.registerMessage(5, FinskiyFirePacket.class,
                (msg, buffer) -> { }, buffer -> new FinskiyFirePacket(),
                (msg, context) -> { context.get().enqueueWork(() -> { ServerPlayer player = context.get().getSender(); if (player != null && player.getMainHandItem().getItem() instanceof FinskiyIceItem) FinskiyIceItem.fire((net.minecraft.server.level.ServerLevel)player.level(), player, player.getMainHandItem()); }); context.get().setPacketHandled(true); });
        CHANNEL.registerMessage(7, MicVolumePacket.class,
                (msg, buffer) -> buffer.writeFloat(msg.volume),
                buffer -> new MicVolumePacket(buffer.readFloat()),
                (msg, context) -> {
                    context.get().enqueueWork(() -> {
                        ServerPlayer player = context.get().getSender();
                        if (player == null || !player.isUsingItem() || !(player.getUseItem().getItem() instanceof MicArmourHeartItem)) return;
                        float volume = Math.max(0.0F, Math.min(1.0F, msg.volume));
                        float peak = player.getPersistentData().getFloat(MicArmourHeartEvents.VOLUME_KEY);
                        player.getPersistentData().putFloat(MicArmourHeartEvents.VOLUME_KEY, Math.max(peak, volume));
                        player.getPersistentData().putLong(MicArmourHeartEvents.VOLUME_TICK_KEY, player.level().getGameTime());
                    });
                    context.get().setPacketHandled(true);
                });
        CHANNEL.registerMessage(8, MicPresetToastPacket.class,
                (msg, buffer) -> buffer.writeInt(msg.preset),
                buffer -> new MicPresetToastPacket(buffer.readInt()),
                (msg, context) -> {
                    context.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                            net.minecraftforge.api.distmarker.Dist.CLIENT,
                            () -> () -> MicClientEvents.showPreset(msg.preset)));
                    context.get().setPacketHandled(true);
                });
        CHANNEL.registerMessage(11, FirecrackerAimPacket.class,
                (msg, buffer) -> { buffer.writeDouble(msg.x); buffer.writeDouble(msg.y); buffer.writeDouble(msg.z); },
                buffer -> new FirecrackerAimPacket(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()),
                (msg, context) -> {
                    context.get().enqueueWork(() -> {
                        ServerPlayer player = context.get().getSender();
                        if (player == null || !player.isUsingItem()
                                || !(player.getUseItem().getItem() instanceof LivingFirecrackersItem)
                                || LivingFirecrackersItem.mode(player.getUseItem()) != 2) return;
                        net.minecraft.world.phys.Vec3 point = new net.minecraft.world.phys.Vec3(msg.x, msg.y, msg.z);
                        if (player.distanceToSqr(point) > 40000.0D) return;
                        net.minecraft.core.BlockPos next = net.minecraft.core.BlockPos.containing(point).above();
                        long oldPacked = player.getPersistentData().getLong("LivingFirecrackersAimLight");
                        net.minecraft.core.BlockPos old = net.minecraft.core.BlockPos.of(oldPacked);
                        if (oldPacked != 0L && !old.equals(next)
                                && player.level().getBlockState(old).is(net.minecraft.world.level.block.Blocks.LIGHT))
                            player.level().setBlock(old, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                        if (player.level().isEmptyBlock(next))
                            player.level().setBlock(next, net.minecraft.world.level.block.Blocks.LIGHT.defaultBlockState()
                                    .setValue(net.minecraft.world.level.block.LightBlock.LEVEL, 5), 3);
                        player.getPersistentData().putLong("LivingFirecrackersAimLight", next.asLong());
                    });
                    context.get().setPacketHandled(true);
                });
        CHANNEL.registerMessage(10, FirecrackerModeToastPacket.class,
                (msg, buffer) -> buffer.writeInt(msg.mode),
                buffer -> new FirecrackerModeToastPacket(buffer.readInt()),
                (msg, context) -> {
                    context.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                            net.minecraftforge.api.distmarker.Dist.CLIENT,
                            () -> () -> MicClientEvents.showFirecrackersMode(msg.mode)));
                    context.get().setPacketHandled(true);
                });
        CHANNEL.registerMessage(9, MicShakePacket.class,
                (msg, buffer) -> buffer.writeFloat(msg.intensity),
                buffer -> new MicShakePacket(buffer.readFloat()),
                (msg, context) -> {
                    context.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                            net.minecraftforge.api.distmarker.Dist.CLIENT,
                            () -> () -> MicClientEvents.setShake(msg.intensity)));
                    context.get().setPacketHandled(true);
                });
        CHANNEL.registerMessage(12, SourRibbonsControlPacket.class,
                (msg, buffer) -> { }, buffer -> new SourRibbonsControlPacket(),
                (msg, context) -> {
                    context.get().enqueueWork(() -> {
                        ServerPlayer player = context.get().getSender();
                        if (player == null || !player.getMainHandItem().is(GranatometMod.SOUR_RIBBONS.get())) return;
                        SourRibbonsEntity tentacle = SourRibbonsEntity.findOwned(player.level(), player);
                        if (tentacle == null || !tentacle.isAlive()) return;

                        // This packet is sent only by a physical LMB press while RMB is held.
                        // Resolve the tether through the owner's stored UUID, never through
                        // the victim's current proximity to the player.
                        if (tentacle.isHoldingTarget()) {
                            tentacle.pullTarget();
                        } else if (tentacle.isLatched()) {
                            tentacle.pullPlayerToAnchor();
                        }
                    });
                    context.get().setPacketHandled(true);
                });
        CHANNEL.registerMessage(6, FinskiyScopeTogglePacket.class,
                (msg, buffer) -> { }, buffer -> new FinskiyScopeTogglePacket(),
                (msg, context) -> {
                    context.get().enqueueWork(() -> {
                        ServerPlayer player = context.get().getSender();
                        if (player != null) FinskiyIceItem.toggleScopeServer(player);
                    });
                    context.get().setPacketHandled(true);
                });
        CHANNEL.registerMessage(13, SerumControlPacket.class,
                (msg, buffer) -> {
                    buffer.writeBoolean(msg.active);
                    buffer.writeEnum(msg.hand);
                    buffer.writeInt(msg.wave);
                    buffer.writeInt(msg.amplitude);
                    buffer.writeInt(msg.octave);
                    buffer.writeInt(msg.unison);
                    buffer.writeBoolean(msg.muted);
                },
                buffer -> new SerumControlPacket(buffer.readBoolean(),
                        buffer.readEnum(net.minecraft.world.InteractionHand.class), buffer.readInt(),
                        buffer.readInt(), buffer.readInt(), buffer.readInt(), buffer.readBoolean()),
                (msg, context) -> {
                    context.get().enqueueWork(() -> {
                        ServerPlayer player = context.get().getSender();
                        if (player != null && player.getItemInHand(msg.hand).getItem() instanceof SerumItem) {
                            SerumItem.setSettings(player.getItemInHand(msg.hand), msg.wave, msg.amplitude,
                                    msg.octave, msg.unison, msg.muted);
                            if (msg.hand == net.minecraft.world.InteractionHand.MAIN_HAND) {
                                SerumEvents.setControl(player, msg.active, msg.wave,
                                        msg.amplitude, msg.octave, msg.unison);
                            }
                        }
                    });
                    context.get().setPacketHandled(true);
                });
    }

    public static void sendFirecrackerModeToast(ServerPlayer player, int mode) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new FirecrackerModeToastPacket(mode));
    }

    public static void sendMicPresetToast(ServerPlayer player, int preset) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new MicPresetToastPacket(preset));
    }

    public static void sendMicShake(ServerPlayer player, float intensity) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new MicShakePacket(intensity));
    }

    public static void syncFinskiyScopeOff(ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new FinskiyScopeOffPacket());
    }

    public static void sync(ServerPlayer player, double value, boolean show) {
        sync(player, value, show, false);
    }

    public static void sync(ServerPlayer player, double value, boolean show, boolean insufficient) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SusloSyncPacket(value, show, insufficient));
    }

    public static class SerumControlPacket {
        final boolean active;
        final net.minecraft.world.InteractionHand hand;
        final int wave;
        final int amplitude;
        final int octave;
        final int unison;
        final boolean muted;
        public SerumControlPacket(boolean active, net.minecraft.world.InteractionHand hand,
                                  int wave, int amplitude, int octave, int unison, boolean muted) {
            this.active = active;
            this.hand = hand;
            this.wave = wave;
            this.amplitude = amplitude;
            this.octave = octave;
            this.unison = unison;
            this.muted = muted;
        }
    }

    public static class MicVolumePacket { final float volume; public MicVolumePacket(float volume) { this.volume = volume; } }
    public static class MicPresetToastPacket { final int preset; public MicPresetToastPacket(int preset) { this.preset = preset; } }
    public static class MicShakePacket { final float intensity; public MicShakePacket(float intensity) { this.intensity = intensity; } }
    public static class FirecrackerModeToastPacket { final int mode; public FirecrackerModeToastPacket(int mode) { this.mode = mode; } }
    public static class FirecrackerAimPacket { final double x,y,z; public FirecrackerAimPacket(double x,double y,double z){this.x=x;this.y=y;this.z=z;} }
    public static class SourRibbonsControlPacket { }
    public static class FinskiyScopeOffPacket { }
    public static class FinskiyFirePacket { }
    public static class FinskiyScopeTogglePacket { }
    public static class SerenadeDashPacket { }
    public static class SerenadeDashReadyPacket { }

    public static class AdidasControlPacket {
        final boolean shiftDown;
        final boolean jump;
        public AdidasControlPacket(boolean shiftDown, boolean jump) {
            this.shiftDown = shiftDown;
            this.jump = jump;
        }
    }

    public static class SusloSyncPacket {
        final double value;
        final boolean show;
        final boolean insufficient;
        SusloSyncPacket(double value, boolean show, boolean insufficient) {
            this.value = value; this.show = show; this.insufficient = insufficient;
        }
    }
}
