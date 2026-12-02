package com.example.keyoverlay;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;

public class KeyOverlayClient implements ClientModInitializer {
	private static final int X = 6;   // overlay top-left
	private static final int Y = 6;
	private static final int K = 18;  // key size
	private static final int S = 20;  // key step (size + gap)

	private static final int BG_OFF = 0x90000000;
	private static final int BG_ON = 0xC0FFFFFF;
	private static final int TXT_OFF = 0xFFFFFFFF;
	private static final int TXT_ON = 0xFF000000;

	private record Key(String label, int code, int x, int y, int w) {}

	private static final Key[] KEYS = {
		// numbers
		new Key("1", GLFW.GLFW_KEY_1, 0, 0, K),
		new Key("2", GLFW.GLFW_KEY_2, S, 0, K),
		new Key("3", GLFW.GLFW_KEY_3, S * 2, 0, K),
		new Key("4", GLFW.GLFW_KEY_4, S * 3, 0, K),
		new Key("5", GLFW.GLFW_KEY_5, S * 4, 0, K),
		// Q row
		new Key("Q", GLFW.GLFW_KEY_Q, 8, S, K),
		new Key("W", GLFW.GLFW_KEY_W, 8 + S, S, K),
		new Key("E", GLFW.GLFW_KEY_E, 8 + S * 2, S, K),
		new Key("R", GLFW.GLFW_KEY_R, 8 + S * 3, S, K),
		new Key("T", GLFW.GLFW_KEY_T, 8 + S * 4, S, K),
		// A row
		new Key("A", GLFW.GLFW_KEY_A, 12, S * 2, K),
		new Key("S", GLFW.GLFW_KEY_S, 12 + S, S * 2, K),
		new Key("D", GLFW.GLFW_KEY_D, 12 + S * 2, S * 2, K),
		new Key("F", GLFW.GLFW_KEY_F, 12 + S * 3, S * 2, K),
		new Key("G", GLFW.GLFW_KEY_G, 12 + S * 4, S * 2, K),
		// Shift row
		new Key("SHIFT", GLFW.GLFW_KEY_LEFT_SHIFT, 0, S * 3, 38),
		new Key("Z", GLFW.GLFW_KEY_Z, 40, S * 3, K),
		new Key("X", GLFW.GLFW_KEY_X, 40 + S, S * 3, K),
		new Key("C", GLFW.GLFW_KEY_C, 40 + S * 2, S * 3, K),
		// bottom row
		new Key("CTRL", GLFW.GLFW_KEY_LEFT_CONTROL, 0, S * 4, 28),
		new Key("ALT", GLFW.GLFW_KEY_LEFT_ALT, 30, S * 4, 22),
		new Key("SPACE", GLFW.GLFW_KEY_SPACE, 54, S * 4, 46),
	};

	private final ArrayDeque<Long> leftClicks = new ArrayDeque<>();
	private final ArrayDeque<Long> rightClicks = new ArrayDeque<>();
	private boolean lastLeft, lastRight;

	@Override
	public void onInitializeClient() {
		HudElementRegistry.attachElementAfter(
			VanillaHudElements.MISC_OVERLAYS,
			Identifier.of("keyoverlay", "overlay"),
			(context, tickCounter) -> render(context)
		);
	}

	private void render(DrawContext ctx) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.options == null || mc.options.hudHidden) return;
		TextRenderer tr = mc.textRenderer;
		long win = mc.getWindow().getHandle();

		// Keyboard
		for (Key k : KEYS) {
			boolean on = GLFW.glfwGetKey(win, k.code()) == GLFW.GLFW_PRESS;
			box(ctx, tr, X + k.x(), Y + k.y(), k.w(), K, k.label(), on);
		}

		// Mouse
		long now = System.currentTimeMillis();
		boolean left = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
		boolean right = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
		boolean mid = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_MIDDLE) == GLFW.GLFW_PRESS;
		if (left && !lastLeft) leftClicks.add(now);
		if (right && !lastRight) rightClicks.add(now);
		lastLeft = left;
		lastRight = right;
		prune(leftClicks, now);
		prune(rightClicks, now);

		int mx = X + 100 + 14;
		int my = Y;
		// body
		ctx.fill(mx, my + 28, mx + 40, my + 66, BG_OFF);
		// buttons (with CPS)
		box(ctx, tr, mx, my, 19, 26, String.valueOf(leftClicks.size()), left);
		box(ctx, tr, mx + 21, my, 19, 26, String.valueOf(rightClicks.size()), right);
		// scroll wheel / middle button
		ctx.fill(mx + 17, my + 6, mx + 23, my + 18, mid ? BG_ON : 0xFF555555);
		// labels
		String cps = "CPS";
		ctx.drawText(tr, cps, mx + (40 - tr.getWidth(cps)) / 2, my + 42, TXT_OFF, false);
	}

	private static void prune(ArrayDeque<Long> q, long now) {
		while (!q.isEmpty() && now - q.peekFirst() > 1000) q.pollFirst();
	}

	private static void box(DrawContext ctx, TextRenderer tr, int x, int y, int w, int h, String label, boolean on) {
		ctx.fill(x, y, x + w, y + h, on ? BG_ON : BG_OFF);
		int tx = x + (w - tr.getWidth(label)) / 2;
		int ty = y + (h - 8) / 2;
		ctx.drawText(tr, label, tx, ty, on ? TXT_ON : TXT_OFF, false);
	}
}
