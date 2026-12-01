package dev.pupsvisuals.util.video;

import dev.pupsvisuals.PupsVisuals;
import net.fabricmc.loader.api.FabricLoader;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

public final class FfmpegHelper {
	private static volatile boolean searched = false;
	private static volatile Path cachedFfmpeg = null;
	private static volatile String cachedEncoder = null;

	private FfmpegHelper() {}

	public static Path findFfmpeg() {
		if (searched) return cachedFfmpeg;
		synchronized (FfmpegHelper.class) {
			if (searched) return cachedFfmpeg;
			cachedFfmpeg = locateExecutable();
			searched = true;
			if (cachedFfmpeg != null) {
				PupsVisuals.LOGGER.info("Detected ffmpeg for MP4 replay/playback: {}", cachedFfmpeg);
			}
			return cachedFfmpeg;
		}
	}

	public static boolean isAvailable() {
		return findFfmpeg() != null;
	}

	public static synchronized String getBestH264Encoder() {
		if (cachedEncoder != null) return cachedEncoder;
		Path ff = findFfmpeg();
		if (ff == null) return null;

		String[] candidates = {"h264_nvenc", "h264_mf", "h264_amf", "libx264", "mpeg4"};
		Path probeOut = null;
		try {
			probeOut = Files.createTempFile("pups_probe_", ".mp4");
			for (String enc : candidates) {
				if (testEncoder(ff, enc, probeOut)) {
					cachedEncoder = enc;
					PupsVisuals.LOGGER.info("Selected FFmpeg MP4 video encoder: {}", enc);
					break;
				}
			}
		} catch (Exception ignored) {
		} finally {
			if (probeOut != null) {
				try { Files.deleteIfExists(probeOut); } catch (IOException ignored) {}
			}
		}
		if (cachedEncoder == null) {
			cachedEncoder = "h264_mf";
		}
		return cachedEncoder;
	}

	public static List<String> buildEncoderArgs(String encoder, int targetFps) {
		List<String> args = new ArrayList<>();
		switch (encoder) {
			case "h264_nvenc" -> {
				args.add("-c:v"); args.add("h264_nvenc");
				args.add("-preset"); args.add("p1");
				args.add("-tune"); args.add("ull");
				args.add("-rc"); args.add("vbr");
				args.add("-cq"); args.add("22");
				args.add("-pix_fmt"); args.add("yuv420p");
			}
			case "h264_mf" -> {
				args.add("-c:v"); args.add("h264_mf");
				args.add("-rate_control"); args.add("quality");
				args.add("-quality"); args.add("82");
				args.add("-pix_fmt"); args.add("yuv420p");
			}
			case "h264_amf" -> {
				args.add("-c:v"); args.add("h264_amf");
				args.add("-quality"); args.add("speed");
				args.add("-pix_fmt"); args.add("yuv420p");
			}
			case "libx264" -> {
				args.add("-c:v"); args.add("libx264");
				args.add("-preset"); args.add("ultrafast");
				args.add("-crf"); args.add("20");
				args.add("-pix_fmt"); args.add("yuv420p");
			}
			default -> {
				args.add("-c:v"); args.add("mpeg4");
				args.add("-q:v"); args.add("4");
				args.add("-pix_fmt"); args.add("yuv420p");
			}
		}
		args.add("-g");
		args.add(String.valueOf(Math.max(15, targetFps)));
		return args;
	}

	public static synchronized void invalidateEncoder(String failedEncoder) {
		if (failedEncoder != null && failedEncoder.equals(cachedEncoder)) {
			cachedEncoder = "h264_mf".equals(failedEncoder) ? "mpeg4" : "h264_mf";
		}
	}

	private static boolean testEncoder(Path ff, String enc, Path out) {
		try {
			ProcessBuilder pb = new ProcessBuilder(
				ff.toString(), "-y", "-hide_banner", "-loglevel", "error",
				"-f", "lavfi", "-i", "color=c=black:s=128x128:r=30",
				"-frames:v", "4",
				"-c:v", enc, "-pix_fmt", "yuv420p",
				out.toAbsolutePath().toString()
			);
			pb.redirectErrorStream(true);
			Process p = pb.start();
			try { p.getInputStream().readAllBytes(); } catch (IOException ignored) {}
			boolean ok = p.waitFor(4, TimeUnit.SECONDS) && p.exitValue() == 0
				&& Files.exists(out) && Files.size(out) > 256;
			if (!ok && p.isAlive()) p.destroyForcibly();
			return ok;
		} catch (Exception e) {
			return false;
		}
	}

	private static Path locateExecutable() {
		List<Path> directCandidates = new ArrayList<>();
		Path cfgDir = FabricLoader.getInstance().getConfigDir().resolve(PupsVisuals.MOD_ID);
		Path gameDir = FabricLoader.getInstance().getGameDir();
		directCandidates.add(cfgDir.resolve("ffmpeg.exe"));
		directCandidates.add(cfgDir.resolve("ffmpeg"));
		directCandidates.add(gameDir.resolve("ffmpeg.exe"));
		directCandidates.add(gameDir.resolve("ffmpeg/bin/ffmpeg.exe"));

		String pathEnv = System.getenv("PATH");
		if (pathEnv != null) {
			for (String entry : pathEnv.split(File.pathSeparator)) {
				if (entry == null || entry.isBlank()) continue;
				Path dir = Path.of(entry.trim());
				directCandidates.add(dir.resolve("ffmpeg.exe"));
				directCandidates.add(dir.resolve("ffmpeg"));
			}
		}

		String pf = System.getenv("ProgramFiles");
		if (pf != null) {
			directCandidates.add(Path.of(pf, "ffmpeg", "bin", "ffmpeg.exe"));
			directCandidates.add(Path.of(pf, "ShareX", "ffmpeg.exe"));
			directCandidates.add(Path.of(pf, "Shotcut", "ffmpeg.exe"));
		}

		for (Path p : directCandidates) {
			if (Files.isRegularFile(p)) return p;
		}

		String localApp = System.getenv("LOCALAPPDATA");
		if (localApp != null) {
			Path capcutApps = Path.of(localApp, "CapCut", "Apps");
			if (Files.isDirectory(capcutApps)) {
				try (Stream<Path> s = Files.list(capcutApps)) {
					List<Path> matches = s.filter(Files::isDirectory)
						.sorted(Comparator.comparing((Path d) -> d.getFileName().toString().toLowerCase(Locale.ROOT)).reversed())
						.map(d -> d.resolve("ffmpeg.exe"))
						.filter(Files::isRegularFile)
						.toList();
					if (!matches.isEmpty()) return matches.get(0);
				} catch (IOException ignored) {}
			}
		}

		return null;
	}
}
