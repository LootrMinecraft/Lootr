package noobanidus.mods.lootr.common.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.core.NonNullList;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import noobanidus.mods.lootr.common.api.LootrAPI;
import noobanidus.mods.lootr.common.api.data.ILootrContainerInstance;
import noobanidus.mods.lootr.common.api.data.ILootrData;
import noobanidus.mods.lootr.common.api.data.ILootrInventoryStore;
import noobanidus.mods.lootr.common.api.data.ILootrSection;
import noobanidus.mods.lootr.common.api.data.base.BaseLootrData;
import noobanidus.mods.lootr.common.api.filler.ILootFiller;
import noobanidus.mods.lootr.common.api.interfaces.inventory.ILootrInventory;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

// TODO: Pull quite a bit of stuff up
public class LootrInventoryStore implements ILootrInventoryStore {
  private static final Component EMPTY_NAME = Component.empty();

  @SuppressWarnings("unchecked")
  public static final Codec<LootrInventoryStore> CODEC = RecordCodecBuilder.create(instance -> instance.group(
      Codec.BOOL.fieldOf("hasInventories").forGetter(LootrInventoryStore::hasInventories),
      ILootrData.CODEC.fieldOf("info").forGetter(data -> data.info),
      Codec.unboundedMap(Codec.STRING.xmap(UUID::fromString, UUID::toString), (Codec<LootrInventory>) (Object) ILootrInventory.CODEC)
          .fieldOf("inventories").forGetter(data -> data.inventories),
      UUIDUtil.CODEC_LINKED_SET.fieldOf("openers").forGetter(data -> data.openers),
      UUIDUtil.CODEC_LINKED_SET.fieldOf("actualOpeners").forGetter(data -> data.actualOpeners),
      Codec.LONG.fieldOf("decayTime").forGetter(data -> data.decayTime),
      Codec.LONG.fieldOf("refreshTime").forGetter(data -> data.refreshTime)
  ).apply(instance, LootrInventoryStore::new));

  private long decayTime = -1;
  private long refreshTime = -1;

  private boolean hasInventories;
  private ILootrData info;
  private BaseLootrData metadata;
  private final Map<UUID, LootrInventory> inventories = new HashMap<>();
  private final Set<UUID> openers = new ObjectOpenHashSet<>();
  private final Set<UUID> actualOpeners = new ObjectOpenHashSet<>();

  private ILootrSection section;

  public LootrInventoryStore(ILootrData info) {
    this(info, false);
  }

  public LootrInventoryStore(ILootrData info, boolean noCopy) {
    if (noCopy) {
      this.info = info;
    } else {
      this.info = BaseLootrData.copy(info);
    }
    this.metadata = snapshotMetadata(this.info, referenceInventory(this.info));
  }

  private LootrInventoryStore(boolean hasInventories, ILootrData info, Map<UUID, LootrInventory> map, Set<UUID> openers, Set<UUID> actualOpeners, long decayTime, long refreshTime) {
    this.hasInventories = hasInventories;
    this.info = info;
    this.metadata = snapshotMetadata(info, referenceInventory(info));
    this.inventories.putAll(map);
    for (var inv : this.inventories.values()) {
      inv.setLootrSavedData(this);
    }
    this.openers.addAll(openers);
    this.actualOpeners.addAll(actualOpeners);
    this.decayTime = decayTime;
    this.refreshTime = refreshTime;
  }

  @Override
  public ILootrData getData() {
    return info;
  }

  @Override
  public Set<UUID> getVisualOpeners() {
    return openers;
  }

  @Override
  public boolean addVisualOpener(Player player) {
    boolean result = ILootrInventoryStore.super.addVisualOpener(player);
    if (result) {
      markInstanceChanged();
    }
    return result;
  }

  @Override
  public boolean removeVisualOpener(Player player) {
    boolean result = ILootrInventoryStore.super.removeVisualOpener(player);
    if (result) {
      markInstanceChanged();
    }
    return result;
  }

  @Override
  public boolean addActualOpener(Player player) {
    boolean result = ILootrInventoryStore.super.addActualOpener(player);
    if (result) {
      markInstanceChanged();
    }
    return result;
  }

  @Override
  public Set<UUID> getActualOpeners() {
    return actualOpeners;
  }

  @Override
  public void markInstanceChanged() {
    markSectionChanged();
  }

  @Override
  public void markSectionChanged() {
    if (this.section != null) {
      this.section.markSectionChanged();
    } else {
      LootrAPI.LOG.error("Attempted to mark section changed for inventory store without section {}", this.getData()
          .getDataId());
    }
  }

  @Override
  @Nullable
  public LootrInventory getInventory(UUID id) {
    LootrInventory inventory = inventories.get(id);
    if (inventory != null) {
      inventory.setInventoryStore(this);
    }
    return inventory;
  }

  @Override
  public LootrInventory createInventory(ILootrContainerInstance provider, ServerPlayer player, ILootFiller filler) {
    if (provider.canPlayerOpen(player)) {
      LootrInventory result = new LootrInventory(provider.buildInitialInventory());
      result.setLootrSavedData(this);
      if (!LootrAPI.isFakePlayer(player)) {
        filler.unpackLootTable(provider, player, result);
      }
      inventories.put(LootrAPI.resolveServerPlayerTeam(player), result);
      hasInventories = true;
      markInstanceChanged();
      return result;
    } else {
      provider.informPlayerCannotOpen(player);
      return null;
    }
  }

  @Override
  public LootrInventory createInventoryRaw(ILootrContainerInstance provider, UUID playerId, ILootFiller filler) {
    var player = LootrAPI.getPlayer(playerId);

    if (player == null && !filler.supportsNullPlayers()) {
      LootrAPI.LOG.error("Loot Filler '{}' for provider '{}' does not support null players.", filler, provider);
      return null;
    }

    LootrInventory result = new LootrInventory(provider.buildInitialInventory());
    result.setLootrSavedData(this);
    if (!LootrAPI.isFakePlayer(player) || player == null) {
      filler.unpackLootTable(provider, player, result);
    }
    inventories.put(playerId, result);
    hasInventories = true;
    markInstanceChanged();
    return result;
  }

  @Override
  public void setSection(ILootrSection section) {
    this.section = section;
  }

  @Override
  public boolean isRefreshing() {
    return refreshTime != -1;
  }

  @Override
  public boolean isDecaying() {
    return decayTime != -1;
  }

  @Override
  public boolean isDecayed() {
    if (decayTime == -1) {
      return false;
    }

    return LootrAPI.getGameTime() >= decayTime;
  }

  @Override
  public boolean isRefreshed() {
    if (refreshTime == -1) {
      return false;
    }

    return LootrAPI.getGameTime() >= refreshTime;
  }

  @Override
  public void beginDecay() {
    decayTime = LootrAPI.getGameTime() + LootrAPI.getDecayValue();
    markInstanceChanged();
  }

  @Override
  public void beginRefresh() {
    refreshTime = LootrAPI.getGameTime() + LootrAPI.getRefreshValue();
    markInstanceChanged();
  }

  @Override
  public int remainingDecayTime() {
    if (decayTime == -1) {
      return -1;
    }

    return (int) (decayTime - LootrAPI.getGameTime());
  }

  @Override
  public int remainingRefreshTime() {
    if (refreshTime == -1) {
      return -1;
    }

    return (int) (refreshTime - LootrAPI.getGameTime());
  }

  @Override
  public void update(ILootrData info) {
    var reference = referenceInventory(info);
    boolean changed = !matchesMetadata(metadata, info, reference);
    this.info = info;
    if (changed) {
      metadata = snapshotMetadata(info, reference);
      markInstanceChanged();
    }
  }

  private static boolean matchesMetadata(BaseLootrData previous, ILootrData current,
                                         @Nullable NonNullList<ItemStack> reference) {
    var table = current.getDataLootTable();
    return previous.containerSize() == current.getDataContainerSize()
        && Objects.equals(previous.type(), current.getDataType())
        && Objects.equals(previous.uuid(), current.getDataId())
        && Objects.equals(previous.identifier(), current.getDataIdentifier())
        && Objects.equals(previous.pos(), current.getDataPos())
        && Objects.equals(previous.dimension(), current.getDataDimension())
        && Objects.equals(previous.table(), table)
        && (table == null || previous.seed() == current.getDataLootSeed())
        && Objects.equals(nameOrEmpty(previous.name()), nameOrEmpty(current.getDataDisplayName()))
        && matchesReferenceInventory(previous.customInventory(), reference);
  }

  private static Component nameOrEmpty(@Nullable Component name) {
    return name == null ? EMPTY_NAME : name;
  }

  private static @Nullable NonNullList<ItemStack> referenceInventory(ILootrData data) {
    var inventory = data.getDataReferenceInventory();
    return inventory != null && data.isDataReferenceInventory() ? inventory : null;
  }

  private static boolean matchesReferenceInventory(@Nullable NonNullList<ItemStack> previous,
                                                    @Nullable NonNullList<ItemStack> current) {
    if (previous == null || current == null) {
      return previous == current;
    }
    if (previous.size() != current.size()) {
      return false;
    }
    for (int slot = 0; slot < previous.size(); slot++) {
      if (!ItemStack.matches(previous.get(slot), current.get(slot))) {
        return false;
      }
    }
    return true;
  }

  private static BaseLootrData snapshotMetadata(ILootrData info, @Nullable NonNullList<ItemStack> reference) {
    // Keep comparisons independent of the live provider and its mutable stacks.
    NonNullList<ItemStack> inventory = null;
    if (reference != null) {
      inventory = NonNullList.withSize(reference.size(), ItemStack.EMPTY);
      for (int slot = 0; slot < reference.size(); slot++) {
        inventory.set(slot, reference.get(slot).copy());
      }
    }
    var name = info.getDataDisplayName();
    return new BaseLootrData(info.getDataType(), info.getDataId(), info.getDataIdentifier(),
        info.getDataPos().immutable(), name == null ? null : name.copy(), info.getDataDimension(),
        info.getDataContainerSize(), inventory, info.getDataLootTable(), info.getDataLootSeed());
  }

  @Override
  public void performRefresh() {
    var openers2 = getVisualOpeners();
    if (openers2 != null) {
      openers2.clear();
    }
    inventories.clear();
    hasInventories = false;
    refreshTime = -1;
    markInstanceChanged();
  }

  public boolean hasInventories() {
    return hasInventories;
  }

  public boolean canBeCulled() {
    if (!inventories.isEmpty()) {
      return false;
    }

    return !hasInventories();
  }

  @Override
  public boolean clearInventories(UUID id) {
    if (inventories.remove(id) != null) {
      removeVisualOpener(id);
      markInstanceChanged();
      return true;
    }

    return false;
  }
}
