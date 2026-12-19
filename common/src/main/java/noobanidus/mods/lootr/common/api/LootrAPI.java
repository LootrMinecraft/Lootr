package noobanidus.mods.lootr.common.api;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Unit;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.storage.loot.LootTable;
import noobanidus.mods.lootr.common.api.adapter.ILootrDataAdapter;
import noobanidus.mods.lootr.common.api.adapter.ILootrItemFrameAdapter;
import noobanidus.mods.lootr.common.api.client.ClientTextureType;
import noobanidus.mods.lootr.common.api.config.SaveMode;
import noobanidus.mods.lootr.common.api.config.SyncedConfig;
import noobanidus.mods.lootr.common.api.data.ILootrInfoProvider;
import noobanidus.mods.lootr.common.api.data.ILootrSavedData;
import noobanidus.mods.lootr.common.api.data.LootFiller;
import noobanidus.mods.lootr.common.api.data.blockentity.ILootrBlockEntity;
import noobanidus.mods.lootr.common.api.data.entity.ILootrEntity;
import noobanidus.mods.lootr.common.api.data.inventory.ILootrInventory;
import noobanidus.mods.lootr.common.api.filter.ILootrFilter;
import noobanidus.mods.lootr.common.api.processor.ILootrBlockEntityProcessor;
import noobanidus.mods.lootr.common.api.processor.ILootrEntityProcessor;
import noobanidus.mods.lootr.common.mixin.accessor.AccessorMixinShulkerBoxMenu;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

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
public class LootrAPI {
  public static final Logger LOG = LogManager.getLogger();
  public static final String MODID = "lootr";
  public static final String NETWORK_VERSION = "lootr-1.21.0-1";
  public static final ResourceKey<LootTable> ELYTRA_CHEST = ResourceKey.create(Registries.LOOT_TABLE, LootrAPI.rl("chests/elytra"));
  public static final ResourceKey<LootTable> TROPHY_REWARD = ResourceKey.create(Registries.LOOT_TABLE, LootrAPI.rl("reward/trophy"));
  public static final ResourceKey<LootTable> ITEM_FRAME_EMPTY = ResourceKey.create(Registries.LOOT_TABLE, LootrAPI.rl("entity/item_frame_empty"));
  @Deprecated
  public static final TicketType<Unit> LOOTR_ENTITY_TICK_TICKET = TicketType.create("lootr_entity_tick_ticket", (unit1, unit2) -> 0, 300);
  public static final Set<ResourceKey<LootTable>> PROBLEMATIC_LOOT_TABLES = Stream.of(LootrAPI.rl("twilightforest", "structures/stronghold_boss"), LootrAPI.rl("atum", "chests/pharaoh"))
      .map(o -> ResourceKey.create(Registries.LOOT_TABLE, o)).collect(Collectors.toSet());
  public static final int DEFAULT_PARTICLE_COLOR = 0xfad64a;
  public static final int DEFAULT_REFRESH_PARTICLE_COLOR = 0x17d45c;
  public static final ResourceLocation DEFAULT_TEAM_RESOLVER = LootrAPI.rl("default");
  public static final ResourceLocation MINECRAFT_TEAM_RESOLVER = ResourceLocation.withDefaultNamespace("vanilla_default");

  public static ILootrAPI INSTANCE = null;
  public static boolean shouldDiscardIdAndOpeners;
  public static @Nullable SyncedConfig SYNCED_CONFIG;

  public static boolean isReady() {
    return INSTANCE != null;
  }

  public static ResourceLocation rl(String path) {
    return ResourceLocation.fromNamespaceAndPath(MODID, path);
  }

  public static ResourceLocation rl(String namespace, String path) {
    return ResourceLocation.fromNamespaceAndPath(namespace, path);
  }

  public static ResourceLocation mc(String path) {
    return ResourceLocation.withDefaultNamespace(path);
  }

  public static Set<UUID> getPlayerIds() {
    return INSTANCE.getPlayerIds();
  }

  public static ServerPlayer getPlayer(UUID player) {
    return INSTANCE.getPlayer(player);
  }

  public static MinecraftServer getServer() {
    return INSTANCE.getServer();
  }

  public static int getCurrentTicks() {
    return INSTANCE.getCurrentTicks();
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

  public static boolean isBlastResistant() {
    return INSTANCE.isBlastResistant();
  }

  public static boolean isBlastImmune() {
    return INSTANCE.isBlastImmune();
  }

  public static float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos position, float defaultProgress) {
    return INSTANCE.getDestroyProgress(state, player, level, position, defaultProgress);
  }

  public static int getAnalogOutputSignal(BlockState pBlockState, Level pLevel, BlockPos pPos, int defaultSignal) {
    return INSTANCE.getAnalogOutputSignal(pBlockState, pLevel, pPos, defaultSignal);
  }

  public static boolean shouldPowerComparators() {
    return INSTANCE.shouldPowerComparators();
  }

  public static ClientTextureType getTextureType() {
    return INSTANCE.getTextureType();
  }

  public static boolean isOldTextures() {
    return INSTANCE.isOldTextures();
  }

  public static boolean isNewTextures() {
    return INSTANCE.isNewTextures();
  }

  public static boolean isVanillaTextures() {
    return INSTANCE.isVanillaTextures();
  }

  public static boolean isDefaultTextures() {
    return INSTANCE.isDefaultTextures();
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

  public static boolean isDecaying(ILootrInfoProvider provider) {
    return INSTANCE.isDecaying(provider);
  }

  public static boolean isAnythingDecaying() {
    return INSTANCE.isAnythingDecaying();
  }

  public static boolean isAnythingRefreshing() {
    return INSTANCE.isAnythingRefreshing();
  }

  public static Set<String> getModidDecayWhitelist() {
    return INSTANCE.getModidDecayWhitelist();
  }

  public static Set<ResourceKey<LootTable>> getDecayWhitelist() {
    return INSTANCE.getDecayWhitelist();
  }

  public static Set<ResourceKey<Level>> getDecayDimensions() {
    return INSTANCE.getDecayDimensions();
  }

  public static Set<String> getRefreshModids() {
    return INSTANCE.getRefreshModids();
  }

  public static Set<ResourceKey<LootTable>> getRefreshWhitelist() {
    return INSTANCE.getRefreshWhitelist();
  }

  public static Set<ResourceKey<Level>> getRefreshDimensions() {
    return INSTANCE.getRefreshDimensions();
  }

  public static boolean isRefreshing(ILootrInfoProvider provider) {
    return INSTANCE.isRefreshing(provider);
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

  @Deprecated
  public static boolean shouldCheckWorldBorder() {
    return INSTANCE.shouldCheckWorldBorder();
  }

  @Deprecated
  public static boolean shouldConvertMineshafts() {
    return INSTANCE.shouldConvertMineshafts();
  }

  @Deprecated
  public static boolean shouldConvertElytras() {
    return INSTANCE.shouldConvertElytras();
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
    return INSTANCE.isBreakDisabled();
  }

  public static boolean isBreakEnabled() {
    return INSTANCE.isBreakEnabled();
  }

  public static boolean isFakePlayerBreakEnabled() {
    return INSTANCE.isFakePlayerBreakEnabled();
  }

  public static boolean shouldDropPlayerLoot() {
    return INSTANCE.shouldDropPlayerLoot();
  }

  public static boolean breakToDropLoot() {
    return INSTANCE.breakToDropLoot();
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

  public static int getTickDelay() {
    return INSTANCE.getTickDelay();
  }

  public static boolean performPiecewiseCheck() {
    return INSTANCE.performPiecewiseCheck();
  }

  @Nullable
  public static BlockState replacementBlockState(BlockState original) {
    return INSTANCE.replacementBlockState(original);
  }


  @Nullable
  @Deprecated // Prefer getInventory with MenuBuilder
  public static ILootrInventory getInventory(ILootrInfoProvider provider, ServerPlayer player, LootFiller filler) {
    return INSTANCE.getInventory(provider, player, filler);
  }

  @Nullable
  public static ILootrInventory getInventory(ILootrInfoProvider provider, ServerPlayer player, @Nullable MenuBuilder builder) {
    return INSTANCE.getInventory(provider, player, builder);
  }

  @Nullable
  public static ILootrInventory getInventory(ILootrInfoProvider provider, ServerPlayer player) {
    return INSTANCE.getInventory(provider, player, (MenuBuilder) null);
  }

  // This is only used when wanting to override the loot filler from the default
  @Nullable
  public static ILootrInventory getInventory(ILootrInfoProvider provider, ServerPlayer player, LootFiller filler, @Nullable MenuBuilder builder) {
    return INSTANCE.getInventory(provider, player, filler, builder);
  }

  @Nullable
  public static ILootrSavedData getData(ILootrInfoProvider provider) {
    return INSTANCE.getData(provider);
  }

  @Deprecated
  public static boolean isAwarded(ILootrInfoProvider provider, ServerPlayer player) {
    return INSTANCE.isAwarded(provider, player);
  }

  @Deprecated
  public static boolean isAwarded(UUID uuid, ServerPlayer player) {
    return INSTANCE.isAwarded(uuid, player);
  }

  @Deprecated
  public static void award(ILootrInfoProvider provider, ServerPlayer player) {
    INSTANCE.award(provider, player);
  }

  @Deprecated
  public static void award(UUID id, ServerPlayer player) {
    INSTANCE.award(id, player);
  }

  public static int getRemainingDecayValue(ILootrInfoProvider provider) {
    return INSTANCE.getRemainingDecayValue(provider);
  }

  public static boolean isDecayed(ILootrInfoProvider provider) {
    return INSTANCE.isDecayed(provider);
  }

  public static void setDecaying(ILootrInfoProvider provider) {
    INSTANCE.setDecaying(provider);
  }

  @Deprecated
  public static void removeDecayed(ILootrInfoProvider provider) {
    INSTANCE.removeDecayed(provider);
  }

  public static int getRemainingRefreshValue(ILootrInfoProvider provider) {
    return INSTANCE.getRemainingRefreshValue(provider);
  }

  public static boolean isRefreshed(ILootrInfoProvider provider) {
    return INSTANCE.isRefreshed(provider);
  }

  public static void setRefreshing(ILootrInfoProvider provider) {
    INSTANCE.setRefreshing(provider);
  }

  @Deprecated
  public static void removeRefreshed(ILootrInfoProvider provider) {
    INSTANCE.removeRefreshed(provider);
  }

  public static void handleProviderOpen(@Nullable ILootrInfoProvider provider, ServerPlayer player) {
    INSTANCE.handleProviderOpen(provider, player);
  }

  public static void handleProviderSneak(@Nullable ILootrInfoProvider provider, ServerPlayer player) {
    INSTANCE.handleProviderSneak(provider, player);
  }

  public static void handleProviderTick(@Nullable ILootrInfoProvider provider) {
    INSTANCE.handleProviderTick(provider);
  }

  public static void handleProviderClientTick(@Nullable ILootrInfoProvider provider) {
    INSTANCE.handleProviderClientTick(provider);
  }

  @Nullable
  public static <T extends BlockEntity> ILootrBlockEntity resolveBlockEntity(T blockEntity) {
    return INSTANCE.resolveBlockEntity(blockEntity);
  }

  public static <T extends Entity> ILootrEntity resolveEntity(T entity) {
    return INSTANCE.resolveEntity(entity);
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

  public static boolean shouldWarnNoLootTables() {
    return INSTANCE.shouldWarnNoLootTables();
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
  public static <T> ILootrDataAdapter<T> getAdapter(T type) {
    return INSTANCE.getAdapter(type);
  }

  @Nullable
  public static <T> ILootrItemFrameAdapter<T> getItemFrameAdapter(T type) {
    return INSTANCE.getItemFrameAdapter(type);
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
  public static PotDecorationsAdapter getDecorationsAdapter(BlockEntity.DataComponentInput container) {
    return INSTANCE.getDecorationsAdapter(container);
  }

  public static SaveMode getFileSaveMode() {
    return INSTANCE.getFileSaveMode();
  }

  public static boolean shouldDisplayUnopenedParticles() {
    return INSTANCE.shouldDisplayUnopenedParticles();
  }

  public static boolean shouldDisplayRefreshParticles() {
    return INSTANCE.shouldDisplayRefreshParticles();
  }

  public static boolean shouldDisplayDecayParticles() {
    return INSTANCE.shouldDisplayDecayParticles();
  }

  public static long getGameTime() {
    return INSTANCE.getGameTime();
  }

  public static void dumpPlayerLoot(ILootrInfoProvider provider, ServerPlayer player, ServerLevel level) {
    INSTANCE.dumpPlayerLoot(provider, player, level);
  }

  public static boolean isTeamLoot() {
    return INSTANCE.isTeamLoot();
  }

  @NotNull
  public static ResourceLocation getPinnedTeamResolver() {
    return INSTANCE.getPinnedTeamResolver();
  }

  public static UUID resolveServerPlayerTeam(Player player) {
    return INSTANCE.resolveServerPlayerTeam(player);
  }

  public static UUID resolveClientPlayerTeam(Player player) {
    return INSTANCE.resolveClientPlayerTeam(player);
  }

  private static Container closingContainer = null;

  @Deprecated
  public static void closeContainers(BlockEntity blockEntity) {
    closeContainers(blockEntity, CloseReason.CONVERT);
  }

  public static void closeContainers(BlockEntity blockEntity, CloseReason reason) {
    Level level = blockEntity.getLevel();

    if (level == null || !(blockEntity instanceof Container container)) {
      return;
    }

    closeContainers(container, level, new AABB(blockEntity.getBlockPos()).inflate(8.5), reason);
  }

  public static void closeContainers (Container container, Level level, AABB aabb, CloseReason reason) {
    if (container.equals(closingContainer)) {
      return;
    }

    List<Player> players = List.copyOf(level.players());

    closingContainer = container;

    try {
      for (Player player : players) {
        if (!player.hasContainerOpen() || !(player instanceof ServerPlayer sPlayer)) {
          continue;
        }

        if (player.containerMenu instanceof ChestMenu chestMenu) {
          if (chestMenu.getContainer().equals(container)) {
            sPlayer.closeContainer();
            sPlayer.displayClientMessage(reason.getMessage(), true);
            reason.trigger(sPlayer);
          }
        } else if (player.containerMenu instanceof ShulkerBoxMenu shulkerMenu) {
          if (((AccessorMixinShulkerBoxMenu) shulkerMenu).lootr$getShulkerMenuContainer().equals(container)) {
            sPlayer.closeContainer();
            sPlayer.displayClientMessage(reason.getMessage(), true);
            reason.trigger(sPlayer);
          }
        }
      }
    } finally {
      closingContainer = null;
    }
  }

  private static UUID closingId = null;

  public static void closeContainers(ILootrInfoProvider provider, CloseReason reason) {
    Level level = provider.getInfoLevel();

    if (level == null || level.isClientSide()) {
      return;
    }

    var id = provider.getInfoUUID();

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
          if (slot.container instanceof ILootrInventory inventory && id.equals(inventory.getInfo().getInfoUUID())) {
            sPlayer.closeContainer();
            sPlayer.displayClientMessage(reason.getMessage(), true);
            reason.trigger(sPlayer);
            break;
          }
        }
      }
    } finally {
      closingId = null;
    }
  }

  public enum CloseReason {
    CONVERT(Component.translatable("lootr.message.emergency_conversion")),
    REFRESH(Component.translatable("lootr.message.refresh_close"));

    private final Component message;

    CloseReason(Component message) {
      this.message = message;
    }

    public Component getMessage() {
      return message;
    }
  }

  public static Set<ResourceKey<LootTable>> gatherProblematicLootTables() {
    return INSTANCE.gatherProblematicLootTables();
  }

  public static SyncedConfig getSyncedConfig() {
    return INSTANCE.getSyncedConfig();
  }

  public static boolean shouldDisplayToasts() {
    return INSTANCE.shouldDisplayToasts();
  }
}
