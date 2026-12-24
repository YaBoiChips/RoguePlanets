package yaboichips.rogue_planets;

import com.mojang.logging.LogUtils;
import commoble.infiniverse.api.InfiniverseAPI;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import yaboichips.rogue_planets.capabilties.RogueCapabilities;
import yaboichips.rogue_planets.capabilties.player.IPlayerData;
import yaboichips.rogue_planets.capabilties.player.PlayerDataProvider;
import yaboichips.rogue_planets.capabilties.player.PlayerDataUtils;
import yaboichips.rogue_planets.common.commands.PartyCommand;
import yaboichips.rogue_planets.common.entities.canon.CanonEntity;
import yaboichips.rogue_planets.common.entities.goober.GooberEntity;
import yaboichips.rogue_planets.common.entities.goober.GooberTrips;
import yaboichips.rogue_planets.common.entities.monsters.GenericMonster;
import yaboichips.rogue_planets.common.entities.workers.HumanMob;
import yaboichips.rogue_planets.common.items.augments.AugmentUtil;
import yaboichips.rogue_planets.common.world.DimensionSeeds;
import yaboichips.rogue_planets.common.world.NearSpawnPlacement;
import yaboichips.rogue_planets.core.RPBlocks;
import yaboichips.rogue_planets.core.RPEntities;
import yaboichips.rogue_planets.core.world.RPCarvers;
import yaboichips.rogue_planets.core.world.RPStructures;
import yaboichips.rogue_planets.network.RoguePackets;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

import static yaboichips.rogue_planets.core.RPBlocks.BLOCKS;
import static yaboichips.rogue_planets.core.RPEntities.ENTITIES;
import static yaboichips.rogue_planets.core.RPItems.CREATIVE_MODE_TABS;
import static yaboichips.rogue_planets.core.RPItems.ITEMS;
import static yaboichips.rogue_planets.core.RPMenus.MENUS;
import static yaboichips.rogue_planets.core.world.RPFeatures.FEATURES;

// The value here should match an entry in the META-INF/mods.toml file
@Mod(RoguePlanets.MODID)
public class RoguePlanets {

    public static final String MODID = "rogueplanets";
    private static final Logger LOGGER = LogUtils.getLogger();
    public static long currentTick = 0;
    private static final TreeMap<Long, List<Runnable>> scheduledTasks = new TreeMap<>();
    public static ResourceKey<Level> MINER_DIMENSION = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(MODID, "miner_dimension"));

    /*
    TODO MAKE PLANET DARK
    TODO REMINDER TO PUT STUFF IN GOOBER
    TODO LIMIT THE AMOUNT OF MOBS THAT SPAWN BASED ON HOW DEEP YOU ARE. LOWER THE FREQUENCY OF MOBS SPAWNING
    TODO MAKE FOOD SOURCE FROM ENEMIES THATS REAL BAD ie rotten flesh
    TODO REBALANCE ORES STARTING AT Y80
    TODO SMALLER POIS FOR MID SECTION
    TODO split up the ores on diff planets, add supply/demand system
    TODO goober item pick up skill tree
    TODO remodel cannon
    TODO fix workshop structure
    TODO add loot chests and random loot items
    TODO make rope attach to the side of blocks
    TODO more dimensions (fire, poison)
     */

    public RoguePlanets() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ENTITIES.register(modEventBus);
        MinecraftForge.EVENT_BUS.register(this);
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        MENUS.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);
        FEATURES.register(modEventBus);
        RPCarvers.CARVERS.register(modEventBus);
        RPStructures.PLACEMENTS.register(modEventBus);
        modEventBus.addListener(this::onCommonSetup);
        modEventBus.addListener(this::registerCapabilities);
        modEventBus.addListener(this::entityAttributes);
        LOGGER.info("Rogue Planets Registered");
    }

    public void onCommonSetup(FMLCommonSetupEvent event) {
        RoguePackets.registerPackets();
        event.enqueueWork(() -> ComposterBlock.COMPOSTABLES.put(RPBlocks.VOID_VINES.get().asItem(), 0.5F));
    }

    public void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.register(IPlayerData.class);
    }

    public void entityAttributes(final EntityAttributeCreationEvent event) {
        event.put(RPEntities.FORGE_MASTER.get(), HumanMob.createAttributes().build());
        event.put(RPEntities.RP_MERCHANT.get(), HumanMob.createAttributes().build());
        event.put(RPEntities.AUGMENTOR.get(), HumanMob.createAttributes().build());
        event.put(RPEntities.CEO.get(), HumanMob.createAttributes().build());
        event.put(RPEntities.MECHANIC.get(), HumanMob.createAttributes().build());
        event.put(RPEntities.GOOBER.get(), GooberEntity.createAttributes().build());

        event.put(RPEntities.CYCLOPS.get(), GenericMonster.createAttributes().build());
        event.put(RPEntities.ALIEN.get(), GenericMonster.createAttributes().build());
    }

    public static void scheduleTask(long delay, Runnable task) {
        scheduledTasks.computeIfAbsent(currentTick + delay, tick -> new ArrayList<>()).add(task);
    }

    public static boolean isPlanet(ResourceKey<Level> dimension) {
        return dimension.location().getNamespace().equals(MODID) && dimension.location().getPath().contains("planet");
    }

    @SubscribeEvent
    public void onAttachCapabilitiesPlayer(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player player) {
            player.reviveCaps();
            if (!event.getObject().getCapability(RogueCapabilities.PLAYER_DATA).isPresent()) {
                event.addCapability(RogueCapabilities.PLAYER_DATA_LOCATION, new PlayerDataProvider());
            }
        }
    }

    @SubscribeEvent
    public void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity().level().isClientSide)
            return;
        if (event.getEntity() instanceof ServerPlayer player) {
            player.reviveCaps();
            recoverStranded(player);
            PlayerDataUtils.syncToClient(player);
        }
    }

    // The launch itself is dropped by its own tasks once the player is gone.
    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        CanonEntity.forgetLaunch(event.getEntity());
    }

    // A planet can be thrown away while someone is logged off on it, which drops them in the overworld
    // still carrying the planet kit.
    private void recoverStranded(ServerPlayer player) {
        if (isPlanet(player.level().dimension()) || !PlayerDataUtils.hasStashedInventory(player)) return;
        GooberTrips.leave(player, player.level().dimension());
        PlayerDataUtils.restoreInventory(player);
        // They kept their planet coordinates, which may well be inside the ground here.
        ServerLevel level = player.serverLevel();
        BlockPos pos = player.blockPosition();
        level.getChunk(pos);
        int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
        player.teleportTo(level, player.getX(), surface, player.getZ(), player.getYRot(), player.getXRot());
        player.resetFallDistance();
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        if (event.getOriginal().level().isClientSide)
            return;

        ResourceKey<Level> fromDimension = event.getOriginal().level().dimension();

        // Check if the dimension the player is leaving is a planet
        if (isPlanet(fromDimension)) {
            discardIfEmpty(event.getEntity().getServer(), fromDimension);
        }
        // The new player entity starts with blank data, whether it replaces a dead one or one
        // coming back through the End's exit portal, so always carry it across.
        event.getOriginal().reviveCaps();
        event.getOriginal().getCapability(RogueCapabilities.PLAYER_DATA).ifPresent(oldStore ->
                event.getEntity().getCapability(RogueCapabilities.PLAYER_DATA).ifPresent(newStore -> {
                    newStore.deserializeNBT(oldStore.serializeNBT());
                    // Only does anything if they died mid-trip.
                    if (event.isWasDeath()) {
                        newStore.getGooberData().loseTrip();
                        if (isPlanet(fromDimension)) {
                            newStore.getLeftPlanets().add(fromDimension.location().toString());
                        }
                    }
                })
        );
        event.getOriginal().invalidateCaps();

        // Dying on a planet ends the trip without the canon, so the overworld inventory comes back here.
        if (event.isWasDeath() && event.getEntity() instanceof ServerPlayer player) {
            PlayerDataUtils.restoreInventory(player);
        }
    }

    @SubscribeEvent
    public void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        ResourceKey<Level> fromDimension = event.getFrom();
        if (!isPlanet(fromDimension)) return;
        if (event.getEntity() instanceof ServerPlayer player) {
            PlayerDataUtils.addLeftPlanet(player, fromDimension);
            GooberTrips.leave(player, fromDimension);
            // However they got off the planet, they get their own things back.
            if (!isPlanet(event.getTo())) {
                PlayerDataUtils.restoreInventory(player);
            }
        }
        discardIfEmpty(event.getEntity().getServer(), fromDimension);
    }

    // Someone still on the death screen may come from a planet that everyone else has since left, and it's gone.
    private void discardIfEmpty(MinecraftServer server, ResourceKey<Level> planet) {
        ServerLevel level = server.getLevel(planet);
        if (level != null && level.players().isEmpty()) {
            InfiniverseAPI.get().markDimensionForUnregistration(server, planet);
            DimensionSeeds.remove(planet);
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        // This fires at the start and the end of every tick; only act on one of them.
        if (event.side.isClient() || event.phase != TickEvent.Phase.END) return;
        ServerPlayer player = (ServerPlayer) event.player;
        PlayerDataUtils.syncToClient(player);
        if (player.serverLevel().dimension().location().getNamespace().equals("rogueplanets")
                && !player.isCreative() && !player.isSpectator()) {
            int extraTanks = AugmentUtil.extraTanks(player);
            if (player.tickCount % (1 + extraTanks) == 0) {
                PlayerDataUtils.subO2(player, 1);
            }
            if (PlayerDataUtils.getO2(player) <= 0) {
                if (player.isAlive()) {
                    player.kill();
                }
            }
        }
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        PartyCommand.register(event.getDispatcher());
    }


    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            return;
        }
        currentTick++;
        while (!scheduledTasks.isEmpty() && scheduledTasks.firstKey() <= currentTick) {
            for (Runnable task : scheduledTasks.pollFirstEntry().getValue()) {
                try {
                    task.run();
                } catch (Exception e) {
                    e.printStackTrace();
                    LOGGER.info("ROGUE PLANET SERVER EVENT KILLED ITSELF, YELL AT CHIPS");
                }
            }
        }
    }

    // The overworld loads first, ahead of any planets still around from last time.
    @SubscribeEvent
    public void onLevelLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) {
            DimensionSeeds.load(level);
            NearSpawnPlacement.prepare(level);
        }
    }

    // Tasks hold on to players and levels, which mustn't carry over into the next world opened.
    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent event) {
        scheduledTasks.clear();
    }
}