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

	public static boolean areBackgroundModsPresent() {
		return FabricLoader.getInstance().isModLoaded("eg-inventory-blur") ||
				FabricLoader.getInstance().isModLoaded("blur");
	}

	@Override
	public void onInitializeClient() {
		FlowConfig.load();

		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("flow", "closing_transition"), (graphics, deltaTracker) -> {
			float frameDuration = deltaTracker.getRealtimeDeltaTicks() / 25;

			if(FlowAPI.isInTransition() && FlowAPI.isClosing()) {
				RenderHelper.renderOutput(graphics, frameDuration);
			}
		});
	}
}
