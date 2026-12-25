package opral.visuals;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class ClickGui extends Screen {
    private static final int[] COLORS = {0x8B5CF6, 0x3B82F6, 0x22D3EE, 0x22C55E, 0xFACC15, 0xEF4444, 0xEC4899, 0xFFFFFF};
    private final long opened = System.currentTimeMillis();
    private Module drag;
    private double dx, dy;

    public ClickGui() { super(Text.literal("OpralVisuals")); }

    private int colW() { return Math.min(100, (width - 20) / 5); }

    // Позиция строки модуля: {x, y}
    private int[] pos(Module m) {
        int row = 0;
        for (Module o : OpralVisuals.MODULES) {
            if (o == m) break;
            if (o.cat == m.cat) row++;
        }
        return new int[]{(width - colW() * 5) / 2 + m.cat.ordinal() * colW(), height / 4 + 22 + row * 20};
    }

    private Module row(double mx, double my) {
        for (Module m : OpralVisuals.MODULES) {
            int[] p = pos(m);
            if (mx >= p[0] && mx < p[0] + colW() - 4 && my >= p[1] && my < p[1] + 18) return m;
        }
        return null;
    }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) {
        c.fill(0, 0, width, height, 0x80000000);
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        super.render(c, mx, my, delta);
        float t = Math.min(1f, (System.currentTimeMillis() - opened) / 250f);
        int slide = (int) (Math.pow(1 - t, 3) * 30);
        int left = (width - colW() * 5) / 2;
        for (Module.Cat cat : Module.Cat.values()) {
            int x = left + cat.ordinal() * colW();
            Hud.round(c, x, height / 4 + slide, colW() - 4, 18, 0xF0181824);
            c.drawCenteredTextWithShadow(textRenderer, cat.name(), x + (colW() - 4) / 2, height / 4 + 5 + slide, 0xFFFFFFFF);
        }
        for (Module m : OpralVisuals.MODULES) {
            int[] p = pos(m);
            int y = p[1] + slide;
            m.anim = m.name.equals("Target HUD") ? m.anim : m.anim + ((m.on ? 1 : 0) - m.anim) * 0.2f;
            float fill = m.name.equals("Target HUD") ? (m.on ? 1 : 0) : m.anim;
            Hud.round(c, p[0], y, colW() - 4, 18, row(mx, my) == m ? 0xF02A2A3A : 0xE0101018);
            c.fill(p[0] + 2, y + 16, p[0] + 2 + (int) ((colW() - 8) * fill), y + 17, 0xFF000000 | m.color);
            c.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(m.name, colW() - 12), p[0] + 5, y + 4,
                    m.on ? 0xFF000000 | m.color : 0xFFAAAAAA);
        }
        c.drawCenteredTextWithShadow(textRenderer,
                "ЛКМ вкл/выкл · ПКМ цвет · колесо: прозрачность (меню) / размер (HUD) · HUD можно тащить",
                width / 2, height - 14, 0xFFBBBBBB);
    }

    private Module hudAt(double mx, double my) {
        for (Module m : OpralVisuals.MODULES)
            if (m.on && m.hud && mx >= m.x && mx <= m.x + m.w * m.scale && my >= m.y && my <= m.y + m.h * m.scale) return m;
        return null;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        Module m = row(click.x(), click.y());
        if (m != null) {
            if (click.button() == 0) m.on = !m.on;
            else {
                int i = 0;
                while (i < COLORS.length - 1 && COLORS[i] != m.color) i++;
                m.color = COLORS[(i + 1) % COLORS.length];
            }
            return true;
        }
        drag = hudAt(click.x(), click.y());
        if (drag != null) { dx = click.x() - drag.x; dy = click.y() - drag.y; }
        return true;
    }

    @Override
    public boolean mouseDragged(Click click, double ox, double oy) {
        if (drag != null) {
            drag.x = (int) Math.max(0, Math.min(width - drag.w * drag.scale, click.x() - dx));
            drag.y = (int) Math.max(0, Math.min(height - drag.h * drag.scale, click.y() - dy));
        }
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) { drag = null; return true; }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        float step = (float) Math.signum(v) * 0.1f;
        Module m = row(mx, my);
        if (m != null) m.alpha = Math.max(0.1f, Math.min(1f, m.alpha + step));
        else if ((m = hudAt(mx, my)) != null) m.scale = Math.max(0.5f, Math.min(2f, m.scale + step));
        return true;
    }

    @Override
    public void removed() { OpralVisuals.save(); }

    @Override
    public boolean shouldPause() { return false; }
}
