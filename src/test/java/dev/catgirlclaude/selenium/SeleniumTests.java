package dev.catgirlclaude.selenium;

import dev.catgirlclaude.selenium.module.impl.PromisingShovelModule.HeldItemTracker;
import dev.catgirlclaude.selenium.module.setting.IntSetting;
import dev.catgirlclaude.selenium.module.setting.ModeSetting;
import dev.catgirlclaude.selenium.module.setting.StringSetting;
import dev.catgirlclaude.selenium.util.SkyblockItemUtils;
import dev.catgirlclaude.selenium.util.TextUtils;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class SeleniumTests {

	@Test
	void heldItemTrackerTriggersOnlyOnUpgradeToEfficiency10() {
		HeldItemTracker tracker = new HeldItemTracker();

		// Initial hold at Efficiency 9 should not trigger
		assertFalse(tracker.update(0, true, "uuid-1", 9));
		// Subsequent tick still at Efficiency 9 should not trigger
		assertFalse(tracker.update(0, true, "uuid-1", 9));
		// Upgrade from 9 -> 10 in the same slot with same UUID MUST trigger
		assertTrue(tracker.update(0, true, "uuid-1", 10));
		// Subsequent ticks at Efficiency 10 must NOT re-trigger
		assertFalse(tracker.update(0, true, "uuid-1", 10));
		assertFalse(tracker.update(0, true, "uuid-1", 10));
	}

	@Test
	void heldItemTrackerIgnoresAlreadyEfficiency10AndSlotSwaps() {
		HeldItemTracker tracker = new HeldItemTracker();

		// Picking up an already Efficiency 10 Promising Shovel must not trigger
		assertFalse(tracker.update(1, true, "uuid-10", 10));

		// Switching from slot 1 (Eff 9) to slot 2 (Eff 10) must not trigger
		assertFalse(tracker.update(1, true, "uuid-9", 9));
		assertFalse(tracker.update(2, true, "uuid-10", 10));

		// Different UUID in same slot must not trigger
		assertFalse(tracker.update(2, true, "uuid-a", 9));
		assertFalse(tracker.update(2, true, "uuid-b", 10));
	}

	@Test
	void heldItemTrackerWorksWithoutUuidAndAfterReset() {
		HeldItemTracker tracker = new HeldItemTracker();

		assertFalse(tracker.update(3, true, "", 0));
		assertTrue(tracker.update(3, true, "", 10));

		tracker.reset();
		assertFalse(tracker.update(3, true, "", 10));
	}

	@Test
	void skyblockItemUtilsParsesPromisingShovelData() {
		CompoundTag enchants = new CompoundTag();
		enchants.putInt("efficiency", 10);

		CompoundTag customData = new CompoundTag();
		customData.putString("id", "PROMISING_SPADE");
		customData.putString("uuid", "1234-abcd");
		customData.put("enchantments", enchants);

		assertEquals("PROMISING_SPADE", SkyblockItemUtils.getSkyblockId(customData));
		assertEquals("1234-abcd", SkyblockItemUtils.getSkyblockUuid(customData));
		assertEquals(10, SkyblockItemUtils.getCustomDataEfficiency(customData));
	}

	@Test
	void textUtilsTranslatesColorCodesAndEscapes() {
		assertEquals("\u00A7a\u00A7l20K BLOCKS!", TextUtils.translateColorCodes("&a&l20K BLOCKS!"));
		assertEquals("A & B \u00A7e10", TextUtils.translateColorCodes("A && B &e10"));
		assertEquals("&zKeepUnknown", TextUtils.translateColorCodes("&zKeepUnknown"));
		assertEquals("", TextUtils.translateColorCodes(null));
	}

	@Test
	void settingsCoerceAndNormalizeValues() {
		IntSetting stay = new IntSetting("stay", "Stay", "desc", 40, 0, 200, "t");
		stay.setValue(999);
		assertEquals(200, stay.getInt());
		stay.setValue(-5);
		assertEquals(0, stay.getInt());
		stay.setFromNormalized(0.5);
		assertEquals(100, stay.getInt());

		StringSetting title = new StringSetting("title", "Title", "desc", "Hi", 5);
		title.setValue("123456789");
		assertEquals("12345", title.getValue());

		ModeSetting theme = new ModeSetting("theme", "Theme", "desc", "A", List.of("A", "B", "C"));
		theme.cycle(false);
		assertEquals("B", theme.getValue());
		theme.cycle(true);
		assertEquals("A", theme.getValue());
		theme.cycle(true);
		assertEquals("C", theme.getValue());
	}

	@Test
	void guiRenderUtilsInterpolatesColorsAndEasings() {
		assertEquals(0.0f, dev.catgirlclaude.selenium.gui.GuiRenderUtils.easeOutCubic(0.0f), 1e-5f);
		assertEquals(1.0f, dev.catgirlclaude.selenium.gui.GuiRenderUtils.easeOutCubic(1.0f), 1e-5f);
		assertTrue(dev.catgirlclaude.selenium.gui.GuiRenderUtils.easeOutCubic(0.5f) > 0.5f);

		int black = 0xFF000000;
		int white = 0xFFFFFFFF;
		int mid = dev.catgirlclaude.selenium.gui.GuiRenderUtils.lerpColor(black, white, 0.5f);
		assertEquals(0xFF, (mid >>> 24) & 0xFF);
		assertEquals(128, (mid >>> 16) & 0xFF);

		int halfAlpha = dev.catgirlclaude.selenium.gui.GuiRenderUtils.scaleAlpha(0xFF2CC98E, 0.5f);
		assertEquals(0x802CC98E, halfAlpha);
	}

	@Test
	void moduleFavoriteAndSearchMatchingWork() {
		dev.catgirlclaude.selenium.module.impl.PromisingShovelModule shovel =
				new dev.catgirlclaude.selenium.module.impl.PromisingShovelModule();
		assertFalse(shovel.isFavorite());
		shovel.toggleFavorite();
		assertTrue(shovel.isFavorite());
		shovel.setFavorite(false);
		assertFalse(shovel.isFavorite());

		assertTrue(shovel.matchesSearch(""));
		assertTrue(shovel.matchesSearch("shovel"));
		assertTrue(shovel.matchesSearch("fade in"));
		assertTrue(shovel.matchesSearch("skyblock"));
		assertFalse(shovel.matchesSearch("nonexistent_module_xyz"));
	}
}
