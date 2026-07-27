package com.makeforge.forgehud;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Base for the soft ForgeHUD interface.
 *
 * Every clickable area is a real (empty label) vanilla Button underneath, and ForgeHUD paints
 * its own rounded, animated row over the top after super.render(). Custom look, stable input.
 */
public abstract class ForgeScreenBase extends Screen {

	protected int hoverX = -1;
	protected int hoverY = -1;

	/** 0..1 open animation, drives the panel scale-in. */
	protected float openProgress = 0.0F;
	/** 0..1 content animation, restarted whenever the panel rebuilds. */
	protected float contentProgress = 0.0F;

	private final List<Zone> zones = new ArrayList<>();
	private long lastFrame = 0L;

	public enum ZoneKind {
		TAB, TOGGLE, ACTION, LABEL, CARD
	}

	protected static class Zone {
		public int x;
		public int y;
		public int width;
		public int height;
		public String label = "";
		public String value = null;
		public String sub = null;
		public HudModule icon = null;
		public ZoneKind kind = ZoneKind.ACTION;
		public boolean on = false;
		public boolean selected = false;
		public boolean danger = false;
		public int tint = 0;
		public int radius = 5;
		/** Stagger index so rows fade in one after another. */
		public int order = 0;

		public float animation = 0.0F;
		public float toggleAnimation = 0.0F;
	}

	protected ForgeScreenBase(String title) {
		super(Component.literal(title));
	}

	protected void clearZones() {
		this.zones.clear();
	}

	protected int zoneCount() {
		return this.zones.size();
	}

	protected Zone addLabel(int x, int y, int width, String label, int tint) {
		Zone zone = new Zone();
		zone.x = x;
		zone.y = y;
		zone.width = width;
		zone.height = 10;
		zone.label = label;
		zone.kind = ZoneKind.LABEL;
		zone.tint = tint;
		zone.order = this.zones.size();
		this.zones.add(zone);
		return zone;
	}

	protected Zone addCard(int x, int y, int width, int height, String label, String sub, int tint) {
		Zone zone = new Zone();
		zone.x = x;
		zone.y = y;
		zone.width = width;
		zone.height = height;
		zone.label = label;
		zone.sub = sub;
		zone.kind = ZoneKind.CARD;
		zone.tint = tint;
		zone.radius = 6;
		zone.order = this.zones.size();
		this.zones.add(zone);
		return zone;
	}

	/** Layout coordinates are multiplied by this to place the real (hidden) button. */
	protected float layoutScale() {
		return 1.0F;
	}

	protected Zone addZone(int x, int y, int width, int height, String label, Runnable action) {
		float scale = layoutScale();
		this.addRenderableWidget(Button.builder(Component.empty(), button -> action.run())
				.bounds(Math.round(x * scale), Math.round(y * scale),
						Math.round(width * scale), Math.round(height * scale)).build());

		Zone zone = new Zone();
		zone.x = x;
		zone.y = y;
		zone.width = width;
		zone.height = height;
		zone.label = label;
		zone.order = this.zones.size();
		this.zones.add(zone);
		return zone;
	}

	protected boolean isHovered(Zone zone) {
		return this.hoverX >= zone.x && this.hoverX <= zone.x + zone.width
				&& this.hoverY >= zone.y && this.hoverY <= zone.y + zone.height;
	}

	/** Advances the shared animation clocks. Call once per frame before drawing. */
	protected void tickAnimations() {
		long now = System.currentTimeMillis();
		float step = this.lastFrame == 0L ? 1.0F : Math.min(1.0F, (now - this.lastFrame) / 110.0F);
		this.lastFrame = now;

		if (!HudConfig.get().uiAnimations) {
			this.openProgress = 1.0F;
			this.contentProgress = 1.0F;
			return;
		}

		this.openProgress += (1.0F - this.openProgress) * step;
		this.contentProgress += (1.0F - this.contentProgress) * step * 0.8F;
	}

	private void advance(Zone zone, float step) {
		boolean hovered = isHovered(zone) && zone.kind != ZoneKind.CARD && zone.kind != ZoneKind.LABEL;
		float targetHover = (zone.selected || hovered) ? 1.0F : 0.0F;
		float targetToggle = zone.on ? 1.0F : 0.0F;

		if (!HudConfig.get().uiAnimations) {
			zone.animation = targetHover;
			zone.toggleAnimation = targetToggle;
			return;
		}

		zone.animation += (targetHover - zone.animation) * step;
		zone.toggleAnimation += (targetToggle - zone.toggleAnimation) * step;

		if (Math.abs(targetHover - zone.animation) < 0.01F) zone.animation = targetHover;
		if (Math.abs(targetToggle - zone.toggleAnimation) < 0.01F) zone.toggleAnimation = targetToggle;
	}

	protected void renderZones(GuiGraphics graphics) {
		long now = System.currentTimeMillis();
		float step = Math.min(1.0F, Math.max(0.05F, (now - this.lastFrame + 16L) / 110.0F));

		int accent = ForgeTheme.accent();

		for (Zone zone : this.zones) {
			advance(zone, step);

			// Staggered entrance: each row slides in slightly after the one above it.
			float stagger = Math.max(0.0F, Math.min(1.0F,
					this.contentProgress * 1.6F - zone.order * 0.035F));
			int slide = Math.round((1.0F - ForgeTheme.ease(stagger)) * 7.0F);
			if (stagger <= 0.0F) continue;

			int x = zone.x + slide;
			int y = zone.y;
			int highlight = zone.danger ? ForgeTheme.DANGER : (zone.tint != 0 ? zone.tint : accent);

			if (zone.kind == ZoneKind.LABEL) {
				graphics.drawString(this.font, zone.label, x, y + 1,
						zone.tint != 0 ? zone.tint : ForgeTheme.TEXT_DIM, false);
				if (zone.value != null) {
					graphics.drawString(this.font, zone.value,
							x + zone.width - this.font.width(zone.value), y + 1,
							ForgeTheme.TEXT_DIM, false);
				}
				continue;
			}

			if (zone.kind == ZoneKind.CARD) {
				ForgeTheme.roundRect(graphics, x, y, zone.width, zone.height, zone.radius, ForgeTheme.CARD);
				graphics.drawString(this.font, zone.label, x + 8, y + 5, ForgeTheme.TEXT, false);
				if (zone.sub != null) {
					graphics.drawString(this.font, zone.sub, x + 8, y + 16, ForgeTheme.TEXT_DIM, false);
				}
				ForgeTheme.roundRect(graphics, x + zone.width - 6, y + 5, 3, zone.height - 10, 1,
						ForgeTheme.withAlpha(highlight, 0xCC));
				continue;
			}

			// Selected tab is a filled pill; everything else is a quiet card that warms on hover.
			if (zone.kind == ZoneKind.TAB) {
				if (zone.animation > 0.01F) {
					int fill = ForgeTheme.lerpColor(ForgeTheme.CARD, highlight,
							zone.selected ? 1.0F : zone.animation * 0.35F);
					ForgeTheme.roundRect(graphics, x, y, zone.width, zone.height, zone.height / 2, fill);
					if (zone.selected) {
						ForgeTheme.glow(graphics, x, y, zone.width, zone.height,
								zone.height / 2, highlight, 2);
					}
				}
				int labelColor = zone.selected ? 0xFF221E1B
						: ForgeTheme.lerpColor(ForgeTheme.TEXT_SOFT, ForgeTheme.TEXT, zone.animation);
				graphics.drawString(this.font, zone.label, x + 9, y + (zone.height - 8) / 2, labelColor, false);
				continue;
			}

			int base = ForgeTheme.lerpColor(ForgeTheme.CARD, ForgeTheme.CARD_HOVER, zone.animation);
			ForgeTheme.roundRect(graphics, x, y, zone.width, zone.height, zone.radius, base);

			if (zone.animation > 0.01F) {
				ForgeTheme.roundOutline(graphics, x, y, zone.width, zone.height, zone.radius,
						ForgeTheme.withAlpha(highlight, Math.round(120 * zone.animation)));
			}

			int textX = x + 9;
			if (zone.icon != null) {
				int iconColor = zone.kind == ZoneKind.TOGGLE && !zone.on ? ForgeTheme.OFF : highlight;
				HudIcons.draw(graphics, zone.icon, x + 8, y + (zone.height - 8) / 2, iconColor);
				textX = x + 19;
			}

			int labelColor = zone.danger
					? ForgeTheme.DANGER
					: (zone.kind == ZoneKind.TOGGLE && !zone.on ? ForgeTheme.TEXT_SOFT : ForgeTheme.TEXT);

			int labelY = zone.sub != null ? y + 4 : y + (zone.height - 8) / 2;
			graphics.drawString(this.font, zone.label, textX, labelY, labelColor, false);

			if (zone.sub != null) {
				graphics.drawString(this.font, zone.sub, textX, y + 14, ForgeTheme.TEXT_DIM, false);
			}

			if (zone.kind == ZoneKind.TOGGLE) {
				ForgeTheme.toggle(graphics, x + zone.width - 30,
						y + (zone.height - 12) / 2, zone.on, zone.toggleAnimation);
			} else if (zone.value != null) {
				int valueX = x + zone.width - 9 - this.font.width(zone.value);
				graphics.drawString(this.font, zone.value, valueX,
						y + (zone.height - 8) / 2, highlight, false);
			}
		}
	}

	protected void rebuild() {
		this.clearWidgets();
		this.clearZones();
		this.contentProgress = 0.0F;
		this.init();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
