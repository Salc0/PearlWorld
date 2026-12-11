package com.custom.pearlworld;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod("pearlworld")
public class PearlWorldMod {
    public static final String MODID = "pearlworld";
    public static final ResourceKey<Level> PEARL_DIM = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(MODID, "pearl_dimension"));

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final RegistryObject<Item> PEARL_WORLD_ITEM = ITEMS.register("pearl_world", () -> new PearlWorldItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public PearlWorldMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(modEventBus);
        modEventBus.addListener(this::addCreative);
        MinecraftForge.EVENT_BUS.register(this);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(PEARL_WORLD_ITEM);
        }
    }

    @SubscribeEvent
    public void onMobSpawn(MobSpawnEvent.FinalizeSpawn event) {
        if (event.getLevel().getLevel().dimension().equals(PEARL_DIM)) {
            if (event.getEntity().getType().getCategory() == MobCategory.MONSTER) {
                event.setSpawnCancelled(true);
            }
        }
    }

    public static class PearlWorldItem extends Item {
        public PearlWorldItem(Properties props) {
            super(props);
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return true;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
                CompoundTag data = serverPlayer.getPersistentData();
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.4F);

                if (level.dimension().equals(PEARL_DIM)) {
                    String dimStr = data.contains("pw_dim") ? data.getString("pw_dim") : "minecraft:overworld";
                    ResourceKey<Level> targetKey = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(dimStr));
                    ServerLevel targetLevel = serverPlayer.server.getLevel(targetKey);
                    if (targetLevel == null) targetLevel = serverPlayer.server.overworld();

                    double x = data.contains("pw_x") ? data.getDouble("pw_x") : 0.5;
                    double y = data.contains("pw_y") ? data.getDouble("pw_y") : 80.0;
                    double z = data.contains("pw_z") ? data.getDouble("pw_z") : 0.5;

                    serverPlayer.teleportTo(targetLevel, x, y, z, serverPlayer.getYRot(), serverPlayer.getXRot());
                } else {
                    ServerLevel pearlLevel = serverPlayer.server.getLevel(PEARL_DIM);
                    if (pearlLevel != null) {
                        data.putString("pw_dim", level.dimension().location().toString());
                        data.putDouble("pw_x", serverPlayer.getX());
                        data.putDouble("pw_y", serverPlayer.getY());
                        data.putDouble("pw_z", serverPlayer.getZ());

                        int hx = data.contains("pw_hx") ? data.getInt("pw_hx") : 0;
                        int hz = data.contains("pw_hz") ? data.getInt("pw_hz") : 0;
                        pearlLevel.getChunk(hx >> 4, hz >> 4);
                        int hy = pearlLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, hx, hz);
                        if (hy <= pearlLevel.getMinBuildHeight()) hy = 70;

                        serverPlayer.teleportTo(pearlLevel, hx + 0.5, hy + 1.0, hz + 0.5, serverPlayer.getYRot(), serverPlayer.getXRot());
                    } else {
                        serverPlayer.sendSystemMessage(Component.literal("Мир в жемчужине ещё не загружен!"));
                    }
                }
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
    }
}
