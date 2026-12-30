package io.github.ynooodle.mincraftserverai;

import com.mojang.brigadier.arguments.StringArgumentType;
import de.kherud.llama.InferenceParameters;
import de.kherud.llama.LlamaModel;
import de.kherud.llama.ModelParameters;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

@Mod(MincraftServerAI.MODID)
@EventBusSubscriber(modid = MincraftServerAI.MODID)
public class MincraftServerAI {
    public static final String MODID = "mincraftserverai";
    private static final Logger LOGGER = LoggerFactory.getLogger(MODID);

    private static LlamaModel model;
    private static final AtomicBoolean IS_GENERATING = new AtomicBoolean(false);
    private static final Path MODEL_PATH = Path.of("config", "mincraftserverai", "model.gguf");

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        CompletableFuture.runAsync(() -> {
            try {
                Files.createDirectories(MODEL_PATH.getParent());
                if (!Files.exists(MODEL_PATH)) {
                    LOGGER.warn("[MincraftServerAI] Model file missing at: {}", MODEL_PATH.toAbsolutePath());
                    return;
                }
                LOGGER.info("[MincraftServerAI] Loading Llama 3.2 3B GGUF model into RAM...");
                ModelParameters params = new ModelParameters()
                        .setModel(MODEL_PATH.toString())
                        .setThreads(2)
                        .setCtxSize(1024);
                model = new LlamaModel(params);
                LOGGER.info("[MincraftServerAI] Language model loaded successfully.");
            } catch (Exception e) {
                LOGGER.error("[MincraftServerAI] Failed to load language model: ", e);
            }
        });
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        if (model != null) {
            model.close();
            model = null;
        }
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
            Commands.literal("ai")
                .then(Commands.argument("message", StringArgumentType.greedyString())
                    .executes(ctx -> {
                        String promptText = StringArgumentType.getString(ctx, "message");
                        MinecraftServer server = ctx.getSource().getServer();
                        ServerPlayer player = ctx.getSource().getPlayer();
                        String senderName = getSenderName(player);

                        if (model == null) {
                            ctx.getSource().sendFailure(Component.literal("§c[AI] Model not loaded or missing at config/mincraftserverai/model.gguf"));
                            return 0;
                        }
                        if (!IS_GENERATING.compareAndSet(false, true)) {
                            ctx.getSource().sendFailure(Component.literal("§e[AI] Still processing another message, please wait a moment..."));
                            return 0;
                        }

                        ctx.getSource().sendSuccess(() -> Component.literal("§7<" + senderName + " -> AI> " + promptText), true);

                        CompletableFuture.runAsync(() -> {
                            try {
                                String formattedPrompt = "<|begin_of_text|><|start_header_id|>system<|end_header_id|>\n\n"
                                        + "Du bist ein lockerer, freundlicher Gesprächspartner auf einem Minecraft-Server. "
                                        + "Unterhalte dich ganz normal auf Deutsch über Alltagsthemen, Wissen, Witze und Smalltalk. "
                                        + "Antworte kurz, natürlich und verständlich in 1 bis 4 Sätzen.<|eot_id|>"
                                        + "<|start_header_id|>user<|end_header_id|>\n\n"
                                        + senderName + ": " + promptText + "<|eot_id|>"
                                        + "<|start_header_id|>assistant<|end_header_id|>\n\n";

                                InferenceParameters inferParams = new InferenceParameters(formattedPrompt)
                                        .setTemperature(0.7f)
                                        .setNPredict(180)
                                        .setStopStrings("<|eot_id|>", "<|end_of_text|>");

                                String response = model.complete(inferParams).trim();

                                server.execute(() -> {
                                    server.getPlayerList().broadcastSystemMessage(
                                            Component.literal("§b[AI] §f" + response), false
                                    );
                                });
                            } catch (Exception e) {
                                LOGGER.error("[MincraftServerAI] Inference error: ", e);
                            } finally {
                                IS_GENERATING.set(false);
                            }
                        });
                        return 1;
                    })
                )
        );
    }

    private static String getSenderName(ServerPlayer player) {
        return (player != null) ? player.getName().getString() : "Console";
    }
}
