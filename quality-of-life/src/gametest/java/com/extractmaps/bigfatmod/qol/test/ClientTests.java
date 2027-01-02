package com.extractmaps.bigfatmod.qol.test;

/** CLIENT_TEST=tooltip|feature|view|item|hud|map picks one of the tests in the real game. Without it all of them run. */
final class ClientTests {
	private ClientTests() {
	}

	static boolean runs(String name) {
		String wanted = System.getenv("CLIENT_TEST");
		return wanted == null || wanted.isEmpty() || wanted.equals(name);
	}
}
