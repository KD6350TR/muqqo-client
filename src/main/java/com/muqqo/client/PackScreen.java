package com.muqqo.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

// Searches Modrinth for resource packs and downloads them into the resourcepacks folder
public class PackScreen extends Screen {
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL).build();

    private record Pack(String id, String title) {}

    private final Screen parent;
    private final List<Pack> results = new ArrayList<>();
    private String query = "";
    private String status = "";

    public PackScreen(Screen parent) {
        super(Component.literal(L.t("Kaynak paketleri (Modrinth)")));
        this.parent = parent;
    }

    @Override
    protected void init() {
        EditBox search = new EditBox(font, width / 2 - 150, 30, 230, 20, Component.literal("Ara"));
        search.setValue(query);
        search.setResponder(text -> query = text);
        addRenderableWidget(search);
        addRenderableWidget(Button.builder(Component.literal(L.t("Ara")), b -> search())
                .bounds(width / 2 + 85, 30, 65, 20).build());

        for (int i = 0; i < results.size(); i++) {
            Pack pack = results.get(i);
            addRenderableWidget(Button.builder(Component.literal(L.t("İndir") + ": " + pack.title()), b -> download(pack))
                    .bounds(width / 2 - 150, 56 + i * 22, 300, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal(L.t("Geri")), b -> onClose())
                .bounds(width / 2 - 50, height - 28, 100, 20).build());
    }

    private static String encode(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    private static HttpRequest request(String url) {
        return HttpRequest.newBuilder(URI.create(url)).header("User-Agent", "muqqo-client/0.3.0").build();
    }

    private static JsonElement json(String url) {
        try {
            HttpResponse<String> response = HTTP.send(request(url), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) throw new IllegalStateException("HTTP " + response.statusCode());
            return JsonParser.parseString(response.body());
        } catch (Exception e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    private static String gameVersion() {
        return SharedConstants.getCurrentVersion().name();
    }

    private void search() {
        status = L.t("Aranıyor...");
        String url = "https://api.modrinth.com/v2/search?limit=6&query=" + encode(query) + "&facets="
                + encode("[[\"project_type:resourcepack\"],[\"versions:" + gameVersion() + "\"]]");
        CompletableFuture.supplyAsync(() -> json(url)).whenComplete((body, error) -> minecraft.execute(() -> {
            if (error != null) {
                status = L.t("Arama başarısız");
                return;
            }
            results.clear();
            for (JsonElement hit : body.getAsJsonObject().getAsJsonArray("hits")) {
                JsonObject o = hit.getAsJsonObject();
                results.add(new Pack(o.get("project_id").getAsString(), o.get("title").getAsString()));
            }
            status = results.isEmpty() ? L.t("Sonuç yok") : "";
            rebuildWidgets();
        }));
    }

    private void download(Pack pack) {
        status = L.t("İndiriliyor") + ": " + pack.title();
        Path folder = minecraft.gameDirectory.toPath().resolve("resourcepacks");
        String url = "https://api.modrinth.com/v2/project/" + pack.id() + "/version?game_versions="
                + encode("[\"" + gameVersion() + "\"]");
        CompletableFuture.supplyAsync(() -> {
            try {
                JsonArray versions = json(url).getAsJsonArray();
                JsonObject file = versions.get(0).getAsJsonObject().getAsJsonArray("files").get(0).getAsJsonObject();
                // Strip any path parts so the file cannot land outside the folder
                String name = Path.of(file.get("filename").getAsString()).getFileName().toString();
                if (!name.endsWith(".zip")) throw new IllegalStateException("zip değil");
                Files.createDirectories(folder);
                Path part = folder.resolve(name + ".part");
                HttpResponse<InputStream> response = HTTP.send(request(file.get("url").getAsString()),
                        HttpResponse.BodyHandlers.ofInputStream());
                try (InputStream in = response.body()) {
                    if (response.statusCode() != 200) throw new IllegalStateException("HTTP " + response.statusCode());
                    Files.copy(in, part, StandardCopyOption.REPLACE_EXISTING);
                }
                Files.move(part, folder.resolve(name), StandardCopyOption.REPLACE_EXISTING);
                return name;
            } catch (Exception e) {
                throw new IllegalStateException(e.getMessage(), e);
            }
        }).whenComplete((name, error) -> minecraft.execute(() ->
                status = error != null ? L.t("İndirme başarısız") : L.t("İndi") + ": " + name));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        g.fill(width / 2 - 160, 8, width / 2 + 160, height - 4, Config.INSTANCE.guiColor);
        super.extractRenderState(g);
        g.text(font, title, width / 2 - font.width(title) / 2, 16, Config.INSTANCE.accentColor, true);
        g.text(font, status, width / 2 - font.width(status) / 2, height - 40, Config.INSTANCE.textColor, true);
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }
}
