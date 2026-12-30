package pl.exoplus;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import java.util.*;

public class ClickGui extends Screen {
    static final int ACCENT = 0xFF9D6BFF;
    private static final int W = 100, H = 14;
    record Module(int cat, String name, String field, String... settings) { }
    private static final String[] CATS = {"Combat", "Movement", "Visual", "Player", "Plus / Config"};
    static final List<Module> MODULES = List.of(
        new Module(0, "Hit Effects", "hitEnabled", "hitParticles", "hitSound", "hitMarker", "hitCombo", "hitRainbow", "hitStyle", "hitAmount", "hitFx"),
        new Module(0, "No Friend Dmg", "noFriendDamage"),
        new Module(1, "No Jump Delay", "noJumpDelay"),
        new Module(1, "No Push", "npEnabled", "npEntities", "npFluids", "npBlocks"),
        new Module(1, "Inv Move", "invMove"),
        new Module(2, "Tracers", "enabled", "players", "friends", "monsters", "stem", "distanceColor", "maxDistance", "pos"),
        new Module(2, "Name Tags", "ntEnabled", "ntItems", "ntEnchants", "ntPing", "ntDistance", "ntRange"),
        new Module(2, "ESP", "espEnabled", "espTracer"),
        new Module(2, "Anti Trap", "atEnabled", "atStands", "atMinecarts", "atBoats", "atFrames", "atItems"),
        new Module(3, "Fast Place", "fpEnabled", "fpBlocksOnly", "fpCooldown"),
        new Module(3, "Name Protect", "protEnabled", "protRainbow", "protStar"),
        new Module(3, "FPS Boost", "fpsBoost", "fpsCull"));
    private final Set<String> open = new HashSet<>();
    private record Row(int x, int y, Runnable left, Runnable right) { }
    private final List<Row> rows = new ArrayList<>();
    private int scroll;
    private String status = "PPM = ustawienia";

    public ClickGui() { super(Text.literal("Exo")); }

    private void row(DrawContext g, int x, int y, int mx, int my, String text, String value, boolean on, Runnable l, Runnable r) {
        boolean hover = mx >= x && mx < x + W && my >= y && my < y + H;
        g.fill(x, y, x + W, y + H, hover ? 0xF02B2738 : 0xF0181620);
        if (on) g.fill(x, y, x + 2, y + H, ACCENT);
        g.drawText(textRenderer, text, x + 6, y + 3, on ? ACCENT : 0xFFD0CDDA, false);
        g.drawText(textRenderer, value, x + W - 4 - textRenderer.getWidth(value), y + 3, 0xFF8A8799, false);
        rows.add(new Row(x, y, l, r));
    }

    private void setting(DrawContext g, int x, int y, int mx, int my, String f) {
        Object v = Exo.get(f);
        String label = f.replaceFirst("^(hit|np|at|fp|nt|prot|fps|esp)(?=[A-Z])", "");
        if (v instanceof Boolean b) row(g, x, y, mx, my, "  " + label, b ? "on" : "off", false,
                () -> Exo.set(f, !b), () -> Exo.set(f, !b));
        else if (v instanceof Integer i) {
            int step = f.equals("maxDistance") || f.equals("ntRange") ? 16 : 1;
            int max = f.equals("maxDistance") || f.equals("ntRange") ? 256 : f.equals("pos") ? 2 : f.equals("fpCooldown") ? 4 : 10;
            row(g, x, y, mx, my, "  " + label, "" + i, false,
                    () -> Exo.set(f, Math.min(max, i + step)), () -> Exo.set(f, Math.max(0, i - step)));
        }
    }

    @Override
    public void render(DrawContext g, int mx, int my, float delta) {
        g.fill(0, 0, width, height, 0x80000000);
        rows.clear();
        int cols = Math.max(1, Math.min(5, width / (W + 6)));
        int[] bottom = new int[cols];
        Arrays.fill(bottom, 16 - scroll);
        for (int c = 0; c < 5; c++) {
            int col = c % cols, x = 6 + col * (W + 6), y = bottom[col];
            g.fill(x, y, x + W, y + 18, 0xFF221E30);
            g.fill(x, y + 17, x + W, y + 18, ACCENT);
            g.drawCenteredTextWithShadow(textRenderer, CATS[c], x + W / 2, y + 5, 0xFFFFFFFF);
            y += 18;
            for (Module m : MODULES) {
                if (m.cat() != c) continue;
                row(g, x, y, mx, my, m.name(), m.settings().length > 0 ? (open.contains(m.name()) ? "-" : "+") : "", Exo.on(m.field()),
                        () -> Exo.set(m.field(), !Exo.on(m.field())),
                        () -> { if (!open.remove(m.name())) open.add(m.name()); });
                y += H;
                if (open.contains(m.name()))
                    for (String f : m.settings()) { setting(g, x, y, mx, my, f); y += H; }
            }
            if (c == 4) y = plus(g, x, y, mx, my);
            bottom[col] = y + 8;
        }
        g.drawTextWithShadow(textRenderer, status, 6, height - 11, 0xFFBBBBBB);
    }

    private int plus(DrawContext g, int x, int y, int mx, int my) {
        Runnable a = () -> ExoPlus.logoutSpots = !ExoPlus.logoutSpots;
        row(g, x, y, mx, my, "Logout Spots", "", ExoPlus.logoutSpots, a, a); y += H;
        Runnable b = () -> ExoPlus.arrayList = !ExoPlus.arrayList;
        row(g, x, y, mx, my, "Lista funkcji", "", ExoPlus.arrayList, b, b); y += H;
        Runnable c = () -> ExoPlus.hover = !ExoPlus.hover;
        row(g, x, y, mx, my, "Air Stuck lewit.", "", ExoPlus.hover, c, c); y += H;
        row(g, x, y, mx, my, "Cząsteczki", ExoPlus.HITS[ExoPlus.hitType], false,
                () -> ExoPlus.hitType = (ExoPlus.hitType + 1) % ExoPlus.HITS.length,
                () -> ExoPlus.hitType = (ExoPlus.hitType + ExoPlus.HITS.length - 1) % ExoPlus.HITS.length); y += H;
        for (int i = 1; i <= 3; i++) {
            int n = i;
            row(g, x, y, mx, my, "Profil " + n, "L / P", false,
                    () -> status = Exo.loadProfile(n) ? "Wczytano profil " + n : "Brak profilu " + n,
                    () -> { Exo.saveProfile(n); status = "Zapisano profil " + n; });
            y += H;
        }
        Runnable ex = () -> { client.keyboard.setClipboard(Exo.export()); status = "Config w schowku"; };
        row(g, x, y, mx, my, "Eksport", "", false, ex, ex); y += H;
        Runnable im = () -> status = Exo.load(client.keyboard.getClipboard()) ? "Zaimportowano" : "Zły config w schowku";
        row(g, x, y, mx, my, "Import", "", false, im, im);
        return y + H;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (Row r : rows)
            if (mx >= r.x() && mx < r.x() + W && my >= r.y() && my < r.y() + H) {
                (button == 1 ? r.right() : r.left()).run();
                return true;
            }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        scroll = Math.max(0, scroll - (int) (v * 14));
        return true;
    }

    @Override
    public void removed() { Exo.save(); }

    @Override
    public boolean shouldPause() { return false; }
}
