package lv;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import java.util.List;
import org.lwjgl.glfw.GLFW;

public class Menu extends Screen {
    private static final String[] CATS = {"☰ Все", "▣ ХУД", "◎ Target ESP", "☁ CustomSky", "✎ Темы"};
    private static final String[] SKIES = {"","Chernaya_bezdna","Izumrud","Kosmos","Krovavoe","Lavanda","Neon","Noch","Okean","Rassvet","Sakura","Seroe","Severnoe_siyanie","Zakat","Zolotoe"};
    private static int cat = 0;
    private int px, py, pw, ph, cw, scroll;
    private String search = "";
    private Module drag;
    private boolean dragSpeed;
    private Module opened; // открытые настройки (ПКМ)

    public Menu() { super(Text.literal("s1mplevisual")); }

    private void layout() {
        pw = Math.min(520, width - 16);
        ph = Math.min(300, height - 16);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        cw = (pw - 100 - 18) / 3;
    }

    private List<Module> shown() {
        return Module.ALL.stream()
                .filter(m -> cat == 0 || (cat == 1) == m.hud)
                .filter(m -> m.name.toLowerCase().contains(search.toLowerCase()))
                .toList();
    }

    private int cardX(int i) { return px + 100 + (i % 3) * (cw + 6); }
    private int cardY(int i) { return py + 34 + (i / 3) * 36 - scroll; }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) {
        applyBlur(c);
        c.fill(0, 0, width, height, 0x40000010);
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        layout();
        var f = textRenderer;
        Glass.panel(c, px, py, pw, ph, 14, Module.COLORS[Module.theme]);
        Glass.gradientText(c, f, "✦ s1mplevisual", px + 9, py + 11, Module.COLORS[Module.theme]);
        c.drawText(f, "Категории", px + 10, py + 34, 0xFF8890A4, false);
        for (int i = 0; i < CATS.length; i++) {
            if (i == cat) Glass.rect(c, px + 6, py + 46 + i * 18, 86, 16, 6, 0x40FFFFFF);
            c.drawText(f, CATS[i], px + 12, py + 50 + i * 18, 0xFFFFFFFF, false);
        }
        c.drawText(f, f.trimToWidth(client.getSession().getUsername(), 88), px + 9, py + ph - 14, 0xFFD0D4E0, false);
        Glass.rect(c, px + 100, py + 7, pw - 110, 18, 7, 0x40000000);
        c.drawText(f, search.isEmpty() ? "Поиск модулей..." : search + "_", px + 108, py + 12, 0xFFB0B6C6, false);

        c.enableScissor(px + 96, py + 30, px + pw - 2, py + ph - 4);
        if (cat >= 3) {
            String[] items = cat == 3 ? SKIES : Module.THEMES;
            for (int i = 0; i < items.length; i++) {
                boolean sel = cat == 3 ? items[i].equals(Module.sky) : i == Module.theme;
                int y = rowY(i), rgb = cat == 3 ? Module.COLORS[Module.theme] : Module.COLORS[i];
                Glass.panel(c, px + 100, y, pw - 110, 18, 6, sel ? rgb : 0x404040);
                c.drawText(f, items[i].isEmpty() ? "Обычное небо" : items[i].replace('_', ' '), px + 108, y + 5, sel ? 0xFF000000 | rgb : 0xFFFFFFFF, false);
            }
            if (cat == 3) c.drawText(f, "Нужен мод Skyboxify", px + 108, rowY(items.length) + 4, 0xFFFFD166, false);
            c.disableScissor();
            return;
        }
        if (opened != null) {
            settings(c, opened);
        } else {
            List<Module> list = shown();
            for (int i = 0; i < list.size(); i++) {
                Module m = list.get(i);
                int x = cardX(i), y = cardY(i);
                Glass.panel(c, x, y, cw, 30, 9, m.on ? m.rgb() : 0xFFFFFF);
                c.drawText(f, f.trimToWidth(m.name, cw - 36), x + 7, y + 11, 0xFFFFFFFF, false);
                toggle(c, m, x + cw - 27, y + 9);
            }
        }
        c.disableScissor();
    }

    private void toggle(DrawContext c, Module m, int x, int y) {
        Glass.rect(c, x, y, 20, 11, 5, m.on ? 0xFF000000 | m.rgb() : 0x60FFFFFF);
        Glass.rect(c, x + (m.on ? 10 : 1), y + 1, 9, 9, 4, 0xFFFFFFFF);
    }

    private int sx() { return px + 110; }
    private int sw() { return pw - 130; }

    private void slider(DrawContext c, String label, float value, float k, int y) {
        var f = textRenderer;
        String v = String.format("%.1f", value);
        c.drawText(f, label, sx(), y, 0xFFB0B6C6, false);
        c.drawText(f, v, sx() + sw() - f.getWidth(v), y, 0xFFFFFFFF, false);
        Glass.rect(c, sx(), y + 13, sw(), 4, 2, 0x50FFFFFF);
        Glass.rect(c, sx() - 4 + (int) (k * sw()), y + 11, 8, 8, 4, 0xFFFFFFFF);
    }

    private void settings(DrawContext c, Module m) {
        var f = textRenderer;
        c.drawText(f, "< " + m.name, sx(), py + 36, 0xFFFFFFFF, false);
        toggle(c, m, sx() + sw() - 20, py + 34);
        slider(c, "Масштаб", m.scale, m.scale - 0.5f, py + 58);
        c.drawText(f, "Цвет", sx(), py + 88, 0xFFB0B6C6, false);
        for (int k = 0; k < Module.COLORS.length; k++) {
            int x = sx() + k * sw() / Module.COLORS.length;
            if (k == m.color) Glass.rect(c, x - 2, py + 99, 16, 16, 8, 0xFFFFFFFF);
            Glass.rect(c, x, py + 101, 12, 12, 6, 0xFF000000 | Module.COLORS[k]);
        }
        if (spins(m)) slider(c, "Скорость вращения", m.speed, m.speed / 3f, py + 124);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        layout();
        for (int i = 0; i < CATS.length; i++)
            if (mx >= px + 6 && mx < px + 92 && my >= py + 46 + i * 18 && my < py + 62 + i * 18) {
                cat = i; scroll = 0; opened = null; return true;
            }
        if (my < py + 30 || my > py + ph - 4) return false;
        if (cat >= 3) {
            int n = cat == 3 ? SKIES.length : Module.THEMES.length;
            for (int i = 0; i < n; i++) {
                if (mx < px + 100 || mx >= px + pw - 10 || my < rowY(i) || my >= rowY(i) + 18) continue;
                if (cat == 3) setSky(SKIES[i]);
                else { Module.theme = i; for (Module m : Module.ALL) m.color = i; }
                return true;
            }
            return false;
        }
        boolean right = GLFW.glfwGetMouseButton(GLFW.glfwGetCurrentContext(), GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        if (opened != null) {
            Module m = opened;
            if (right || (my < py + 48 && mx < sx() + sw() - 24)) opened = null;
            else if (my < py + 48) m.on = !m.on;
            else if (my >= py + 64 && my < py + 80) { drag = m; dragSpeed = false; slide(mx); }
            else if (my >= py + 98 && my < py + 117)
                m.color = (int) Math.max(0, Math.min(Module.COLORS.length - 1, (mx - sx()) * Module.COLORS.length / sw()));
            else if (my >= py + 130 && my < py + 146 && spins(m)) { drag = m; dragSpeed = true; slide(mx); }
            return true;
        }
        List<Module> list = shown();
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int x = cardX(i), y = cardY(i);
            if (mx < x || mx >= x + cw || my < y || my >= y + 30) continue;
            if (right) opened = m;
            else m.on = !m.on;
            return true;
        }
        return false;
    }

    private static boolean spins(Module m) { return m == Module.RHOMB || m == Module.ROUND; }

    private int rowY(int i) { return py + 34 + i * 22 - scroll; }

    private void setSky(String name) {
        Module.sky = name;
        Module.save();
        var packs = client.getResourcePackManager();
        String want = "s1mplesky_" + name.toLowerCase();
        for (String id : List.copyOf(packs.getIds())) {
            if (!id.contains("s1mplesky_")) continue;
            if (!name.isEmpty() && id.endsWith(want)) packs.enable(id);
            else packs.disable(id);
        }
        client.options.refreshResourcePacks(packs);
    }

    private void slide(double mx) {
        float k = (float) Math.max(0, Math.min(1, (mx - sx()) / sw()));
        if (dragSpeed) drag.speed = Math.round(k * 30) / 10f;
        else drag.scale = Math.round((0.5f + k) * 10) / 10f;
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (drag != null) slide(click.x());
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) { drag = null; return true; }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        layout();
        int total = cat == 3 ? (SKIES.length + 1) * 22 : cat == 4 ? Module.THEMES.length * 22 : (shown().size() + 2) / 3 * 36;
        int max = Math.max(0, total - (ph - 40));
        scroll = (int) Math.max(0, Math.min(max, scroll - v * 20));
        return true;
    }

    @Override
    public boolean charTyped(CharInput input) { search += input.asString(); scroll = 0; return true; }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.getKeycode();
        if (key == 259 && !search.isEmpty()) { search = search.substring(0, search.length() - 1); return true; }
        if (key == 344) { close(); return true; }
        return super.keyPressed(input);
    }

    @Override
    public void removed() { Module.save(); }

    @Override
    public boolean shouldPause() { return false; }
}
