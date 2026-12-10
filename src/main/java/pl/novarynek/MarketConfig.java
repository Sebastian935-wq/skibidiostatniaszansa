package pl.novarynek;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryOps;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

public final class MarketConfig {
    public static final int CAPACITY = 10000;
    public static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("fakerynek.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private MarketConfig() {}

    public record Loaded(List<MarketOffer> offers, int skipped, int overflow) { }

    private static RegistryOps<JsonElement> ops(MinecraftClient client) {
        if (client.world == null) throw new IllegalStateException("Najpierw wejdź do świata.");
        return RegistryOps.of(JsonOps.INSTANCE, client.world.getRegistryManager());
    }

    private static JsonObject readRoot() throws IOException {
        if (Files.notExists(FILE)) {
            Files.createDirectories(FILE.getParent());
            try (InputStream input = MarketConfig.class.getResourceAsStream("/assets/novarynek/default-market.json")) {
                if (input == null) throw new IOException("Brak przykładowej konfiguracji w JAR.");
                Files.copy(input, FILE);
            }
        }
        try (Reader reader = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            if (!root.has("offers") || !root.get("offers").isJsonArray()) {
                throw new IOException("Konfiguracja musi zawierać tablicę offers.");
            }
            return root;
        } catch (RuntimeException e) {
            throw new IOException("Nieprawidłowy JSON w " + FILE.getFileName(), e);
        }
    }

    public static Loaded load(MinecraftClient client) throws IOException {
        JsonArray rows = readRoot().getAsJsonArray("offers");
        RegistryOps<JsonElement> registryOps = ops(client);
        List<MarketOffer> offers = new ArrayList<>();
        int skipped = 0;
        int overflow = 0;
        for (int i = 0; i < rows.size(); i++) {
            try {
                JsonObject row = rows.get(i).getAsJsonObject();
                String seller = row.get("seller").getAsString();
                long price = row.get("price").getAsBigDecimal().longValueExact();
                if (price < 1 || seller.isBlank()) throw new IllegalArgumentException("Nieprawidłowa cena lub sprzedawca.");
                ItemStack stack = ItemStack.CODEC.parse(registryOps, row.get("stack"))
                    .getOrThrow();
                if (stack.isEmpty()) throw new IllegalArgumentException("Pusty przedmiot.");
                if (offers.size() == CAPACITY) overflow++;
                else offers.add(new MarketOffer(seller, price, stack));
            } catch (RuntimeException e) {
                skipped++;
                NovaRynekClient.LOGGER.warn("Pominięto ofertę {}: {}", i + 1, e.getMessage());
            }
        }
        return new Loaded(List.copyOf(offers), skipped, overflow);
    }

    public static void add(MinecraftClient client, ItemStack stack, String seller, long price) throws IOException {
        if (stack.isEmpty() || price < 1 || seller.isBlank()) throw new IllegalArgumentException("Nieprawidłowa oferta.");
        JsonObject root = readRoot();
        JsonArray rows = root.getAsJsonArray("offers");
        if (rows.size() >= CAPACITY) throw new IOException("Rynek jest pełny (10000 ofert). Usuń wpis z pliku JSON.");
        // Pełny kodek stosu zachowuje liczbę sztuk, komponenty, lore i enchanty.
        JsonElement encoded = ItemStack.CODEC.encodeStart(ops(client), stack.copy()).getOrThrow();
        JsonObject row = new JsonObject();
        row.addProperty("seller", seller);
        row.addProperty("price", price);
        row.add("stack", encoded);
        rows.add(row);
        Path tmp = Files.createTempFile(FILE.getParent(), "fakerynek-", ".tmp");
        try {
            Files.writeString(tmp, GSON.toJson(root) + "\n", StandardCharsets.UTF_8);
            try {
                Files.move(tmp, FILE, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, FILE, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(tmp);
        }
    }
}
