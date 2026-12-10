package pl.novarynek;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

/** Vanilla-style local GUI with no inventory handler and no network actions. */
public final class WalletScreen extends Screen {
    private static final int W = 220, H = 146;
    private final MinecraftClient mc;
    private WalletConfig.Wallet wallet;
    private int x, y;

    public WalletScreen(MinecraftClient mc) {
        super(Text.literal("Portfel DEMO"));
        this.mc = mc;
    }

    @Override protected void init() {
        x = (width - W) / 2;
        y = (height - H) / 2;
        refresh();
    }

    private void refresh() {
        try { wallet = WalletConfig.load(); }
        catch (Exception e) {
            wallet = null;
            NovaRynekClient.LOGGER.warn("Nie udało się odczytać portfela", e);
        }
    }

    private static void panel(DrawContext c, int x, int y, int w, int h, boolean inset) {
        int light = inset ? 0xFF373737 : 0xFFFFFFFF;
        int dark = inset ? 0xFFFFFFFF : 0xFF555555;
        c.fill(x, y, x + w, y + h, 0xFF000000);
        c.fill(x+1, y+1, x+w-1, y+h-1, 0xFFC6C6C6);
        c.fill(x+1, y+1, x+w-1, y+3, light);
        c.fill(x+1, y+1, x+3, y+h-1, light);
        c.fill(x+1, y+h-3, x+w-1, y+h-1, dark);
        c.fill(x+w-3, y+1, x+w-1, y+h-1, dark);
    }

    private void line(DrawContext c, ItemStack icon, String label, String value, int color, int dy) {
        panel(c, x+10, y+dy, 20, 20, true);
        c.drawItem(icon, x+12, y+dy+2);
        c.drawText(textRenderer, label, x+36, y+dy+1, 0xFF404040, false);
        c.drawText(textRenderer, value, x+36, y+dy+11, color, false);
    }

    private boolean over(int mx, int my, int bx, int by, int w, int h) {
        return mx >= bx && mx < bx+w && my >= by && my < by+h;
    }

    @Override public void render(DrawContext c, int mx, int my, float delta) {
        renderBackground(c, mx, my, delta);
        panel(c, x, y, W, H, false);
        c.drawText(textRenderer, "NovaRynek - portfel", x+10, y+8, 0xFF404040, false);
        c.drawText(textRenderer, "DEMO", x+184, y+8, 0xFF555555, false);
        if (wallet != null) {
            line(c, new ItemStack(Items.EMERALD), "Możesz wydać:", WalletConfig.money(wallet.available()), 0xFF006600, 24);
            line(c, new ItemStack(Items.GOLD_INGOT), "Budżet początkowy:", WalletConfig.money(wallet.limit()), 0xFF805000, 48);
            line(c, new ItemStack(Items.PAPER), "Wydano na rynku:", WalletConfig.money(wallet.spent()), 0xFF990000, 72);
            int px = wallet.limit() == 0 ? 0 : (int)(198.0 * wallet.available() / wallet.limit());
            c.fill(x+10, y+97, x+210, y+104, 0xFF373737);
            c.fill(x+11, y+98, x+209, y+103, 0xFF888888);
            if (px > 0) c.fill(x+11, y+98, x+11+px, y+103, 0xFF449944);
        } else {
            c.drawCenteredTextWithShadow(textRenderer, "Błąd pliku portfela", x+W/2, y+43, 0xFFFF5555);
            c.drawCenteredTextWithShadow(textRenderer, "Sprawdź config/novarynek-wallet.json", x+W/2, y+60, 0xFFFFFFFF);
        }
        button(c, "Rynek", x+10, y+110, 97, 19, mx, my);
        button(c, "Zamknij", x+113, y+110, 97, 19, mx, my);
        c.drawText(textRenderer, "Tylko lokalna symulacja", x+10, y+134, 0xFF555555, false);
    }

    private void button(DrawContext c, String label, int bx, int by, int bw, int bh, int mx, int my) {
        panel(c, bx, by, bw, bh, false);
        if (over(mx, my, bx, by, bw, bh)) c.fill(bx+3, by+3, bx+bw-3, by+bh-3, 0x55FFFFFF);
        c.drawCenteredTextWithShadow(textRenderer, label, bx+bw/2, by+6, 0xFFFFFFFF);
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            if (over((int)mx, (int)my, x+10, y+110, 97, 19) && mc.world != null && mc.player != null) {
                mc.setScreen(new MarketScreen(mc));
            } else if (over((int)mx, (int)my, x+113, y+110, 97, 19)) close();
        }
        return true;
    }
    @Override public boolean keyPressed(int code, int scan, int mods) {
        if (code == GLFW.GLFW_KEY_ESCAPE || NovaRynekClient.isWalletKey(code, scan)) close();
        return true;
    }
    @Override public boolean mouseReleased(double x, double y, int b) { return true; }
    @Override public boolean mouseDragged(double x, double y, int b, double dx, double dy) { return true; }
    @Override public boolean charTyped(char chr, int mods) { return true; }
    @Override public void close() { if (mc.currentScreen == this) mc.setScreen(null); }
    @Override public boolean shouldPause() { return false; }
}
