package com.roxiun.mellow.autoupdate;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.roxiun.mellow.Mellow;
import com.roxiun.mellow.config.MellowOneConfig;
import com.roxiun.mellow.util.ChatUtils;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.event.ClickEvent;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;
//? if ornithe {
import org.polyfrost.oneconfig.api.event.v1.EventManager;
import org.polyfrost.oneconfig.api.event.v1.events.TickEvent;
import org.polyfrost.oneconfig.api.event.v1.invoke.impl.Subscribe;
//?} else {
/*import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
*///?}
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public final class GitHubUpdater {

    private static final String RELEASE_API_URL =
        "https://api.github.com/repos/liwwyy/stattings/releases";
    private static final String RELEASES_PAGE =
        "https://github.com/liwwyy/stattings/releases";
    private static final String TARGET_GAME_VERSION = "1.8.9";
    //? if ornithe {
    private static final String TARGET_LOADER = "ornithe";
    //?} else {
    /*private static final String TARGET_LOADER = "forge";
    *///?}
    private static final int CHANGELOG_PREVIEW_MAX = 180;

    private static final OkHttpClient HTTP_CLIENT = new OkHttpClient();
    private static final AtomicBoolean INITIALIZED = new AtomicBoolean(false);
    private static final GitHubUpdater INSTANCE = new GitHubUpdater();

    private static volatile boolean isOutdated = false;
    private static volatile boolean hasPromptedThisLaunch = false;
    private static volatile String latestVersion = "";
    private static volatile String downloadUrl = RELEASES_PAGE;
    private static volatile String changelog = "";

    private GitHubUpdater() {}

    public static void init(MellowOneConfig config) {
        if (!Mellow.isEnabled() || config == null || !config.autoUpdateCheck) {
            return;
        }
        if (!INITIALIZED.compareAndSet(false, true)) {
            return;
        }

        //? if ornithe {
        EventManager.INSTANCE.register(INSTANCE);
        //?} else {
        /*MinecraftForge.EVENT_BUS.register(INSTANCE);
        *///?}
        checkForUpdates();
    }

    private static void checkForUpdates() {
        Request request = new Request.Builder()
            .url(RELEASE_API_URL)
            .header("User-Agent", "Mellow/" + Mellow.VERSION)
            .build();

        HTTP_CLIENT
            .newCall(request)
            .enqueue(
                new Callback() {
                    @Override
                    public void onFailure(Call call, IOException e) {
                        logDebug("GitHub update check failed.", e);
                    }

                    @Override
                    public void onResponse(Call call, Response response)
                        throws IOException {
                        try (Response safeResponse = response) {
                            if (
                                !safeResponse.isSuccessful() ||
                                safeResponse.body() == null
                            ) {
                                return;
                            }

                            String responseBody = safeResponse.body().string();
                            JsonElement parsed = new JsonParser().parse(
                                responseBody
                            );
                            if (!parsed.isJsonArray()) {
                                return;
                            }

                            JsonObject compatibleVersion =
                                findLatestCompatibleVersion(
                                    parsed.getAsJsonArray()
                                );
                            if (compatibleVersion == null) {
                                return;
                            }

                            String remoteVersion = getString(
                                compatibleVersion,
                                "tag_name"
                            );
                            if (remoteVersion.isEmpty()) {
                                return;
                            }
                            if (
                                !isRemoteVersionNewer(
                                    Mellow.VERSION,
                                    remoteVersion.startsWith("v") ? remoteVersion.substring(1) : remoteVersion
                                )
                            ) {
                                return;
                            }

                            latestVersion = remoteVersion.startsWith("v") ? remoteVersion.substring(1) : remoteVersion;
                            changelog = getString(
                                compatibleVersion,
                                "body"
                            );
                            downloadUrl = getDownloadUrl(compatibleVersion);
                            hasPromptedThisLaunch = false;
                            isOutdated = true;
                        } catch (Exception e) {
                            logDebug("Failed to parse GitHub releases.", e);
                        }
                    }
                }
            );
    }

    static JsonObject findLatestCompatibleVersion(JsonArray releases) {
        JsonObject latest = null;
        for (JsonElement entry : releases) {
            if (!entry.isJsonObject()) continue;
            JsonObject release = entry.getAsJsonObject();
            if ("true".equals(getString(release, "draft")) || "true".equals(getString(release, "prerelease"))) continue;
            String tag = getString(release, "tag_name");
            String version = tag.startsWith("v") ? tag.substring(1) : tag;
            if (parseNumericVersion(version) == null || !release.has("assets") || !release.get("assets").isJsonArray()) continue;
            String jar = "Stattings-" + TARGET_GAME_VERSION + "-" + TARGET_LOADER + "-" + version + ".jar";
            boolean hasJar = false;
            for (JsonElement asset : release.getAsJsonArray("assets")) {
                if (asset.isJsonObject() && jar.equals(getString(asset.getAsJsonObject(), "name"))) {
                    hasJar = true;
                    break;
                }
            }
            if (hasJar && (latest == null || isRemoteVersionNewer(getString(latest, "tag_name").replaceFirst("^v", ""), version))) latest = release;
        }
        return latest;
    }

    private static String getDownloadUrl(JsonObject release) {
        String tag = getString(release, "tag_name");
        return tag.isEmpty() ? RELEASES_PAGE : RELEASES_PAGE + "/tag/" + tag;
    }

    private static String getString(JsonObject object, String key) {
        if (object == null || key == null || !object.has(key)) {
            return "";
        }
        JsonElement element = object.get(key);
        if (element == null || element.isJsonNull()) {
            return "";
        }
        try {
            return element.getAsString();
        } catch (Exception ignored) {
            return "";
        }
    }

    static boolean isRemoteVersionNewer(
        String currentVersion,
        String remoteVersion
    ) {
        if (currentVersion == null || remoteVersion == null) {
            return false;
        }

        String current = currentVersion.trim();
        String remote = remoteVersion.trim();

        if (current.isEmpty() || remote.isEmpty() || current.equals(remote)) {
            return false;
        }

        int[] currentParts = parseNumericVersion(current);
        int[] remoteParts = parseNumericVersion(remote);
        if (currentParts == null || remoteParts == null) {
            return true;
        }

        int maxLength = Math.max(currentParts.length, remoteParts.length);
        for (int i = 0; i < maxLength; i++) {
            int currentPart = i < currentParts.length ? currentParts[i] : 0;
            int remotePart = i < remoteParts.length ? remoteParts[i] : 0;

            if (remotePart > currentPart) {
                return true;
            }
            if (remotePart < currentPart) {
                return false;
            }
        }

        return false;
    }

    private static int[] parseNumericVersion(String version) {
        if (version == null || !version.matches("\\d+(\\.\\d+)*")) {
            return null;
        }

        String[] tokens = version.split("\\.");
        int[] parts = new int[tokens.length];
        for (int i = 0; i < tokens.length; i++) {
            try {
                parts[i] = Integer.parseInt(tokens[i]);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return parts;
    }

    //? if ornithe {
    @Subscribe
    public void onClientTick(TickEvent.End event) {
    //?} else {
    /*@SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
    *///?}
        if (!Mellow.isEnabled() || !Mellow.config.autoUpdateCheck) return;
        if (!isOutdated || hasPromptedThisLaunch) {
            return;
        }

        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.thePlayer == null) {
            return;
        }

        hasPromptedThisLaunch = true;

        ChatUtils.sendMessage(
            "§7A new version of §dStattings§7 is available: §c" +
            Mellow.VERSION +
            " §7-> §a" +
            latestVersion
        );

        IChatComponent downloadMessage = new ChatComponentText(
            "§7Click §b§nhere§r§7 to open the download page."
        );
        downloadMessage
            .getChatStyle()
            .setChatClickEvent(
                new ClickEvent(ClickEvent.Action.OPEN_URL, downloadUrl)
            );
        ChatUtils.sendMessage(downloadMessage);

        String changelogPreview = formatChangelogPreview(changelog);
        if (!changelogPreview.isEmpty()) {
            ChatUtils.sendMessage("§aChangelog: §7" + changelogPreview);
        }
    }

    private static String formatChangelogPreview(String rawChangelog) {
        if (rawChangelog == null) {
            return "";
        }

        String normalized = rawChangelog
            .replace("\r", "")
            .replace("\n", " ")
            .trim();

        if (normalized.isEmpty()) {
            return "";
        }
        if (normalized.length() <= CHANGELOG_PREVIEW_MAX) {
            return normalized;
        }
        return normalized.substring(0, CHANGELOG_PREVIEW_MAX - 3) + "...";
    }

    private static void logDebug(String message, Exception exception) {
        if (exception == null) {
            System.out.println("[Mellow] " + message);
            return;
        }

        String detail = exception.getMessage();
        if (detail == null || detail.trim().isEmpty()) {
            detail = exception.getClass().getSimpleName();
        }
        System.out.println("[Mellow] " + message + " " + detail);
    }
}
