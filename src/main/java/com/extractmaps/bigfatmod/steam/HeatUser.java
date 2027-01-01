package com.extractmaps.bigfatmod.steam;

/** Something a firebox can heat from below. */
public interface HeatUser {
	/** Fireboxes only light new fuel while this is true, so that none is wasted. */
	boolean wantsHeat();
}
