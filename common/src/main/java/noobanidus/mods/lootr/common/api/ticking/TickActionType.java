package noobanidus.mods.lootr.common.api.ticking;

import noobanidus.mods.lootr.common.api.data.ILootrInfoProvider;

public interface TickActionType {
  // Determines if the ticking has completed; used to trigger `performAction`
  boolean isTickingComplete(ILootrInfoProvider provider);

  // Determines whether the provider even supports this
  // defers to the ILootrType
  boolean supportsAction(ILootrInfoProvider provider);

  // Actually performs the relevant action
  boolean performAction(ILootrInfoProvider provider);

  // These control whether the ticking is taking place
  boolean isActivelyTicking(ILootrInfoProvider provider);

  boolean beginActivelyTicking(ILootrInfoProvider provider);

  boolean stopActivelyTicking(ILootrInfoProvider provider);

  // How many ticks until the action completes
  long actionCompletesAt(ILootrInfoProvider provider);

  // Determines the priority of the tick type; decay has a higher priority by default so it occurs first
  default int getPriority() {
    return 0;
  }
}
