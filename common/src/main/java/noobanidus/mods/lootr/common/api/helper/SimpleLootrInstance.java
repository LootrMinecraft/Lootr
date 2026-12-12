package noobanidus.mods.lootr.common.api.helper;

import com.google.common.collect.Sets;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import noobanidus.mods.lootr.common.api.LootrAPI;
import noobanidus.mods.lootr.common.api.NBTConstants;
import noobanidus.mods.lootr.common.api.data.IKeyedData;
import noobanidus.mods.lootr.common.data.DataStorage;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

public class SimpleLootrInstance {
  protected final NonNullList<ItemStack> items;
  protected final Supplier<Set<UUID>> visualOpenersSupplier;
  protected final Set<UUID> clientOpeners = new ObjectOpenHashSet<>();

  protected NonNullList<ItemStack> customInventory = null;
  protected UUID id = null;
  protected Identifier cachedIdentifier;
  protected boolean clientOpened = false;
  protected boolean hasBeenOpened = false;
  protected boolean providesOwnUuid = false;

  protected int randomOffset = -1;
  protected boolean isClientRefreshing = false;
  protected boolean isClientDecaying = false;

  private @Nullable DataStorage.ContainerStore cachedStore;

  public SimpleLootrInstance(Supplier<Set<UUID>> visualOpenersSupplier, int size) {
    this.items = NonNullList.withSize(size, ItemStack.EMPTY);
    // Note for future me: don't memoize this, that defeats the purpose.
    // The whole point is to get the *live* visual openers rather than
    // a potentially stale copy.
    this.visualOpenersSupplier = visualOpenersSupplier;
  }

  @NotNull
  public NonNullList<ItemStack> getEmptyInventory() {
    return items;
  }

  @ApiStatus.Internal
  public @Nullable DataStorage.ContainerStore getCachedStore() {
    return cachedStore;
  }

  @ApiStatus.Internal
  public void setCachedStore(DataStorage.ContainerStore cachedStore) {
    this.cachedStore = cachedStore;
  }

  @Deprecated
  public void setCustomInventory(@Nullable NonNullList<ItemStack> customInventory) {
    setReferenceInventory(customInventory);
  }

  public void setReferenceInventory(@Nullable NonNullList<ItemStack> customInventory) {
    if (customInventory == null) {
      this.customInventory = null;
    } else {
      NonNullList<ItemStack> copy = NonNullList.withSize(customInventory.size(), ItemStack.EMPTY);
      for (int i = 0; i < customInventory.size(); i++) {
        copy.set(i, customInventory.get(i).copy());
      }
      this.customInventory = copy;
    }
  }

  @Nullable
  public NonNullList<ItemStack> getCustomInventory() {
    return this.customInventory;
  }

  public Set<UUID> getClientOpeners() {
    return clientOpeners;
  }

  public boolean isClientOpened() {
    return clientOpened;
  }

  public void setClientOpened(boolean opened) {
    this.clientOpened = opened;
  }

  public @NotNull UUID getId() {
    if (providesOwnUuid) {
      throw new IllegalStateException("This instance provides its own UUID but hasn't overriden `getInfoUUID`: " + this);
    }
    if (this.id == null) {
      this.id = UUID.randomUUID();
    }
    return this.id;
  }

  public Identifier getIdentifier() {
    if (cachedIdentifier == null) {
      this.cachedIdentifier = IKeyedData.generateInfoIdentifier(getId());
    }
    return cachedIdentifier;
  }

  public int getContainerSize() {
    return items.size();
  }

  public boolean hasBeenOpened() {
    return hasBeenOpened;
  }

  public void setHasBeenOpened() {
    this.hasBeenOpened = true;
  }

  public void setHasBeenOpened(boolean value) {
    this.hasBeenOpened = value;
  }

  public void loadAdditional(ValueInput input) {
    if (!providesOwnUuid) {
      this.id = input.read(NBTConstants.INSTANCE_ID, UUIDUtil.CODEC).orElse(null);
    }
    this.hasBeenOpened = input.getBooleanOr(NBTConstants.HAS_BEEN_OPENED, false);
    if (this.id == null && !providesOwnUuid) {
      getId();
    }
    if (this.cachedIdentifier == null) {
      getIdentifier();
    }
    clientOpeners.clear();
    input.read(NBTConstants.OPENERS, UUIDUtil.CODEC_SET).map(clientOpeners::addAll);

    if (input.getBooleanOr(NBTConstants.IS_CUSTOM_INVENTORY, false)) {
      if (this.customInventory == null) {
        this.customInventory = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
      }
      loadAllItems(input, this.customInventory, NBTConstants.CUSTOM_INVENTORY);
    }
    this.isClientDecaying = input.getBooleanOr(NBTConstants.CLIENT_DECAYING, false);
    this.isClientRefreshing = input.getBooleanOr(NBTConstants.CLIENT_REFRESHING, false);
  }

  public void saveAdditional(ValueOutput output, boolean isClientSide) {
    if (!LootrAPI.shouldDiscard() && !providesOwnUuid) {
      output.store(NBTConstants.INSTANCE_ID, UUIDUtil.CODEC, getId());
    }
    output.putBoolean(NBTConstants.HAS_BEEN_OPENED, this.hasBeenOpened);
    if (isClientSide) {
      if (!clientOpeners.isEmpty()) {
        output.store(NBTConstants.OPENERS, UUIDUtil.CODEC_SET, clientOpeners);
      }
    }
    if (this.customInventory != null) {
      output.putBoolean(NBTConstants.IS_CUSTOM_INVENTORY, true);
      saveAllItems(output, this.customInventory, NBTConstants.CUSTOM_INVENTORY);
    } else {
      output.putBoolean(NBTConstants.IS_CUSTOM_INVENTORY, false);
    }
    output.putBoolean(NBTConstants.CLIENT_DECAYING, isClientDecaying);
    output.putBoolean(NBTConstants.CLIENT_REFRESHING, isClientRefreshing);
  }

  public CompoundTag fillUpdateTag(HolderLookup.Provider provider, boolean isClientSide, BlockEntity parent) {
    try (ProblemReporter.ScopedCollector p = new ProblemReporter.ScopedCollector(LootrAPI.LOG)) {
      ProblemReporter p2 = p.forChild(parent.problemPath());
      TagValueOutput output = TagValueOutput.createWithContext(p2, provider);

      saveAdditional(output, isClientSide);
      if (!isClientSide) {
        Set<UUID> currentOpeners = visualOpenersSupplier.get();
        output.store(NBTConstants.OPENERS, UUIDUtil.CODEC_SET, LootrAPI.isTeamLoot() ? currentOpeners : Sets.intersection(currentOpeners, LootrAPI.getPlayerIds()));
      } else {
        LootrAPI.LOG.error("Tried to fillUpdateTag on the client side for SimpleLootrInstance: {}", this);
      }

      return output.buildResult();
    }
  }

  public boolean isCustomInventory() {
    return customInventory != null && !customInventory.isEmpty();
  }

  private static final RandomSource random = RandomSource.createThreadLocalInstance();

  public int getRandomOffset() {
    if (randomOffset == -1) {
      this.randomOffset = random.nextInt(20);
    }
    return this.randomOffset;
  }

  public void setClientRefreshing(boolean value) {
    this.isClientRefreshing = value;
  }

  public void setClientDecaying(boolean value) {
    this.isClientDecaying = value;
  }

  public boolean isClientRefreshing() {
    return isClientRefreshing;
  }

  public boolean isClientDecaying() {
    return isClientDecaying;
  }

  public static void saveAllItems(ValueOutput output, NonNullList<ItemStack> itemStacks, String key) {
    ValueOutput.TypedOutputList<ItemStackWithSlot> itemsOutput = output.list(key, ItemStackWithSlot.CODEC);

    for (int i = 0; i < itemStacks.size(); i++) {
      ItemStack itemStack = itemStacks.get(i);
      if (!itemStack.isEmpty()) {
        itemsOutput.add(new ItemStackWithSlot(i, itemStack));
      }
    }
  }

  public static void loadAllItems(ValueInput input, NonNullList<ItemStack> itemStacks, String key) {
    for (ItemStackWithSlot item : input.listOrEmpty(key, ItemStackWithSlot.CODEC)) {
      if (item.isValidInContainer(itemStacks.size())) {
        itemStacks.set(item.slot(), item.stack());
      }
    }
  }
}
