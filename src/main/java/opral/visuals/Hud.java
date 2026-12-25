package opral.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.EntityHitResult;
import java.util.*;

public final class Hud {
    private static final Deque<Long> CLICKS = new ArrayDeque<>();
    private static boolean wasAttack;
    private static LivingEntity target;
    private static long targetTime, damageTime;
    private static float lastHealth, damage;

    static void tick(MinecraftClient mc) {
        if (mc.targetedEntity instanceof LivingEntity t) { target = t; targetTime = System.currentTimeMillis(); }
        float hp = mc.player.getHealth();
        if (hp < lastHealth) { damage = lastHealth - hp; damageTime = System.currentTimeMillis(); }
        lastHealth = hp;
    }

    static void round(DrawContext c, int x, int y, int w, int h, int color) {
        c.fill(x + 2, y, x + w - 2, y + h, color);
        c.fill(x, y + 2, x + 2, y + h - 2, color);
        c.fill(x + w - 2, y + 2, x + w, y + h - 2, color);
        c.fill(x + 1, y + 1, x + 2, y + 2, color);
        c.fill(x + 1, y + h - 2, x + 2, y + h - 1, color);
        c.fill(x + w - 2, y + 1, x + w - 1, y + 2, color);
        c.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, color);
    }

    private static void panel(DrawContext c, Module m, int w, int h) {
        m.w = w; m.h = h;
        round(c, 0, 0, w, h, (int) (m.alpha * 255) << 24 | 0x101018);
        c.fillGradient(2, h - 1, w - 2, h, 0xFF000000 | m.color, 0xFF000000 | m.color);
    }

    private static void text(DrawContext c, String s, int x, int y, int color) {
        c.drawTextWithShadow(MinecraftClient.getInstance().textRenderer, s, x, y, 0xFF000000 | color);
    }

    private static void lines(DrawContext c, Module m, List<String> list) {
        int w = 40;
        for (String s : list) w = Math.max(w, MinecraftClient.getInstance().textRenderer.getWidth(s) + 10);
        panel(c, m, w, list.size() * 10 + 6);
        for (int i = 0; i < list.size(); i++) text(c, list.get(i), 5, 4 + i * 10, 0xFFFFFF);
    }

    private static void key(DrawContext c, Module m, KeyBinding k, String label, int x, int y, int w) {
        int bg = k.isPressed() ? 0xDD000000 | m.color : (int) (m.alpha * 255) << 24 | 0x101018;
        round(c, x, y, w, 20, bg);
        text(c, label, x + (w - MinecraftClient.getInstance().textRenderer.getWidth(label)) / 2, y + 6, 0xFFFFFF);
    }

    static void render(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        long now = System.currentTimeMillis();
        boolean attack = mc.options.attackKey.isPressed();
        if (attack && !wasAttack) CLICKS.add(now);
        wasAttack = attack;
        while (!CLICKS.isEmpty() && now - CLICKS.peek() > 1000) CLICKS.poll();
        boolean editing = mc.currentScreen instanceof ClickGui;

        for (Module m : OpralVisuals.MODULES) {
            if (!m.on || !m.hud) continue;
            var stack = c.getMatrices();
            stack.pushMatrix();
            stack.translate(m.x, m.y);
            stack.scale(m.scale, m.scale);
            switch (m.name) {
                case "FPS" -> lines(c, m, List.of("FPS " + mc.getCurrentFps()));
                case "CPS" -> lines(c, m, List.of("CPS " + CLICKS.size()));
                case "Ping" -> {
                    var e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
                    lines(c, m, List.of("Ping " + (e == null ? 0 : e.getLatency()) + " ms"));
                }
                case "Coordinates" -> lines(c, m, List.of("XYZ " + mc.player.getBlockX() + " "
                        + mc.player.getBlockY() + " " + mc.player.getBlockZ()));
                case "Reach Display" -> {
                    double d = mc.crosshairTarget instanceof EntityHitResult hit
                            ? mc.player.getEyePos().distanceTo(hit.getPos()) : 0;
                    lines(c, m, List.of(String.format("Reach %.2f", d)));
                }
                case "Potion HUD" -> {
                    List<String> list = new ArrayList<>();
                    for (StatusEffectInstance s : mc.player.getStatusEffects()) {
                        String time = s.isInfinite() ? "∞" : String.format("%d:%02d", s.getDuration() / 1200, s.getDuration() / 20 % 60);
                        list.add(s.getEffectType().value().getName().getString() + " " + (s.getAmplifier() + 1) + "  " + time);
                    }
                    if (list.isEmpty() && editing) list.add("Potion HUD");
                    if (!list.isEmpty()) lines(c, m, list);
                }
                case "Armor HUD" -> {
                    panel(c, m, 84, 30);
                    EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
                    for (int i = 0; i < 4; i++) {
                        ItemStack item = mc.player.getEquippedStack(slots[i]);
                        c.drawItem(item, 4 + i * 20, 6);
                        c.drawStackOverlay(mc.textRenderer, item, 4 + i * 20, 6);
                    }
                }
                case "Keystrokes" -> {
                    var o = mc.options;
                    m.w = 68; m.h = 90;
                    key(c, m, o.forwardKey, "W", 23, 0, 22);
                    key(c, m, o.leftKey, "A", 0, 23, 22);
                    key(c, m, o.backKey, "S", 23, 23, 22);
                    key(c, m, o.rightKey, "D", 46, 23, 22);
                    key(c, m, o.attackKey, "LMB", 0, 46, 33);
                    key(c, m, o.useKey, "RMB", 35, 46, 33);
                    key(c, m, o.jumpKey, "SPACE", 0, 69, 68);
                }
                case "Target HUD" -> {
                    boolean live = target != null && target.isAlive() && now - targetTime < 2000;
                    if (live || editing) {
                        LivingEntity t = live ? target : mc.player;
                        float ratio = Math.min(1f, t.getHealth() / t.getMaxHealth());
                        m.anim += (ratio - m.anim) * 0.1f;
                        panel(c, m, 130, 38);
                        text(c, t.getName().getString(), 7, 6, 0xFFFFFF);
                        text(c, String.format("%.1f HP  %.1f м", t.getHealth(), mc.player.distanceTo(t)), 7, 17, 0xAAAAAA);
                        round(c, 7, 29, 116, 5, 0xFF2A2A35);
                        if (m.anim > 0.05f) round(c, 7, 29, (int) (116 * m.anim), 5, 0xFF000000 | m.color);
                    }
                }
                default -> {}
            }
            stack.popMatrix();
        }

        Module d = OpralVisuals.get("Damage Indicator");
        long age = now - damageTime;
        if (d.on && age < 1000) {
            int alpha = (int) (255 * (1 - age / 1000f));
            if (alpha > 8) c.drawTextWithShadow(mc.textRenderer, String.format("-%.1f", damage),
                    c.getScaledWindowWidth() / 2 + 14, c.getScaledWindowHeight() / 2 - (int) (age / 50), alpha << 24 | d.color);
        }
    }
}
