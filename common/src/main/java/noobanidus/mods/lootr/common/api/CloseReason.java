package noobanidus.mods.lootr.common.api;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import noobanidus.mods.lootr.common.api.advancement.IPlayerTrigger;
import noobanidus.mods.lootr.common.api.registry.LootrRegistry;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

public enum CloseReason {
  CONVERT(Component.translatable("lootr.message.emergency_conversion"), LootrRegistry::getTrapdoorTrigger),
  REFRESH(Component.translatable("lootr.message.refresh_close"));

  private final Component message;
  @Nullable
  private final Supplier<IPlayerTrigger> trigger;

  CloseReason(Component message, @Nullable Supplier<IPlayerTrigger> trigger) {
    this.message = message;
    this.trigger = trigger;
  }

  CloseReason(Component message) {
    this(message, null);
  }

  public Component getMessage() {
    return message;
  }

  public void trigger(ServerPlayer player) {
    if (this.trigger != null) {
      this.trigger.get().trigger(player);
    }
  }
}
