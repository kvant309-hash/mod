package ru.example.granatomet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BurmaldanEvents {
    private static final ResourceLocation DRUNK_ORDER = new ResourceLocation(GranatometMod.MOD_ID, "craft_drunk_order");
    private static final ResourceLocation SERVICE_ISSUE = new ResourceLocation(GranatometMod.MOD_ID, "tabellnoe");
    private static final ResourceLocation POWERFUL_METAL = new ResourceLocation(GranatometMod.MOD_ID, "potuzhny_metal");
    private BurmaldanEvents() {}

    public static void award(ServerPlayer player, ResourceLocation id, String criterion) {
        var advancement = player.getServer().getAdvancements().getAdvancement(id);
        if (advancement != null) player.getAdvancements().award(advancement, criterion);
        if (id.equals(POWERFUL_METAL)) BurmaldanData.world(player.getServer()).unlockInfusion();
    }

    @SubscribeEvent
    public static void onCraft(PlayerEvent.ItemCraftedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (event.getCrafting().is(GranatometMod.MALACHITE_WORKBENCH_ITEM.get()))
            award(player, DRUNK_ORDER, "crafted");
        if (event.getCrafting().is(GranatometMod.DAGON.get()))
            award(player, SERVICE_ISSUE, "crafted");
    }

    @SubscribeEvent
    public static void onMobDeath(LivingDeathEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel level) || level.isClientSide
                || event.getEntity() instanceof Player) return;
        if (level.dimension() != net.minecraft.world.level.Level.NETHER) return;
        if (!BurmaldanData.world(level.getServer()).isInfusionUnlocked()) return;

        LivingEntity mob = event.getEntity();
        BlockPos origin = mob.blockPosition();
        BlockPos.betweenClosedStream(origin.offset(-8, -8, -8), origin.offset(8, 8, 8)).forEach(pos -> {
            if (Vec3.atCenterOf(pos).distanceToSqr(mob.position()) > 64.0D
                    || !level.getBlockState(pos).is(Blocks.NETHER_QUARTZ_ORE)) return;
            int deaths = BurmaldanData.dimension(level).addDeath(pos.asLong());
            spawnBloodTrail(level, mob.position().add(0.0D, mob.getBbHeight() * 0.5D, 0.0D), Vec3.atCenterOf(pos));
            if (deaths >= 5) {
                level.setBlock(pos, GranatometMod.BURMALDAN_ORE.get().defaultBlockState(), 3);
                level.levelEvent(2001, pos, net.minecraft.world.level.block.Block.getId(Blocks.NETHER_QUARTZ_ORE.defaultBlockState()));
            }
        });
    }

    private static void spawnBloodTrail(ServerLevel level, Vec3 start, Vec3 end) {
        DustParticleOptions red = new DustParticleOptions(new Vector3f(0.95F, 0.015F, 0.055F), 0.8F);
        Vec3 delta = end.subtract(start);
        int steps = Math.max(2, (int)Math.ceil(delta.length() * 5.0D));
        for (int i = 0; i <= steps; i++) {
            Vec3 point = start.add(delta.scale(i / (double) steps));
            level.sendParticles(red, point.x, point.y, point.z, 1, 0.015D, 0.015D, 0.015D, 0.0D);
        }
    }
}
