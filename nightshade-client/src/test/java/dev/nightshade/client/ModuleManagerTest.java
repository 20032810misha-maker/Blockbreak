package dev.nightshade.client;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

final class ModuleManagerTest {
    @Test
    void registersExpectedModulesAndCategories() {
        ModuleManager manager = new ModuleManager();

        assertTrue(manager.find("ESP").isPresent());
        assertTrue(manager.find("Block ESP").isPresent());
        assertTrue(manager.find("Freecam").isPresent());
        assertTrue(manager.find("Mouse Tweaks").isPresent());
        assertEquals(Module.Category.RENDER,
                manager.find("ESP").orElseThrow().category());
        assertEquals(Module.Category.MOVEMENT,
                manager.find("Freecam").orElseThrow().category());
        assertEquals(Module.Category.MISC,
                manager.find("Mouse Tweaks").orElseThrow().category());
    }

    @Test
    void lookupIsCaseInsensitiveAndMissingModulesAreEmpty() {
        ModuleManager manager = new ModuleManager();

        assertTrue(manager.find("fReEcAm").isPresent());
        assertTrue(manager.find("not-a-module").isEmpty());
    }

    @Test
    void categoryListsContainOnlyMatchingModulesAndAreReadOnly() {
        ModuleManager manager = new ModuleManager();

        assertTrue(manager.in(Module.Category.RENDER).stream()
                .allMatch(module -> module.category() == Module.Category.RENDER));
        assertThrows(UnsupportedOperationException.class,
                () -> manager.all().clear());
    }

    @Test
    void enableAndDisableCallbacksRunOnlyOnStateChanges() {
        AtomicInteger enabled = new AtomicInteger();
        AtomicInteger disabled = new AtomicInteger();
        Module module = new Module("Test", "Lifecycle test", Module.Category.MISC) {
            @Override protected void onEnable() { enabled.incrementAndGet(); }
            @Override protected void onDisable() { disabled.incrementAndGet(); }
        };

        module.setEnabled(true);
        module.setEnabled(true);
        module.toggle();
        module.toggle();

        assertEquals(2, enabled.get());
        assertEquals(1, disabled.get());
        assertFalse(module.enabled());
    }
}
