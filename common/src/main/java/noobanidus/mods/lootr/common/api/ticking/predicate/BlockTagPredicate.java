package noobanidus.mods.lootr.common.api.ticking.predicate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.Structure;
import noobanidus.mods.lootr.common.api.LootrAPI;
import noobanidus.mods.lootr.common.api.data.ILootrInfoProvider;
import noobanidus.mods.lootr.common.api.data.blockentity.ILootrBlockEntity;
import noobanidus.mods.lootr.common.api.registry.LootrRegistry;

public record BlockTagPredicate(TagKey<Block> block) implements TickActionPredicate {
  public static final MapCodec<BlockTagPredicate> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(TagKey.codec(Registries.BLOCK)
      .fieldOf("block").forGetter(BlockTagPredicate::block)).apply(instance, BlockTagPredicate::new));

  public static final Codec<BlockTagPredicate> INLINE_CODEC = TagKey.codec(Registries.BLOCK)
      .xmap(BlockTagPredicate::new, BlockTagPredicate::block);

  @Override
  public TickActionPredicateType getType() {
    // TODO:
    return LootrRegistry.getLootTablePredicate();
  }

  @Override
  public boolean test(ILootrInfoProvider provider) {
    if (provider.isEntity()) {
      return false;
    }

    if (provider instanceof ILootrBlockEntity blockEntity) {
      return blockEntity.asBlockEntity().getBlockState().is(block);
    }

    return false;
  }
}
