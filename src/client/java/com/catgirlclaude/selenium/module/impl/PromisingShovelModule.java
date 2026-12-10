package com.catgirlclaude.selenium.module.impl;

import com.catgirlclaude.selenium.module.Category;
import com.catgirlclaude.selenium.module.Module;
import com.catgirlclaude.selenium.module.setting.ActionSetting;
import com.catgirlclaude.selenium.module.setting.BooleanSetting;
import com.catgirlclaude.selenium.module.setting.IntSetting;
import com.catgirlclaude.selenium.module.setting.StringSetting;
import com.catgirlclaude.selenium.util.SkyblockItemUtils;
import com.catgirlclaude.selenium.util.TextUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

/**
 * Alerts the player with a customizable title when their held Promising Shovel
 * upgrades to Efficiency 10 (20,000 blocks broken).
 */
public class PromisingShovelModule extends Module {
	private final StringSetting titleText;
	private final StringSetting subtitleText;
	private final IntSetting fadeInTicks;
	private final IntSetting stayTicks;
	private final IntSetting fadeOutTicks;
	private final BooleanSetting playSound;
	private final BooleanSetting chatMessage;
	private final HeldItemTracker tracker = new HeldItemTracker();

	public PromisingShovelModule() {
		super(
				"promising_shovel_20k",
				"Promising Shovel 20k",
				"Displays a title alert when your held Promising Shovel reaches Efficiency 10 (20k blocks).",
				Category.SKYBLOCK,
				true,
				true,
				true
		);

		this.titleText = addSetting(new StringSetting(
				"title_text",
				"Title Text",
				"Title displayed on alert (supports & color codes).",
				"&a&l20K BLOCKS!",
				120
		));

		this.subtitleText = addSetting(new StringSetting(
				"subtitle_text",
				"Subtitle Text",
				"Optional subtitle displayed under the title (leave blank to hide).",
				"&7Promising Shovel reached &eEfficiency X",
				120
		));

		this.fadeInTicks = addSetting(new IntSetting(
				"fade_in",
				"Fade In",
				"Title fade-in duration in ticks (20 ticks = 1s).",
				10,
				0,
				100,
				"t"
		));

		this.stayTicks = addSetting(new IntSetting(
				"stay",
				"Stay",
				"Title stay duration in ticks (20 ticks = 1s).",
				40,
				0,
				200,
				"t"
		));

		this.fadeOutTicks = addSetting(new IntSetting(
				"fade_out",
				"Fade Out",
				"Title fade-out duration in ticks (20 ticks = 1s).",
				10,
				0,
				100,
				"t"
		));

		this.playSound = addSetting(new BooleanSetting(
				"play_sound",
				"Play Sound",
				"Plays a client-side chime when the 20k milestone is reached.",
				true
		));

		this.chatMessage = addSetting(new BooleanSetting(
				"chat_message",
				"Chat Message",
				"Also prints a notification in client chat.",
				true
		));

		addSetting(new ActionSetting(
				"preview_alert",
				"Preview Title Alert",
				"Closes the ClickGUI and previews the title with current text & timings.",
				() -> previewAlert(Minecraft.getInstance())
		));
	}

	@Override
	public void onDisable() {
		tracker.reset();
	}

	@Override
	public void onTick(Minecraft mc) {
		if (mc.player == null || mc.level == null) {
			tracker.reset();
			return;
		}

		int slot = mc.player.getInventory().getSelectedSlot();
		ItemStack held = mc.player.getMainHandItem();
		if (!SkyblockItemUtils.isPromisingShovel(held)) {
			tracker.update(slot, false, "", 0);
			return;
		}

		CompoundTag data = SkyblockItemUtils.getSkyblockData(held);
		String uuid = SkyblockItemUtils.getSkyblockUuid(data);
		int efficiency = SkyblockItemUtils.getEfficiencyLevel(held, data);

		if (tracker.update(slot, true, uuid, efficiency)) {
			triggerAlert(mc);
		}
	}

	public void previewAlert(Minecraft mc) {
		if (mc == null) {
			return;
		}
		if (mc.gui.screen() != null) {
			mc.gui.setScreen(null);
		}
		triggerAlert(mc);
	}

	public void triggerAlert(Minecraft mc) {
		if (mc == null || mc.gui == null) {
			return;
		}

		int fadeIn = fadeInTicks.getInt();
		int stay = stayTicks.getInt();
		int fadeOut = fadeOutTicks.getInt();

		String rawTitle = titleText.getValue();
		Component title = (rawTitle == null || rawTitle.isBlank())
				? Component.literal(" ")
				: TextUtils.parseFormattedComponent(rawTitle);

		String rawSubtitle = subtitleText.getValue();
		Component subtitle = (rawSubtitle == null || rawSubtitle.isBlank())
				? Component.empty()
				: TextUtils.parseFormattedComponent(rawSubtitle);

		mc.gui.hud.setTimes(fadeIn, stay, fadeOut);
		mc.gui.hud.setSubtitle(subtitle);
		mc.gui.hud.setTitle(title);

		if (playSound.isEnabled()) {
			mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.0f, 1.0f));
		}

		if (chatMessage.isEnabled() && mc.player != null) {
			mc.player.sendSystemMessage(
					TextUtils.parseFormattedComponent("&b[Selenium] &aPromising Shovel hit &e20,000 blocks &7(Efficiency X)!")
			);
		}
	}

	public StringSetting getTitleText() {
		return titleText;
	}

	public StringSetting getSubtitleText() {
		return subtitleText;
	}

	public IntSetting getFadeInTicks() {
		return fadeInTicks;
	}

	public IntSetting getStayTicks() {
		return stayTicks;
	}

	public IntSetting getFadeOutTicks() {
		return fadeOutTicks;
	}

	/**
	 * Tracks consecutive held-item snapshots to detect an Efficiency upgrade to 10
	 * on the currently held Promising Shovel without false triggers on slot swaps.
	 */
	public static final class HeldItemTracker {
		private int lastSlot = -1;
		private boolean lastWasPromisingShovel = false;
		private String lastUuid = "";
		private int lastEfficiency = 0;

		public boolean update(int slot, boolean isPromisingShovel, String uuid, int efficiencyLevel) {
			String normalizedUuid = uuid == null ? "" : uuid;
			boolean triggered = false;

			if (isPromisingShovel
					&& lastWasPromisingShovel
					&& slot == lastSlot
					&& (lastUuid.isEmpty() || normalizedUuid.isEmpty() || lastUuid.equals(normalizedUuid))
					&& lastEfficiency < 10
					&& efficiencyLevel >= 10) {
				triggered = true;
			}

			this.lastSlot = slot;
			this.lastWasPromisingShovel = isPromisingShovel;
			this.lastUuid = normalizedUuid;
			this.lastEfficiency = efficiencyLevel;
			return triggered;
		}

		public void reset() {
			this.lastSlot = -1;
			this.lastWasPromisingShovel = false;
			this.lastUuid = "";
			this.lastEfficiency = 0;
		}
	}
}
