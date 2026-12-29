package com.neuronrobotics.bowlerstudio.creature;

import java.io.File;
import java.util.Locale;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.neuronrobotics.bowlerstudio.physics.CaDoodlePhysicsDisplay;
import com.neuronrobotics.bowlerstudio.physics.CaDoodlePhysicsManager;
import com.neuronrobotics.bowlerstudio.physics.CaDoodlePhysicsManager.State;
import com.neuronrobotics.bowlerstudio.scripting.ScriptingEngine;
import com.neuronrobotics.bowlerstudio.scripting.cadoodle.CaDoodleFile;

import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;

/** Controls for the document physics session; independent of MobileBase controls. */
public final class CaDoodlePhysicsControls extends GridPane implements AutoCloseable {
	private static final Logger LOGGER = Logger.getLogger(CaDoodlePhysicsControls.class.getName());
	private final CaDoodlePhysicsManager manager;
	private final ExecutorService commands;
	private final ResourceBundle resources;
	private final Button start;
	private final Button pause;
	private final Button step;
	private final Button stop;
	private final Label status = new Label();
	private final Label error = new Label();
	private final AtomicBoolean closed = new AtomicBoolean();
	private volatile long generation;
	// Owned by JavaFX; pending commands retain the editing lock through cleanup.
	private int pendingCommands;
	private boolean starting;
	private boolean stopping;
	private boolean sessionActive;
	private java.util.concurrent.CompletableFuture<Void> observedCleanup = java.util.concurrent.CompletableFuture
			.completedFuture(null);
	private Consumer<Boolean> sessionActiveListener = active -> {
	};
	private final CaDoodlePhysicsManager.Listener listener = new CaDoodlePhysicsManager.Listener() {
		@Override
		public void onStateChanged(State state) {
			long observedGeneration = generation;
			onFx(() -> {
				if (!closed.get() && observedGeneration == generation) {
					refresh();
				}
			});
		}

		@Override
		public void onError(Throwable failure) {
			reportError(failure, true, generation);
		}
	};

	public CaDoodlePhysicsControls(CaDoodleFile file, ResourceBundle resources) {
		this(file, resources, CaDoodlePhysicsDisplay.cachedMeshes());
	}

	public CaDoodlePhysicsControls(CaDoodleFile file, ResourceBundle resources, CaDoodlePhysicsDisplay display) {
		this(new CaDoodlePhysicsManager(Objects.requireNonNull(file, "file"),
				new File(new File(ScriptingEngine.getWorkspace(), "MuJoCo_Physics"),
						file.getMyProjectName().replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_") + "-" + UUID.randomUUID()),
				Objects.requireNonNull(display, "display")), resources);
	}

	CaDoodlePhysicsControls(CaDoodlePhysicsManager manager, ResourceBundle resources) {
		this(manager, resources, Executors.newSingleThreadExecutor(action -> {
			Thread thread = new Thread(action, "cadoodle-physics-controls");
			thread.setDaemon(true);
			return thread;
		}));
	}

	CaDoodlePhysicsControls(CaDoodlePhysicsManager manager, ResourceBundle resources, ExecutorService commands) {
		this.manager = Objects.requireNonNull(manager, "manager");
		this.resources = Objects.requireNonNull(resources, "resources");
		this.commands = Objects.requireNonNull(commands, "commands");
		setHgap(6);
		setVgap(6);
		start = button("start");
		pause = button("pause");
		step = button("step");
		stop = button("stop");
		add(start, 0, 0);
		add(pause, 1, 0);
		add(step, 2, 0);
		add(stop, 3, 0);
		add(status, 0, 1, 4, 1);
		add(error, 0, 2, 4, 1);
		error.setWrapText(true);
		error.setVisible(false);
		error.setManaged(false);
		start.setOnAction(event -> requestStart());
		pause.setOnAction(event -> submit(manager::pause, false, false));
		step.setOnAction(event -> submit(manager::step, false, false));
		stop.setOnAction(event -> stop());
		manager.addListener(listener);
		refresh();
	}

	private Button button(String action) {
		ImageView icon = new ImageView();
		icon.getStyleClass().add("physics-" + action + "-icon");
		icon.setFitWidth(24);
		icon.setFitHeight(24);
		icon.setPreserveRatio(true);
		Button button = new Button(resources.getString("physics." + action), icon);
		button.setContentDisplay(ContentDisplay.TOP);
		return button;
	}

	private void requestStart() {
		if (closed.get() || pendingCommands != 0) {
			return;
		}
		boolean resume = manager.getState() == State.PAUSED;
		if (!resume) {
			generation++;
		}
		starting = !resume;
		setSessionActive(true);
		submit(resume ? manager::resume : manager::start, !resume, false);
	}

	private void refresh() {
		State state = starting ? State.STARTING : manager.getState();
		java.util.concurrent.CompletableFuture<Void> cleanup = manager.getCleanupCompletion();
		if (cleanup != observedCleanup) {
			observedCleanup = cleanup;
			cleanup.thenRun(() -> onFx(() -> {
				if (!closed.get())
					refresh();
			}));
		}
		if (state != State.STOPPED && state != State.ERROR) {
			setSessionActive(true);
		} else if (pendingCommands == 0 && cleanup.isDone()) {
			setSessionActive(false);
		}
		start.setText(resources.getString(state == State.PAUSED ? "physics.resume" : "physics.start"));
		start.setDisable(
				pendingCommands != 0 || (state != State.STOPPED && state != State.PAUSED && state != State.ERROR)
						|| ((state == State.STOPPED || state == State.ERROR) && !cleanup.isDone()));
		pause.setDisable(pendingCommands != 0 || state != State.RUNNING);
		step.setDisable(pendingCommands != 0 || state != State.PAUSED);
		stop.setDisable(stopping || ((state == State.STOPPED || state == State.ERROR) && !sessionActive));
		status.setText(resources.getString("physics.status." + state.name().toLowerCase(Locale.ROOT)));
		error.setVisible(state == State.ERROR);
		error.setManaged(state == State.ERROR);
		if (state == State.ERROR) {
			error.setText(resources.getString("physics.error"));
		}
	}

	private void submit(Runnable action, boolean startCommand, boolean stopCommand) {
		if (closed.get()) {
			return;
		}
		long commandGeneration = generation;
		pendingCommands++;
		refresh();
		commands.execute(() -> {
			RuntimeException failure = null;
			try {
				action.run();
			} catch (RuntimeException problem) {
				failure = problem;
			} finally {
				RuntimeException result = failure;
				onFx(() -> {
					pendingCommands--;
					if (startCommand) {
						starting = false;
					}
					if (stopCommand) {
						stopping = false;
					}
					if (!closed.get() && commandGeneration == generation) {
						refresh();
						if (result != null) {
							reportError(result, false, commandGeneration);
						}
					}
				});
			}
		});
	}

	private void reportError(Throwable failure, boolean managerCallback, long observedGeneration) {
		LOGGER.log(Level.SEVERE, "CaDoodle physics failed", failure);
		onFx(() -> {
			if (!closed.get() && observedGeneration == generation
					&& (!managerCallback || (!starting && manager.getState() == State.ERROR))) {
				error.setText(resources.getString("physics.error"));
				error.setVisible(true);
				error.setManaged(true);
			}
		});
	}

	/** Reports session ownership on JavaFX; registration never emits an inactive event. */
	public void setSessionActiveListener(Consumer<Boolean> listener) {
		Objects.requireNonNull(listener, "listener");
		onFx(() -> {
			sessionActiveListener = listener;
			if (sessionActive) {
				notifySessionActive(true);
			}
		});
	}

	private void setSessionActive(boolean active) {
		if (sessionActive != active) {
			sessionActive = active;
			notifySessionActive(active);
		}
	}

	private void notifySessionActive(boolean active) {
		try {
			sessionActiveListener.accept(active);
		} catch (RuntimeException failure) {
			LOGGER.log(Level.SEVERE, "CaDoodle physics session listener failed", failure);
		}
	}

	public void stop() {
		onFx(() -> {
			if (!closed.get() && !stopping) {
				stopping = true;
				submit(manager::stop, false, true);
			}
		});
	}

	@Override
	public void close() {
		if (closed.compareAndSet(false, true)) {
			onFx(() -> {
				generation++;
				setDisable(true);
				commands.execute(() -> {
					try {
						manager.removeListener(listener);
						manager.close();
						manager.getCleanupCompletion().thenRun(() -> onFx(() -> setSessionActive(false)));
					} catch (RuntimeException failure) {
						LOGGER.log(Level.SEVERE, "Closing CaDoodle physics failed", failure);
					}
				});
				commands.shutdown();
			});
		}
	}

	private static void onFx(Runnable action) {
		if (Platform.isFxApplicationThread()) {
			action.run();
		} else {
			Platform.runLater(action);
		}
	}
}
