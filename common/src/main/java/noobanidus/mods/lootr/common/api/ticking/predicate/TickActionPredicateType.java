package noobanidus.mods.lootr.common.api.ticking.predicate;

import com.mojang.serialization.MapCodec;

public record TickActionPredicateType(MapCodec<? extends TickActionPredicate> codec) {
  // list of exact loot tables
  // list of exact loot table modids
  // list of exact dimensions (ResourceKey<Level>)
  // tagged structure
  // block tag
  // entity tag
  // TODO: Handle everything
}
