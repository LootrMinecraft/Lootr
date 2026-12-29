package noobanidus.mods.lootr.common.api.ticking.predicate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import noobanidus.mods.lootr.common.api.LootrAPI;
import noobanidus.mods.lootr.common.api.data.ILootrInfoProvider;
import noobanidus.mods.lootr.common.api.registry.LootrRegistry;

public record StructureTagPredicate(TagKey<Structure> structure) implements TickActionPredicate {
  public static final MapCodec<StructureTagPredicate> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(TagKey.codec(Registries.STRUCTURE)
      .fieldOf("structure").forGetter(StructureTagPredicate::structure)).apply(instance, StructureTagPredicate::new));

  public static final Codec<StructureTagPredicate> INLINE_CODEC = TagKey.codec(Registries.STRUCTURE)
      .xmap(StructureTagPredicate::new, StructureTagPredicate::structure);

  @Override
  public TickActionPredicateType getType() {
    // TODO:
    return LootrRegistry.getLootTablePredicate();
  }

  @Override
  public boolean test(ILootrInfoProvider provider) {
    return LootrAPI.isTaggedStructurePresent((ServerLevel) provider.getInfoLevel(), new ChunkPos(provider.getInfoPos()), structure, provider.getInfoPos());
  }
}
