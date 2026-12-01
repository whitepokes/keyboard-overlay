package com.example.keyoverlay;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.util.Identifier;

import java.util.ArrayDeque;

public class KeyOverlayClient implements ClientModInitializer {
	private static final int KEY = 22;      // key box size
	private static final int GAP = 2;
	private static final int X = 6;         // top-left of overlay
	private static final int Y = 6;

	private static final int BG_OFF = 0x90000000;
	private static final int BG_ON = 0xB0FFFFFF;
	private static final int TXT_OFF = 0xFFFFFFFF;
	private static final int TXT_ON = 0xFF000000;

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

		long now = System.currentTimeMillis();
		boolean left = mc.options.attackKey.isPressed();
		boolean right = mc.options.useKey.isPressed();
		if (left && !lastLeft) leftClicks.add(now);
		if (right && !lastRight) rightClicks.add(now);
		lastLeft = left;
		lastRight = right;
		prune(leftClicks, now);
		prune(rightClicks, now);

		int step = KEY + GAP;
		// WASD
		key(ctx, tr, X + step, Y, KEY, KEY, "W", mc.options.forwardKey);
		key(ctx, tr, X, Y + step, KEY, KEY, "A", mc.options.leftKey);
		key(ctx, tr, X + step, Y + step, KEY, KEY, "S", mc.options.backKey);
		key(ctx, tr, X + 2 * step, Y + step, KEY, KEY, "D", mc.options.rightKey);

		// Mouse buttons with CPS
		int my = Y + 2 * step;
		int mw = (KEY * 3 + GAP * 2 - GAP) / 2;
		box(ctx, tr, X, my, mw, KEY + 4, "LMB " + leftClicks.size(), left);
		box(ctx, tr, X + mw + GAP, my, mw, KEY + 4, "RMB " + rightClicks.size(), right);

		// Space and sprint/sneak
		int sy = my + KEY + 4 + GAP;
		int full = KEY * 3 + GAP * 2;
		key(ctx, tr, X, sy, full, 14, "SPACE", mc.options.jumpKey);
		key(ctx, tr, X, sy + 16, mw, 14, "SHIFT", mc.options.sneakKey);
		key(ctx, tr, X + mw + GAP, sy + 16, mw, 14, "SPRINT", mc.options.sprintKey);
	}

	private static void prune(ArrayDeque<Long> q, long now) {
		while (!q.isEmpty() && now - q.peekFirst() > 1000) q.pollFirst();
	}

	private static void key(DrawContext ctx, TextRenderer tr, int x, int y, int w, int h, String label, KeyBinding kb) {
		box(ctx, tr, x, y, w, h, label, kb.isPressed());
	}

	private static void box(DrawContext ctx, TextRenderer tr, int x, int y, int w, int h, String label, boolean on) {
		ctx.fill(x, y, x + w, y + h, on ? BG_ON : BG_OFF);
		int tx = x + (w - tr.getWidth(label)) / 2;
		int ty = y + (h - 8) / 2;
		ctx.drawText(tr, label, tx, ty, on ? TXT_ON : TXT_OFF, false);
	}
}
