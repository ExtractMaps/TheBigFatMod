package com.extractmaps.bigfatmod.client.network;

import java.util.Locale;
import java.util.OptionalLong;

/** Reads sums with + - * / and brackets, and k or m after a number. */
public final class Sum {
	private final String text;
	private int at;

	private Sum(String text) {
		this.text = text;
	}

	public static OptionalLong read(String text) {
		Sum sum = new Sum(text.toLowerCase(Locale.ROOT).replaceAll("\\s", ""));
		try {
			double value = sum.add();
			return sum.at == sum.text.length() && !Double.isNaN(value) && Math.abs(value) < 1.0E15 ? OptionalLong.of((long)Math.floor(value)) : OptionalLong.empty();
		} catch (IllegalArgumentException e) {
			return OptionalLong.empty();
		}
	}

	private boolean take(char wanted) {
		if (this.at < this.text.length() && this.text.charAt(this.at) == wanted) {
			this.at++;
			return true;
		}

		return false;
	}

	private double add() {
		double value = this.multiply();
		while (true) {
			if (this.take('+')) {
				value += this.multiply();
			} else if (this.take('-')) {
				value -= this.multiply();
			} else {
				return value;
			}
		}
	}

	private double multiply() {
		double value = this.number();
		while (true) {
			if (this.take('*') || this.take('x')) {
				value *= this.number();
			} else if (this.take('/')) {
				value /= this.number();
			} else {
				return value;
			}
		}
	}

	private double number() {
		if (this.take('-')) {
			return -this.number();
		} else if (this.take('(')) {
			double value = this.add();
			if (!this.take(')')) {
				throw new IllegalArgumentException();
			}

			return value;
		}

		int start = this.at;
		while (this.at < this.text.length() && (Character.isDigit(this.text.charAt(this.at)) || this.text.charAt(this.at) == '.')) {
			this.at++;
		}

		// Throws the same exception when there is no number.
		double value = Double.parseDouble(this.text.substring(start, this.at));
		return this.take('k') ? value * 1000 : this.take('m') ? value * 1_000_000 : value;
	}
}
