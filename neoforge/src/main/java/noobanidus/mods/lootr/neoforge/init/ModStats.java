package noobanidus.mods.lootr.neoforge.init;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.stats.Stat;
import net.minecraft.stats.Stats;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import noobanidus.mods.lootr.common.api.LootrAPI;

public class ModStats {
  private static final DeferredRegister<Identifier> REGISTER = DeferredRegister.create(Registries.CUSTOM_STAT, LootrAPI.MODID);
  public static final DeferredHolder<Identifier, Identifier> LOOTED_LOCATION = REGISTER.register("looted_stat", () -> LootrAPI.rl("looted_stat"));
  public static Stat<Identifier> LOOTED_STAT;

  public static void register(IEventBus bus) {
    REGISTER.register(bus);
  }

  public static void load() {
    LOOTED_STAT = Stats.CUSTOM.get(LOOTED_LOCATION.get());
  }
}
