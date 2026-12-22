package com.neuronrobotics.bowlerstudio.creature;

import java.io.File;
import java.util.Locale;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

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
	private final ResourceBundle resources;
	private final Button start;
	private final Button pause;
	private final Button step;
	private final Button stop;
	private final Label status = new Label();
	private final Label error = new Label();
	private final AtomicBoolean closed = new AtomicBoolean();
	private final CaDoodlePhysicsManager.Listener listener = new CaDoodlePhysicsManager.Listener() {
		@Override
		public void onStateChanged(State state) {
			onFx(() -> {
				if (!closed.get()) {
					render(manager.getState());
				}
			});
		}

		@Override
		public void onError(Throwable failure) {
			reportError(failure, true);
		}
	};

	public CaDoodlePhysicsControls(CaDoodleFile file, ResourceBundle resources) {
		this(new CaDoodlePhysicsManager(Objects.requireNonNull(file, "file"),
				new File(ScriptingEngine.getWorkspace(), "physics-cadoodle-" + UUID.randomUUID())), resources);
	}

	CaDoodlePhysicsControls(CaDoodlePhysicsManager manager, ResourceBundle resources) {
		this.manager = Objects.requireNonNull(manager, "manager");
		this.resources = Objects.requireNonNull(resources, "resources");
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
		start.setOnAction(event -> invoke(() -> {
			if (manager.getState() == State.PAUSED) {
				manager.resume();
			} else {
				manager.start();
			}
		}));
		pause.setOnAction(event -> invoke(manager::pause));
		step.setOnAction(event -> invoke(manager::step));
		stop.setOnAction(event -> stop());
		manager.addListener(listener);
		render(manager.getState());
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

	private void render(State state) {
		start.setText(resources.getString(state == State.PAUSED ? "physics.resume" : "physics.start"));
		start.setDisable(state != State.STOPPED && state != State.PAUSED && state != State.ERROR);
		pause.setDisable(state != State.RUNNING);
		step.setDisable(state != State.PAUSED);
		stop.setDisable(state == State.STOPPED);
		status.setText(resources.getString("physics.status." + state.name().toLowerCase(Locale.ROOT)));
		if (state != State.ERROR) {
			error.setVisible(false);
			error.setManaged(false);
		}
	}

	private void invoke(Runnable action) {
		if (closed.get()) {
			return;
		}
		try {
			action.run();
		} catch (RuntimeException failure) {
			reportError(failure, false);
		}
	}

	private void reportError(Throwable failure, boolean managerCallback) {
		LOGGER.log(Level.SEVERE, "CaDoodle physics failed", failure);
		onFx(() -> {
			if (!closed.get() && (!managerCallback || manager.getState() == State.ERROR)) {
				error.setText(resources.getString("physics.error"));
				error.setVisible(true);
				error.setManaged(true);
			}
		});
	}

	public void stop() {
		invoke(manager::stop);
	}

	@Override
	public void close() {
		if (closed.compareAndSet(false, true)) {
			manager.removeListener(listener);
			try {
				manager.close();
			} catch (RuntimeException failure) {
				LOGGER.log(Level.SEVERE, "Closing CaDoodle physics failed", failure);
			}
			onFx(() -> setDisable(true));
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
