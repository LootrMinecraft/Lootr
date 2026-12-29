package noobanidus.mods.lootr.common.api.ticking.predicate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import noobanidus.mods.lootr.common.api.data.ILootrInfoProvider;
import noobanidus.mods.lootr.common.api.registry.LootrRegistry;

public record DimensionPredicate(ResourceKey<Level> dimension) implements TickActionPredicate {
  public static final MapCodec<DimensionPredicate> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(ResourceKey.codec(Registries.DIMENSION)
      .fieldOf("dimension").forGetter(DimensionPredicate::dimension)).apply(instance, DimensionPredicate::new));

  public static final Codec<DimensionPredicate> INLINE_CODEC = ResourceKey.codec(Registries.DIMENSION)
      .xmap(DimensionPredicate::new, DimensionPredicate::dimension);

  @Override
  public TickActionPredicateType getType() {
    // TODO:
    return LootrRegistry.getLootTablePredicate();
  }

  @Override
  public boolean test(ILootrInfoProvider provider) {
    return dimension.equals(provider.getInfoDimension());
  }
}
