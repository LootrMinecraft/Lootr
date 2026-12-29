package noobanidus.mods.lootr.common.api.ticking.predicate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import noobanidus.mods.lootr.common.api.data.ILootrInfoProvider;
import noobanidus.mods.lootr.common.api.data.blockentity.ILootrBlockEntity;
import noobanidus.mods.lootr.common.api.data.entity.ILootrEntity;
import noobanidus.mods.lootr.common.api.registry.LootrRegistry;

public record EntityTagPredicate(TagKey<EntityType<?>> entityTag) implements TickActionPredicate {
  public static final MapCodec<EntityTagPredicate> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(TagKey.codec(Registries.ENTITY_TYPE)
      .fieldOf("entity_tag").forGetter(EntityTagPredicate::entityTag)).apply(instance, EntityTagPredicate::new));

  public static final Codec<EntityTagPredicate> INLINE_CODEC = TagKey.codec(Registries.ENTITY_TYPE)
      .xmap(EntityTagPredicate::new, EntityTagPredicate::entityTag);

  @Override
  public TickActionPredicateType getType() {
    // TODO:
    return LootrRegistry.getLootTablePredicate();
  }

  @Override
  public boolean test(ILootrInfoProvider provider) {
    if (!provider.isEntity()) {
      return false;
    }

    if (provider instanceof ILootrEntity entity) {
      return entity.asEntity().getType().is(entityTag);
    }

    return false;
  }
}
