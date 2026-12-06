package com.richardtwi.worldwake.text;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.richardtwi.worldwake.WORLDWAKE;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.resources.ResourceLocation;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

/**
 * Динамические фразы из data/worldwake/discovery_messages.json
 * Схема: opening + middle + ending.
 */
public final class MessagePool {

    private static final Gson GSON = new Gson();
    private static final Map<String, Entry> ENTRIES = new HashMap<>();
    private static boolean loaded;

    public record Entry(List<String> openings, List<String> middles, List<String> endings) {}

    private MessagePool() {}

    public static void load(MinecraftServer server) {
        ENTRIES.clear();
        boolean ok = false;

        // 1) classpath (jar / build resources)
        try (InputStream in = MessagePool.class.getResourceAsStream("/data/worldwake/discovery_messages.json")) {
            if (in != null) {
                parse(new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)));
                ok = true;
            }
        } catch (Exception e) {
            WORLDWAKE.LOGGER.warn("MessagePool classpath load: {}", e.toString());
        }

        // 2) resource manager (datapack)
        if (!ok) {
            try {
                ResourceManager rm = server.getResourceManager();
                ResourceLocation loc = ResourceLocation.fromNamespaceAndPath(WORLDWAKE.MODID, "discovery_messages.json");
                Optional<Resource> res = rm.getResource(loc);
                if (res.isPresent()) {
                    try (BufferedReader reader = new BufferedReader(new InputStreamReader(res.get().open(), StandardCharsets.UTF_8))) {
                        parse(reader);
                        ok = true;
                    }
                }
            } catch (Exception e) {
                WORLDWAKE.LOGGER.warn("MessagePool RM load: {}", e.toString());
            }
        }

        if (!ok || ENTRIES.isEmpty()) {
            loadFallbacks();
            WORLDWAKE.LOGGER.warn("MessagePool using fallbacks ({} keys)", ENTRIES.size());
        } else {
            loaded = true;
            WORLDWAKE.LOGGER.info("MessagePool loaded {} keys", ENTRIES.size());
        }
    }

    private static void parse(BufferedReader reader) {
        JsonObject root = GSON.fromJson(reader, JsonObject.class);
        if (root == null) return;
        for (Map.Entry<String, JsonElement> e : root.entrySet()) {
            JsonObject o = e.getValue().getAsJsonObject();
            ENTRIES.put(e.getKey(), new Entry(
                    readList(o, "openings"),
                    readList(o, "middles"),
                    readList(o, "endings")
            ));
        }
        loaded = true;
    }

    private static List<String> readList(JsonObject o, String key) {
        List<String> list = new ArrayList<>();
        if (o.has(key)) {
            for (JsonElement el : o.getAsJsonArray(key)) {
                list.add(el.getAsString());
            }
        }
        return list;
    }

    private static void loadFallbacks() {
        ENTRIES.clear();
        ENTRIES.put("region_uneasy", new Entry(
                List.of("Здесь тишина какая-то неправильная.", "Воздух тяжелее обычного."),
                List.of("звери ведут себя настороженно", "даже ветер будто обходит это место"),
                List.of("словно край только начал портиться.", "и это уже не случайность.")
        ));
        ENTRIES.put("region_anomaly", new Entry(
                List.of("Пространство здесь ведёт себя странно.", "Ощущение, будто место смотрит в ответ."),
                List.of("аномалия уже не прячется", "фон мира искажён"),
                List.of("и это чувствуется кожей.", "без всяких видимых причин.")
        ));
        ENTRIES.put("region_dead", new Entry(
                List.of("Жизни здесь почти не осталось.", "Природа отступила."),
                List.of("подлесок пуст", "даже насекомые редки"),
                List.of("восстановление займёт время.", "если ему вообще дадут шанс.")
        ));
        ENTRIES.put("first_center", new Entry(
                List.of("В этом чанке чувствуется очаг перемен.", "Здесь активность мира сгустилась."),
                List.of("влияние ещё локальное", "но оно уже задаёт тон округе"),
                List.of("стоит запомнить это место.", "от него всё и начинается.")
        ));
        ENTRIES.put("eco_collapse", new Entry(
                List.of("Местная жизнь сдаёт позиции.", "Экосистема проседает."),
                List.of("популяции редеют", "миграция становится единственным выходом"),
                List.of("если давление не спадёт.", "и хищники это уже чувствуют.")
        ));
        ENTRIES.put("eco_recover", new Entry(
                List.of("Кажется, место начинает отдышаться.", "Признаки восстановления слабые, но есть."),
                List.of("ресурсы понемногу восполняются", "давление на среду снижается"),
                List.of("если не потревожить снова.", "миру нужно время.")
        ));
        loaded = true;
    }

    public static String compose(String key, Random random) {
        if (!loaded) loadFallbacks();
        Entry e = ENTRIES.get(key);
        if (e == null || e.openings().isEmpty()) {
            return "§7Ты замечаешь перемены в этом краю.";
        }
        String open = pick(e.openings(), random);
        String mid = e.middles().isEmpty() ? "" : pick(e.middles(), random);
        String end = e.endings().isEmpty() ? "" : pick(e.endings(), random);
        StringBuilder sb = new StringBuilder(open);
        if (!mid.isEmpty()) {
            sb.append(" ").append(mid);
        }
        if (!end.isEmpty()) {
            sb.append(" ").append(end);
        }
        return "§7" + sb;
    }

    public static Component composeComponent(String key, Random random) {
        return Component.literal(compose(key, random));
    }

    private static String pick(List<String> list, Random random) {
        return list.get(random.nextInt(list.size()));
    }
}
