package dev.nightshade.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class ModuleManager {
    private final List<Module> modules = new ArrayList<>();

    public ModuleManager() {
        register(new Module("ESP", "Player bounding-box highlighting", Module.Category.RENDER));
        register(new Module("Tracers", "Lines toward players", Module.Category.RENDER));
        register(new Module("Entity ESP", "Highlights mobs and other living entities", Module.Category.RENDER));
        register(new Module("Entity Tracers", "Lines toward mobs and other living entities", Module.Category.RENDER));
        register(new BlockEspModule());
        register(new FreecamModule());
        register(new MouseTweaksModule());
    }

    public void register(Module module) {
        modules.add(Objects.requireNonNull(module));
    }

    public Optional<Module> find(String name) {
        return modules.stream().filter(module -> module.name().equalsIgnoreCase(name)).findFirst();
    }

    public List<Module> all() {
        return Collections.unmodifiableList(modules);
    }

    public List<Module> in(Module.Category category) {
        return modules.stream().filter(module -> module.category() == category).toList();
    }
}
