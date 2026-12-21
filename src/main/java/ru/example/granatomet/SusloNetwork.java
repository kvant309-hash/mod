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
        CHANNEL.registerMessage(7, MicVolumePacket.class,\n                (msg, buffer) -> buffer.writeFloat(msg.volume),\n                buffer -> new MicVolumePacket(buffer.readFloat()),\n                (msg, context) -> {\n                    context.get().enqueueWork(() -> {\n                        ServerPlayer player = context.get().getSender();\n                        if (player == null || !player.isUsingItem() || !(player.getUseItem().getItem() instanceof MicArmourHeartItem)) return;\n                        float volume = Math.max(0.0F, Math.min(1.0F, msg.volume));\n                        player.getPersistentData().putFloat(MicArmourHeartEvents.VOLUME_KEY, volume);\n                        player.getPersistentData().putLong(MicArmourHeartEvents.VOLUME_TICK_KEY, player.level().getGameTime());\n                    });\n                    context.get().setPacketHandled(true);\n                });\n        CHANNEL.registerMessage(8, MicPresetToastPacket.class,\n                (msg, buffer) -> buffer.writeInt(msg.preset),\n                buffer -> new MicPresetToastPacket(buffer.readInt()),\n                (msg, context) -> {\n                    context.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(\n                            net.minecraftforge.api.distmarker.Dist.CLIENT,\n                            () -> () -> MicClientEvents.showPreset(msg.preset)));\n                    context.get().setPacketHandled(true);\n                });\n        CHANNEL.registerMessage(9, MicShakePacket.class,\n                (msg, buffer) -> buffer.writeFloat(msg.intensity),\n                buffer -> new MicShakePacket(buffer.readFloat()),\n                (msg, context) -> {\n                    context.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(\n                            net.minecraftforge.api.distmarker.Dist.CLIENT,\n                            () -> () -> MicClientEvents.setShake(msg.intensity)));\n                    context.get().setPacketHandled(true);\n                });\n        CHANNEL.registerMessage(6, FinskiyScopeTogglePacket.class,
                (msg, buffer) -> { }, buffer -> new FinskiyScopeTogglePacket(),
                (msg, context) -> {
                    context.get().enqueueWork(() -> {
                        ServerPlayer player = context.get().getSender();
                        if (player != null) FinskiyIceItem.toggleScopeServer(player);
                    });
                    context.get().setPacketHandled(true);
                });
    }

    public static void sendMicPresetToast(ServerPlayer player, int preset) {\n        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new MicPresetToastPacket(preset));\n    }\n\n    public static void sendMicShake(ServerPlayer player, float intensity) {\n        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new MicShakePacket(intensity));\n    }\n\n    public static void syncFinskiyScopeOff(ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new FinskiyScopeOffPacket());
    }

    public static void sync(ServerPlayer player, double value, boolean show) {
        sync(player, value, show, false);
    }

    public static void sync(ServerPlayer player, double value, boolean show, boolean insufficient) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SusloSyncPacket(value, show, insufficient));
    }

    public static class MicVolumePacket { final float volume; public MicVolumePacket(float volume) { this.volume = volume; } }\n    public static class MicPresetToastPacket { final int preset; public MicPresetToastPacket(int preset) { this.preset = preset; } }\n    public static class MicShakePacket { final float intensity; public MicShakePacket(float intensity) { this.intensity = intensity; } }\n    public static class FinskiyScopeOffPacket { }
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
