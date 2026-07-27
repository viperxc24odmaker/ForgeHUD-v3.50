package com.makeforge.forgehud;

import net.minecraft.client.gui.GuiGraphics;

/**
 * The "soft" ForgeHUD look: warm neutrals, rounded corners, pill toggles.
 * Still fill() rectangles only - rounded shapes are drawn as one horizontal span per row,
 * so a rounded box costs about as many draw calls as it is tall.
 */
public class ForgeTheme {

	public static final int[] ACCENTS = {
			0xFFE8A87C, // peach
			0xFFA8C09A, // sage
			0xFF8FB8D9, // sky
			0xFFD99AA0, // rose
			0xFFE8C87C, // amber
			0xFFB7A5D9, // lilac
			0xFF8FC7B8, // seafoam
			0xFFD9A88F  // clay
	};

	public static final String[] ACCENT_NAMES = {
			"Peach", "Sage", "Sky", "Rose", "Amber", "Lilac", "Seafoam", "Clay"
	};

	public static final int BACKDROP = 0xE6120F0E;
	public static final int PANEL = 0xFA1C1A19;
	public static final int PANEL_EDGE = 0xFF332F2C;
	public static final int CARD = 0xFF252220;
	public static final int CARD_HOVER = 0xFF2F2B28;
	public static final int TEXT = 0xFFF2EDE7;
	public static final int TEXT_SOFT = 0xFFB8AFA6;
	public static final int TEXT_DIM = 0xFF9A9088;
	public static final int OFF = 0xFF6B635C;
	public static final int TRACK = 0xFF3A3532;
	public static final int DANGER = 0xFFD98A8A;

	// ------------------------------------------------------------------ accent

	public static int accent() {
		if (HudConfig.get().rainbowAccent) {
			float hue = (System.currentTimeMillis() % 9000L) / 9000.0F;
			return hsv(hue, 0.42F, 0.93F);
		}
		int index = HudConfig.get().accentIndex;
		if (index < 0 || index >= ACCENTS.length) index = 0;
		return ACCENTS[index];
	}

	public static String accentName() {
		if (HudConfig.get().rainbowAccent) return "Rainbow";
		int index = HudConfig.get().accentIndex;
		if (index < 0 || index >= ACCENT_NAMES.length) index = 0;
		return ACCENT_NAMES[index];
	}

	public static void cycleAccent() {
		HudConfig config = HudConfig.get();
		if (config.rainbowAccent) {
			config.rainbowAccent = false;
			config.accentIndex = 0;
			return;
		}
		config.accentIndex++;
		if (config.accentIndex >= ACCENTS.length) {
			config.accentIndex = 0;
			config.rainbowAccent = true;
		}
	}

	public static int groupColor(HudGroup group) {
		return switch (group) {
			case WORLD -> 0xFFA8C09A;
			case PLAYER -> 0xFF8FB8D9;
			case COMBAT -> 0xFFE8A87C;
			case SYSTEM -> 0xFFB7A5D9;
			case SOCIAL -> 0xFFE8C87C;
			case WAYPOINT -> 0xFF8FC7B8;
		};
	}

	public static int hsv(float hue, float saturation, float value) {
		float h = (hue % 1.0F) * 6.0F;
		int sector = (int) h;
		float f = h - sector;
		float p = value * (1.0F - saturation);
		float q = value * (1.0F - saturation * f);
		float t = value * (1.0F - saturation * (1.0F - f));

		float r;
		float g;
		float b;
		switch (sector % 6) {
			case 0 -> { r = value; g = t; b = p; }
			case 1 -> { r = q; g = value; b = p; }
			case 2 -> { r = p; g = value; b = t; }
			case 3 -> { r = p; g = q; b = value; }
			case 4 -> { r = t; g = p; b = value; }
			default -> { r = value; g = p; b = q; }
		}
		return 0xFF000000 | (Math.round(r * 255) << 16) | (Math.round(g * 255) << 8) | Math.round(b * 255);
	}

	// ------------------------------------------------------------------ colour maths

	public static int withAlpha(int color, int alpha) {
		return (color & 0x00FFFFFF) | ((alpha & 0xFF) << 24);
	}

	public static int lerpColor(int from, int to, float t) {
		t = Math.max(0.0F, Math.min(1.0F, t));
		int a = lerp((from >> 24) & 0xFF, (to >> 24) & 0xFF, t);
		int r = lerp((from >> 16) & 0xFF, (to >> 16) & 0xFF, t);
		int g = lerp((from >> 8) & 0xFF, (to >> 8) & 0xFF, t);
		int b = lerp(from & 0xFF, to & 0xFF, t);
		return (a << 24) | (r << 16) | (g << 8) | b;
	}

	private static int lerp(int from, int to, float t) {
		return from + Math.round((to - from) * t);
	}

	public static float ease(float t) {
		t = Math.max(0.0F, Math.min(1.0F, t));
		return 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
	}

	// ------------------------------------------------------------------ shapes

	/** Horizontal inset of a rounded corner for a given row. */
	private static int inset(int row, int height, int radius) {
		int distance = -1;
		if (row < radius) {
			distance = radius - row - 1;
		} else if (row >= height - radius) {
			distance = row - (height - radius);
		}
		if (distance < 0) return 0;
		double reach = Math.sqrt((double) radius * radius - (double) distance * distance);
		return radius - (int) Math.round(reach);
	}

	/** Rounded rectangle: one fill per row, so cost scales with height, not area. */
	public static void roundRect(GuiGraphics graphics, int x, int y, int width, int height,
	                             int radius, int color) {
		if (width <= 0 || height <= 0) return;
		radius = Math.max(0, Math.min(radius, Math.min(width, height) / 2));
		for (int row = 0; row < height; row++) {
			int inset = inset(row, height, radius);
			graphics.fill(x + inset, y + row, x + width - inset, y + row + 1, color);
		}
	}

	/** Rounded rectangle with a soft vertical gradient. */
	public static void roundRectGradient(GuiGraphics graphics, int x, int y, int width, int height,
	                                     int radius, int top, int bottom) {
		if (width <= 0 || height <= 0) return;
		radius = Math.max(0, Math.min(radius, Math.min(width, height) / 2));
		for (int row = 0; row < height; row++) {
			int inset = inset(row, height, radius);
			graphics.fill(x + inset, y + row, x + width - inset, y + row + 1,
					lerpColor(top, bottom, row / (float) height));
		}
	}

	public static void roundOutline(GuiGraphics graphics, int x, int y, int width, int height,
	                                int radius, int color) {
		if (width <= 0 || height <= 0) return;
		radius = Math.max(0, Math.min(radius, Math.min(width, height) / 2));
		for (int row = 0; row < height; row++) {
			int inset = inset(row, height, radius);
			int previous = row == 0 ? width : inset(row - 1, height, radius);
			int next = row == height - 1 ? width : inset(row + 1, height, radius);
			if (row == 0 || row == height - 1 || inset != previous || inset != next) {
				graphics.fill(x + inset, y + row, x + width - inset, y + row + 1, color);
			} else {
				graphics.fill(x + inset, y + row, x + inset + 1, y + row + 1, color);
				graphics.fill(x + width - inset - 1, y + row, x + width - inset, y + row + 1, color);
			}
		}
	}

	/** Horizontal gradient, one column per pixel. Used by the day cycle bar. */
	public static void gradientH(GuiGraphics graphics, int x, int y, int width, int height,
	                             int left, int right) {
		if (width <= 0 || height <= 0) return;
		for (int i = 0; i < width; i++) {
			graphics.fill(x + i, y, x + i + 1, y + height, lerpColor(left, right, i / (float) width));
		}
	}

	public static void gradientV(GuiGraphics graphics, int x, int y, int width, int height,
	                             int top, int bottom) {
		if (width <= 0 || height <= 0) return;
		for (int i = 0; i < height; i++) {
			graphics.fill(x, y + i, x + width, y + i + 1, lerpColor(top, bottom, i / (float) height));
		}
	}

	public static void circle(GuiGraphics graphics, int x, int y, int diameter, int color) {
		roundRect(graphics, x, y, diameter, diameter, diameter / 2, color);
	}

	/** Soft glow: concentric rounded outlines fading outwards. */
	public static void glow(GuiGraphics graphics, int x, int y, int width, int height,
	                        int radius, int color, int rings) {
		if (!HudConfig.get().uiGlow) return;
		for (int i = 1; i <= rings; i++) {
			int alpha = Math.max(0, 34 - i * (30 / Math.max(1, rings)));
			roundOutline(graphics, x - i, y - i, width + i * 2, height + i * 2,
					radius + i, withAlpha(color, alpha));
		}
	}

	/** Pill toggle with a round sliding knob. */
	public static void toggle(GuiGraphics graphics, int x, int y, boolean on, float animation) {
		int width = 22;
		int height = 12;
		int track = lerpColor(TRACK, on ? accent() : TRACK, animation);
		roundRect(graphics, x, y, width, height, height / 2, track);

		int knob = 8;
		int travel = Math.round((width - knob - 4) * animation);
		circle(graphics, x + 2 + travel, y + 2, knob, on ? PANEL : OFF);
	}

	/** Panel behind HUD modules: 0 off, 1 subtle, 2 solid, 3 deep. */
	public static int hudPanelColor() {
		return switch (HudConfig.get().panelStyle) {
			case 1 -> 0x33120F0E;
			case 2 -> 0x99181514;
			case 3 -> 0xCC1C1A19;
			default -> 0;
		};
	}

	public static int hudPanelRadius() {
		return HudConfig.get().panelStyle == 0 ? 0 : 4;
	}
}
