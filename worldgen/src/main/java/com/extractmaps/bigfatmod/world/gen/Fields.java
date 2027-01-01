package com.extractmaps.bigfatmod.world.gen;

/**
 * Splits the land into irregular fields. Every field grows around a point, and two fields meet halfway between their points.
 * The result depends only on the world seed and the position, so borders run on across chunks.
 */
final class Fields {
	private static final int SIZE = 30;
	private static final double HALF_WIDTH = 0.72;

	enum Border {
		NONE, HEDGE, WALL
	}

	record Spot(long field, Border border) {
	}

	private Fields() {
	}

	static Spot at(long seed, int x, int z) {
		int cellX = Math.floorDiv(x, SIZE);
		int cellZ = Math.floorDiv(z, SIZE);
		double near = Double.MAX_VALUE;
		double next = Double.MAX_VALUE;
		double nearX = 0;
		double nearZ = 0;
		double nextX = 0;
		double nextZ = 0;
		long nearId = 0;
		long nextId = 0;
		for (int cx = cellX - 2; cx <= cellX + 2; cx++) {
			for (int cz = cellZ - 2; cz <= cellZ + 2; cz++) {
				long id = hash(seed, cx, cz);
				double px = (cx + 0.15 + 0.7 * ((id & 0xFFFF) / 65536.0)) * SIZE;
				double pz = (cz + 0.15 + 0.7 * ((id >>> 16 & 0xFFFF) / 65536.0)) * SIZE;
				double distance = (px - x) * (px - x) + (pz - z) * (pz - z);
				if (distance < near) {
					next = near;
					nextX = nearX;
					nextZ = nearZ;
					nextId = nearId;
					near = distance;
					nearX = px;
					nearZ = pz;
					nearId = id;
				} else if (distance < next) {
					next = distance;
					nextX = px;
					nextZ = pz;
					nextId = id;
				}
			}
		}

		double apart = Math.sqrt((nextX - nearX) * (nextX - nearX) + (nextZ - nearZ) * (nextZ - nearZ));
		if ((next - near) / (2.0 * apart) > HALF_WIDTH) {
			return new Spot(nearId, Border.NONE);
		}

		// Both sides of a border have to agree on what it is, so the two fields are combined in a way that ignores their order.
		long pair = mix(nearId ^ nextId);
		double alongX = -(nextZ - nearZ) / apart;
		double alongZ = (nextX - nearX) / apart;
		double along = (x - (nearX + nextX) / 2.0) * alongX + (z - (nearZ + nextZ) / 2.0) * alongZ;
		int kind = (int)(pair >>> 8 & 15);
		if (kind == 0 || Math.abs(along) < 1.6) {
			return new Spot(nearId, Border.NONE);
		}

		return new Spot(nearId, kind < 11 ? Border.HEDGE : Border.WALL);
	}

	static long hash(long seed, int x, int z) {
		return mix(mix(seed + x * 0x9E3779B97F4A7C15L) + z * 0xC2B2AE3D27D4EB4FL);
	}

	static long mix(long value) {
		value = (value ^ value >>> 30) * 0xBF58476D1CE4E5B9L;
		value = (value ^ value >>> 27) * 0x94D049BB133111EBL;
		return value ^ value >>> 31;
	}
}
