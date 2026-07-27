package com.makeforge.forgehud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayDeque;
import java.util.Deque;

/** Custom drawn notifications, so ForgeHUD never has to borrow the vanilla toast look. */
public class ForgeToasts {

	private static final long LIFETIME = 2600L;
	private static final Deque<Toast> TOASTS = new ArrayDeque<>();

	private static class Toast {
		final String text;
		final long born;

		Toast(String text) {
			this.text = text;
			this.born = System.currentTimeMillis();
		}
	}

	public static void show(String text) {
		if (!HudConfig.get().toastsEnabled) return;
		if (TOASTS.size() > 4) TOASTS.pollFirst();
		TOASTS.addLast(new Toast(text));
	}

	public static void render(GuiGraphics graphics, Minecraft client, int screenWidth) {
		if (TOASTS.isEmpty()) return;

		long now = System.currentTimeMillis();
		while (!TOASTS.isEmpty() && now - TOASTS.peekFirst().born > LIFETIME) {
			TOASTS.pollFirst();
		}

		int y = 6;
		for (Toast toast : TOASTS) {
			long age = now - toast.born;
			int width = client.font.width(toast.text) + 26;
			int slide = age < 200L ? (int) ((200L - age) / 12L) : 0;
			int x = screenWidth - width - 6 + slide;

			ForgeTheme.roundRect(graphics, x, y, width, 18, 6, ForgeTheme.CARD);
			ForgeTheme.roundOutline(graphics, x, y, width, 18, 6,
					ForgeTheme.withAlpha(ForgeTheme.accent(), 0x66));
			ForgeTheme.circle(graphics, x + 6, y + 6, 6, ForgeTheme.accent());
			graphics.drawString(client.font, toast.text, x + 16, y + 5, ForgeTheme.TEXT, false);

			// Drain bar showing the remaining time.
			int drain = (int) ((width - 12) * (1.0F - (age / (float) LIFETIME)));
			ForgeTheme.roundRect(graphics, x + 6, y + 15, Math.max(1, drain), 2, 1,
					ForgeTheme.withAlpha(ForgeTheme.accent(), 0x99));

			y += 22;
		}
	}

	public static void clear() {
		TOASTS.clear();
	}
}
