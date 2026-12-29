package noobanidus.mods.lootr.common.api.ticking.predicate;

import com.mojang.serialization.MapCodec;
import noobanidus.mods.lootr.common.api.data.ILootrInfoProvider;

public interface PredicateOperator {
  MapCodec<PredicateOperator> codec ();

  boolean test(TickActionPredicateCollection predicates, ILootrInfoProvider provider);

  // TODO: Map codecs make no sense
  PredicateOperator ALL_OF = new PredicateOperator() {
    private static final MapCodec<PredicateOperator> CODEC = MapCodec.unit(ALL_OF);

    @Override
    public MapCodec<PredicateOperator> codec() {
      return CODEC;
    }

    @Override
    public boolean test(TickActionPredicateCollection predicates, ILootrInfoProvider provider) {
      for (TickActionPredicate predicate : predicates) {
        if (!predicate.test(provider)) {
          return false;
        }
      }

      return true;
    }
  };

  PredicateOperator ANY_OF = new PredicateOperator() {
    private static final MapCodec<PredicateOperator> CODEC = MapCodec.unit(ANY_OF);

    @Override
    public MapCodec<PredicateOperator> codec() {
      return CODEC;
    }

    @Override
    public boolean test(TickActionPredicateCollection predicates, ILootrInfoProvider provider) {
      for (TickActionPredicate predicate : predicates) {
        if (predicate.test(provider)) {
          return true;
        }
      }

      return false;
    }
  };

  PredicateOperator NONE_OF = new PredicateOperator() {
    private static final MapCodec<PredicateOperator> CODEC = MapCodec.unit(NONE_OF);

    @Override
    public MapCodec<PredicateOperator> codec() {
      return CODEC;
    }

    @Override
    public boolean test(TickActionPredicateCollection predicates, ILootrInfoProvider provider) {
      for (TickActionPredicate predicate : predicates) {
        if (predicate.test(provider)) {
          return false;
        }
      }

      return true;
    }
  };
}
