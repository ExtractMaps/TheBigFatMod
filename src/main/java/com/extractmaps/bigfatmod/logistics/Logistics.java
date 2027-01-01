package com.extractmaps.bigfatmod.logistics;

import com.extractmaps.bigfatmod.card.Card;
import com.extractmaps.bigfatmod.registry.ModMenus;
import java.util.Map;
import net.minecraft.world.inventory.MenuType;

/** The devices that move things in and out of a network. They share one screen. */
public enum Logistics {
	IMPORTER(9, 4, 1, Map.of(Card.REDSTONE, 1, Card.FILTER_SIZE, 2, Card.SPEED, 4, Card.MATCH_ANY, 1, Card.INVERT, 1)),
	EXPORTER(9, 4, 1, Map.of(Card.REDSTONE, 1, Card.FILTER_SIZE, 2, Card.SPEED, 4, Card.MATCH_ANY, 1, Card.CRAFTING, 1)),
	/** Options: read and write, only read, only write. */
	STORAGE_LINK(9, 4, 3, Map.of(Card.FILTER_SIZE, 2, Card.MATCH_ANY, 1, Card.INVERT, 1, Card.OVERFLOW, 1)),
	INTERFACE(9, 1, 1, Map.of(Card.CRAFTING, 1)),
	BREAKER(9, 3, 1, Map.of(Card.REDSTONE, 1, Card.FILTER_SIZE, 2, Card.SPEED, 2, Card.INVERT, 1)),
	/** Options: place as a block, drop as an item. */
	PLACER(9, 3, 2, Map.of(Card.REDSTONE, 1, Card.FILTER_SIZE, 2, Card.SPEED, 2, Card.CRAFTING, 1)),
	/** Options: signal from the amount on, signal below it. */
	LEVEL_SENSOR(1, 1, 2, Map.of(Card.MATCH_ANY, 1, Card.CRAFTING, 1));

	public static final int MAX_FILTER = 27;
	private final int filter;
	private final int cardSlots;
	private final int options;
	private final Map<Card, Integer> cards;

	Logistics(int filter, int cardSlots, int options, Map<Card, Integer> cards) {
		this.filter = filter;
		this.cardSlots = cardSlots;
		this.options = options;
		this.cards = cards;
	}

	/** How many things can be listed without a card for more. */
	public int filter() {
		return this.filter;
	}

	public int cardSlots() {
		return this.cardSlots;
	}

	public int options() {
		return this.options;
	}

	public Map<Card, Integer> cards() {
		return this.cards;
	}

	public boolean canInvert() {
		return this.cards.containsKey(Card.INVERT);
	}

	public MenuType<LogisticsMenu> menu() {
		return ModMenus.LOGISTICS.get(this);
	}
}
