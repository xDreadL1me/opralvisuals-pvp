package opral.visuals;

import com.google.gson.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import java.nio.file.*;
import java.util.*;
import opral.visuals.Module.Cat;

public class OpralVisuals implements ClientModInitializer {
    public static final List<Module> MODULES = new ArrayList<>();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("opralvisuals.json");
    private static KeyBinding zoomKey;
    private static float zoom = 1f;

    private static void add(String n, Cat c, boolean hud, int x, int y) { MODULES.add(new Module(n, c, hud, x, y)); }

    public static Module get(String n) {
        for (Module m : MODULES) if (m.name.equals(n)) return m;
        throw new IllegalArgumentException(n);
    }

    public static float zoomFactor() {
        float target = get("Zoom").on && zoomKey.isPressed() ? 0.25f : 1f;
        zoom += (target - zoom) * 0.2f;
        return zoom;
    }

    @Override
    public void onInitializeClient() {
        add("Target HUD", Cat.Combat, true, 250, 160);
        add("Hit Sound", Cat.Combat, false, 0, 0);
        add("Reach Display", Cat.Combat, true, 5, 120);
        add("Damage Indicator", Cat.Combat, false, 0, 0);
        add("Armor HUD", Cat.Visuals, true, 5, 150);
        add("Potion HUD", Cat.Visuals, true, 5, 185);
        add("Keystrokes", Cat.Visuals, true, 5, 45);
        add("Crosshair", Cat.Visuals, false, 0, 0);
        add("Toggle Sprint", Cat.Movement, false, 0, 0);
        add("Coordinates", Cat.Player, true, 5, 25);
        add("Zoom", Cat.Player, false, 0, 0);
        add("FPS", Cat.Misc, true, 5, 5);
        add("CPS", Cat.Misc, true, 60, 5);
        add("Ping", Cat.Misc, true, 130, 5);
        load();

        KeyBinding menu = KeyBindingHelper.registerKeyBinding(new KeyBinding("Open OpralVisuals",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, KeyBinding.Category.MISC));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("Zoom",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, KeyBinding.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menu.wasPressed()) mc.setScreen(new ClickGui());
            if (mc.player == null) return;
            if (get("Toggle Sprint").on) mc.options.sprintKey.setPressed(true);
            Hud.tick(mc);
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && get("Hit Sound").on)
                player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.5f, 1.6f);
            return ActionResult.PASS;
        });

        HudElementRegistry.addLast(Identifier.of("opralvisuals", "hud"), (ctx, tick) -> Hud.render(ctx));
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (ctx, tick) -> {
            Module m = get("Crosshair");
            if (!m.on) { vanilla.render(ctx, tick); return; }
            int x = ctx.getScaledWindowWidth() / 2, y = ctx.getScaledWindowHeight() / 2, c = 0xFF000000 | m.color;
            ctx.fill(x - 6, y, x - 2, y + 1, c); ctx.fill(x + 3, y, x + 7, y + 1, c);
            ctx.fill(x, y - 6, x + 1, y - 2, c); ctx.fill(x, y + 3, x + 1, y + 7, c);
        });
    }

    public static void save() {
        JsonObject root = new JsonObject();
        for (Module m : MODULES) {
            JsonObject o = new JsonObject();
            o.addProperty("on", m.on); o.addProperty("color", m.color);
            o.addProperty("alpha", m.alpha); o.addProperty("scale", m.scale);
            o.addProperty("x", m.x); o.addProperty("y", m.y);
            root.add(m.name, o);
        }
        try { Files.writeString(FILE, root.toString()); } catch (Exception e) { e.printStackTrace(); }
    }

    private static void load() {
        try {
            if (!Files.exists(FILE)) return;
            JsonObject root = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
            for (Module m : MODULES) {
                JsonObject o = root.getAsJsonObject(m.name);
                if (o == null) continue;
                m.on = o.get("on").getAsBoolean(); m.color = o.get("color").getAsInt();
                m.alpha = o.get("alpha").getAsFloat(); m.scale = o.get("scale").getAsFloat();
                m.x = o.get("x").getAsInt(); m.y = o.get("y").getAsInt();
            }
        } catch (Exception e) { e.printStackTrace(); }
    }
}
