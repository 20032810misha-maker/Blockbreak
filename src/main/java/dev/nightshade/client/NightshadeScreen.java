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
    private static final int TEXT = 0xFFF4ECFF;
    private static final int MUTED = 0xFFB8A9C8;
    private static final int BORDER = 0x995D347B;
    private static final int PANEL_W = 1080;
    private static final int PANEL_H = 650;

    // All UI drawing uses a 1080x650 design canvas. It is uniformly scaled
    // to the available Minecraft GUI area, so GUI scale/resolution cannot crop it.
    private float uiScale = 1.0f;
    private float panelX;
    private float panelY;
    private int dragOffsetX;
    private int dragOffsetY;
    private boolean dragging;
    private boolean opacityDragging;
    private int selectedIndex = 0;

    private record Module(String name, String description, String category, boolean available,
                          BooleanSupplier enabled, Consumer<Boolean> setter) {}

    private final List<Module> modules = new ArrayList<>();

    public NightshadeScreen() {
        super(Component.literal("Nightshade Client"));
        modules.add(module("ESP", "Показує рамки гравців крізь блоки та перешкоди", "RENDER", true,
            () -> NightshadeConfig.esp, v -> NightshadeConfig.esp = v));
        modules.add(module("Tracers", "Малює лінії від камери до інших гравців", "RENDER", true,
            () -> NightshadeConfig.tracers, v -> NightshadeConfig.tracers = v));
        modules.add(module("Freecam", "Від'єднує камеру від персонажа", "MOVEMENT", false,
            () -> NightshadeConfig.freecam, v -> NightshadeConfig.freecam = v));
        modules.add(module("X-Ray", "Відображає вибрані руди крізь блоки", "WORLD", false,
            () -> NightshadeConfig.xray, v -> NightshadeConfig.xray = v));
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
        float availableWidth = Math.max(1, width - 32);
        float availableHeight = Math.max(1, height - 32);
        uiScale = Math.min(1.0f, Math.min(availableWidth / PANEL_W, availableHeight / PANEL_H));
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

        // Main floating window.
        g.fill(0, 0, PANEL_W, PANEL_H, panel);
        outline(g, 0, 0, PANEL_W, PANEL_H, 0xFF8C3BD1);
        g.fill(1, 1, PANEL_W - 1, 58, soft);
        g.fill(1, 57, PANEL_W - 1, 60, PURPLE);

        g.drawString(font, "✦  NIGHTSHADE", 26, 19, TEXT);
        g.drawString(font, "CLIENT  •  v0.1.0-alpha", 218, 22, MUTED);
        g.drawString(font, "MINECRAFT 1.21.11  /  FABRIC", 730, 22, MUTED);
        g.drawString(font, "×", PANEL_W - 34, 19, TEXT);

        // Left side: real module cards.
        g.drawString(font, "MODULES", 28, 86, TEXT);
        g.drawString(font, "Керування функціями клієнта", 28, 108, MUTED);
        g.drawString(font, "УВІМКНЕНО: " + enabledCount() + " / " + availableCount(), 28, 132, PURPLE);

        for (int i = 0; i < modules.size(); i++) {
            Module m = modules.get(i);
            int col = i % 2;
            int row = i / 2;
            int cx = 28 + col * 238;
            int cy = 158 + row * 102;
            boolean selected = selectedIndex == i;
            int edge = selected ? PURPLE : BORDER;

            g.fill(cx, cy, cx + 224, cy + 88, card);
            outline(g, cx, cy, 224, 88, edge);
            g.drawString(font, iconFor(m.name()) + "  " + m.name(), cx + 14, cy + 15, TEXT);
            g.drawString(font, m.category(), cx + 14, cy + 34, MUTED);
            drawWrapped(g, m.description(), cx + 14, cy + 53, 192, MUTED);

            if (m.available()) drawToggle(g, cx + 183, cy + 12, m.enabled().getAsBoolean());
            else g.drawString(font, "SOON", cx + 170, cy + 16, MUTED);
        }

        // Right side: details for the currently selected module.
        Module selected = modules.get(selectedIndex);
        int sx = 520, sy = 86, sw = 532, sh = 500;
        g.fill(sx, sy, sx + sw, sy + sh, card);
        outline(g, sx, sy, sw, sh, BORDER);

        g.drawString(font, "MODULE DETAILS", sx + 22, sy + 22, PURPLE);
        g.drawString(font, iconFor(selected.name()) + "  " + selected.name(), sx + 22, sy + 58, TEXT);
        g.drawString(font, selected.category(), sx + 22, sy + 82, MUTED);
        drawWrapped(g, selected.description(), sx + 22, sy + 116, sw - 44, MUTED);
        g.fill(sx + 22, sy + 164, sx + sw - 22, sy + 165, BORDER);

        g.drawString(font, "СТАН МОДУЛЯ", sx + 22, sy + 190, PURPLE);
        if (selected.available()) {
            g.drawString(font, selected.enabled().getAsBoolean() ? "УВІМКНЕНО" : "ВИМКНЕНО",
                sx + 22, sy + 222, selected.enabled().getAsBoolean() ? PURPLE : MUTED);
            g.drawString(font, "Натисни перемикач на картці, щоб змінити стан.", sx + 22, sy + 252, MUTED);
        } else {
            g.drawString(font, "ЩЕ В РОЗРОБЦІ", sx + 22, sy + 222, MUTED);
            g.drawString(font, "Цей модуль поки не активний. Перемикач недоступний.", sx + 22, sy + 252, MUTED);
        }

        g.fill(sx + 22, sy + 292, sx + sw - 22, sy + 293, BORDER);
        g.drawString(font, "ІНТЕРФЕЙС", sx + 22, sy + 320, PURPLE);
        g.drawString(font, "Прозорість вікна", sx + 22, sy + 356, TEXT);
        g.drawString(font, NightshadeConfig.opacity * 100 / 255 + "%", sx + sw - 62, sy + 356, TEXT);

        int trackX = sx + 22, trackY = sy + 388, trackW = sw - 44;
        g.fill(trackX, trackY, trackX + trackW, trackY + 6, 0xFF3A2A49);
        int knob = trackX + (NightshadeConfig.opacity - 80) * trackW / 175;
        g.fill(trackX, trackY, knob, trackY + 6, PURPLE);
        g.fill(knob - 5, trackY - 4, knob + 5, trackY + 10, TEXT);
        g.drawString(font, "Right Shift  •  відкрити / закрити", sx + 22, sy + 432, MUTED);
        g.drawString(font, "Перетягни верхню панель, щоб перемістити вікно.", sx + 22, sy + 458, MUTED);

        // Footer.
        g.fill(28, 604, PANEL_W - 28, 605, BORDER);
        g.drawString(font, "FPS " + minecraft.getFps() + "   •   NIGHTSHADE", 28, 620, MUTED);
        g.drawString(font, "ESC  ЗАКРИТИ", PANEL_W - 132, 620, MUTED);

        g.pose().popMatrix();
    }

    private int enabledCount() {
        int count = 0;
        for (Module module : modules) if (module.available() && module.enabled().getAsBoolean()) count++;
        return count;
    }

    private int availableCount() {
        int count = 0;
        for (Module module : modules) if (module.available()) count++;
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
            } else {
                line = new StringBuilder(candidate);
            }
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
            case "X-Ray" -> "◇";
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

        if (inside(mx, my, PANEL_W - 48, 0, 48, 60)) {
            onClose();
            return true;
        }

        if (inside(mx, my, 0, 0, PANEL_W, 60)) {
            dragging = true;
            dragOffsetX = (int) (click.x() - panelX);
            dragOffsetY = (int) (click.y() - panelY);
            return true;
        }

        if (inside(mx, my, 542, 460, 488, 32)) {
            opacityDragging = true;
            updateOpacity(mx, 542, 488);
            NightshadeConfig.save();
            return true;
        }

        for (int i = 0; i < modules.size(); i++) {
            int cx = 28 + (i % 2) * 238;
            int cy = 158 + (i / 2) * 102;
            if (!inside(mx, my, cx, cy, 224, 88)) continue;

            selectedIndex = i;
            Module module = modules.get(i);
            if (module.available() && inside(mx, my, cx + 178, cy + 7, 42, 26)) {
                module.setter().accept(!module.enabled().getAsBoolean());
                NightshadeConfig.save();
            }
            return true;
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

        if (opacityDragging) {
            double mx = (click.x() - panelX) / uiScale;
            updateOpacity(mx, 542, 488);
            NightshadeConfig.save();
            return true;
        }

        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        dragging = false;
        opacityDragging = false;
        return super.mouseReleased(click);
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
