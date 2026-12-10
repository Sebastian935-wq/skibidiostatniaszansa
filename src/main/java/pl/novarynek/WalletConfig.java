package pl.novarynek;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.text.NumberFormat;
import java.util.Locale;

/** Independent local demonstration budget. Never reads server economy or EasyCzek. */
public final class WalletConfig {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("novarynek-wallet.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static final long DEFAULT_LIMIT = 1_000_000L;
    public static final long MAX_LIMIT = 999_999_999_999L;
    private WalletConfig() {}

    public record Wallet(long limit, long spent) {
        public Wallet {
            if (limit < 0 || limit > MAX_LIMIT || spent < 0 || spent > limit) {
                throw new IllegalArgumentException("Nieprawidłowy budżet lub wydatki.");
            }
        }
        public long available() { return limit - spent; }
    }

    public static Wallet load() throws IOException {
        if (Files.notExists(FILE)) {
            Wallet initial = new Wallet(DEFAULT_LIMIT, 0);
            save(initial);
            return initial;
        }
        try {
            JsonObject root = JsonParser.parseString(Files.readString(FILE, StandardCharsets.UTF_8)).getAsJsonObject();
            return new Wallet(root.get("limit").getAsBigDecimal().longValueExact(),
                root.get("spent").getAsBigDecimal().longValueExact());
        } catch (RuntimeException e) {
            throw new IOException("Nieprawidłowy novarynek-wallet.json", e);
        }
    }

    public static void setLimit(long value) throws IOException { save(new Wallet(value, 0)); }

    /** null means insufficient funds; IO failure must never be treated as a purchase. */
    public static Wallet purchase(long price) throws IOException {
        if (price <= 0) throw new IllegalArgumentException("Cena musi być dodatnia.");
        Wallet before = load();
        if (price > before.available()) return null;
        Wallet after = new Wallet(before.limit(), before.spent() + price);
        save(after);
        return after;
    }

    private static void save(Wallet wallet) throws IOException {
        Files.createDirectories(FILE.getParent());
        JsonObject root = new JsonObject();
        root.addProperty("limit", wallet.limit());
        root.addProperty("spent", wallet.spent());
        Path tmp = Files.createTempFile(FILE.getParent(), "novarynek-wallet-", ".tmp");
        try {
            Files.writeString(tmp, GSON.toJson(root) + "\n", StandardCharsets.UTF_8);
            try {
                Files.move(tmp, FILE, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, FILE, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally { Files.deleteIfExists(tmp); }
    }

    public static String money(long value) {
        return NumberFormat.getIntegerInstance(Locale.forLanguageTag("pl-PL")).format(value) + " $";
    }
}
