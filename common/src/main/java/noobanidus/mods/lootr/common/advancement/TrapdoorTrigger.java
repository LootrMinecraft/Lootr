package noobanidus.mods.lootr.common.advancement;

import com.mojang.serialization.Codec;
import net.minecraft.advancements.triggers.Criterion;
import net.minecraft.advancements.triggers.SimpleCriterionTrigger;
import net.minecraft.server.level.ServerPlayer;
import noobanidus.mods.lootr.common.api.interfaces.advancement.IPlayerTrigger;
import noobanidus.mods.lootr.common.api.interfaces.advancement.ITrapdoorTrigger;
import noobanidus.mods.lootr.common.api.interfaces.advancement.ITrigger;

import java.util.Optional;

public class TrapdoorTrigger extends SimpleCriterionTrigger<AlwaysTriggerInstance> implements IPlayerTrigger {
  @Override
  public void trigger(ServerPlayer player) {
    this.trigger(player, AlwaysTriggerInstance::test);
  }

  @Override
  public Codec<AlwaysTriggerInstance> codec() {
    return AlwaysTriggerInstance.CODEC;
  }

  public static Criterion<AlwaysTriggerInstance> trapdoor(ITrigger trigger) {
    return ((TrapdoorTrigger) trigger.getTrigger()).createCriterion(new
        AlwaysTriggerInstance(Optional.empty()));
  }
}
