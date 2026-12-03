package com.magicalmod.client;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.TargetDataLine;

import org.vosk.Model;
import org.vosk.Recognizer;

import com.google.gson.Gson;
import com.google.gson.JsonParser;
import com.magicalmod.magic.Spell;
import com.magicalmod.net.ModPayloads.CastSpellPayload;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Бесплатный голосовой ввод заклинаний на английском.
 *
 * <p>Использует офлайн-движок Vosk (Apache-2.0) и маленькую English-модель, которую игрок
 * скачивает один раз командой {@code /voice download}. Никаких ключей и платных API.
 * Клавиша V — push-to-talk; колесо на ] и команды работают как раньше.
 */
public final class VoiceInput {
    private VoiceInput() {}

    private static final String MODEL_URL =
            "https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip";
    private static final List<String> GRAMMAR = Arrays.asList(
            "fireball", "fire", "frost", "ice", "heal", "healing",
            "lightning", "bolt", "poison", "water", "wind",
            "shield", "meteor", "pull", "[unk]");
    private static final Map<String, Spell> WORDS = new LinkedHashMap<>();
    private static final Gson GSON = new Gson();

    static {
        WORDS.put("fireball", Spell.FIREBALL);
        WORDS.put("fire", Spell.FIREBALL);
        WORDS.put("frost", Spell.FROST);
        WORDS.put("ice", Spell.FROST);
        WORDS.put("heal", Spell.HEAL);
        WORDS.put("healing", Spell.HEAL);
        WORDS.put("lightning", Spell.LIGHTNING);
        WORDS.put("bolt", Spell.LIGHTNING);
        WORDS.put("poison", Spell.POISON);
        WORDS.put("water", Spell.WATER);
        WORDS.put("wind", Spell.WIND);
        WORDS.put("shield", Spell.SHIELD);
        WORDS.put("meteor", Spell.METEOR);
        WORDS.put("pull", Spell.PULL);
    }

    private static volatile Minecraft client;
    private static volatile boolean enabled = true;
    private static volatile boolean voiceDown = false;
    private static volatile boolean recording = false;
    private static volatile boolean downloading = false;
    private static volatile TargetDataLine line;
    private static Model model;

    public static void init(Minecraft minecraft) {
        client = minecraft;
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registries) ->
                dispatcher.register(ClientCommandManager.literal("voice")
                        .then(ClientCommandManager.literal("status").executes(ctx -> {
                            Path path = findModel(ctx.getSource().getClient());
                            String state = !enabled ? "выключен"
                                    : downloading ? "скачивается модель"
                                    : path != null ? "готов (" + path.getFileName() + ")"
                                    : "модель не установлена";
                            feedback(ctx.getSource(),"Голосовое управление: " + state
                                    + ". Слова: fireball, frost/ice, heal, lightning, poison, water, wind, shield, meteor, pull.");
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("download").executes(ctx -> {
                            download(ctx.getSource().getClient());
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("on").executes(ctx -> {
                            enabled = true;
                            feedback(ctx.getSource(),"Голосовое управление включено.");
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("off").executes(ctx -> {
                            enabled = false;
                            stop();
                            feedback(ctx.getSource(),"Голосовое управление выключено.");
                            return 1;
                        }))));
    }

    /** Вызывается каждый клиентский тик: V работает как push-to-talk. */
    public static void tick(Minecraft minecraft) {
        client = minecraft;
        boolean down = ModKeys.VOICE.isDown();
        if (down && !voiceDown) {
            start();
        } else if (!down && voiceDown) {
            stop();
        }
        voiceDown = down;
    }

    private static void start() {
        if (!enabled) return;
        if (recording || downloading) return;
        Minecraft mc = client;
        if (mc == null || mc.player == null) return;

        Path path = findModel(mc);
        if (path == null) {
            overlay("Голос: нет модели. Введите /voice download");
            return;
        }
        try {
            if (model == null) {
                model = new Model(path.toString());
            }
            Recognizer recognizer = new Recognizer(model, 16000.0F);
            recognizer.setGrammar(GSON.toJson(GRAMMAR));

            recording = true;
            Thread worker = new Thread(() -> recognize(recognizer), "magicalmod-voice");
            worker.setDaemon(true);
            worker.start();
            overlay("Голос: слушаю...");
        } catch (Exception e) {
            overlay("Голос: ошибка запуска (" + e.getClass().getSimpleName() + ")");
        }
    }

    private static void stop() {
        if (!recording) return;
        recording = false;
        TargetDataLine active = line;
        if (active != null) {
            active.stop();
            active.close();
            line = null;
        }
    }

    private static void recognize(Recognizer recognizer) {
        AudioFormat format = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED,
                16000.0F, 16, 1, 2, 16000.0F, false);
        DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);
        try (Recognizer rec = recognizer) {
            TargetDataLine mic = (TargetDataLine) AudioSystem.getLine(info);
            mic.open(format);
            mic.start();
            line = mic;

            byte[] buffer = new byte[4096];
            while (recording) {
                int count = mic.read(buffer, 0, buffer.length);
                if (count > 0) {
                    rec.acceptWaveForm(buffer, count);
                }
            }
            mic.stop();
            mic.close();
            line = null;

            String json = rec.getFinalResult();
            String text = JsonParser.parseString(json).getAsJsonObject()
                    .get("text").getAsString().toLowerCase(Locale.ROOT);
            Spell spell = match(text);
            Minecraft mc = client;
            if (spell != null && mc != null) {
                mc.execute(() -> {
                    ClientPlayNetworking.send(new CastSpellPayload(spell.id()));
                    mc.gui.setOverlayMessage(Component.literal(
                            "Голос: " + spell.displayName()), false);
                });
            } else if (mc != null) {
                mc.execute(() -> overlay("Голос: не распознал (" + text.trim() + ")"));
            }
        } catch (Exception e) {
            Minecraft mc = client;
            if (mc != null) {
                mc.execute(() -> overlay("Голос: нет доступа к микрофону"));
            }
        }
    }

    private static Spell match(String text) {
        for (Map.Entry<String, Spell> entry : WORDS.entrySet()) {
            if (text.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return null;
    }

    private static void download(Minecraft mc) {
        if (downloading) {
            feedback(null, "Модель уже скачивается.");
            return;
        }
        downloading = true;
        feedback(null, "Скачиваю бесплатную модель Vosk (~41 МБ) — это один раз...");
        Thread thread = new Thread(() -> {
            Path dir = voiceDir(mc);
            Path zip = dir.resolve("model.zip");
            try {
                Files.createDirectories(dir);
                HttpClient http = HttpClient.newBuilder()
                        .followRedirects(HttpClient.Redirect.NORMAL).build();
                HttpRequest request = HttpRequest.newBuilder(URI.create(MODEL_URL)).GET().build();
                HttpResponse<Path> response = http.send(request, HttpResponse.BodyHandlers.ofFile(zip));
                if (response.statusCode() != 200) {
                    throw new IOException("HTTP " + response.statusCode());
                }
                if (Files.size(zip) < 30_000_000L) {
                    throw new IOException("Файл слишком маленький");
                }
                unzip(zip, dir);
                Files.deleteIfExists(zip);
                model = null;
                feedback(null, "Готово! Напишите /voice status и удерживайте V.");
            } catch (Exception e) {
                feedback(null, "Не удалось скачать модель: " + e.getMessage());
            } finally {
                downloading = false;
            }
        }, "magicalmod-voice-download");
        thread.setDaemon(true);
        thread.start();
    }

    private static void unzip(Path zip, Path target) throws IOException {
        try (InputStream in = Files.newInputStream(zip);
             ZipInputStream zin = new ZipInputStream(in)) {
            ZipEntry entry;
            while ((entry = zin.getNextEntry()) != null) {
                Path out = target.resolve(entry.getName()).normalize();
                if (!out.startsWith(target)) continue;
                if (entry.isDirectory()) {
                    Files.createDirectories(out);
                } else {
                    Files.createDirectories(out.getParent());
                    Files.copy(zin, out, StandardCopyOption.REPLACE_EXISTING);
                }
                zin.closeEntry();
            }
        }
    }

    private static Path voiceDir(Minecraft mc) {
        return mc.gameDirectory.toPath()
                .resolve("config").resolve("magicalmod").resolve("voice");
    }

    private static Path findModel(Minecraft mc) {
        Path dir = voiceDir(mc);
        if (!Files.isDirectory(dir)) return null;
        try (Stream<Path> stream = Files.list(dir)) {
            return stream.filter(Files::isDirectory)
                    .filter(p -> p.getFileName().toString().startsWith("vosk-model-"))
                    .filter(p -> Files.isDirectory(p.resolve("conf")))
                    .findFirst().orElse(null);
        } catch (IOException e) {
            return null;
        }
    }

    private static void feedback(FabricClientCommandSource source, String message) {
        Minecraft mc = client;
        if (source != null) {
            source.sendFeedback(Component.literal(message));
        } else if (mc != null) {
            mc.execute(() -> overlay(message));
        }
    }

    private static void overlay(String message) {
        Minecraft mc = client;
        if (mc != null) {
            mc.gui.setOverlayMessage(Component.literal(message), false);
        }
    }
}
