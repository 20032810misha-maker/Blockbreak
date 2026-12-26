package dev.nightshade.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public final class NightshadeScreen extends Screen {
    private static final int PURPLE = 0xFFB45CFF;
    private static final int TEXT = 0xFFF4ECFF;
    private static final int MUTED = 0xFFB8A9C8;
    private static final int CARD = 0xD9161020;
    private static final int BORDER = 0x995D347B;
    private static final int PANEL_W = 1080;
    private static final int PANEL_H = 650;
    private int x, y;
    private int dragX, dragY;
    private boolean dragging;
    private boolean opacityDragging;

    private record Module(String name, String description, String category, int icon, boolean available, java.util.function.BooleanSupplier enabled, java.util.function.Consumer<Boolean> setter) {}
    private final List<Module> modules = new ArrayList<>();

    public NightshadeScreen() {
        super(Component.literal("Nightshade Client"));
        modules.add(module("ESP", "Показує гравців, мобів та об'єкти крізь стіни", "Render", 0x25, true, () -> NightshadeConfig.esp, v -> NightshadeConfig.esp = v));
        modules.add(module("Tracers", "Лінії до гравців та сутностей", "Render", 0x2F, true, () -> NightshadeConfig.tracers, v -> NightshadeConfig.tracers = v));
        modules.add(module("Freecam", "Вільна камера без обмежень", "Movement", 0x25, false, () -> NightshadeConfig.freecam, v -> NightshadeConfig.freecam = v));
        modules.add(module("X-Ray", "Показує руди та корисні блоки", "World", 0x25, false, () -> NightshadeConfig.xray, v -> NightshadeConfig.xray = v));
        modules.add(module("Flight", "Політ у режимі виживання", "Movement", 0x27, false, () -> NightshadeConfig.flight, v -> NightshadeConfig.flight = v));
        modules.add(module("Speed", "Збільшення швидкості пересування", "Movement", 0x26, false, () -> NightshadeConfig.speed, v -> NightshadeConfig.speed = v));
        modules.add(module("AutoEat", "Автоматично їсть їжу", "Player", 0x26, true, () -> NightshadeConfig.autoEat, v -> NightshadeConfig.autoEat = v));
        modules.add(module("AutoTool", "Автоматично обирає інструмент", "Player", 0x26, true, () -> NightshadeConfig.autoTool, v -> NightshadeConfig.autoTool = v));
    }

    private Module module(String name, String desc, String category, int icon, boolean available, java.util.function.BooleanSupplier getter, java.util.function.Consumer<Boolean> setter) {
        return new Module(name, desc, category, icon, available, getter, setter);
    }

    @Override
    protected void init() {
        x = (width - PANEL_W) / 2;
        y = (height - PANEL_H) / 2;
        clampPosition();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int alpha = NightshadeConfig.opacity;
        int panel = (alpha << 24) | 0x000B0811;
        int card = ((int)(alpha * 0.88f) << 24) | 0x00171020;
        int soft = ((int)(alpha * 0.72f) << 24) | 0x0020172A;

        g.fill(x, y, x + PANEL_W, y + PANEL_H, panel);
        outline(g, x, y, PANEL_W, PANEL_H, 0xFF8C3BD1);
        g.fill(x, y, x + PANEL_W, y + 58, soft);
        g.fill(x + 1, y + 57, x + PANEL_W - 1, y + 59, PURPLE);

        g.drawString(font, "✦  NIGHTSHADE", x + 24, y + 17, TEXT);
        g.drawString(font, "CLIENT  •  v0.1.0-alpha", x + 190, y + 20, MUTED);
        g.drawString(font, "Minecraft 1.21.11  /  Fabric", x + 710, y + 20, MUTED);
        g.drawString(font, "×", x + PANEL_W - 34, y + 17, TEXT);

        // Left navigation rail.
        g.fill(x + 16, y + 76, x + 190, y + PANEL_H - 18, soft);
        String[] nav = {"Modules", "Config", "HUD", "Themes", "Profiles", "Settings", "About"};
        for (int i = 0; i < nav.length; i++) {
            int ny = y + 94 + i * 48;
            if (i == 0) {
                g.fill(x + 24, ny - 8, x + 182, ny + 26, 0xAA6526A5);
                outline(g, x + 24, ny - 8, 158, 34, PURPLE);
            }
            g.drawString(font, nav[i], x + 42, ny + 2, i == 0 ? TEXT : MUTED);
        }

        // Main module grid.
        g.drawString(font, "Modules", x + 218, y + 82, TEXT);
        g.drawString(font, "Керування функціями клієнта", x + 218, y + 101, MUTED);
        g.fill(x + 660, y + 78, x + 840, y + 108, soft);
        outline(g, x + 660, y + 78, 180, 30, BORDER);
        g.drawString(font, "⌕  Пошук модулів", x + 672, y + 88, MUTED);

        for (int i = 0; i < modules.size(); i++) {
            Module m = modules.get(i);
            int col = i % 2;
            int row = i / 2;
            int cx = x + 218 + col * 238;
            int cy = y + 132 + row * 102;
            g.fill(cx, cy, cx + 224, cy + 88, card);
            outline(g, cx, cy, 224, 88, m.enabled().getAsBoolean() ? PURPLE : BORDER);
            g.drawString(font, iconFor(m.name()) + "  " + m.name(), cx + 14, cy + 15, TEXT);
            drawWrapped(g, m.description(), cx + 14, cy + 38, 188, MUTED);
            if (m.available()) drawToggle(g, cx + 183, cy + 13, m.enabled().getAsBoolean(), alpha);
            else g.drawString(font, "SOON", cx + 176, cy + 16, MUTED);
        }

        // Selected module settings panel.
        int sx = x + 710, sy = y + 132, sw = 342, sh = 480;
        g.fill(sx, sy, sx + sw, sy + sh, card);
        outline(g, sx, sy, sw, sh, BORDER);
        g.drawString(font, "◉  ESP", sx + 18, sy + 18, TEXT);
        g.drawString(font, "Візуалізація гравців та сутностей", sx + 18, sy + 39, MUTED);
        g.fill(sx + 16, sy + 66, sx + sw - 16, sy + 67, BORDER);
        g.drawString(font, "НАЛАШТУВАННЯ ІНТЕРФЕЙСУ", sx + 18, sy + 84, PURPLE);
        g.drawString(font, "Прозорість вікна", sx + 18, sy + 120, TEXT);
        g.drawString(font, NightshadeConfig.opacity * 100 / 255 + "%", sx + sw - 52, sy + 120, TEXT);
        int trackX = sx + 18, trackY = sy + 151, trackW = sw - 36;
        g.fill(trackX, trackY, trackX + trackW, trackY + 5, 0xFF3A2A49);
        int knob = trackX + (NightshadeConfig.opacity - 80) * trackW / 175;
        g.fill(trackX, trackY, knob, trackY + 5, PURPLE);
        g.fill(knob - 4, trackY - 4, knob + 5, trackY + 10, TEXT);
        g.drawString(font, "Вікно не перекриває весь екран", sx + 18, sy + 178, MUTED);
        g.drawString(font, "Гаряча клавіша: Right Shift", sx + 18, sy + 208, MUTED);
        g.drawString(font, "Збереження конфігурації: автоматично", sx + 18, sy + 238, MUTED);
        g.fill(sx + 18, sy + 280, sx + sw - 18, sy + 281, BORDER);
        g.drawString(font, "СТАН КЛІЄНТА", sx + 18, sy + 298, PURPLE);
        g.drawString(font, "Незалежна реалізація Nightshade", sx + 18, sy + 326, TEXT);
        g.drawString(font, "Без коду та залежностей Meteor", sx + 18, sy + 350, MUTED);

        // Footer status.
        g.fill(x + 218, y + PANEL_H - 48, x + 690, y + PANEL_H - 20, soft);
        g.drawString(font, "FPS: " + (minecraft.getFps()) + "     •     Nightshade  •  Online", x + 232, y + PANEL_H - 39, MUTED);
        g.drawString(font, "Drag header to move  •  ESC to close", x + 710, y + PANEL_H - 39, MUTED);
    }

    private void drawWrapped(GuiGraphics g, String text, int x, int y, int maxWidth, int color) {
        StringBuilder line = new StringBuilder();
        int yy = y;
        for (String word : text.split(" ")) {
            String candidate = line.isEmpty() ? word : line + " " + word;
            if (font.width(candidate) > maxWidth && !line.isEmpty()) {
                g.drawString(font, line.toString(), x, yy, color);
                line = new StringBuilder(word);
                yy += 12;
            } else line = new StringBuilder(candidate);
        }
        if (!line.isEmpty()) g.drawString(font, line.toString(), x, yy, color);
    }

    private void drawToggle(GuiGraphics g, int x, int y, boolean on, int alpha) {
        int bg = on ? 0xFF8D32D8 : 0xFF51465D;
        g.fill(x, y, x + 26, y + 14, bg);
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
        double mouseX = click.x();
        double mouseY = click.y();
        int button = click.button();
        if (button == GLFW.GLFW_MOUSE_BUTTON_1 && inside(mouseX, mouseY, x + PANEL_W - 48, y, 48, 58)) {
            onClose();
            return true;
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_1 && inside(mouseX, mouseY, x, y, PANEL_W, 58)) {
            dragging = true;
            dragX = (int) mouseX - x;
            dragY = (int) mouseY - y;
            return true;
        }
        int sx = x + 710, sy = y + 132;
        if (button == GLFW.GLFW_MOUSE_BUTTON_1 && inside(mouseX, mouseY, sx + 18, sy + 140, 306, 28)) {
            opacityDragging = true;
            updateOpacity(mouseX, sx + 18, 306);
            return true;
        }
        for (int i = 0; i < modules.size(); i++) {
            int cx = x + 218 + (i % 2) * 238;
            int cy = y + 132 + (i / 2) * 102;
            if (button == GLFW.GLFW_MOUSE_BUTTON_1 && inside(mouseX, mouseY, cx, cy, 224, 88) && modules.get(i).available()) {
                Module m = modules.get(i);
                m.setter().accept(!m.enabled().getAsBoolean());
                NightshadeConfig.save();
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double offsetX, double offsetY) {
        double mouseX = click.x();
        double mouseY = click.y();
        if (click.button() != GLFW.GLFW_MOUSE_BUTTON_1) return super.mouseDragged(click, offsetX, offsetY);
        if (dragging) {
            x = (int) mouseX - this.dragX;
            y = (int) mouseY - this.dragY;
            clampPosition();
            return true;
        }
        if (opacityDragging) {
            updateOpacity(mouseX, x + 710 + 18, 306);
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
        NightshadeConfig.opacity = Math.max(80, Math.min(255, 80 + (int)((mouseX - trackX) / trackW * 175)));
    }

    private boolean inside(double mx, double my, int rx, int ry, int rw, int rh) {
        return mx >= rx && my >= ry && mx <= rx + rw && my <= ry + rh;
    }

    private void clampPosition() {
        x = Math.max(8 - PANEL_W + 180, Math.min(width - 180, x));
        y = Math.max(8, Math.min(height - 66, y));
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
