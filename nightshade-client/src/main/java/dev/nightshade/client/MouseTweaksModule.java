package dev.nightshade.client;

/**
 * Adds an inventory scroll shortcut: scrolling over an occupied slot
 * quick-moves that stack to the opposite inventory section.
 */
public final class MouseTweaksModule extends Module {
    public MouseTweaksModule() {
        super("Mouse Tweaks", "Scroll over an item to quick-move its stack", Category.MISC);
    }
}
