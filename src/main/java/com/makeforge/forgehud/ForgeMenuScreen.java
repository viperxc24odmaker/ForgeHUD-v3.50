package com.makeforge.forgehud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

import java.util.List;

public class ForgeMenuScreen extends ForgeScreenBase {

	private enum Tab {
		DASHBOARD("Dashboard", HudModule.INFO),
		MODULES("Modules", HudModule.KEYSTROKES),
		PRESETS("Presets", HudModule.STATS),
		LAYOUT("Layout", HudModule.COMPASS),
		SCALE("Size", HudModule.SPEED),
		WAYPOINTS("Waypoints", HudModule.WAYPOINTS),
		VISUALS("Visuals", HudModule.MOTION),
		ABOUT("About", HudModule.SERVER);

		final String title;
		final HudModule icon;

		Tab(String title, HudModule icon) {
			this.title = title;
			this.icon = icon;
		}
	}

	private static Tab activeTab = Tab.DASHBOARD;

	private int panelX;
	private int panelY;
	private int panelWidth;
	private int panelHeight;
	private int contentX;
	private int contentY;
	private int contentWidth;
	private int contentHeight;

	private int waypointPage = 0;

	public ForgeMenuScreen() {
		super("ForgeHUD");
	}

	@Override
	protected float layoutScale() {
		return Mth.clamp(HudConfig.get().uiScale, 0.6F, 1.6F);
	}

	@Override
	protected void init() {
		clearZones();

		// Lay the panel out in UI-scale space so it always fits, however small the window is.
		float uiScale = Mth.clamp(HudConfig.get().uiScale, 0.6F, 1.6F);
		int usableWidth = Math.round(this.width / uiScale);
		int usableHeight = Math.round(this.height / uiScale);

		this.panelWidth = Math.max(200, Math.min(usableWidth - 12, 380));
		this.panelHeight = Math.max(140, Math.min(usableHeight - 12, 214));
		this.panelX = (usableWidth - this.panelWidth) / 2;
		this.panelY = (usableHeight - this.panelHeight) / 2;

		int sidebarWidth = 76;
		this.contentX = this.panelX + sidebarWidth + 12;
		this.contentY = this.panelY + 38;
		this.contentWidth = this.panelWidth - sidebarWidth - 24;
		this.contentHeight = this.panelHeight - 50;

		int tabY = this.panelY + 38;
		for (Tab tab : Tab.values()) {
			Tab target = tab;
			Zone zone = addZone(this.panelX + 8, tabY, sidebarWidth - 12, 15, tab.title, () -> {
				activeTab = target;
				this.waypointPage = 0;
				this.rebuild();
			});
			zone.kind = ZoneKind.TAB;
			zone.icon = tab.icon;
			zone.selected = activeTab == tab;
			tabY += 17;
		}

		Zone close = addZone(this.panelX + 8, this.panelY + this.panelHeight - 23,
				sidebarWidth - 12, 15, "Close", this::onClose);
		close.danger = true;

		switch (activeTab) {
			case DASHBOARD -> buildDashboard();
			case MODULES -> buildModules();
			case PRESETS -> buildPresets();
			case LAYOUT -> buildLayout();
			case SCALE -> buildScale();
			case WAYPOINTS -> buildWaypoints();
			case VISUALS -> buildVisuals();
			case ABOUT -> {
			}
		}
	}

	// ------------------------------------------------------------------ dashboard

	private void buildDashboard() {
		Minecraft client = Minecraft.getInstance();
		int gap = 6;
		int cardWidth = (this.contentWidth - gap) / 2;
		int y = this.contentY;

		addCard(this.contentX, y, cardWidth, 27, String.valueOf(HudTrackers.fps()),
				"frames per second", ForgeTheme.groupColor(HudGroup.WORLD));
		addCard(this.contentX + cardWidth + gap, y, cardWidth, 27,
				HudTrackers.ping(client) + " ms", "ping to server",
				ForgeTheme.groupColor(HudGroup.PLAYER));
		y += 31;

		addCard(this.contentX, y, cardWidth, 27, HudPresets.enabledCount() + " of "
				+ HudModule.values().length, "modules switched on",
				ForgeTheme.groupColor(HudGroup.SYSTEM));
		addCard(this.contentX + cardWidth + gap, y, cardWidth, 27,
				String.valueOf(HudConfig.get().waypoints.size()), "spots saved here",
				ForgeTheme.groupColor(HudGroup.WAYPOINT));
		y += 35;

		addLabel(this.contentX, y, this.contentWidth, "Quick controls", ForgeTheme.accent());
		y += 15;

		int half = (this.contentWidth - gap) / 2;

		Zone[] master = new Zone[1];
		master[0] = addZone(this.contentX, y, half, 17, "Show my HUD", () -> {
			HudConfig.get().masterEnabled = !HudConfig.get().masterEnabled;
			master[0].on = HudConfig.get().masterEnabled;
			HudConfig.save();
		});
		master[0].kind = ZoneKind.TOGGLE;
		master[0].on = HudConfig.get().masterEnabled;

		Zone[] glow = new Zone[1];
		glow[0] = addZone(this.contentX + half + gap, y, half, 17, "UI glow", () -> {
			HudConfig.get().uiGlow = !HudConfig.get().uiGlow;
			glow[0].on = HudConfig.get().uiGlow;
			HudConfig.save();
		});
		glow[0].kind = ZoneKind.TOGGLE;
		glow[0].on = HudConfig.get().uiGlow;
		y += 20;

		Zone arrange = addZone(this.contentX, y, half, 17, "Auto arrange", () -> {
			HudLayout.autoArrange(this.width, this.height);
		});
		arrange.value = "run";

		Zone move = addZone(this.contentX + half + gap, y, half, 17, "Move modules", () -> {
			if (this.minecraft != null) this.minecraft.setScreen(new HudEditorScreen(this));
		});
		move.value = "open";
	}

	// ------------------------------------------------------------------ modules

	private void buildModules() {
		int columns = 3;
		int gap = 6;
		int columnWidth = (this.contentWidth - gap * (columns - 1)) / columns;

		int[] columnY = new int[columns];
		for (int i = 0; i < columns; i++) {
			columnY[i] = this.contentY;
		}

		int column = 0;
		int bottom = this.contentY + this.contentHeight;

		for (HudGroup group : HudGroup.values()) {
			int count = 0;
			int on = 0;
			for (HudModule module : HudModule.values()) {
				if (module.group != group) continue;
				count++;
				if (HudConfig.get().module(module).enabled) on++;
			}

			int needed = 14 + count * 18 + 8;
			if (columnY[column] + needed > bottom && column < columns - 1) {
				column++;
			}

			int x = this.contentX + column * (columnWidth + gap);
			int y = columnY[column];

			Zone header = addLabel(x, y, columnWidth, group.title, ForgeTheme.groupColor(group));
			header.value = on + "/" + count;
			y += 15;

			for (HudModule module : HudModule.values()) {
				if (module.group != group) continue;

				HudConfig.ModuleData data = HudConfig.get().module(module);
				Zone[] holder = new Zone[1];
				holder[0] = addZone(x, y, columnWidth, 16, module.label, () -> {
					data.enabled = !data.enabled;
					holder[0].on = data.enabled;
					HudConfig.save();
				});
				holder[0].kind = ZoneKind.TOGGLE;
				holder[0].icon = module;
				holder[0].on = data.enabled;
				holder[0].tint = ForgeTheme.groupColor(group);
				y += 18;
			}

			columnY[column] = y + 8;
		}
	}

	// ------------------------------------------------------------------ presets

	private void buildPresets() {
		int y = this.contentY;

		addLabel(this.contentX, y, this.contentWidth, "Pick a starting point", ForgeTheme.accent());
		y += 16;

		for (HudPresets.Preset preset : HudPresets.Preset.values()) {
			HudPresets.Preset target = preset;
			Zone zone = addZone(this.contentX, y, this.contentWidth, 24, preset.title, () -> {
				HudPresets.apply(target, this.width, this.height);
				this.rebuild();
			});
			zone.sub = preset.description;
			zone.value = "apply";
			y += 27;
		}
	}

	// ------------------------------------------------------------------ scale

	private static final float[] SCALE_STEPS = {0.75F, 0.9F, 1.0F, 1.25F, 1.5F, 1.75F, 2.0F, 2.5F};

	private static float nextScale(float current) {
		for (float step : SCALE_STEPS) {
			if (step > current + 0.001F) return step;
		}
		return SCALE_STEPS[0];
	}

	private void buildScale() {
		int columns = 3;
		int gap = 5;
		int columnWidth = (this.contentWidth - gap * (columns - 1)) / columns;
		int bottom = this.contentY + this.contentHeight - 20;

		int column = 0;
		int y = this.contentY;

		Zone global = addZone(this.contentX, y, this.contentWidth, 15, "Everything at once", () -> {
			HudConfig.get().hudScale = nextScale(HudConfig.get().hudScale);
			HudConfig.save();
			this.rebuild();
		});
		global.value = Math.round(HudConfig.get().hudScale * 100.0F) + "%";
		global.tint = ForgeTheme.accent();
		y += 19;

		int top = y;

		for (HudModule module : HudModule.values()) {
			HudConfig.ModuleData data = HudConfig.get().module(module);
			if (!data.enabled) continue;

			if (y + 15 > bottom && column < columns - 1) {
				column++;
				y = top;
			}

			int x = this.contentX + column * (columnWidth + gap);

			Zone[] holder = new Zone[1];
			holder[0] = addZone(x, y, columnWidth, 16, module.label, () -> {
				data.scale = nextScale(data.scale);
				holder[0].value = Math.round(data.scale * 100.0F) + "%";
				HudConfig.save();
			});
			holder[0].icon = module;
			holder[0].value = Math.round(data.scale * 100.0F) + "%";
			holder[0].tint = ForgeTheme.groupColor(module.group);
			y += 16;
		}

		Zone reset = addZone(this.contentX, this.contentY + this.contentHeight - 17,
				this.contentWidth, 16, "Back to normal size", () -> {
					HudConfig.get().hudScale = 1.0F;
					for (HudModule module : HudModule.values()) {
						HudConfig.get().module(module).scale = 1.0F;
					}
					HudConfig.save();
					ForgeToasts.show("Sizes reset");
					this.rebuild();
				});
		reset.danger = true;
	}

	// ------------------------------------------------------------------ layout

	private void buildLayout() {
		int width = this.contentWidth;
		int y = this.contentY;

		addLabel(this.contentX, y, width, "Where things sit", ForgeTheme.accent());
		y += 16;

		Zone arrange = addZone(this.contentX, y, width, 16, "Tidy everything up for me", () -> {
			HudLayout.autoArrange(this.width, this.height);
		});
		arrange.value = "run";
		y += 19;

		Zone move = addZone(this.contentX, y, width, 16, "Let me place them myself", () -> {
			if (this.minecraft != null) this.minecraft.setScreen(new HudEditorScreen(this));
		});
		move.value = "open";
		y += 19;

		Zone fit = addZone(this.contentX, y, width, 16, "Pull it all on screen", () -> {
			HudLayout.fitToScreen(this.width, this.height);
			ForgeToasts.show("Everything is on screen");
		});
		fit.value = "fix";
		y += 19;

		Zone reset = addZone(this.contentX, y, width, 16, "Put everything back", () -> {
			for (HudModule module : HudModule.values()) {
				HudConfig.ModuleData data = HudConfig.get().module(module);
				data.x = module.defaultX;
				data.y = module.defaultY;
			}
			HudConfig.save();
			ForgeToasts.show("Positions reset");
		});
		reset.danger = true;
		y += 25;

		addLabel(this.contentX, y, width, "How it behaves", ForgeTheme.accent());
		y += 16;

		Zone[] master = new Zone[1];
		master[0] = addZone(this.contentX, y, width, 16, "Show my HUD", () -> {
			HudConfig.get().masterEnabled = !HudConfig.get().masterEnabled;
			master[0].on = HudConfig.get().masterEnabled;
			HudConfig.save();
		});
		master[0].kind = ZoneKind.TOGGLE;
		master[0].on = HudConfig.get().masterEnabled;
		y += 19;

		Zone[] shadow = new Zone[1];
		shadow[0] = addZone(this.contentX, y, width, 16, "Shadow behind text", () -> {
			HudConfig.get().textShadow = !HudConfig.get().textShadow;
			shadow[0].on = HudConfig.get().textShadow;
			HudConfig.save();
		});
		shadow[0].kind = ZoneKind.TOGGLE;
		shadow[0].on = HudConfig.get().textShadow;
	}

	// ------------------------------------------------------------------ visuals

	private void buildVisuals() {
		int gap = 6;
		int half = (this.contentWidth - gap) / 2;
		int leftX = this.contentX;
		int rightX = this.contentX + half + gap;
		int y = this.contentY;

		addLabel(leftX, y, half, "Colour", ForgeTheme.accent());
		addLabel(rightX, y, half, "Feel", ForgeTheme.accent());
		y += 16;

		Zone accent = addZone(leftX, y, half, 16, "Colour", () -> {
			ForgeTheme.cycleAccent();
			HudConfig.save();
			this.rebuild();
		});
		accent.value = ForgeTheme.accentName();

		Zone[] glow = new Zone[1];
		glow[0] = addZone(rightX, y, half, 16, "Soft glow", () -> {
			HudConfig.get().uiGlow = !HudConfig.get().uiGlow;
			glow[0].on = HudConfig.get().uiGlow;
			HudConfig.save();
		});
		glow[0].kind = ZoneKind.TOGGLE;
		glow[0].on = HudConfig.get().uiGlow;
		y += 19;

		Zone text = addZone(leftX, y, half, 16, "Text colour", () -> {
			HudColors.cycle();
			HudConfig.save();
			this.rebuild();
		});
		text.value = HudColors.currentName();

		Zone[] animations = new Zone[1];
		animations[0] = addZone(rightX, y, half, 16, "Movement", () -> {
			HudConfig.get().uiAnimations = !HudConfig.get().uiAnimations;
			animations[0].on = HudConfig.get().uiAnimations;
			HudConfig.save();
		});
		animations[0].kind = ZoneKind.TOGGLE;
		animations[0].on = HudConfig.get().uiAnimations;
		y += 19;

		Zone panels = addZone(leftX, y, half, 16, "Backdrops", () -> {
			HudConfig.get().panelStyle = (HudConfig.get().panelStyle + 1) % 4;
			HudConfig.save();
			this.rebuild();
		});
		panels.value = switch (HudConfig.get().panelStyle) {
			case 1 -> "subtle";
			case 2 -> "solid";
			case 3 -> "deep";
			default -> "off";
		};

		Zone[] toasts = new Zone[1];
		toasts[0] = addZone(rightX, y, half, 16, "Little pop-ups", () -> {
			HudConfig.get().toastsEnabled = !HudConfig.get().toastsEnabled;
			toasts[0].on = HudConfig.get().toastsEnabled;
			HudConfig.save();
			if (HudConfig.get().toastsEnabled) ForgeToasts.show("Notifications on");
		});
		toasts[0].kind = ZoneKind.TOGGLE;
		toasts[0].on = HudConfig.get().toastsEnabled;
		y += 25;

		addLabel(leftX, y, this.contentWidth, "Extras", ForgeTheme.accent());
		y += 16;

		Zone motion = addZone(leftX, y, half, 16, "Motion FX", () -> {
			HudConfig.get().motionIntensity = (HudConfig.get().motionIntensity + 1) % 4;
			HudConfig.save();
			this.rebuild();
		});
		motion.icon = HudModule.MOTION;
		motion.value = switch (HudConfig.get().motionIntensity) {
			case 1 -> "light";
			case 2 -> "medium";
			case 3 -> "heavy";
			default -> "off";
		};

		Zone menuSize = addZone(leftX, y + 19, half, 16, "Menu size", () -> {
			float next = Math.round((HudConfig.get().uiScale + 0.1F) * 100.0F) / 100.0F;
			if (next > 1.55F) next = 0.7F;
			HudConfig.get().uiScale = next;
			HudConfig.save();
			this.rebuild();
		});
		menuSize.value = Math.round(HudConfig.get().uiScale * 100.0F) + "%";

		Zone crosshair = addZone(rightX, y, half, 16, "Crosshair", () -> {
			HudConfig.get().crosshairStyle = (HudConfig.get().crosshairStyle + 1) % 4;
			HudConfig.save();
			this.rebuild();
		});
		crosshair.icon = HudModule.CROSSHAIR;
		crosshair.value = switch (HudConfig.get().crosshairStyle) {
			case 1 -> "dot";
			case 2 -> "circle";
			case 3 -> "corners";
			default -> "cross";
		};
	}

	// ------------------------------------------------------------------ waypoints

	private void buildWaypoints() {
		int width = this.contentWidth;
		int y = this.contentY;

		Zone add = addZone(this.contentX, y, width / 2 - 3, 18, "Save this spot", () -> {
			addWaypointHere();
			this.rebuild();
		});
		add.value = "B";
		add.icon = HudModule.WAYPOINTS;

		Zone[] all = new Zone[1];
		all[0] = addZone(this.contentX + width / 2 + 3, y, width / 2 - 3, 18, "Show every world", () -> {
			HudConfig.get().waypointsAllWorlds = !HudConfig.get().waypointsAllWorlds;
			all[0].on = HudConfig.get().waypointsAllWorlds;
			HudConfig.save();
		});
		all[0].kind = ZoneKind.TOGGLE;
		all[0].on = HudConfig.get().waypointsAllWorlds;

		y += 23;

		List<Waypoint> waypoints = HudConfig.get().waypoints;
		int rows = Math.max(1, (this.contentY + this.contentHeight - y - 22) / 17);

		int maxPage = Math.max(0, (waypoints.size() - 1) / rows);
		if (this.waypointPage > maxPage) this.waypointPage = maxPage;
		int start = this.waypointPage * rows;

		for (int i = start; i < Math.min(start + rows, waypoints.size()); i++) {
			Waypoint waypoint = waypoints.get(i);

			Zone[] row = new Zone[1];
			row[0] = addZone(this.contentX, y, width - 78, 16,
					waypoint.name + "  " + waypoint.x + " " + waypoint.y + " " + waypoint.z, () -> {
						waypoint.enabled = !waypoint.enabled;
						row[0].on = waypoint.enabled;
						HudConfig.save();
					});
			row[0].kind = ZoneKind.TOGGLE;
			row[0].on = waypoint.enabled;
			row[0].tint = waypoint.color();

			Zone colour = addZone(this.contentX + width - 74, y, 38, 16, "", () -> {
				waypoint.colorIndex = (waypoint.colorIndex + 1) % WaypointColors.COLORS.length;
				HudConfig.save();
				this.rebuild();
			});
			colour.value = WaypointColors.name(waypoint.colorIndex);
			colour.tint = waypoint.color();

			Zone delete = addZone(this.contentX + width - 34, y, 34, 16, "Del", () -> {
				HudConfig.get().waypoints.remove(waypoint);
				HudConfig.save();
				ForgeToasts.show("Waypoint deleted");
				this.rebuild();
			});
			delete.danger = true;

			y += 17;
		}

		int footerY = this.contentY + this.contentHeight - 18;

		addZone(this.contentX, footerY, 42, 18, "Prev", () -> {
			if (this.waypointPage > 0) {
				this.waypointPage--;
				this.rebuild();
			}
		});

		addZone(this.contentX + 46, footerY, 42, 18, "Next", () -> {
			if ((this.waypointPage + 1) * rows < HudConfig.get().waypoints.size()) {
				this.waypointPage++;
				this.rebuild();
			}
		});

		Zone clear = addZone(this.contentX + width - 64, footerY, 64, 18, "Forget them all", () -> {
			HudConfig.get().waypoints.clear();
			HudConfig.save();
			ForgeToasts.show("Waypoints cleared");
			this.rebuild();
		});
		clear.danger = true;
	}

	/** Adds a waypoint at the player's feet, tagged with the current world and dimension. */
	public static void addWaypointHere() {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || client.level == null) return;

		Waypoint waypoint = new Waypoint(
				"WP " + (HudConfig.get().waypoints.size() + 1),
				client.player.blockPosition().getX(),
				client.player.blockPosition().getY(),
				client.player.blockPosition().getZ(),
				ForgeHudRenderer.dimensionOf(client),
				HudTrackers.worldId(client),
				HudConfig.get().waypoints.size() % WaypointColors.COLORS.length);

		HudConfig.get().waypoints.add(waypoint);
		HudConfig.save();
		ForgeToasts.show("Waypoint added");
	}

	// ------------------------------------------------------------------ render

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		tickAnimations();

		float uiScale = Mth.clamp(HudConfig.get().uiScale, 0.6F, 1.6F);
		boolean scaled = Math.abs(uiScale - 1.0F) > 0.001F;

		this.hoverX = Math.round(mouseX / uiScale);
		this.hoverY = Math.round(mouseY / uiScale);

		super.render(graphics, mouseX, mouseY, delta);

		int accent = ForgeTheme.accent();
		graphics.fill(0, 0, this.width, this.height,
				ForgeTheme.withAlpha(ForgeTheme.BACKDROP, Math.round(230 * ForgeTheme.ease(this.openProgress))));

		var pose = graphics.pose();
		if (scaled) {
			pose.pushMatrix();
			pose.scale(uiScale, uiScale);
		}

		// Panel eases up into place instead of snapping in.
		int lift = Math.round((1.0F - ForgeTheme.ease(this.openProgress)) * 10.0F);
		int px = this.panelX;
		int py = this.panelY + lift;

		ForgeTheme.glow(graphics, px, py, this.panelWidth, this.panelHeight, 10, accent, 3);
		ForgeTheme.roundRect(graphics, px, py, this.panelWidth, this.panelHeight, 10, ForgeTheme.PANEL);
		ForgeTheme.roundOutline(graphics, px, py, this.panelWidth, this.panelHeight, 10,
				ForgeTheme.withAlpha(ForgeTheme.PANEL_EDGE, 0xFF));

		graphics.drawString(this.font, "ForgeHUD", px + 13, py + 11, ForgeTheme.TEXT, false);
		graphics.drawString(this.font, greeting(), px + 13, py + 22, ForgeTheme.TEXT_DIM, false);

		String version = "v4.0.0";
		graphics.drawString(this.font, version,
				px + this.panelWidth - 13 - this.font.width(version), py + 11, ForgeTheme.TEXT_DIM, false);
		String hint = "Right Shift  \u00b7  Right Ctrl  \u00b7  B";
		graphics.drawString(this.font, hint,
				px + this.panelWidth - 13 - this.font.width(hint), py + 22,
				ForgeTheme.withAlpha(accent, 0xAA), false);

		renderZones(graphics);

		if (activeTab == Tab.ABOUT) {
			renderAbout(graphics);
		}
		if (activeTab == Tab.WAYPOINTS) {
			String world = HudConfig.get().waypointsAllWorlds
					? "showing every world"
					: "you are in " + HudTrackers.worldId(Minecraft.getInstance());
			graphics.drawString(this.font, world, this.contentX + 96,
					this.contentY + this.contentHeight - 13, ForgeTheme.TEXT_DIM, false);
		}

		if (scaled) {
			pose.popMatrix();
		}
	}

	private static String greeting() {
		int hour = java.time.LocalTime.now().getHour();
		if (hour < 5) return "Late one. Everything's ready.";
		if (hour < 12) return "Morning. Everything's ready.";
		if (hour < 18) return "Afternoon. Everything's ready.";
		return "Evening. Everything's ready.";
	}

	private void renderAbout(GuiGraphics graphics) {
		String[] lines = {
				"ForgeHUD  -  MakeForge / PixelForge Studios",
				"",
				"30 modules across 6 categories, all optional,",
				"all movable, all drawn with GuiGraphics only.",
				"No mixins, no raw GL, no framebuffers, no",
				"textures. That is why it holds up on Vulkan.",
				"",
				"Right Shift   this menu",
				"Right Ctrl    toggle the whole HUD",
				"B             drop a waypoint"
		};

		int y = this.contentY + 4;
		for (String line : lines) {
			boolean key = line.startsWith("Right") || line.startsWith("B ");
			graphics.drawString(this.font, line, this.contentX, y,
					key ? ForgeTheme.accent() : ForgeTheme.TEXT_DIM, false);
			y += 11;
		}
	}

	@Override
	public void onClose() {
		HudConfig.save();
		if (this.minecraft != null) {
			this.minecraft.setScreen(null);
		}
	}
}
