package dev.imb11.flow;

import dev.imb11.flow.api.FlowAPI;
import dev.imb11.flow.config.FlowConfig;
import dev.imb11.flow.render.RenderHelper;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Flow implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("flow");

    // Loaded mods are immutable at runtime; holder gives thread-safe lazy init without per-frame map lookups.
    private static final class BackgroundModsHolder {
        private static final boolean PRESENT =
                FabricLoader.getInstance().isModLoaded("eg-inventory-blur")
                        || FabricLoader.getInstance().isModLoaded("blur");
    }

    public static boolean areBackgroundModsPresent() {
        return BackgroundModsHolder.PRESENT;
    }

    @Override
    public void onInitializeClient() {
        FlowConfig.load();

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("flow", "closing_transition"), (graphics, deltaTracker) -> {
            if (!FlowAPI.isInTransition() || !FlowAPI.isClosing()) {
                return;
            }

            float frameDuration = deltaTracker.getRealtimeDeltaTicks() / 25f;
            RenderHelper.renderOutput(graphics, frameDuration);
        });
    }
}
