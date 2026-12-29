package noobanidus.mods.lootr.common.api.ticking.predicate;

import noobanidus.mods.lootr.common.api.data.ILootrInfoProvider;
import org.jetbrains.annotations.NotNull;

import java.util.Iterator;
import java.util.List;

public record TickActionPredicateCollection(List<TickActionPredicate> predicates, PredicateOperator operator) implements Iterable<TickActionPredicate> {
  @Override
  public @NotNull Iterator<TickActionPredicate> iterator() {
    return predicates.iterator();
  }

  public boolean test (ILootrInfoProvider provider) {
    return operator.test(this, provider);
  }
}
