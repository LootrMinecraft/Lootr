package noobanidus.mods.lootr.common.data;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.SavedDataStorage;
import noobanidus.mods.lootr.common.api.LootrAPI;
import noobanidus.mods.lootr.common.api.data.ILootrContainerInstance;
import noobanidus.mods.lootr.common.api.data.ILootrData;
import noobanidus.mods.lootr.common.api.data.blockentity.ILootrBlockEntity;
import noobanidus.mods.lootr.common.api.data.entity.ILootrEntity;
import noobanidus.mods.lootr.common.api.filler.ILootFiller;
import noobanidus.mods.lootr.common.api.interfaces.inventory.ILootrInventory;
import noobanidus.mods.lootr.common.chunk.LoadedChunks;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@SuppressWarnings({"unused", "DataFlowIssue"})
public final class DataStorage {
  // Data storage is *always* the 'universal' server-based storage,
  // as there's the possibility that containers will be moved between
  // dimensions.
  @ApiStatus.Internal
  @Nullable
  public static SavedDataStorage getDataStorage() {
    MinecraftServer server = LootrAPI.getServer();
    if (server == null) {
      LootrAPI.LOG.error("MinecraftServer is null at this stage; Lootr cannot fetch data storage.");
      return null;
    }
    return server.getDataStorage();
  }

  @ApiStatus.Internal
  public static LootrInventoryStore getData(ILootrContainerInstance instance) {
    SavedDataStorage manager = DataStorage.getDataStorage();
    if (manager == null) {
      if (instance.getDataLevel() == null || (instance.getDataLevel() != null && instance.getDataLevel()
          .isClientSide())) {
        return null;
      }
      LootrAPI.LOG.error("DataStorage is null at this stage; Lootr cannot fetch data for {} at {} with ID {} and cannot continue.", instance.getDataDimension(), instance.getDataPos(), instance.getDataId());
      return null;
    }

    var instanceData = instance.getInstance();
    var cached = instanceData == null ? null : instanceData.getCachedStore();
    var identifier = instance.getDataIdentifier();
    if (cached != null && cached.matches(manager, identifier, instance.getDataId())) {
      cached.store().update(instance);
      return cached.store();
    }

    var type = getSectionSavedData(identifier);
    var section = manager.computeIfAbsent(type);
    var store = section.getStore(instance);
    if (instanceData != null) {
      instanceData.setCachedStore(new ContainerStore(type, section, instance.getDataId(), store));
    }
    return store;
  }

  @ApiStatus.Internal
  public record ContainerStore(SavedDataType<Section> type, Section section, UUID id, LootrInventoryStore store) {
    private boolean matches(SavedDataStorage manager, Identifier identifier, UUID id) {
      // The game owns section replacement. Fetch the current section before reusing a store.
      return type.id().equals(identifier) && this.id.equals(id) && manager.get(type) == section;
    }
  }

  private static final Map<Identifier, SavedDataType<Section>> SECTION_SAVED_DATA = new HashMap<>();

  public static SavedDataType<Section> getSectionSavedData(Identifier id) {
    return SECTION_SAVED_DATA.computeIfAbsent(id, i -> new SavedDataType<>(i, () -> new Section(i), Section.CODEC.apply(i), null));
  }

  @Nullable
  public static ILootrInventory getInventory(ILootrContainerInstance instance, ServerPlayer player, ILootFiller filler) {
    LootrInventoryStore data = getData(instance);
    if (data == null) {
      return null;
    }
    return data.getOrCreateInventory(instance, player, filler);
  }

  @ApiStatus.Internal
  public static boolean clearInventories(Player player) {
    return clearInventories(LootrAPI.resolveServerPlayerTeam(player));
  }

  @ApiStatus.Internal
  // This is now safe!
  public static boolean clearInventories(UUID playerId) {
    SavedDataStorage data = getDataStorage();
    if (data == null) {
      // Errors are already generated in `getDataStorage`
      return false;
    }

    MinecraftServer server = LootrAPI.getServer();
    if (server == null) {
      LootrAPI.LOG.error("MinecraftServer is null at this stage; Lootr cannot clear inventories.");
      return false;
    }

    int count = 0;

    for (Identifier id : LootrAPI.ALL_LOOTR_FILES) {
      Section datum = data.get(getSectionSavedData(id));
      if (datum == null) {
        continue;
      }

      for (LootrInventoryStore store : datum.getStores()) {
        if (store.clearInventories(playerId)) {
          count++;
          datum.markSectionChanged();

          ILootrData lootrSavedData = store.getData();

          ServerLevel level = server.getLevel(lootrSavedData.getDataDimension());
          if (level != null) {
            ServerChunkCache chunkCache = level.getChunkSource();
            ChunkPos chunkPos = ChunkPos.containing(lootrSavedData.getDataPos());
            if (chunkCache.hasChunk(chunkPos.x(), chunkPos.z()) /* <- this is level.isLoaded */ && LoadedChunks.getLoadedChunks(lootrSavedData.getDataDimension())
                .contains(chunkPos)) {
              // TODO: This should still be simplified
              ILootrContainerInstance instance = null;
              if (lootrSavedData.getDataType().isEntity()) {
                Entity entity = level.getEntity(lootrSavedData.getDataId());
                if (LootrAPI.wrapEntity(entity) instanceof ILootrEntity e) {
                  instance = e;
                }
              } else {
                BlockEntity entity = level.getBlockEntity(lootrSavedData.getDataPos());
                if (LootrAPI.wrapBlockEntity(entity) instanceof ILootrBlockEntity blockEntity) {
                  instance = blockEntity;
                }
              }
              if (instance != null) {
                instance.removeVisualOpener(playerId);
                instance.performClose();
                instance.performUpdate();
              }
            }
          }
        }
      }
    }

    if (count > 0) {
      data.scheduleSave();
      LootrAPI.LOG.info("Cleared {} inventories for player UUID {}", count, playerId.toString());
      return true;
    }

    return false;
  }
}
