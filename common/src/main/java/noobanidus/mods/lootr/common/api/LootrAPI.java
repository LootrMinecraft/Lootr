package noobanidus.mods.lootr.common.api;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.storage.loot.LootTable;
import noobanidus.mods.lootr.common.api.config.BreakMode;
import noobanidus.mods.lootr.common.api.config.ResistanceMode;
import noobanidus.mods.lootr.common.api.config.SaveMode;
import noobanidus.mods.lootr.common.api.config.SyncedConfig;
import noobanidus.mods.lootr.common.api.data.ILootrContainerInstance;
import noobanidus.mods.lootr.common.api.data.ILootrData;
import noobanidus.mods.lootr.common.api.data.ILootrInventoryStore;
import noobanidus.mods.lootr.common.api.data.blockentity.ILootrBlockEntity;
import noobanidus.mods.lootr.common.api.data.entity.ILootrEntity;
import noobanidus.mods.lootr.common.api.filler.ILootFiller;
import noobanidus.mods.lootr.common.api.integration.decorated.PotDecorationsAdapter;
import noobanidus.mods.lootr.common.api.interfaces.accessor.ILootrDataAccessor;
import noobanidus.mods.lootr.common.api.interfaces.accessor.ILootrItemFrameAccessor;
import noobanidus.mods.lootr.common.api.interfaces.container.IMenuBuilder;
import noobanidus.mods.lootr.common.api.interfaces.filter.ILootrFilter;
import noobanidus.mods.lootr.common.api.interfaces.inventory.ILootrInventory;
import noobanidus.mods.lootr.common.api.interfaces.lootr.ILootrAPI;
import noobanidus.mods.lootr.common.api.interfaces.processor.ILootrBlockEntityProcessor;
import noobanidus.mods.lootr.common.api.interfaces.processor.ILootrEntityProcessor;
import noobanidus.mods.lootr.common.api.interfaces.type.ILootrType;
import org.apache.commons.lang3.stream.IntStreams;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * This is the standard access to the platform-specific implementations of ILootrAPI.
 * <br />
 * Beware that this is only initialized during mod creation. Accessing the API too early
 * will result in a NullPointerException.
 * <br />
 * All non-platform methods are implemented in DefaultLootrAPIImpl.
 */
public final class LootrAPI {
  public static final Logger LOG = LogUtils.getLogger();
  public static final String MODID = "lootr";
  public static final String NETWORK_VERSION = "lootr-26.1-1";
  public static final ResourceKey<LootTable> ELYTRA_CHEST = ResourceKey.create(Registries.LOOT_TABLE, LootrAPI.rl("chests/elytra"));
  public static final ResourceKey<LootTable> TROPHY_REWARD = ResourceKey.create(Registries.LOOT_TABLE, LootrAPI.rl("reward/trophy"));
  public static final ResourceKey<LootTable> ITEM_FRAME_EMPTY = ResourceKey.create(Registries.LOOT_TABLE, LootrAPI.rl("entity/item_frame_empty"));
  public static final Set<ResourceKey<LootTable>> PROBLEMATIC_LOOT_TABLES = Stream.of(LootrAPI.rl("twilightforest", "structures/stronghold_boss"), LootrAPI.rl("atum", "chests/pharaoh"))
      .map(o -> ResourceKey.create(Registries.LOOT_TABLE, o)).collect(Collectors.toSet());
  public static final List<Identifier> ALL_LOOTR_FILES = IntStreams.rangeClosed(256).boxed().map(o -> {
    var str = Integer.toHexString(o);
    return LootrAPI.rl(str.charAt(0) + "/" + str);
  }).toList();
  public static SyncedConfig SYNCED_CONFIG = null;

  public static final BoundingBox DESERT_PYRAMID_ADDITIONAL = new BoundingBox(-5, -30, -5, 5, 4, 4);
  public static final int DEFAULT_PARTICLE_COLOR = 0xfad64a;
  public static final int DEFAULT_REFRESH_PARTICLE_COLOR = 0x17d45c;

  public static Identifier DEFAULT_TEAM_RESOLVER = LootrAPI.rl("default");
  public static Identifier MINECRAFT_TEAM_RESOLVER = Identifier.fromNamespaceAndPath("minecraft", "vanilla_default");

  public static ILootrAPI INSTANCE = null;
  public static boolean shouldDiscardIdAndOpeners;

  public static Identifier rl(String path) {
    return Identifier.fromNamespaceAndPath(MODID, path);
  }

  public static Identifier rl(String namespace, String path) {
    return Identifier.fromNamespaceAndPath(namespace, path);
  }

  public static int getCurrentTicks() {
    return INSTANCE.getCurrentTicks();
  }

  public static Set<UUID> getPlayerIds() {
    return INSTANCE.getPlayerIds();
  }

  @Nullable
  public static Player getPlayer(UUID id) {
    return INSTANCE.getPlayer(id);
  }

  public static MinecraftServer getServer() {
    return INSTANCE.getServer();
  }

  public static boolean isFakePlayer(Player player) {
    return INSTANCE.isFakePlayer(player);
  }

  public static boolean clearPlayerLoot(ServerPlayer entity) {
    return INSTANCE.clearPlayerLoot(entity);
  }

  public static boolean clearPlayerLoot(UUID id) {
    return INSTANCE.clearPlayerLoot(id);
  }

  public static long getLootSeed(long seed) {
    return INSTANCE.getLootSeed(seed);
  }

  public static boolean shouldDiscard() {
    return INSTANCE.shouldDiscard();
  }

  public static float getExplosionResistance(Block block, float defaultResistance) {
    return INSTANCE.getExplosionResistance(block, defaultResistance);
  }

  public static float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos position, float defaultProgress) {
    return INSTANCE.getDestroyProgress(state, player, level, position, defaultProgress);
  }

  public static int getAnalogOutputSignal(BlockState pBlockState, Level pLevel, BlockPos pPos, int defaultSignal, Direction direction) {
    return INSTANCE.getAnalogOutputSignal(pBlockState, pLevel, pPos, defaultSignal, direction);
  }

  public static boolean shouldPowerComparators() {
    return INSTANCE.shouldPowerComparators();
  }

  public static boolean isVanillaTextures() {
    return INSTANCE.isVanillaTextures();
  }

  public static boolean shouldNotify(int remaining) {
    return INSTANCE.shouldNotify(remaining);
  }

  public static int getNotificationDelay() {
    return INSTANCE.getNotificationDelay();
  }

  public static boolean isNotificationsEnabled() {
    return INSTANCE.isNotificationsEnabled();
  }

  public static boolean isDisabled() {
    return INSTANCE.isDisabled();
  }

  public static boolean isLootTableBlacklisted(ResourceKey<LootTable> table) {
    return INSTANCE.isLootTableBlacklisted(table);
  }

  public static boolean isDimensionBlocked(ResourceKey<Level> dimension) {
    return INSTANCE.isDimensionBlocked(dimension);
  }

  // Unused
  public static Set<ResourceKey<Level>> getDimensionBlacklist() {
    return INSTANCE.getDimensionBlacklist();
  }

  public static Set<ResourceKey<Level>> getDimensionWhitelist() {
    return INSTANCE.getDimensionWhitelist();
  }

  public static Set<ResourceKey<LootTable>> getLootTableBlacklist() {
    return INSTANCE.getLootTableBlacklist();
  }

  public static Set<String> getLootModidBlacklist() {
    return INSTANCE.getLootModidBlacklist();
  }

  public static Set<String> getModidDimensionWhitelist() {
    return INSTANCE.getModidDimensionWhitelist();
  }

  public static Set<String> getModidDimensionBlacklist() {
    return INSTANCE.getModidDimensionBlacklist();
  }

  public static boolean shouldBeginDecaying(ILootrContainerInstance instance) {
    return INSTANCE.shouldBeginDecaying(instance);
  }

  public static Set<String> getDecayModIds() {
    return INSTANCE.getDecayModIds();
  }

  public static boolean isAnythingDecaying() {
    return INSTANCE.isAnythingDecaying();
  }

  public static boolean isAnythingRefreshing() {
    return INSTANCE.isAnythingRefreshing();
  }

  public static Set<String> getModidDecayWhitelist() {
    return INSTANCE.getDecayModIds();
  }

  public static Set<ResourceKey<LootTable>> getDecayLootTables() {
    return INSTANCE.getDecayLootTables();
  }

  public static boolean isDimensionDecaying(ResourceKey<Level> dimension) {
    return INSTANCE.isDimensionDecaying(dimension);
  }

  public static Set<ResourceKey<Level>> getDecayDimensions() {
    return INSTANCE.getDecayDimensions();
  }

  public static Set<String> getRefreshLootTableModIds() {
    return INSTANCE.getRefreshLootTableModIds();
  }

  public static Set<ResourceKey<LootTable>> getRefreshLootTables() {
    return INSTANCE.getRefreshLootTables();
  }

  public static Set<ResourceKey<Level>> getRefreshDimensions() {
    return INSTANCE.getRefreshDimensions();
  }

  public static boolean shouldBeginRefreshing(ILootrContainerInstance instance) {
    return INSTANCE.shouldBeginRefreshing(instance);
  }

  public static boolean reportUnresolvedTables() {
    return INSTANCE.reportUnresolvedTables();
  }

  public static boolean isCustomTrapped() {
    return INSTANCE.isCustomTrapped();
  }

  public static boolean isWorldBorderSafe(Level level, BlockPos pos) {
    return INSTANCE.isWorldBorderSafe(level, pos);
  }

  public static boolean isWorldBorderSafe(Level level, ChunkPos pos) {
    return INSTANCE.isWorldBorderSafe(level, pos);
  }

  public static boolean shouldCheckWorldBorder() {
    return INSTANCE.shouldCheckWorldBorder();
  }

  public static boolean shouldConvertElytrasToChests() {
    return INSTANCE.shouldConvertElytrasToChests();
  }

  public static boolean shouldConvertElytrasToItemFrames() {
    return INSTANCE.shouldConvertElytrasToItemFrames();
  }

  public static boolean shouldConvertStructureItemFrames() {
    return INSTANCE.shouldConvertStructureItemFrames();
  }

  public static int getDecayValue() {
    return INSTANCE.getDecayValue();
  }

  public static boolean shouldDecayAll() {
    return INSTANCE.shouldDecayAll();
  }

  public static int getRefreshValue() {
    return INSTANCE.getRefreshValue();
  }

  public static boolean shouldRefreshAll() {
    return INSTANCE.shouldRefreshAll();
  }

  public static boolean isMessageStylesEnabled() {
    return INSTANCE.isMessageStylesEnabled();
  }

  public static Style getInvalidStyle() {
    return INSTANCE.getInvalidStyle();
  }

  public static Style getDecayStyle() {
    return INSTANCE.getDecayStyle();
  }

  public static Style getRefreshStyle() {
    return INSTANCE.getRefreshStyle();
  }

  public static Style getChatStyle() {
    return INSTANCE.getChatStyle();
  }

  public static Component getInvalidTableComponent(ResourceKey<LootTable> lootTable) {
    return INSTANCE.getInvalidTableComponent(lootTable);
  }

  public static boolean canDestroyOrBreak(Player player) {
    return INSTANCE.canDestroyOrBreak(player);
  }

  public static boolean canBrushablesSelfSupport() {
    return INSTANCE.canBrushablesSelfSupport();
  }

  public static boolean canItemFramesSelfSupport() {
    return INSTANCE.canItemFramesSelfSupport();
  }

  public static boolean isBreakDisabled() {
    return INSTANCE.getBreakMode() == BreakMode.NEVER;
  }

  public static boolean isBreakEnabled() {
    return INSTANCE.getBreakMode() == BreakMode.ALWAYS;
  }

  public static boolean isFakePlayerBreakEnabled() {
    return INSTANCE.isFakePlayerBreakEnabled();
  }

  public static boolean shouldDropPlayerLoot() {
    return INSTANCE.shouldDropPlayerLoot();
  }

  public static boolean shouldPerformDecayWhileTicking() {
    return INSTANCE.shouldPerformDecayWhileTicking();
  }

  public static boolean shouldPerformRefreshWhileTicking() {
    return INSTANCE.shouldPerformRefreshWhileTicking();
  }

  public static boolean shouldStartDecayWhileTicking() {
    return INSTANCE.shouldStartDecayWhileTicking();
  }

  public static boolean shouldStartRefreshWhileTicking() {
    return INSTANCE.shouldStartRefreshWhileTicking();
  }

  public static boolean performPiecewiseCheck() {
    return INSTANCE.performPiecewiseCheck();
  }

  @Nullable
  public static BlockState replacementBlockState(BlockState original) {
    return INSTANCE.getConvertedBlockState(original);
  }

  @Nullable
  public static ILootrInventory getInventory(ILootrContainerInstance instance, ServerPlayer player, @Nullable IMenuBuilder builder) {
    return INSTANCE.getInventory(instance, player, builder);
  }

  @Nullable
  public static ILootrInventory getInventory(ILootrContainerInstance instance, ServerPlayer player) {
    return INSTANCE.getInventory(instance, player, (IMenuBuilder) null);
  }

  // This is only used when wanting to override the loot filler from the default
  @Nullable
  public static ILootrInventory getInventory(ILootrContainerInstance instance, ServerPlayer player, ILootFiller filler, @Nullable IMenuBuilder builder) {
    return INSTANCE.getInventory(instance, player, filler, builder);
  }

  @Nullable
  public static ILootrInventoryStore getData(ILootrContainerInstance instance) {
    return INSTANCE.getData(instance);
  }

  public static void handleInstanceOpen(@Nullable ILootrContainerInstance instance, ServerPlayer player) {
    INSTANCE.handleInstanceOpen(instance, player);
  }

  public static void handleInstanceSneak(@Nullable ILootrContainerInstance instance, ServerPlayer player) {
    INSTANCE.handleInstanceSneak(instance, player);
  }

  public static void handleInstanceTick(@Nullable ILootrContainerInstance instance) {
    INSTANCE.handleInstanceTick(instance);
  }

  public static void handleInstanceClientTick(@Nullable ILootrContainerInstance instance) {
    INSTANCE.handleInstanceClientTick(instance);
  }

  @Nullable
  public static <T extends BlockEntity> ILootrBlockEntity wrapBlockEntity(T blockEntity) {
    return INSTANCE.wrapBlockEntity(blockEntity);
  }

  @Nullable
  public static <T extends Entity> ILootrEntity wrapEntity(T entity) {
    return INSTANCE.wrapEntity(entity);
  }

  public static boolean isTaggedStructurePresent(ServerLevel level, ChunkPos chunkPos, TagKey<Structure> tag, BlockPos pos) {
    return INSTANCE.isTaggedStructurePresent(level, chunkPos, tag, pos);
  }

  public static void playerDestroyed(Level level, Player player, BlockPos blockPos, @Nullable BlockEntity blockEntity) {
    INSTANCE.playerDestroyed(level, player, blockPos, blockEntity);
  }

  public static void refreshSections() {
    INSTANCE.refreshSections();
  }

  public static void refreshServices() {
    INSTANCE.refreshServices();
  }

  public static List<ILootrFilter> getFilters() {
    return INSTANCE.getFilters();
  }

  public static List<ILootrBlockEntityProcessor.Pre> getBlockEntityPreProcessors() {
    return INSTANCE.getBlockEntityPreProcessors();
  }

  public static List<ILootrBlockEntityProcessor.Post> getBlockEntityPostProcessors() {
    return INSTANCE.getBlockEntityPostProcessors();
  }

  public static List<ILootrEntityProcessor.Pre> getEntityPreProcessors() {
    return INSTANCE.getEntityPreProcessors();
  }

  public static List<ILootrEntityProcessor.Post> getEntityPostProcessors() {
    return INSTANCE.getEntityPostProcessors();
  }

  public static boolean shouldBypassSpawnProtection() {
    return INSTANCE.shouldBypassSpawnProtection();
  }

  public static boolean shouldReplaceWhenDecayed() {
    return INSTANCE.shouldReplaceWhenDecayed();
  }

  public static void postProcess(ServerLevel level, BlockPos position, BlockEntity newBlockEntity, BlockState newState, ResourceKey<LootTable> lootTable, long lootTableSeed) {
    for (ILootrBlockEntityProcessor.Post processor : getBlockEntityPostProcessors()) {
      processor.process(level, position, newBlockEntity, newState, lootTable, lootTableSeed);
    }
  }

  public static void preProcess(ServerLevel level, BlockPos position, BlockEntity oldBlockEntity, BlockState newState, ResourceKey<LootTable> lootTable, long lootTableSeed) {
    for (ILootrBlockEntityProcessor.Pre processor : getBlockEntityPreProcessors()) {
      processor.process(level, position, oldBlockEntity, newState, lootTable, lootTableSeed);
    }
  }

  public static void postProcess(ServerLevel level, Entity newBlockEntity, ResourceKey<LootTable> lootTable, long lootTableSeed) {
    BlockPos pos = newBlockEntity.blockPosition();
    for (ILootrEntityProcessor.Post processor : getEntityPostProcessors()) {
      processor.process(level, pos, newBlockEntity, null, lootTable, lootTableSeed);
    }
  }

  public static void preProcess(ServerLevel level, Entity newBlockEntity, ResourceKey<LootTable> lootTable, long lootTableSeed) {
    BlockPos pos = newBlockEntity.blockPosition();
    for (ILootrEntityProcessor.Pre processor : getEntityPreProcessors()) {
      processor.process(level, pos, newBlockEntity, null, lootTable, lootTableSeed);
    }
  }

  @Nullable
  public static <T> ILootrDataAccessor<T> getAccessor(T type) {
    return INSTANCE.getAccessor(type);
  }

  @Nullable
  public static <T> ILootrItemFrameAccessor<T> getItemFrameAccessor(T type) {
    return INSTANCE.getItemFrameAccessor(type);
  }

  @Nullable
  public static ILootrType getType(String type) {
    return INSTANCE.getType(type);
  }

  @Nullable
  public static PotDecorationsAdapter getDecorationsAdapter(BlockEntity blockEntity) {
    return INSTANCE.getDecorationsAdapter(blockEntity);
  }

  @Nullable
  public static PotDecorationsAdapter getDecorationsAdapter(ItemStack stack) {
    return INSTANCE.getDecorationsAdapter(stack);
  }

  @Nullable
  public static PotDecorationsAdapter getDecorationsAdapter(DataComponentGetter container) {
    return INSTANCE.getDecorationsAdapter(container);
  }

  public static SaveMode getFileSaveMode() {
    return INSTANCE.getFileSaveMode();
  }

  public static boolean shouldDisplayUnopenedParticles() {
    return INSTANCE.shouldDisplayUnopenedParticles();
  }

  public static long getGameTime() {
    return INSTANCE.getGameTime();
  }

  private static Container closingContainer = null;

  @Deprecated
  public static void closeContainers(BlockEntity blockEntity) {
    closeContainers(blockEntity, CloseReason.CONVERT);
  }

  public static void closeContainers(BlockEntity blockEntity, CloseReason reason) {
    if (!(blockEntity instanceof Container container)) {
      return;
    }

    if (container.equals(closingContainer)) {
      return;
    }

    closingContainer = container;

    try {
      for (ContainerUser user : container.getEntitiesWithContainerOpen()) {
        if (user instanceof ServerPlayer player) {
          player.closeContainer();
          player.sendOverlayMessage(reason.getMessage());
          reason.trigger(player);
        }
      }
    } finally {
      closingContainer = null;
    }
  }

  private static UUID closingId = null;

  public static void closeContainers(ILootrData instance, CloseReason reason) {
    Level level = instance.getDataLevel();

    if (level == null || level.isClientSide()) {
      return;
    }

    var id = instance.getDataId();

    if (id.equals(closingId)) {
      return;
    }

    List<Player> players = List.copyOf(level.players());

    closingId = id;

    try {
      for (Player player : players) {
        if (!player.hasContainerOpen() || !(player instanceof ServerPlayer sPlayer)) {
          continue;
        }

        for (Slot slot : player.containerMenu.slots) {
          if (slot.container instanceof ILootrContainerInstance playerInstance) {
            if (id.equals(playerInstance.getDataId())) {
              sPlayer.closeContainer();
              sPlayer.sendOverlayMessage(reason.getMessage());
              reason.trigger(sPlayer);
            }
          }
        }
      }

    } finally {
      closingId = null;
    }
  }

  public static ResistanceMode getBlastResistanceMode() {
    return INSTANCE.getBlastResistanceMode();
  }

  public static BreakMode getBreakMode() {
    return INSTANCE.getBreakMode();
  }

  public static boolean isDimensionRefreshing(@NotNull ResourceKey<Level> dataDimension) {
    return INSTANCE.isDimensionRefreshing(dataDimension);
  }

  public static int getTickDelay() {
    return INSTANCE.getTickDelay();
  }

  public static UUID resolveServerPlayerTeam(Player player) {
    return INSTANCE.resolveServerPlayerTeam(player);
  }

  public static UUID resolveClientPlayerTeam(Player player) {
    return INSTANCE.resolveClientPlayerTeam(player);
  }

  public static boolean isTeamLoot() {
    return INSTANCE.isTeamLoot();
  }

  public static Identifier getPinnedTeamResolver() {
    return INSTANCE.getPinnedTeamResolver();
  }

  public static boolean breakToDropLoot() {
    return INSTANCE.breakToDropLoot();
  }

  public static void dumpPlayerLoot(ILootrContainerInstance instance, ServerPlayer player, ServerLevel level) {
    INSTANCE.dumpPlayerLoot(instance, player, level);
  }

  public static Set<ResourceKey<LootTable>> gatherProblematicLootTables() {
    return INSTANCE.gatherProblematicLootTables();
  }

  public static SyncedConfig getSyncedConfig() {
    return INSTANCE.getSyncedConfig();
  }

  public static boolean shouldDisplayRefreshParticles() {
    return INSTANCE.shouldDisplayRefreshParticles();
  }

  public static boolean shouldDisplayDecayParticles() {
    return INSTANCE.shouldDisplayDecayParticles();
  }

  public static boolean shouldDisplayToasts() {
    return INSTANCE.shouldDisplayToasts();
  }
}