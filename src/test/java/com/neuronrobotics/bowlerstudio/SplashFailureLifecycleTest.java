package com.neuronrobotics.bowlerstudio;

import static org.junit.Assert.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import javafx.application.Platform;
import javafx.embed.swing.JFXPanel;
import org.junit.BeforeClass;
import org.junit.Ignore;
import org.junit.Test;

public class SplashFailureLifecycleTest {
	@BeforeClass
	public static void startFx() {
		new JFXPanel();
		Platform.setImplicitExit(false);
	}

	@Test
	public void failureClosesPendingSplashWithoutEvaluatingOrReplacingPolicy() throws Exception {
		BooleanSupplier previous = SplashManager.getClosePreventer();
		BooleanSupplier policy = () -> {
			throw new AssertionError("failure must bypass policy");
		};
		AtomicReference<PsudoSplash> pending = new AtomicReference<PsudoSplash>();
		try {
			SplashManager.setClosePreventer(policy);
			fx(() -> {
				pending.set(PsudoSplash.get());
				pending.get().setMessage("pending");
				SplashManager.closeSplashOnFailure();
			});
			fx(() -> {
				assertFalse(PsudoSplash.isInitialized());
				assertNull(pending.get().getPopupStage());
				pending.get().setMessage("late update");
				pending.get().updateSplash();
			});
			assertSame(policy, SplashManager.getClosePreventer());
		} finally {
			SplashManager.setClosePreventer(previous);
			fx(SplashManager::closeSplashOnFailure);
		}
	}

	@Test
	@Ignore("Opens splash windows")
	public void failureClosesVisibleSplashAndNextSplashCanOpen() throws Exception {
		BooleanSupplier previous = SplashManager.getClosePreventer();
		try {
			SplashManager.setClosePreventer(() -> true);
			fx(PsudoSplash::get);
			fx(() -> assertTrue(PsudoSplash.isVisibleSplash()));
			fx(SplashManager::closeSplash);
			fx(() -> assertTrue(PsudoSplash.isVisibleSplash()));
			SplashManager.closeSplashOnFailure();
			fx(() -> assertFalse(PsudoSplash.isVisibleSplash()));
			fx(PsudoSplash::get);
			fx(() -> assertTrue(PsudoSplash.isVisibleSplash()));
		} finally {
			SplashManager.setClosePreventer(previous);
			fx(SplashManager::closeSplashOnFailure);
		}
	}

	private static void fx(Runnable action) throws Exception {
		CountDownLatch done = new CountDownLatch(1);
		AtomicReference<Throwable> failure = new AtomicReference<Throwable>();
		Platform.runLater(() -> {
			try {
				action.run();
			} catch (Throwable thrown) {
				failure.set(thrown);
			} finally {
				done.countDown();
			}
		});
		assertTrue("FX action completed", done.await(10, TimeUnit.SECONDS));
		if (failure.get() != null)
			throw new AssertionError(failure.get());
	}
}
