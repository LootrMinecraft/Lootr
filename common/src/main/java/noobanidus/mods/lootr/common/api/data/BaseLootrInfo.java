package noobanidus.mods.lootr.common.api.data;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootTable;
import noobanidus.mods.lootr.common.api.ILootrType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * This is a canonical, immutable implementation of ILootrInfo.
 * <br />
 * It is specifically used to store data in `LootrSavedData`.
 */
public record BaseLootrInfo(@Nullable ILootrType type, UUID uuid,
                            String cachedKey, BlockPos pos, @Nullable Component name, ResourceKey<Level> dimension,
                            int containerSize, NonNullList<ItemStack> customInventory, ResourceKey<LootTable> table,
                            long seed) implements ILootrInfo {

  @SuppressWarnings("deprecation")
  public BaseLootrInfo(@Nullable LootrBlockType infoBlockType, @Nullable ILootrInfo.LootrInfoType infoType, @Nullable ILootrType infoNewType, @NotNull UUID infoUUID, String infoKey, @NotNull BlockPos infoPos, @Nullable Component infoDisplayName, @NotNull ResourceKey<Level> infoDimension, int infoContainerSize, @Nullable NonNullList<ItemStack> infoReferenceInventory, @Nullable ResourceKey<LootTable> infoLootTable, long infoLootSeed) {
    this(ILootrInfo.resolveNewType(infoNewType, infoBlockType, infoType), infoUUID, infoKey, infoPos, infoDisplayName, infoDimension, infoContainerSize, infoReferenceInventory, infoLootTable, infoLootSeed);
  }

  @SuppressWarnings("deprecation")
  public static BaseLootrInfo copy(ILootrInfo info) {
    return new BaseLootrInfo(info.getInfoBlockType(), info.getInfoType(), info.getInfoNewType(), info.getInfoUUID(), info.getInfoKey(), info.getInfoPos(), info.getInfoDisplayName(), info.getInfoDimension(), info.getInfoContainerSize(), info.getInfoReferenceInventory(), info.getInfoLootTable(), info.getInfoLootSeed());
  }

  @Override
  @Deprecated
  @Nullable
  public LootrBlockType getInfoBlockType() {
    return null;
  }

  @Deprecated
  @Nullable
  public LootrBlockType blockType() {
    return null;
  }

  @Override
  @Deprecated
  @Nullable
  public LootrInfoType getInfoType() {
    return null;
  }

  @Deprecated
  @Nullable
  public LootrInfoType infoType() {
    return null;
  }

  @Override
  @Nullable
  public ILootrType getInfoNewType() {
    return type();
  }

  @Override
  public @NotNull UUID getInfoUUID() {
    return uuid();
  }

  @Override
  public String getInfoKey() {
    return cachedKey();
  }

  @Override
  public boolean hasBeenOpened() {
    return false;
  }

  @Override
  public boolean isPhysicallyOpen() {
    return false;
  }

  @Override
  public @NotNull BlockPos getInfoPos() {
    return pos();
  }

  @Override
  public Component getInfoDisplayName() {
    return name;
  }

  @Override
  public @NotNull ResourceKey<Level> getInfoDimension() {
    return dimension();
  }

  @Override
  public int getInfoContainerSize() {
    return containerSize();
  }

  @Override
  public @Nullable NonNullList<ItemStack> getInfoReferenceInventory() {
    return customInventory();
  }

  @Override
  public boolean isInfoReferenceInventory() {
    return customInventory() != null && !customInventory().isEmpty();
  }

  @Override
  public @Nullable ResourceKey<LootTable> getInfoLootTable() {
    return table();
  }

  @Override
  public long getInfoLootSeed() {
    return seed();
  }

  @Override
  public Level getInfoLevel() {
    return getDefaultLevel();
  }
}
