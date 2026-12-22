package com.neuronrobotics.bowlerstudio;

import java.awt.Graphics2D;
import java.util.Objects;
import java.util.function.BooleanSupplier;


public class SplashManager {
	private static Graphics2D splashGraphics;

	private static boolean loadFirst = true;
	private static volatile BooleanSupplier closePreventer = () -> false;
	private static volatile BooleanSupplier openPreventer = () -> false;
	private static final ThreadLocal<Integer> silentDepth = ThreadLocal.withInitial(() -> 0);

	public static void closeSplash() {
		if (silentDepth.get() > 0)
			return;
		if (!closePreventer.getAsBoolean())
			closeSplashOnFailure();
	}

	/** Closes visible and pending splashes without changing the close policy. */
	public static void closeSplashOnFailure() {
		if (silentDepth.get() > 0)
			return;
		try {
			if (BowlerStudio.splash != null && BowlerStudio.splash.isVisible())
				BowlerStudio.splash.close();
		} finally {
			splashGraphics = null;
			PsudoSplash.close();
		}
	}

	public static boolean isVisibleSplash() {
		if (BowlerStudio.splash != null)
			return BowlerStudio.splash.isVisible();
		if (!PsudoSplash.isInitialized())
			return false;
		return PsudoSplash.isVisibleSplash();
	}


	public static void renderSplashFrame(int percent, String message) {
		if (isOpeningPrevented())
			return;
		if (loadFirst) {

			initialize();
		}
		String string = percent + "% " + message;
		// com.neuronrobotics.sdk.common.Log.debug(" Splash Rendering " + percent + " "
		// + message);
		PsudoSplash current = PsudoSplash.get();
		current.setMessage(string);
		waitForUpdate(current);
	}

	public static void onLogUpdate(String message) {
		if (isOpeningPrevented())
			return;
		if (loadFirst) {

			initialize();
		}
		PsudoSplash current = PsudoSplash.get();
		current.onLogUpdate(message, null);
		waitForUpdate(current);
	}

	private static void waitForUpdate(PsudoSplash current) {
		current.updateSplash();

		// if (Platform.isFxApplicationThread())
		// throw new RuntimeException("Splash manager can not be opened from a javafx
		// thread!");
		int index = 0;
		while (!current.isClosed() && !SplashManager.isVisibleSplash()) {
			com.neuronrobotics.sdk.common.Log.debug("Waiting for splash to open before moving on");
			try {
				Thread.sleep(100);
				index++;
			} catch (InterruptedException e) {
				return;
			}
			if (index > 10)
				return;
		}
	}

	private static void initialize() {
		com.neuronrobotics.sdk.common.Log.error("No splash screen available!");

		loadFirst = false;
	}

	public static BooleanSupplier getClosePreventer() {
		return closePreventer;
	}

	public static synchronized void setClosePreventer(BooleanSupplier cp) {
		closePreventer = activePreventer(Objects.requireNonNull(cp, "closePreventer"));
	}

	/** Holds the close-preventer policy until the owning operation completes. */
	public static synchronized CloseHold preventClosing() {
		CloseHold hold = new CloseHold(closePreventer);
		closePreventer = hold;
		return hold;
	}

	private static BooleanSupplier activePreventer(BooleanSupplier preventer) {
		while (preventer instanceof CloseHold && !((CloseHold) preventer).active)
			preventer = ((CloseHold) preventer).previous;
		return preventer;
	}

	public static final class CloseHold implements BooleanSupplier, AutoCloseable {
		private final BooleanSupplier previous;
		private volatile boolean active = true;

		private CloseHold(BooleanSupplier previous) {
			this.previous = previous;
		}

		@Override
		public boolean getAsBoolean() {
			return active || previous.getAsBoolean();
		}

		@Override
		public void close() {
			synchronized (SplashManager.class) {
				if (!active)
					return;
				active = false;
				// An approval dialog may temporarily own the policy; preserve its override.
				if (closePreventer == this)
					closePreventer = activePreventer(previous);
			}
		}
	}

	public static BooleanSupplier getOpenPreventer() {
		return openPreventer;
	}

	public static synchronized void setOpenPreventer(BooleanSupplier preventer) {
		openPreventer = activeOpenPreventer(Objects.requireNonNull(preventer, "openPreventer"));
	}

	public static boolean isOpeningPrevented() {
		return silentDepth.get() > 0 || openPreventer.getAsBoolean();
	}

	/** Adds an opening condition; the returned hold may be closed from any thread. */
	public static synchronized OpenHold preventOpening(BooleanSupplier condition) {
		OpenHold hold = new OpenHold(openPreventer, Objects.requireNonNull(condition, "condition"));
		openPreventer = hold;
		return hold;
	}

	private static BooleanSupplier activeOpenPreventer(BooleanSupplier preventer) {
		while (preventer instanceof OpenHold && !((OpenHold) preventer).active)
			preventer = ((OpenHold) preventer).previous;
		return preventer;
	}

	public static final class OpenHold implements BooleanSupplier, AutoCloseable {
		private final BooleanSupplier previous;
		private final BooleanSupplier condition;
		private volatile boolean active = true;

		private OpenHold(BooleanSupplier previous, BooleanSupplier condition) {
			this.previous = previous;
			this.condition = condition;
		}

		@Override
		public boolean getAsBoolean() {
			return (active && condition.getAsBoolean()) || previous.getAsBoolean();
		}

		@Override
		public void close() {
			synchronized (SplashManager.class) {
				if (!active)
					return;
				active = false;
				// Preserve temporary dialog overrides; unwrap released holds on restoration.
				if (openPreventer == this)
					openPreventer = activeOpenPreventer(previous);
			}
		}
	}

	/** Suppresses splash writes and closes on this thread; callbacks need their own scope. */
	public static SilentScope suppressForCurrentThread() {
		silentDepth.set(silentDepth.get() + 1);
		return new SilentScope();
	}

	/** Nestable, idempotent scope; close only on the creating thread, in any order. */
	public static final class SilentScope implements AutoCloseable {
		private final Thread owner = Thread.currentThread();
		private boolean active = true;

		private SilentScope() {
		}

		@Override
		public void close() {
			if (Thread.currentThread() != owner)
				throw new IllegalStateException("SilentScope must be closed on its creating thread");
			if (!active)
				return;
			active = false;
			int remaining = silentDepth.get() - 1;
			if (remaining == 0)
				silentDepth.remove();
			else
				silentDepth.set(remaining);
		}
	}

}
