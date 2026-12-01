package dev.pupsvisuals.render;

public final class RenderStateBridge {
	public static volatile float latestFovDeg = 70.0f;
	public static volatile float sunAngleRad = 0.0f;
	public static volatile float rainGradient = 0.0f;

	private RenderStateBridge() {}
}
