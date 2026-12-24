package yaboichips.rogue_planets.common.entities.canon;

import com.mojang.serialization.DynamicOps;
import commoble.infiniverse.api.InfiniverseAPI;
import net.minecraft.commands.CommandRuntimeException;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;
import yaboichips.rogue_planets.RoguePlanets;
import yaboichips.rogue_planets.capabilties.player.PlayerData;
import yaboichips.rogue_planets.capabilties.player.PlayerDataUtils;
import yaboichips.rogue_planets.common.containers.PlanetArmorContainer;
import yaboichips.rogue_planets.common.containers.PlanetInventoryContainer;
import yaboichips.rogue_planets.common.entities.goober.GooberTrips;
import yaboichips.rogue_planets.common.items.ExplorerSuit;
import yaboichips.rogue_planets.common.items.LevelableItem;
import yaboichips.rogue_planets.common.items.PlanetGear;
import yaboichips.rogue_planets.common.items.augments.AugmentTarget;
import yaboichips.rogue_planets.common.items.augments.AugmentUtil;
import yaboichips.rogue_planets.common.nbt.parties.PartyData;
import yaboichips.rogue_planets.common.world.CanonSite;
import yaboichips.rogue_planets.common.world.DimensionSeeds;
import yaboichips.rogue_planets.core.RPEntities;

import static yaboichips.rogue_planets.RoguePlanets.MODID;
import net.minecraft.sounds.SoundSource;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;


public class CanonEntity extends Entity implements GeoEntity {
    private static final int LAUNCH_TICKS = 60;
    // When each player's current launch finishes.
    private static final Map<UUID, Long> LAUNCH_ENDS = new HashMap<>();

    private final AnimatableInstanceCache animatableInstanceCache = GeckoLibUtil.createInstanceCache(this);

    public CanonEntity(EntityType<? extends Entity> p_21368_, Level p_21369_) {
        super(p_21368_, p_21369_);
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compoundTag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compoundTag) {
    }

    @Override
    protected boolean canRide(Entity p_20339_) {
        return true;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        // Handled on the client too, or it sends a second click for the off hand.
        if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResult.SUCCESS;
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        // Clicking again during a launch would queue a second one, which would fire them straight back.
        if (isLaunching(serverPlayer)) return InteractionResult.SUCCESS;

        // The way home is always open, whatever has become of the rest of the party.
        if (serverPlayer.level().dimension() != Level.OVERWORLD) {
            scheduleLaunch(player);
            return InteractionResult.SUCCESS;
        }
        if (!PlayerDataUtils.getIsInitiated(serverPlayer)) {
            player.sendSystemMessage(Component.literal("Talk to the CEO First"));
            return InteractionResult.FAIL;
        }
        PartyData partyData = PartyData.get(serverPlayer.serverLevel());
        if (partyData.isInParty(serverPlayer.getUUID()) && !partyData.isLeader(serverPlayer.getUUID())) {
            ServerPlayer leader = getLeaderOnPlanet(serverPlayer, partyData);
            if (leader == null) {
                player.sendSystemMessage(Component.literal("Party Leader must enter first"));
                return InteractionResult.FAIL;
            }
            if (PlayerDataUtils.hasLeft(serverPlayer, leader.level().dimension())) {
                player.sendSystemMessage(Component.literal(
                        "You've already left this planet. Wait for your Party Leader to launch to a new one, or use /party leave."));
                return InteractionResult.FAIL;
            }
        }
        scheduleLaunch(player);
        return InteractionResult.SUCCESS;
    }

    public void scheduleLaunch(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            LAUNCH_ENDS.put(serverPlayer.getUUID(), RoguePlanets.currentTick + LAUNCH_TICKS);
            serverPlayer.startRiding(this);
            later(serverPlayer, 27, ServerPlayer::stopRiding);
            later(serverPlayer, 30, p -> launchPlayer(p, true));
            later(serverPlayer, 45, p -> launchPlayer(p, false));
            later(serverPlayer, LAUNCH_TICKS, this::teleportToLevel);
        }
    }

    /** For a player logging out. Left sat in the canon, they'd take it with them and come back in it. */
    public static void forgetLaunch(Player player) {
        LAUNCH_ENDS.remove(player.getUUID());
        if (player.getVehicle() instanceof CanonEntity) {
            player.stopRiding();
        }
    }

    private static boolean isLaunching(ServerPlayer player) {
        return LAUNCH_ENDS.getOrDefault(player.getUUID(), 0L) >= RoguePlanets.currentTick;
    }

    // Runs a step of a launch, unless the player has since died, logged out or left the dimension.
    private static void later(ServerPlayer player, int delay, Consumer<ServerPlayer> step) {
        ResourceKey<Level> from = player.level().dimension();
        RoguePlanets.scheduleTask(delay, () -> {
            if (player.isAlive() && player.level().dimension() == from) {
                step.accept(player);
            }
        });
    }

    public void launchPlayer(ServerPlayer serverPlayer, boolean playSound) {
        Vec3 launchVelocity = new Vec3(0, 70, 0); // Upward velocity
        serverPlayer.connection.send(new ClientboundSetEntityMotionPacket(serverPlayer.getId(), launchVelocity)); // Send packet to sync with client
        serverPlayer.setDeltaMovement(launchVelocity); // Launch player upwards
        if (playSound) {
            // With no player to leave out, the one being launched hears it too.
            serverPlayer.level().playSound(null, serverPlayer.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
    }

    private void teleportToLevel(ServerPlayer serverPlayer) {
        PartyData partyData = PartyData.get(serverPlayer.serverLevel());
        if (serverPlayer.level().dimension() == Level.OVERWORLD) {
            if (partyData.isInParty(serverPlayer.getUUID()) && !partyData.isLeader(serverPlayer.getUUID())) {
                ServerPlayer leader = getLeaderOnPlanet(serverPlayer, partyData);
                if (leader == null) {
                    // The leader left while this player was still in the air.
                    serverPlayer.sendSystemMessage(Component.literal("Party Leader must enter first"));
                    serverPlayer.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 420));
                    return;
                }
                PlayerDataUtils.setO2(serverPlayer, PlayerData.MAX_O2);
                BlockPos landing = findLandingSpot(leader.serverLevel(), serverPlayer.getBlockX(), serverPlayer.getBlockZ());
                serverPlayer.teleportTo(leader.serverLevel(), landing.getX() + 0.5, 145, landing.getZ() + 0.5, 0, 0);
                serverPlayer.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 120));
                swapToPlanetInventory(serverPlayer);
                // The planet inventory is in place, so the compass won't be overwritten by it.
                BlockPos canon = CanonSite.get(leader.serverLevel());
                if (canon != null) giveCompass(serverPlayer, leader.serverLevel(), canon);
                GooberTrips.arrive(serverPlayer, 120);
            } else {
                ResourceKey<Level> dimensionKey = ResourceKey.create(Registries.DIMENSION,
                        ResourceLocation.fromNamespaceAndPath(MODID, serverPlayer.getStringUUID() + "planet" + serverPlayer.level().random.nextInt()));
                DimensionSeeds.set(dimensionKey, serverPlayer.level().random.nextLong());
                ServerLevel world = InfiniverseAPI.get().getOrCreateLevel(serverPlayer.server, dimensionKey, () -> getWorldSettings(serverPlayer.serverLevel()));
                swapToPlanetInventory(serverPlayer);
                PlayerDataUtils.setO2(serverPlayer, PlayerData.MAX_O2);
                BlockPos landing = findLandingSpot(world, serverPlayer.getBlockX(), serverPlayer.getBlockZ());
                serverPlayer.teleportTo(world, landing.getX() + 0.5, 145, landing.getZ() + 0.5, 0, 0);
                serverPlayer.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 140));
                createCanon(world, landing.getX(), landing.getZ(), serverPlayer);
                GooberTrips.arrive(serverPlayer, 140);
            }
        } else {
            serverPlayer.teleportTo(serverPlayer.getServer().getLevel(Level.OVERWORLD), serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(), 0, 0);
            PlayerDataUtils.restoreInventory(serverPlayer);
            serverPlayer.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 420));
            later(serverPlayer, 419, this::checkToAddSlowFalling);
        }
    }

    /**
     * The nearest place to these coordinates with its ground still whole; only x and z of the result matter.
     * Caves open onto planets all over, so someone could otherwise arrive over a crack with a long way under it.
     */
    public static BlockPos findLandingSpot(ServerLevel level, int x, int z) {
        for (int ring = 0; ring <= 12; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) continue;
                    BlockPos spot = new BlockPos(x + dx * 8, 0, z + dz * 8);
                    if (isUncarved(level, spot.getX(), spot.getZ())) return spot;
                }
            }
        }
        return new BlockPos(x, 0, z);
    }

    // Whether the canon's 3x3 platform here would be level with the terrain as it was before any caves.
    private static boolean isUncarved(ServerLevel level, int x, int z) {
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        RandomState randomState = level.getChunkSource().randomState();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int expected = generator.getBaseHeight(x + dx, z + dz, Heightmap.Types.WORLD_SURFACE_WG, level, randomState);
                level.getChunk((x + dx) >> 4, (z + dz) >> 4);
                if (level.getHeight(Heightmap.Types.MOTION_BLOCKING, x + dx, z + dz) < expected - 2) return false;
            }
        }
        return true;
    }

    public static void createCanon(ServerLevel level, int x, int z, ServerPlayer player) {
        int foundY = Integer.MIN_VALUE;
        for (int y = 150; y > level.getMinBuildHeight(); y--) {
            BlockPos pos = new BlockPos(x, y, z);
            if (!level.getBlockState(pos).isAir()) {
                foundY = y;
                break;
            }
        }
        if (foundY == Integer.MIN_VALUE) return;

        BlockPos platformY = new BlockPos(x, foundY, z);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.setBlock(platformY.offset(dx, 0, dz), Blocks.SMOOTH_STONE.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        CanonEntity canon = RPEntities.CANON.get().create(level);
        if (canon == null) return;
        canon.moveTo(x + 0.5, foundY + 1, z + 0.5, 0f, 0f);
        canon.setGlowingTag(true);
        level.addFreshEntity(canon);

        CanonSite.set(level, platformY);
        giveCompass(player, level, platformY);
    }

    // A compass that leads back to the canon, the only way home.
    private static void giveCompass(ServerPlayer player, ServerLevel level, BlockPos canon) {
        player.getInventory().items.replaceAll(stack -> stack.is(Items.COMPASS) ? ItemStack.EMPTY : stack);

        ItemStack compass = new ItemStack(Items.COMPASS);
        CompoundTag nbt = compass.getOrCreateTag();
        nbt.putBoolean("LodestoneTracked", false); // no actual lodestone block needed
        nbt.putString("LodestoneDimension", level.dimension().location().toString());
        CompoundTag lodestonePos = new CompoundTag();
        lodestonePos.putInt("X", canon.getX());
        lodestonePos.putInt("Y", canon.getY());
        lodestonePos.putInt("Z", canon.getZ());
        nbt.put("LodestonePos", lodestonePos);

        if (!player.getInventory().add(compass)) {
            player.drop(compass, false);
        }
    }

    private static boolean isPlanet(String dimension) {
        return dimension.startsWith(MODID + ":") && dimension.contains("planet");
    }

    /** The player's party leader, if they are online and on a planet. */
    private static ServerPlayer getLeaderOnPlanet(ServerPlayer player, PartyData partyData) {
        ServerPlayer leader = player.server.getPlayerList().getPlayer(partyData.getParty(player.getUUID()).leader);
        if (leader == null || !isPlanet(leader.level().dimension().location().toString())) return null;
        return leader;
    }

    public void checkToAddSlowFalling(ServerPlayer player) {
        BlockPos playerPos = player.blockPosition();
        BlockPos targetPos = playerPos.below(10);
        ServerLevel world = player.serverLevel();
        if (world.getBlockState(targetPos).isAir()) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 420));
        }
    }

    public LevelStem getWorldSettings(ServerLevel serverLevel) {
        MinecraftServer server = serverLevel.getServer();
        ServerLevel oldLevel = server.getLevel(RoguePlanets.MINER_DIMENSION);
        DynamicOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, server.registryAccess());
        ChunkGenerator oldChunkGenerator = oldLevel.getChunkSource().getGenerator();
        ChunkGenerator newChunkGenerator = ChunkGenerator.CODEC.encodeStart(ops, oldChunkGenerator)
                .flatMap(nbt -> ChunkGenerator.CODEC.parse(ops, nbt))
                .getOrThrow(false, s ->
                {
                    throw new CommandRuntimeException(Component.literal(String.format("Error copying dimension: %s", s)));
                });
        Holder<DimensionType> typeHolder = oldLevel.dimensionTypeRegistration();
        return new LevelStem(typeHolder, newChunkGenerator);
    }

    // Loading the planet loadout overwrites the whole inventory, so the two always go together.
    private void swapToPlanetInventory(ServerPlayer player) {
        storeWornGear(player);
        PlayerDataUtils.stashInventory(player);
        loadPlanetInventory(player);
    }

    // Older versions could leave suit pieces on the player's body; those belong in storage.
    private void storeWornGear(ServerPlayer player) {
        PlanetArmorContainer armor = PlayerDataUtils.getArmorContainer(player);
        PlanetInventoryContainer planet = PlayerDataUtils.getPlanetContainer(player);
        for (AugmentTarget target : AugmentTarget.values()) {
            if (target.getEquipmentSlot() == null) continue;
            ItemStack worn = player.getItemBySlot(target.getEquipmentSlot());
            if (target.matches(worn) && AugmentUtil.getTargetItem(target, armor, planet).isEmpty()) {
                armor.addItem(worn.copy());
                player.setItemSlot(target.getEquipmentSlot(), ItemStack.EMPTY);
            }
        }
    }

    // Supplies leave storage with the player, and unused ones are put back on the way home. Gear is only copied,
    // so it comes through the trip whatever happens down there.
    private void loadPlanetInventory(ServerPlayer player) {
        PlanetInventoryContainer planet = PlayerDataUtils.getPlanetContainer(player);
        PlanetArmorContainer armor = PlayerDataUtils.getArmorContainer(player);
        Inventory inventory = player.getInventory();
        inventory.clearContent();

        for (AugmentTarget target : AugmentTarget.values()) {
            if (target.getEquipmentSlot() == null) continue;
            ItemStack piece = AugmentUtil.getTargetItem(target, armor, planet);
            if (!piece.isEmpty()) {
                player.setItemSlot(target.getEquipmentSlot(), repaired(piece));
            }
        }
        for (int i = 0; i < planet.getContainerSize(); i++) {
            ItemStack item = planet.getItem(i);
            if (item.isEmpty() || item.getItem() instanceof ExplorerSuit) continue;
            inventory.setItem(i, repaired(item));
            if (!PlanetGear.isGear(item)) {
                planet.setItem(i, ItemStack.EMPTY);
            }
        }
    }

    private static ItemStack repaired(ItemStack stored) {
        ItemStack item = stored.copy();
        if (item.getItem() instanceof LevelableItem) {
            item.setDamageValue(0);
        }
        return item;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animatableInstanceCache;
    }
}
