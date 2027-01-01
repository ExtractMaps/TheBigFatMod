package com.extractmaps.bigfatmod.power;

/** A block entity with room for power. Amounts are in NV. */
public interface PowerHolder {
	enum Role {
		MAKES,
		STORES,
		USES
	}

	Role role();

	long stored();

	long capacity();

	/** @return how much of it went in */
	long insert(long amount);
}
