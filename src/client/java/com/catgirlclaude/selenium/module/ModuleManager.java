package com.catgirlclaude.selenium.module;

import com.catgirlclaude.selenium.module.impl.ClickGuiModule;
import com.catgirlclaude.selenium.module.impl.PromisingShovelModule;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;

public class ModuleManager {
	private final List<Module> modules = new ArrayList<>();
	private final PromisingShovelModule promisingShovelModule;
	private final ClickGuiModule clickGuiModule;

	public ModuleManager() {
		this.promisingShovelModule = register(new PromisingShovelModule());
		this.clickGuiModule = register(new ClickGuiModule());
	}

	private <M extends Module> M register(M module) {
		modules.add(module);
		return module;
	}

	public List<Module> getModules() {
		return Collections.unmodifiableList(modules);
	}

	public List<Module> getModulesByCategory(Category category) {
		List<Module> result = new ArrayList<>();
		for (Module module : modules) {
			if (module.getCategory() == category) {
				result.add(module);
			}
		}
		return result;
	}

	public PromisingShovelModule getPromisingShovelModule() {
		return promisingShovelModule;
	}

	public ClickGuiModule getClickGuiModule() {
		return clickGuiModule;
	}

	public void onTick(Minecraft mc) {
		for (Module module : modules) {
			if (module.isEnabled()) {
				module.onTick(mc);
			}
		}
	}
}
