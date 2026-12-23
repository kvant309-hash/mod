package ru.example.granatomet;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

public class MalachiteWorkbenchBlock extends Block {
    public MalachiteWorkbenchBlock(Properties properties) { super(properties); }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            BurmaldanEvents.award(serverPlayer, new net.minecraft.resources.ResourceLocation(GranatometMod.MOD_ID, "craft_drunk_order"), "opened");
            MenuProvider provider = new net.minecraft.world.SimpleMenuProvider(
                    (id, inventory, p) -> new MalachiteWorkbenchMenu(id, inventory, pos),
                    Component.translatable("block.granatomet.malachite_workbench"));
            NetworkHooks.openScreen(serverPlayer, provider, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
