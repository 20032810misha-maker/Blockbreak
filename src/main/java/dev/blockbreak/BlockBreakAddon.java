package dev.blockbreak;

import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Modules;

public class BlockBreakAddon extends MeteorAddon {
    public static final Category CATEGORY = new Category("Block Break");

    @Override
    public void onInitialize() {
        Modules.get().add(new ClickCycle());
        Modules.get().add(new DualHoldCycle());
        Modules.get().add(new VioletCompanion());
    }

    @Override
    public void onRegisterCategories() {
        Modules.registerCategory(CATEGORY);
    }

    @Override
    public String getPackage() {
        return "dev.blockbreak";
    }
}
