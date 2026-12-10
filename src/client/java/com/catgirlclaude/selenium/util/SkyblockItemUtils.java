package com.catgirlclaude.selenium.util;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import it.unimi.dsi.fastutil.objects.Object2IntMap;

/**
 * Helpers for inspecting Hypixel SkyBlock item metadata stored in modern Minecraft ItemStacks.
 */
public final class SkyblockItemUtils {
	public static final String PROMISING_SHOVEL_ID = "PROMISING_SHOVEL";

	private SkyblockItemUtils() {}

	/**
	 * Returns the SkyBlock custom data compound for the given stack, supporting both modern
	 * flattened custom_data and legacy nested ExtraAttributes wrappers.
	 */
	public static CompoundTag getSkyblockData(ItemStack stack) {
		if (stack == null || stack.isEmpty()) {
			return new CompoundTag();
		}
		CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
		if (customData == null || customData.isEmpty()) {
			return new CompoundTag();
		}
		CompoundTag tag = customData.copyTag();
		if (tag.contains("id")) {
			return tag;
		}
		if (tag.contains("ExtraAttributes")) {
			return tag.getCompoundOrEmpty("ExtraAttributes");
		}
		return tag;
	}

	/**
	 * Extracts the SkyBlock item ID (e.g. "PROMISING_SHOVEL"), or an empty string if absent.
	 */
	public static String getSkyblockId(ItemStack stack) {
		return getSkyblockId(getSkyblockData(stack));
	}

	public static String getSkyblockId(CompoundTag skyblockData) {
		if (skyblockData == null) {
			return "";
		}
		return skyblockData.getStringOr("id", "");
	}

	/**
	 * Extracts the SkyBlock item UUID, or an empty string if absent.
	 */
	public static String getSkyblockUuid(CompoundTag skyblockData) {
		if (skyblockData == null) {
			return "";
		}
		return skyblockData.getStringOr("uuid", "");
	}

	/**
	 * Checks whether the stack is an iron shovel with SkyBlock ID "PROMISING_SHOVEL".
	 */
	public static boolean isPromisingShovel(ItemStack stack) {
		if (stack == null || stack.isEmpty() || !stack.is(Items.IRON_SHOVEL)) {
			return false;
		}
		String id = getSkyblockId(stack);
		return PROMISING_SHOVEL_ID.equalsIgnoreCase(id);
	}

	/**
	 * Reads the Efficiency enchantment level from SkyBlock custom_data.enchantments.efficiency
	 * and/or vanilla DataComponents.ENCHANTMENTS, returning the highest detected level (0 if absent).
	 */
	public static int getEfficiencyLevel(ItemStack stack, CompoundTag skyblockData) {
		int customLevel = getCustomDataEfficiency(skyblockData);
		int vanillaLevel = getVanillaEfficiency(stack);
		return Math.max(customLevel, vanillaLevel);
	}

	public static int getCustomDataEfficiency(CompoundTag skyblockData) {
		if (skyblockData == null || !skyblockData.contains("enchantments")) {
			return 0;
		}
		CompoundTag enchants = skyblockData.getCompoundOrEmpty("enchantments");
		return Math.max(0, enchants.getIntOr("efficiency", 0));
	}

	public static int getVanillaEfficiency(ItemStack stack) {
		if (stack == null || stack.isEmpty()) {
			return 0;
		}
		ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
		for (Object2IntMap.Entry<Holder<Enchantment>> entry : enchantments.entrySet()) {
			if (entry.getKey().is(Enchantments.EFFICIENCY)) {
				return Math.max(0, entry.getIntValue());
			}
		}
		return 0;
	}
}
