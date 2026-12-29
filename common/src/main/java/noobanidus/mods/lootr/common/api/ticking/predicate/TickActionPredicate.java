package noobanidus.mods.lootr.common.api.ticking.predicate;

import com.mojang.serialization.Codec;
import noobanidus.mods.lootr.common.api.data.ILootrInfoProvider;
import noobanidus.mods.lootr.common.api.registry.LootrRegistries;

public interface TickActionPredicate {
  Codec<TickActionPredicate> CODEC = LootrRegistries.TICK_PREDICATE_TYPES.byNameCodec()
      .dispatch(TickActionPredicate::getType, TickActionPredicateType::codec);

  TickActionPredicateType getType();

  boolean test(ILootrInfoProvider provider);
}
