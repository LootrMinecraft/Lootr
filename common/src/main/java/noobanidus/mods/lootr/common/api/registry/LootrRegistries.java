package noobanidus.mods.lootr.common.api.registry;

import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import noobanidus.mods.lootr.common.api.LootrAPI;
import noobanidus.mods.lootr.common.api.ticking.predicate.TickActionPredicateType;

public class LootrRegistries {
  public static final ResourceKey<Registry<TickActionPredicateType>> TICK_PREDICATE_TYPE_KEY = ResourceKey.createRegistryKey(LootrAPI.rl("tick_action_predicate_type"));

  // TODO:
  public static final MappedRegistry<TickActionPredicateType> TICK_PREDICATE_TYPES = null;
}
