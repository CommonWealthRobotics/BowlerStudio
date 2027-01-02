package com.neuronrobotics.bowlerstudio.scripting.external;

import java.io.File;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.neuronrobotics.bowlerstudio.BowlerStudio;
import com.neuronrobotics.bowlerstudio.assets.AssetFactory;
import com.neuronrobotics.bowlerstudio.scripting.DownloadManager;
import com.neuronrobotics.bowlerstudio.scripting.IExternalEditor;
import com.neuronrobotics.bowlerstudio.scripting.JythonHelper;
import com.neuronrobotics.sdk.common.Log;

import javafx.scene.control.Button;
import javafx.scene.image.Image;

public final class ThonnyExternalEditor implements IExternalEditor {
	public interface Runtime {
		File executable(IExternalEditor editor);

		Map<String, String> environment();

		Thread run(Map<String, String> environment, IExternalEditor editor, File directory, List<String> command);
	}

	private final Runtime runtime;

	public ThonnyExternalEditor() {
		this(new Runtime() {
			public File executable(IExternalEditor editor) {
				return DownloadManager.getRunExecutable("thonny", editor);
			}

			public Map<String, String> environment() {
				return DownloadManager.getEnvironment("thonny");
			}

			public Thread run(Map<String, String> environment, IExternalEditor editor, File directory,
					List<String> command) {
				return DownloadManager.run(environment, editor, directory, System.out, command);
			}
		});
	}

	public ThonnyExternalEditor(Runtime runtime) {
		this.runtime = java.util.Objects.requireNonNull(runtime, "runtime");
	}

	@Override
	public List<Class> getSupportedLangauge() {
		return Collections.<Class>singletonList(JythonHelper.class);
	}

	@Override
	public void launch(File file, Button advanced, Runnable onExit) {
		new Thread(() -> {
			try {
				start(file).join();
			} catch (InterruptedException failure) {
				Thread.currentThread().interrupt();
				Log.error(failure);
			} catch (Exception failure) {
				Log.error(failure);
			} finally {
				BowlerStudio.runLater(() -> {
					if (advanced != null)
						advanced.setDisable(false);
					if (onExit != null)
						onExit.run();
				});
			}
		}, "thonny-editor").start();
	}

	public static Thread launchFolder(File folder) throws IOException {
		return new ThonnyExternalEditor().openFolder(folder);
	}

	public Thread openFolder(File folder) throws IOException {
		if (!folder.isDirectory())
			throw new IOException("Firmware folder is unavailable: " + folder);
		return start(folder);
	}

	private Thread start(File target) throws IOException {
		if (!target.isDirectory() && !target.isFile())
			throw new IOException("Thonny target is unavailable: " + target);
		File executable = runtime.executable(this);
		if (executable == null || !executable.isFile())
			throw new IOException("Thonny executable is unavailable: " + executable);
		ProcessBuilder command = prepareCommand(executable.getAbsolutePath(), target,
				Files.createTempDirectory("cadoodle-thonny-"));
		Map<String, String> environment = new HashMap<>(runtime.environment());
		environment.put("THONNY_USER_DIR", command.environment().get("THONNY_USER_DIR"));
		return runtime.run(environment, this, command.directory(), command.command());
	}

	public static ProcessBuilder prepareCommand(String executable, File target, Path profile) throws IOException {
		File absolute = target.getCanonicalFile();
		if (!absolute.isDirectory() && !absolute.isFile())
			throw new IOException("Thonny target is unavailable: " + absolute);
		File directory = absolute.isDirectory() ? absolute : absolute.getParentFile();
		String workingDirectory = directory.getPath();
		if (workingDirectory.indexOf('\n') >= 0 || workingDirectory.indexOf('\r') >= 0)
			throw new IOException("Thonny working directories cannot contain line breaks: " + directory);
		// An isolated profile opens the Files view without an unsupported folder flag
		// Thonny reads string options as raw INI values; quotes become part of the path
		String configuration = "[general]\nsingle_instance = False\n\n[run]\nworking_directory = " + workingDirectory
				+ "\n\n[view]\nFilesView.visible = True\n";
		Files.createDirectories(profile);
		Files.write(profile.resolve("configuration.ini"), configuration.getBytes(StandardCharsets.UTF_8));
		List<String> arguments = new ArrayList<>();
		arguments.add(executable);
		if (absolute.isFile())
			arguments.add(absolute.getPath());
		ProcessBuilder command = new ProcessBuilder(arguments);
		command.directory(directory);
		command.environment().put("THONNY_USER_DIR", profile.toAbsolutePath().toString());
		return command;
	}

	@Override
	public String nameOfEditor() {
		return "Thonny";
	}

	@Override
	public URL getInstallURL() throws MalformedURLException {
		return new URL("https://thonny.org/");
	}

	@Override
	public void onProcessExit(int exitCode) {
		// The launch worker owns UI completion; folder callers manage their own UI
	}

	@Override
	public Image getImage() {
		try {
			return AssetFactory.loadAsset("Script-Tab-Jython.png");
		} catch (Exception failure) {
			throw new IllegalStateException("Python editor icon is unavailable", failure);
		}
	}
}
