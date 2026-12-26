package dev.nightshade.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public final class NightshadeScreen extends Screen {
    private static final int PURPLE = 0xFFB45CFF;
    private static final int PINK = 0xFFFF57C8;
    private static final int TEXT = 0xFFF4ECFF;
    private static final int MUTED = 0xFFB8A9C8;
    private static final int BORDER = 0x995D347B;
    private static final int PANEL_W = 1080;
    private static final int PANEL_H = 650;
    private static final int SIDEBAR_W = 174;

    private float uiScale = 1.0f;
    private float panelX;
    private float panelY;
    private int dragOffsetX;
    private int dragOffsetY;
    private boolean dragging;
    private boolean opacityDragging;
    private boolean fillOpacityDragging;
    private boolean rangeDragging;
    private int selectedIndex = 0;
    private String category = "ALL";
    private String page = "MODULES";

    private record Module(String name, String description, String category, boolean available,
                          BooleanSupplier enabled, Consumer<Boolean> setter) {}

    private final List<Module> modules = new ArrayList<>();

    public NightshadeScreen() {
        super(Component.literal("Nightshade Client"));
        modules.add(module("ESP", "Показує рамки гравців та мобів у світі", "RENDER", true,
            () -> NightshadeConfig.esp, v -> NightshadeConfig.esp = v));
        modules.add(module("Tracers", "Малює лінії від камери до інших гравців", "RENDER", true,
            () -> NightshadeConfig.tracers, v -> NightshadeConfig.tracers = v));
        modules.add(module("Freecam", "Від'єднує камеру від персонажа", "MOVEMENT", false,
            () -> NightshadeConfig.freecam, v -> NightshadeConfig.freecam = v));
        modules.add(module("Block ESP", "Підсвічує вибрані руди в завантаженій зоні", "WORLD", true,
            () -> NightshadeConfig.espBlocks, v -> { NightshadeConfig.espBlocks = v; NightshadeConfig.xray = v; }));
        modules.add(module("Flight", "Керування польотом у світі", "MOVEMENT", false,
            () -> NightshadeConfig.flight, v -> NightshadeConfig.flight = v));
        modules.add(module("Speed", "Налаштування швидкості пересування", "MOVEMENT", false,
            () -> NightshadeConfig.speed, v -> NightshadeConfig.speed = v));
        modules.add(module("AutoEat", "Автоматично використовує їжу з хотбару", "PLAYER", true,
            () -> NightshadeConfig.autoEat, v -> NightshadeConfig.autoEat = v));
        modules.add(module("AutoTool", "Обирає ефективний інструмент під час копання", "PLAYER", true,
            () -> NightshadeConfig.autoTool, v -> NightshadeConfig.autoTool = v));
    }

    private Module module(String name, String desc, String category, boolean available,
                          BooleanSupplier getter, Consumer<Boolean> setter) {
        return new Module(name, desc, category, available, getter, setter);
    }

    @Override
    protected void init() {
        float availableWidth = Math.max(1, width - 16);
        float availableHeight = Math.max(1, height - 16);
        // Keep the client visibly windowed: never occupy more than 92% of the game viewport.
        uiScale = Math.min(1.0f, Math.min((availableWidth * 0.92f) / PANEL_W,
                                          (availableHeight * 0.90f) / PANEL_H));
        panelX = (width - PANEL_W * uiScale) / 2.0f;
        panelY = (height - PANEL_H * uiScale) / 2.0f;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int alpha = NightshadeConfig.opacity;
        int panel = (alpha << 24) | 0x000B0811;
        int card = ((int) (alpha * 0.91f) << 24) | 0x00171020;
        int soft = ((int) (alpha * 0.78f) << 24) | 0x0020172A;

        g.pose().pushMatrix();
        g.pose().translate(panelX, panelY);
        g.pose().scale(uiScale, uiScale);

        // Floating window and top bar.
        g.fill(0, 0, PANEL_W, PANEL_H, panel);
        outline(g, 0, 0, PANEL_W, PANEL_H, 0xFF8C3BD1);
        g.fill(1, 1, PANEL_W - 1, 62, soft);
        g.fill(1, 61, PANEL_W - 1, 64, PURPLE);
        g.drawString(font, "✦", 20, 22, PURPLE);
        g.drawString(font, "NIGHTSHADE", 46, 14, TEXT);
        g.drawString(font, "CLIENT  •  v0.1.0-alpha", 46, 33, MUTED);
        g.drawString(font, "Minecraft 1.21.11  /  Fabric", 760, 24, MUTED);
        g.drawString(font, "×", PANEL_W - 34, 21, TEXT);

        // Sidebar, visually close to the supplied concept.
        g.fill(1, 64, SIDEBAR_W, PANEL_H - 1, soft);
        g.fill(SIDEBAR_W, 64, SIDEBAR_W + 1, PANEL_H - 1, BORDER);
        String[][] nav = {
            {"MODULES", "Модулі"}, {"CONFIG", "Конфігурація"}, {"HUD", "HUD"},
            {"THEMES", "Теми"}, {"PROFILES", "Профілі"}, {"SETTINGS", "Налаштування"},
            {"ABOUT", "Про клієнт"}
        };
        for (int i = 0; i < nav.length; i++) {
            int y = 112 + i * 54;
            boolean active = page.equals(nav[i][0]);
            if (active) {
                g.fill(12, y - 8, SIDEBAR_W - 12, y + 30, 0x553F155E);
                outline(g, 12, y - 8, SIDEBAR_W - 24, 38, PURPLE);
            }
            g.drawString(font, nav[i][1], 27, y + 3, active ? TEXT : MUTED);
        }
        g.drawString(font, "NIGHTSHADE", 22, PANEL_H - 58, PURPLE);
        g.drawString(font, "Independent client", 22, PANEL_H - 38, MUTED);

        if (page.equals("MODULES")) {
            renderModules(g, card);
        } else if (page.equals("CONFIG") || page.equals("SETTINGS")) {
            renderSettings(g, card);
        } else {
            g.drawString(font, pageTitle(page), 208, 104, TEXT);
            g.drawString(font, "Цей розділ буде доступний у наступному оновленні.", 208, 142, MUTED);
        }

        g.fill(196, PANEL_H - 34, PANEL_W - 22, PANEL_H - 33, BORDER);
        g.drawString(font, "FPS " + minecraft.getFps() + "   •   NIGHTSHADE", 198, PANEL_H - 22, MUTED);
        g.drawString(font, "ESC  ЗАКРИТИ", PANEL_W - 132, PANEL_H - 22, MUTED);
        g.pose().popMatrix();
    }

    private void renderModules(GuiGraphics g, int card) {
        g.drawString(font, "Modules", 202, 84, TEXT);
        g.drawString(font, "Управління функціями клієнта", 202, 104, MUTED);

        String[] filters = {"ALL", "RENDER", "PLAYER", "MOVEMENT", "WORLD"};
        int fx = 202;
        for (String filter : filters) {
            int w = filter.equals("MOVEMENT") ? 104 : 82;
            boolean active = category.equals(filter);
            g.fill(fx, 122, fx + w, 151, active ? 0xFF42165F : card);
            outline(g, fx, 122, w, 29, active ? PURPLE : BORDER);
            g.drawString(font, filter, fx + 10, 132, active ? TEXT : MUTED);
            fx += w + 8;
        }

        List<Integer> visible = new ArrayList<>();
        for (int i = 0; i < modules.size(); i++) {
            if (category.equals("ALL") || modules.get(i).category().equals(category)) visible.add(i);
        }
        int cardY = 168;
        for (int i = 0; i < visible.size(); i++) {
            int index = visible.get(i);
            Module m = modules.get(index);
            int col = i % 2;
            int row = i / 2;
            int cx = 202 + col * 246;
            int cy = cardY + row * 100;
            boolean selected = selectedIndex == index;
            g.fill(cx, cy, cx + 232, cy + 86, card);
            outline(g, cx, cy, 232, 86, selected ? PURPLE : BORDER);
            g.drawString(font, iconFor(m.name()) + "  " + m.name(), cx + 14, cy + 14, TEXT);
            g.drawString(font, m.category(), cx + 14, cy + 33, MUTED);
            drawWrapped(g, m.description(), cx + 14, cy + 52, 195, MUTED);
            if (m.available()) drawToggle(g, cx + 190, cy + 12, m.enabled().getAsBoolean());
            else g.drawString(font, "SOON", cx + 181, cy + 16, MUTED);
        }

        Module selected = modules.get(selectedIndex);
        int sx = 710, sy = 86, sw = 342, sh = 520;
        g.fill(sx, sy, sx + sw, sy + sh, card);
        outline(g, sx, sy, sw, sh, BORDER);
        g.drawString(font, "MODULE DETAILS", sx + 20, sy + 22, PURPLE);
        g.drawString(font, iconFor(selected.name()) + "  " + selected.name(), sx + 20, sy + 58, TEXT);
        g.drawString(font, selected.category(), sx + 20, sy + 82, MUTED);
        drawWrapped(g, selected.description(), sx + 20, sy + 112, sw - 40, MUTED);
        g.fill(sx + 20, sy + 160, sx + sw - 20, sy + 161, BORDER);
        g.drawString(font, "СТАН МОДУЛЯ", sx + 20, sy + 188, PURPLE);
        if (selected.available()) {
            g.drawString(font, selected.enabled().getAsBoolean() ? "УВІМКНЕНО" : "ВИМКНЕНО",
                sx + 20, sy + 220, selected.enabled().getAsBoolean() ? PURPLE : MUTED);
        } else {
            g.drawString(font, "ЩЕ В РОЗРОБЦІ", sx + 20, sy + 220, MUTED);
        }
        g.fill(sx + 20, sy + 256, sx + sw - 20, sy + 257, BORDER);
        if (selected.name().equals("ESP") || selected.name().equals("Block ESP") || selected.name().equals("Tracers")) {
            g.drawString(font, "ESP TARGETS", sx + 20, sy + 278, PURPLE);
            g.drawString(font, "Гравці", sx + 20, sy + 300, TEXT);
            drawToggle(g, sx + 286, sy + 296, NightshadeConfig.espPlayers);
            g.drawString(font, "Моби", sx + 20, sy + 324, TEXT);
            drawToggle(g, sx + 286, sy + 320, NightshadeConfig.espMobs);
            g.drawString(font, "Руди / блоки", sx + 20, sy + 348, TEXT);
            drawToggle(g, sx + 286, sy + 344, NightshadeConfig.espBlocks);
            g.drawString(font, "ВИБІР БЛОКІВ", sx + 20, sy + 376, PURPLE);
            String[] oreNames = {"Diamond", "Debris", "Emerald", "Gold", "Iron", "Coal", "Lapis", "Redstone"};
            boolean[] oreEnabled = {NightshadeConfig.oreDiamond, NightshadeConfig.oreAncientDebris,
                NightshadeConfig.oreEmerald, NightshadeConfig.oreGold, NightshadeConfig.oreIron,
                NightshadeConfig.oreCoal, NightshadeConfig.oreLapis, NightshadeConfig.oreRedstone};
            for (int i = 0; i < oreNames.length; i++) {
                int ox = sx + 20 + (i % 2) * 150;
                int oy = sy + 396 + (i / 2) * 19;
                g.fill(ox, oy + 2, ox + 10, oy + 12, oreEnabled[i] ? PURPLE : 0xFF51465D);
                g.drawString(font, oreNames[i], ox + 16, oy + 2, TEXT);
            }
            g.drawString(font, "КОЛІР ПІДСВІТКИ", sx + 20, sy + 470, PURPLE);
            g.fill(sx + 20, sy + 484, sx + 58, sy + 501, NightshadeConfig.playerEspColor);
            g.fill(sx + 72, sy + 484, sx + 110, sy + 501, NightshadeConfig.mobEspColor);
            g.fill(sx + 124, sy + 484, sx + 162, sy + 501, NightshadeConfig.blockEspColor);
            g.drawString(font, "Гравці", sx + 20, sy + 507, MUTED);
            g.drawString(font, "Моби", sx + 72, sy + 507, MUTED);
            g.drawString(font, "Блоки", sx + 124, sy + 507, MUTED);
        } else {
            g.drawString(font, "ШВИДКІ НАЛАШТУВАННЯ", sx + 20, sy + 284, PURPLE);
            g.drawString(font, "Прозорість вікна", sx + 20, sy + 320, TEXT);
            g.drawString(font, NightshadeConfig.opacity * 100 / 255 + "%", sx + sw - 52, sy + 320, TEXT);
            drawOpacitySlider(g, sx + 20, sy + 354, sw - 40);
            g.drawString(font, "Перетягни верхню панель для", sx + 20, sy + 404, MUTED);
            g.drawString(font, "переміщення вікна.", sx + 20, sy + 422, MUTED);
            g.drawString(font, "Right Shift  •  відкрити / закрити", sx + 20, sy + 458, MUTED);
        }
    }

    private void renderSettings(GuiGraphics g, int card) {
        g.drawString(font, "Налаштування інтерфейсу", 202, 88, TEXT);
        g.drawString(font, "Віконний режим та вигляд Nightshade", 202, 110, MUTED);
        g.fill(202, 142, 1052, 520, card);
        outline(g, 202, 142, 850, 378, BORDER);
        g.drawString(font, "ПРОЗОРІСТЬ ВІКНА", 226, 176, PURPLE);
        g.drawString(font, NightshadeConfig.opacity * 100 / 255 + "%", 980, 176, TEXT);
        drawOpacitySlider(g, 226, 220, 800);
        g.drawString(font, "ESP FILL OPACITY", 226, 270, PURPLE);
        g.drawString(font, NightshadeConfig.espFillOpacity * 100 / 255 + "%", 980, 270, TEXT);
        drawValueSlider(g, 226, 314, 800, NightshadeConfig.espFillOpacity, 0, 200);
        g.drawString(font, "ESP RANGE", 226, 364, PURPLE);
        g.drawString(font, NightshadeConfig.espRange + " blocks", 980, 364, TEXT);
        drawValueSlider(g, 226, 408, 800, NightshadeConfig.espRange, 8, 64);
        g.drawString(font, "Right Shift — відкрити або закрити меню", 226, 464, TEXT);
        g.drawString(font, "Escape — закрити меню", 226, 490, MUTED);
    }

    private void drawValueSlider(GuiGraphics g, int x, int y, int width, int value, int min, int max) {
        g.fill(x, y, x + width, y + 6, 0xFF3A2A49);
        int knob = x + (value - min) * width / (max - min);
        g.fill(x, y, knob, y + 6, PURPLE);
        g.fill(knob - 5, y - 4, knob + 5, y + 10, TEXT);
    }

    private void drawOpacitySlider(GuiGraphics g, int x, int y, int width) {
        g.fill(x, y, x + width, y + 6, 0xFF3A2A49);
        int knob = x + (NightshadeConfig.opacity - 80) * width / 175;
        g.fill(x, y, knob, y + 6, PURPLE);
        g.fill(knob - 5, y - 4, knob + 5, y + 10, TEXT);
    }

    private String pageTitle(String value) {
        return switch (value) {
            case "HUD" -> "HUD";
            case "THEMES" -> "Теми";
            case "PROFILES" -> "Профілі";
            default -> "Про Nightshade";
        };
    }

    private int enabledCount() {
        int count = 0;
        for (Module module : modules) if (module.available() && module.enabled().getAsBoolean()) count++;
        return count;
    }

    private void drawWrapped(GuiGraphics g, String text, int x, int y, int maxWidth, int color) {
        StringBuilder line = new StringBuilder();
        int yy = y;
        for (String word : text.split(" ")) {
            String candidate = line.isEmpty() ? word : line + " " + word;
            if (font.width(candidate) > maxWidth && !line.isEmpty()) {
                g.drawString(font, line.toString(), x, yy, color);
                line = new StringBuilder(word);
                yy += 13;
            } else line = new StringBuilder(candidate);
        }
        if (!line.isEmpty()) g.drawString(font, line.toString(), x, yy, color);
    }

    private void drawToggle(GuiGraphics g, int x, int y, boolean on) {
        g.fill(x, y, x + 26, y + 14, on ? 0xFF8D32D8 : 0xFF51465D);
        int knobX = on ? x + 15 : x + 2;
        g.fill(knobX, y + 2, knobX + 10, y + 12, TEXT);
    }

    private void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    private String iconFor(String name) {
        return switch (name) {
            case "ESP" -> "◉";
            case "Tracers" -> "⌁";
            case "Freecam" -> "◎";
            case "X-Ray", "Block ESP" -> "◇";
            case "Flight" -> "➤";
            case "Speed" -> "ϟ";
            case "AutoEat" -> "♡";
            default -> "⚒";
        };
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        double mx = (click.x() - panelX) / uiScale;
        double my = (click.y() - panelY) / uiScale;
        if (click.button() != GLFW.GLFW_MOUSE_BUTTON_1) return super.mouseClicked(click, doubled);

        if (inside(mx, my, PANEL_W - 48, 0, 48, 64)) {
            onClose();
            return true;
        }
        if (inside(mx, my, 0, 0, PANEL_W, 64)) {
            dragging = true;
            dragOffsetX = (int) (click.x() - panelX);
            dragOffsetY = (int) (click.y() - panelY);
            return true;
        }

        String[] pages = {"MODULES", "CONFIG", "HUD", "THEMES", "PROFILES", "SETTINGS", "ABOUT"};
        for (int i = 0; i < pages.length; i++) {
            int y = 112 + i * 54;
            if (inside(mx, my, 12, y - 8, SIDEBAR_W - 24, 38)) {
                page = pages[i];
                return true;
            }
        }

        if (page.equals("MODULES")) {
            String[] filters = {"ALL", "RENDER", "PLAYER", "MOVEMENT", "WORLD"};
            int fx = 202;
            for (String filter : filters) {
                int w = filter.equals("MOVEMENT") ? 104 : 82;
                if (inside(mx, my, fx, 122, w, 29)) {
                    category = filter;
                    for (int moduleIndex = 0; moduleIndex < modules.size(); moduleIndex++) {
                        if (category.equals("ALL") || modules.get(moduleIndex).category().equals(category)) {
                            selectedIndex = moduleIndex;
                            break;
                        }
                    }
                    return true;
                }
                fx += w + 8;
            }
            List<Integer> visible = new ArrayList<>();
            for (int i = 0; i < modules.size(); i++) {
                if (category.equals("ALL") || modules.get(i).category().equals(category)) visible.add(i);
            }
            for (int i = 0; i < visible.size(); i++) {
                int index = visible.get(i);
                int cx = 202 + (i % 2) * 246;
                int cy = 168 + (i / 2) * 100;
                if (!inside(mx, my, cx, cy, 232, 86)) continue;
                selectedIndex = index;
                Module module = modules.get(index);
                if (module.available() && inside(mx, my, cx + 184, cy + 6, 44, 28)) {
                    module.setter().accept(!module.enabled().getAsBoolean());
                    NightshadeConfig.save();
                }
                return true;
            }
            if (selectedIndex >= 0 && selectedIndex < modules.size()
                && (modules.get(selectedIndex).name().equals("ESP") || modules.get(selectedIndex).name().equals("Block ESP") || modules.get(selectedIndex).name().equals("Tracers"))) {
                int sx = 710, sy = 86;
                if (inside(mx, my, sx + 270, sy + 292, 48, 22)) NightshadeConfig.espPlayers = !NightshadeConfig.espPlayers;
                else if (inside(mx, my, sx + 270, sy + 316, 48, 22)) NightshadeConfig.espMobs = !NightshadeConfig.espMobs;
                else if (inside(mx, my, sx + 270, sy + 340, 48, 22)) NightshadeConfig.espBlocks = !NightshadeConfig.espBlocks;
                else if (inside(mx, my, sx + 16, sy + 396, 140, 18)) NightshadeConfig.oreDiamond = !NightshadeConfig.oreDiamond;
                else if (inside(mx, my, sx + 166, sy + 396, 140, 18)) NightshadeConfig.oreAncientDebris = !NightshadeConfig.oreAncientDebris;
                else if (inside(mx, my, sx + 16, sy + 415, 140, 18)) NightshadeConfig.oreEmerald = !NightshadeConfig.oreEmerald;
                else if (inside(mx, my, sx + 166, sy + 415, 140, 18)) NightshadeConfig.oreGold = !NightshadeConfig.oreGold;
                else if (inside(mx, my, sx + 16, sy + 434, 140, 18)) NightshadeConfig.oreIron = !NightshadeConfig.oreIron;
                else if (inside(mx, my, sx + 166, sy + 434, 140, 18)) NightshadeConfig.oreCoal = !NightshadeConfig.oreCoal;
                else if (inside(mx, my, sx + 16, sy + 453, 140, 18)) NightshadeConfig.oreLapis = !NightshadeConfig.oreLapis;
                else if (inside(mx, my, sx + 166, sy + 453, 140, 18)) NightshadeConfig.oreRedstone = !NightshadeConfig.oreRedstone;
                else if (inside(mx, my, sx + 16, sy + 484, 44, 22)) NightshadeConfig.playerEspColor = nextColor(NightshadeConfig.playerEspColor);
                else if (inside(mx, my, sx + 68, sy + 484, 44, 22)) NightshadeConfig.mobEspColor = nextColor(NightshadeConfig.mobEspColor);
                else if (inside(mx, my, sx + 120, sy + 484, 44, 22)) NightshadeConfig.blockEspColor = nextColor(NightshadeConfig.blockEspColor);
                else return false;
                NightshadeConfig.save();
                return true;
            }
            if (inside(mx, my, 730, 420, 302, 32)) {
                opacityDragging = true;
                updateOpacity(mx, 730, 302);
                NightshadeConfig.save();
                return true;
            }
        } else if (page.equals("CONFIG") || page.equals("SETTINGS")) {
            if (inside(mx, my, 220, 202, 812, 36)) {
                opacityDragging = true;
                updateOpacity(mx, 226, 800);
                NightshadeConfig.save();
                return true;
            }
            if (inside(mx, my, 220, 296, 812, 36)) {
                fillOpacityDragging = true;
                updateFillOpacity(mx, 226, 800);
                NightshadeConfig.save();
                return true;
            }
            if (inside(mx, my, 220, 390, 812, 36)) {
                rangeDragging = true;
                updateRange(mx, 226, 800);
                NightshadeConfig.save();
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double offsetX, double offsetY) {
        if (click.button() != GLFW.GLFW_MOUSE_BUTTON_1) return super.mouseDragged(click, offsetX, offsetY);
        if (dragging) {
            panelX = (float) click.x() - dragOffsetX;
            panelY = (float) click.y() - dragOffsetY;
            clampPosition();
            return true;
        }
        if (opacityDragging || fillOpacityDragging || rangeDragging) {
            double mx = (click.x() - panelX) / uiScale;
            if (opacityDragging) updateOpacity(mx, 226, 800);
            if (fillOpacityDragging) updateFillOpacity(mx, 226, 800);
            if (rangeDragging) updateRange(mx, 226, 800);
            NightshadeConfig.save();
            return true;
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        dragging = false;
        opacityDragging = false;
        fillOpacityDragging = false;
        rangeDragging = false;
        return super.mouseReleased(click);
    }

    private int nextColor(int current) {
        int[] palette = {0xFFB15CFF, 0xFFFF57C8, 0xFF55D6FF, 0xFF63E6A5, 0xFFFFC857, 0xFFFF6B6B, 0xFFFFFFFF};
        for (int i = 0; i < palette.length; i++) if (palette[i] == current) return palette[(i + 1) % palette.length];
        return palette[0];
    }

    private void updateFillOpacity(double mouseX, int trackX, int trackW) {
        NightshadeConfig.espFillOpacity = Math.max(0, Math.min(200,
            (int) ((mouseX - trackX) / trackW * 200)));
    }

    private void updateRange(double mouseX, int trackX, int trackW) {
        NightshadeConfig.espRange = Math.max(8, Math.min(64,
            8 + (int) ((mouseX - trackX) / trackW * 56)));
    }

    private void updateOpacity(double mouseX, int trackX, int trackW) {
        NightshadeConfig.opacity = Math.max(80, Math.min(255,
            80 + (int) ((mouseX - trackX) / trackW * 175)));
    }

    private boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx <= x + w && my <= y + h;
    }

    private void clampPosition() {
        float scaledWidth = PANEL_W * uiScale;
        float scaledHeight = PANEL_H * uiScale;
        panelX = Math.max(8, Math.min(width - scaledWidth - 8, panelX));
        panelY = Math.max(8, Math.min(height - scaledHeight - 8, panelY));
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void onClose() {
        NightshadeConfig.save();
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
