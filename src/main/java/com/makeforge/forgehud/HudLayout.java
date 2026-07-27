package com.makeforge.forgehud;

import net.minecraft.util.Mth;

/**
 * Shared sizing + auto arrangement.
 *
 * Positions are stored as an ANCHOR POINT (0..1 of the screen), not as a top-left corner.
 * How a module aligns to that point depends on where the point is:
 *   left third   -> the block's left edge is pinned
 *   middle third -> the block is centred on the point
 *   right third  -> the block's RIGHT edge is pinned
 *
 * That is the fix for modules drifting: a right-side block whose text gets wider
 * (99 fps -> 100 fps) now grows leftwards instead of shoving itself across the screen.
 */
public class HudLayout {

	public static int[] size(HudModule module) {
		return switch (module) {
			case INFO -> new int[]{110, 40};
			case NETHER -> new int[]{80, 10};
			case NETWORK -> new int[]{70, 20};
			case SPEED -> new int[]{80, 20};
			case LIGHT -> new int[]{100, 20};
			case STATS -> new int[]{80, 30};
			case DURABILITY -> new int[]{70, 90};
			case EFFECTS -> new int[]{95, 40};
			case TARGET -> new int[]{80, 26};
			case CPS -> new int[]{70, 10};
			case KEYSTROKES -> new int[]{56, 46};
			case SESSION -> new int[]{80, 10};
			case DEATH -> new int[]{95, 20};
			case WAYPOINTS -> new int[]{100, 60};
			case COMPASS -> new int[]{180, 14};
			case FPS_GRAPH -> new int[]{80, 34};
			case MOTION -> new int[]{60, 14};
			case CHUNK -> new int[]{90, 20};
			case WEATHER -> new int[]{80, 20};
			case DAYCYCLE -> new int[]{110, 16};
			case VITALS -> new int[]{90, 20};
			case XP -> new int[]{90, 20};
			case HELD -> new int[]{110, 20};
			case STATE -> new int[]{90, 10};
			case CROSSHAIR -> new int[]{16, 16};
			case NETGRAPH -> new int[]{80, 34};
			case FRAMETIME -> new int[]{70, 10};
			case MEMORY -> new int[]{90, 20};
			case PLAYERS -> new int[]{90, 40};
			case SERVER -> new int[]{110, 20};
			case REACH -> new int[]{80, 10};
			case ATTACK -> new int[]{80, 16};
			case BOW -> new int[]{80, 16};
			case THREAT -> new int[]{100, 20};
			case FACING -> new int[]{90, 20};
			case GAMETIME -> new int[]{80, 10};
			case TOTALXP -> new int[]{90, 10};
			case SHIELD -> new int[]{80, 10};
			case UPTIME -> new int[]{90, 10};
			case SYSINFO -> new int[]{110, 20};
			case ARROW -> new int[]{40, 40};
		};
	}

	/** Left edge for a block of the given width, honouring the anchor alignment. */
	public static int resolveX(float fraction, int screenWidth, int contentWidth) {
		int point = Math.round(fraction * screenWidth);
		int left;
		if (fraction < 0.34F) {
			left = point;
		} else if (fraction > 0.66F) {
			left = point - contentWidth;
		} else {
			left = point - contentWidth / 2;
		}
		return Mth.clamp(left, 2, Math.max(2, screenWidth - contentWidth - 2));
	}

	public static int resolveY(float fraction, int screenHeight, int contentHeight) {
		int top = Math.round(fraction * screenHeight);
		return Mth.clamp(top, 2, Math.max(2, screenHeight - contentHeight - 2));
	}

	/** Snaps near-edge / near-centre drops so hand-placed modules line up cleanly. */
	public static float snap(float fraction) {
		if (fraction < 0.06F) return 0.0F;
		if (fraction > 0.94F) return 1.0F;
		if (fraction > 0.47F && fraction < 0.53F) return 0.5F;
		return Mth.clamp(fraction, 0.0F, 1.0F);
	}

	private static final HudModule[] LEFT_STACK = {
			HudModule.INFO, HudModule.NETHER, HudModule.CHUNK, HudModule.NETWORK, HudModule.SPEED,
			HudModule.LIGHT, HudModule.WEATHER, HudModule.STATS, HudModule.DURABILITY
	};

	private static final HudModule[] RIGHT_STACK = {
			HudModule.EFFECTS, HudModule.SERVER, HudModule.PLAYERS, HudModule.WAYPOINTS,
			HudModule.DEATH, HudModule.MEMORY, HudModule.FRAMETIME, HudModule.SESSION,
			HudModule.FPS_GRAPH, HudModule.NETGRAPH
	};

	private static final HudModule[] BOTTOM_LEFT = {
			HudModule.KEYSTROKES, HudModule.CPS
	};

	/**
	 * Lays every enabled module out in tidy non-overlapping stacks for the current screen size.
	 */
	/**
	 * Pulls every module fully back on screen and shrinks anything too large to fit.
	 * Runs on world join and from the Layout tab.
	 */
	public static void fitToScreen(int screenWidth, int screenHeight) {
		HudConfig config = HudConfig.get();
		float global = Mth.clamp(config.hudScale, 0.5F, 2.0F);

		for (HudModule module : HudModule.values()) {
			HudConfig.ModuleData data = config.module(module);
			int[] size = size(module);

			float scale = Mth.clamp(data.scale, 0.5F, 2.5F) * global;
			int width = Math.round(size[0] * scale);
			int height = Math.round(size[1] * scale);

			// Too big to ever fit? shrink it until it does.
			while (scale > 0.5F && (width > screenWidth - 4 || height > screenHeight - 4)) {
				scale -= 0.1F;
				data.scale = Math.max(0.5F, data.scale - 0.1F);
				width = Math.round(size[0] * scale);
				height = Math.round(size[1] * scale);
			}

			data.x = Mth.clamp(data.x, 0.0F, 1.0F);
			data.y = Mth.clamp(data.y, 0.0F, 1.0F);

			// Keep the whole block inside the bottom edge.
			float maxY = Math.max(0.0F, (screenHeight - height - 2) / (float) Math.max(1, screenHeight));
			if (data.y > maxY) data.y = maxY;
		}

		HudConfig.save();
	}

	public static void autoArrange(int screenWidth, int screenHeight) {
		HudConfig config = HudConfig.get();
		float gap = 6.0F / Math.max(1, screenHeight);

		float y = 0.02F;
		for (HudModule module : LEFT_STACK) {
			HudConfig.ModuleData data = config.module(module);
			if (!data.enabled) continue;
			data.x = 0.0F;
			data.y = Mth.clamp(y, 0.0F, 0.92F);
			y += (size(module)[1] / (float) Math.max(1, screenHeight)) + gap;
		}

		y = 0.02F;
		for (HudModule module : RIGHT_STACK) {
			HudConfig.ModuleData data = config.module(module);
			if (!data.enabled) continue;
			data.x = 1.0F;
			data.y = Mth.clamp(y, 0.0F, 0.92F);
			y += (size(module)[1] / (float) Math.max(1, screenHeight)) + gap;
		}

		// Bottom left, stacked upwards from just above the hotbar area.
		float bottom = 0.86F;
		for (int i = BOTTOM_LEFT.length - 1; i >= 0; i--) {
			HudModule module = BOTTOM_LEFT[i];
			HudConfig.ModuleData data = config.module(module);
			if (!data.enabled) continue;
			data.x = 0.0F;
			data.y = Mth.clamp(bottom, 0.0F, 0.96F);
			bottom -= (size(module)[1] / (float) Math.max(1, screenHeight)) + gap;
		}

		config.module(HudModule.COMPASS).x = 0.5F;
		config.module(HudModule.COMPASS).y = 0.02F;

		config.module(HudModule.DAYCYCLE).x = 0.5F;
		config.module(HudModule.DAYCYCLE).y = 0.10F;

		// Centre column above the hotbar.
		float centre = 0.62F;
		for (HudModule module : new HudModule[]{HudModule.STATE, HudModule.HELD, HudModule.VITALS, HudModule.XP}) {
			HudConfig.ModuleData data = config.module(module);
			if (!data.enabled) continue;
			data.x = 0.5F;
			data.y = Mth.clamp(centre, 0.0F, 0.92F);
			centre += (size(module)[1] / (float) Math.max(1, screenHeight)) + gap;
		}

		config.module(HudModule.TARGET).x = 0.5F;
		config.module(HudModule.TARGET).y = 0.56F;

		fitToScreen(screenWidth, screenHeight);
	}
}
