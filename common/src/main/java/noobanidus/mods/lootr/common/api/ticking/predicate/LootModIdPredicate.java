package noobanidus.mods.lootr.common.api.ticking.predicate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import noobanidus.mods.lootr.common.api.data.ILootrInfoProvider;
import noobanidus.mods.lootr.common.api.registry.LootrRegistry;

import java.util.Locale;

public record LootModIdPredicate(String lootModId) implements TickActionPredicate {
  public static final MapCodec<LootModIdPredicate> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(Codec.STRING
      .fieldOf("mod_id").forGetter(LootModIdPredicate::lootModId)).apply(instance, LootModIdPredicate::new));

  public static final Codec<LootModIdPredicate> INLINE_CODEC = Codec.STRING.xmap(LootModIdPredicate::new, LootModIdPredicate::lootModId);

  @Override
  public TickActionPredicateType getType() {
    // TODO:
    return LootrRegistry.getLootModIdPredicate();
  }

  @Override
  public boolean test(ILootrInfoProvider provider) {
    var lootTable = provider.getInfoLootTable();

    if (lootTable == null) {
      return false;
    }

    return lootTable.location().getPath().equals(lootModId().toLowerCase(Locale.ROOT));
  }
}
