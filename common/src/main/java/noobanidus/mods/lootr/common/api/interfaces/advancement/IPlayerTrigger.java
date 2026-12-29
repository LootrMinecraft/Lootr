package noobanidus.mods.lootr.common.api.interfaces.advancement;

import net.minecraft.server.level.ServerPlayer;

public interface IPlayerTrigger extends ITrigger {
  void trigger(ServerPlayer player);
}
