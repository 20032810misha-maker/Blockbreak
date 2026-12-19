# BlockBreak v1.2.0

## Configurable click cycle
- Independent checkboxes for right click, left action, initial delay, and each inter-action delay.
- Configurable number of right-click presses.
- Left action can use separate one-tick press/release pulses or a continuous hold.
- Configurable total left-action window and interval between separate presses.
- Safe release of the left button when the module is disabled or the game loses focus.

## Dual hold cycle
- Independent left/right button checkboxes.
- Separate press/release pulse mode (default) or continuous hold mode.
- Configurable active window, pulse interval, and optional delay between cycles.

## Input behavior
Pulse mode creates distinct client-side press/release transitions instead of leaving the mouse key continuously down. Minecraft sends game interaction actions, not raw physical mouse events, so exact server-side handling still depends on the game mode and server implementation.
