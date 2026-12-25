package opral.visuals;

public class Module {
    public enum Cat { Combat, Visuals, Movement, Player, Misc }
    public final String name;
    public final Cat cat;
    public final boolean hud;
    public boolean on;
    public int color = 0x8B5CF6, x, y, w, h;
    public float alpha = 0.7f, scale = 1f, anim;

    Module(String name, Cat cat, boolean hud, int x, int y) {
        this.name = name; this.cat = cat; this.hud = hud; this.x = x; this.y = y;
    }
}
