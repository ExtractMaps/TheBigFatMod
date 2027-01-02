package com.extractmaps.bigfatmod.qol.client;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.slf4j.LoggerFactory;

/**
 * Settings that the other parts of The Big Fat Mod add to the settings screen.
 *
 * <p>They name a class under the entry point {@code bigfatmod:settings}, which is a {@code Supplier<List<Map<String, Object>>>}.
 * That way neither mod needs the classes of the other. Each map is one setting:
 * <ul>
 * <li>{@code tab}: the section of the categories, such as {@code "technology"}, with the text {@code options.bigfatmod.tab.technology}
 * <li>{@code group}, {@code label} and {@code description}: translation keys of the category, the name and the explanation. The category can have a second line, with {@code .summary} behind its key
 * <li>{@code type}: {@code "switch"}, {@code "choice"} or {@code "slider"}
 * <li>{@code options}: for a choice the list of its values, which are translation keys, and for a slider the list of its lowest and highest number and its step
 * <li>{@code get}: a {@code Supplier} of the value now: a Boolean, one of the options, or a Number
 * <li>{@code set}: a {@code Consumer} of the new value, which also saves it. A slider gives a Double
 * </ul>
 */
final class OtherSettings {
	static final String ENTRY_POINT = "bigfatmod:settings";

	private OtherSettings() {
	}

	/** One category for each tab and group, both in the order in which they were added. */
	static List<SettingsScreen.Category> create() {
		Map<String, Map<String, List<SettingsScreen.Option>>> tabs = new LinkedHashMap<>();
		for (EntrypointContainer<Supplier> container : FabricLoader.getInstance().getEntrypointContainers(ENTRY_POINT, Supplier.class)) {
			String mod = container.getProvider().getMetadata().getId();
			try {
				for (Object entry : (List<?>)container.getEntrypoint().get()) {
					Map<?, ?> setting = (Map<?, ?>)entry;
					Component label = Component.translatable((String)setting.get("label"));
					var option = new SettingsScreen.Option(label, Component.translatable((String)setting.get("description")), createControl(label, setting));
					tabs.computeIfAbsent((String)setting.get("tab"), tab -> new LinkedHashMap<>())
						.computeIfAbsent((String)setting.get("group"), group -> new ArrayList<>())
						.add(option);
				}
			} catch (RuntimeException e) {
				// A mistake in another mod must not take our own settings away.
				LoggerFactory.getLogger("bigfatmod").error("Could not read the settings of {}", mod, e);
			}
		}
		List<SettingsScreen.Category> categories = new ArrayList<>();
		tabs.forEach((tab, groups) -> groups.forEach((group, options) -> categories.add(new SettingsScreen.Category(tab, group, Component.translatable(group), options))));
		return categories;
	}

	@SuppressWarnings("unchecked")
	private static AbstractWidget createControl(Component label, Map<?, ?> setting) {
		Object value = ((Supplier<Object>)setting.get("get")).get();
		Consumer<Object> set = (Consumer<Object>)setting.get("set");
		String type = (String)setting.get("type");
		return switch (type) {
			case "switch" -> CycleButton.onOffBuilder((Boolean)value).displayOnlyValue().create(label, (button, now) -> set.accept(now));
			case "choice" -> CycleButton.builder(Component::translatable, (String)value)
				.withValues((List<String>)setting.get("options"))
				.displayOnlyValue()
				.create(label, (button, now) -> set.accept(now));
			case "slider" -> {
				List<Number> range = (List<Number>)setting.get("options");
				yield new Slider(label, range.get(0).doubleValue(), range.get(1).doubleValue(), range.get(2).doubleValue(), ((Number)value).doubleValue(), set);
			}
			default -> throw new IllegalArgumentException("Unknown type of setting: " + type);
		};
	}

	static class Slider extends AbstractSliderButton {
		private final Component label;
		private final double min;
		private final double max;
		private final double step;
		private final Consumer<Object> set;

		Slider(Component label, double min, double max, double step, double now, Consumer<Object> set) {
			super(0, 0, Button.DEFAULT_WIDTH, Button.DEFAULT_HEIGHT, Component.empty(), Math.clamp((now - min) / (max - min), 0, 1));
			this.label = label;
			this.min = min;
			this.max = max;
			this.step = step;
			this.set = set;
			this.updateMessage();
		}

		/** The closest step. Counting in steps keeps 0.1 from turning into 0.30000000000000004. */
		private BigDecimal number() {
			long steps = Math.round(this.value * (this.max - this.min) / this.step);
			return BigDecimal.valueOf(this.step).multiply(BigDecimal.valueOf(steps)).add(BigDecimal.valueOf(this.min)).min(BigDecimal.valueOf(this.max));
		}

		@Override
		protected void updateMessage() {
			this.setMessage(Component.literal(this.number().stripTrailingZeros().toPlainString()));
		}

		/** The name is beside the slider and not on it, so the narrator needs to hear it here. */
		@Override
		protected MutableComponent createNarrationMessage() {
			return Component.translatable("gui.narrate.slider", CommonComponents.optionNameValue(this.label, this.getMessage()));
		}

		@Override
		protected void applyValue() {
			this.set.accept(this.number().doubleValue());
		}
	}
}
