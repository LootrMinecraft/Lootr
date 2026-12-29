package noobanidus.mods.lootr.common.api.ticking.predicate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootTable;
import noobanidus.mods.lootr.common.api.data.ILootrInfoProvider;
import noobanidus.mods.lootr.common.api.registry.LootrRegistry;

public record LootTablePredicate(ResourceKey<LootTable> lootTable) implements TickActionPredicate {
  public static final MapCodec<LootTablePredicate> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(ResourceKey.codec(Registries.LOOT_TABLE)
      .fieldOf("loot_table").forGetter(LootTablePredicate::lootTable)).apply(instance, LootTablePredicate::new));

  public static final Codec<LootTablePredicate> INLINE_CODEC = ResourceKey.codec(Registries.LOOT_TABLE)
      .xmap(LootTablePredicate::new, LootTablePredicate::lootTable);

  @Override
  public TickActionPredicateType getType() {
    // TODO:
    return LootrRegistry.getLootTablePredicate();
  }

  @Override
  public boolean test(ILootrInfoProvider provider) {
    return lootTable.equals(provider.getInfoLootTable());
  }
}
