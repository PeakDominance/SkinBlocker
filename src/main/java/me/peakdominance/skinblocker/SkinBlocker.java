package me.peakdominance.skinblocker;

import com.google.gson.*;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.api.ModInitializer;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.world.entity.player.Player;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class SkinBlocker implements ModInitializer {
    public static final String MOD_ID = "skinblocker";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final Path configFilePath = FabricLoader.getInstance().getGameDir().resolve("config/.skinblocker");
    public static final Gson gson = new Gson();
    public static List<String> blockedSkinTextures = new ArrayList<>();
    public static List<String> blockedSkinUuids = new ArrayList<>();
    public static List<String> blockedUsernames = new ArrayList<>();
    private static final List<KeyMapping> keyBindings = new ArrayList<>();

    @Override
    public void onInitialize() {
        try {
            System.out.println(configFilePath);
            System.out.println(configFilePath.getParent());
            if (!Files.exists(configFilePath)) {
                if (!Files.exists(configFilePath.getParent())) Files.createDirectories(configFilePath.getParent());
                Files.writeString(configFilePath, generateConfigObject(null, null, null).toString());
                LOGGER.info("Created config file: {}", configFilePath);
            } else loadConfig();
        } catch (IOException e) {
            LOGGER.info("Failed to create config file; an I/O error occurred or the parent directory does not exist");
            throw new Error(e);
        }

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registry) -> {
            LiteralArgumentBuilder<FabricClientCommandSource> mainCommand = ClientCommandManager.literal("sblock")
                    .then(ClientCommandManager.argument("targetUsername", StringArgumentType.string())
                            .suggests(new PlayerSuggestionProvider())
                            .executes((context) -> BlockCommand.execute(context, "texture"))
                            .then(ClientCommandManager.argument("type", StringArgumentType.string())
                                    .suggests(new BlockTypeSuggestionProvider())
                                    .executes((context) -> BlockCommand.execute(context, StringArgumentType.getString(context, "type")))));

            LiteralArgumentBuilder<FabricClientCommandSource> testCmd = ClientCommandManager.literal("stest").executes(TestCommand::execute);

            dispatcher.register(mainCommand);
            dispatcher.register(testCmd);
        });

        keyBindings.add(KeyBindingHelper.registerKeyBinding(new KeyMapping("skinblocker.block_texture", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_0, "Skin Blocker")));
        keyBindings.add(KeyBindingHelper.registerKeyBinding(new KeyMapping("skinblocker.block_uuid", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, "Skin Blocker")));
        keyBindings.add(KeyBindingHelper.registerKeyBinding(new KeyMapping("skinblocker.block_username", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, "Skin Blocker")));
        ClientTickEvents.START_CLIENT_TICK.register((minecraft) -> {
            for (KeyMapping keyBinding : keyBindings) {
                if (keyBinding.consumeClick() && minecraft.player != null && (minecraft.crosshairPickEntity instanceof Player) && (minecraft.getConnection() != null)) {
                    minecraft.player.connection.sendCommand(String.format("sblock %s %s", minecraft.crosshairPickEntity.getName().getString(), keyBinding.getName().split("_")[1]));
                }
            }
        });

        LOGGER.info("SkinBlocker loaded!");
    }

    public static JsonObject generateConfigObject(List<String> skinTextures, List<String> skinUuids, List<String> usernames) {
        JsonObject newObject = new JsonObject();
        newObject.add("skinTextures", skinTextures != null ?  gson.toJsonTree(skinTextures) : gson.toJsonTree(new ArrayList<>()));
        newObject.add("skinUuids", skinUuids != null ? gson.toJsonTree(skinUuids) : gson.toJsonTree(new ArrayList<>()));
        newObject.add("usernames", usernames != null ? gson.toJsonTree(usernames) : gson.toJsonTree(new ArrayList<>()));
        return newObject;
    }

    public static void loadConfig() {
        try {
            String configFileContent = Files.readString(configFilePath);
            JsonObject configObject = configFileContent.isBlank() ? generateConfigObject(null, null, null) : JsonParser.parseString(configFileContent).getAsJsonObject();
            JsonElement configTextures = configObject.get("skinTextures");
            JsonElement configUuids = configObject.get("skinUuids");
            JsonElement configUsernames = configObject.get("usernames");
            if (configTextures.isJsonArray()) {
                List<JsonElement> list = configTextures.getAsJsonArray().asList();
                list.removeIf((texture) -> !texture.isJsonPrimitive() || !texture.getAsJsonPrimitive().isString() || texture.getAsJsonPrimitive().getAsString().isBlank());
                blockedSkinTextures = list.stream().map(((texture) -> texture.getAsJsonPrimitive().getAsString())).collect(Collectors.toList());
            }
            if (configUuids.isJsonArray()) {
                List<JsonElement> list = configUuids.getAsJsonArray().asList();
                list.removeIf((uuid) -> !uuid.isJsonPrimitive() || !uuid.getAsJsonPrimitive().isString() || uuid.getAsJsonPrimitive().getAsString().isBlank());
                blockedSkinUuids = list.stream().map(((uuid) -> uuid.getAsJsonPrimitive().getAsString())).collect(Collectors.toList());
            }
            if (configUsernames.isJsonArray()) {
                List<JsonElement> list = configUsernames.getAsJsonArray().asList();
                list.removeIf((username) -> !username.isJsonPrimitive() || !username.getAsJsonPrimitive().isString() || username.getAsJsonPrimitive().getAsString().isBlank());
                blockedUsernames = list.stream().map(((username) -> username.getAsJsonPrimitive().getAsString())).collect(Collectors.toList());
            }
        } catch (IOException e) {
            LOGGER.error("Failed to load config; an I/O error occurred or the parent directory does not exist");
        } catch (IllegalStateException e) {
            LOGGER.error("Failed to load config; {}", e.getMessage());
        }
    }

    public static String hashBlockedNames(String text) {
        if (SkinBlocker.blockedUsernames.isEmpty()) return text;
        Pattern pattern = Pattern.compile(String.join("|", SkinBlocker.blockedUsernames), Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(text);
        StringBuilder builder = new StringBuilder();
        if (matcher.find()) {
            matcher.reset();
            while (matcher.find()) {
                matcher.appendReplacement(builder, String.valueOf(matcher.group().hashCode()));
            }
            matcher.appendTail(builder);
            return builder.toString();
        }
        return text;
    }
}