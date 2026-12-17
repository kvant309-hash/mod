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
        CHANNEL.registerMessage(6, FinskiyScopeTogglePacket.class,
                (msg, buffer) -> { }, buffer -> new FinskiyScopeTogglePacket(),
                (msg, context) -> {
                    context.get().enqueueWork(() -> {
                        ServerPlayer player = context.get().getSender();
                        if (player != null) FinskiyIceItem.toggleScopeServer(player);
                    });
                    context.get().setPacketHandled(true);
                });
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
