package me.vladimir.assistrelay;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.os.Looper;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class RelayActivityTest {
    public static class RecordingRelay extends RelayActivity {
        final List<Intent> requests = new ArrayList<>();
        final CompletableFuture<Boolean> rootResult = new CompletableFuture<>();
        int rootCalls;
        boolean rejectAssistant;
        boolean rejectFallback;

        @Override
        CompletableFuture<Boolean> requestRootAssistant() {
            rootCalls++;
            return rootResult;
        }

        @Override
        public void startActivity(Intent intent) {
            assertFalse("Relay finished before dispatch", isFinishing());
            requests.add(intent);
            if (Intent.ACTION_ASSIST.equals(intent.getAction())) {
                if (rejectAssistant) throw new ActivityNotFoundException();
            } else if (rejectFallback) {
                throw new SecurityException();
            }
        }
    }

    private Context app;
    private ActivityController<RecordingRelay> controller;
    private RecordingRelay relay;

    @Before
    public void setUp() {
        app = RuntimeEnvironment.getApplication();
        Prefs.setChime(app, false);
        controller = Robolectric.buildActivity(RecordingRelay.class);
        relay = controller.get();
    }

    @Test
    public void defaultGestureRequestsSystemAssistantAndSkipsRoot() {
        controller.setup();
        assertEquals(0, relay.rootCalls);
        assertEquals(1, relay.requests.size());
        assertEquals(Intent.ACTION_ASSIST, relay.requests.get(0).getAction());
        assertTrue(relay.isFinishing());
        assertEquals(Boolean.TRUE, Prefs.lastRequestAccepted(app));
    }

    @Test
    public void successfulRootRequestRunsOnceAndDoesNotLaunchAnotherAssistant() {
        Prefs.setUseRoot(app, true);
        controller.setup();
        assertFalse(relay.isFinishing());
        relay.rootResult.complete(true);
        shadowOf(Looper.getMainLooper()).idle();
        assertEquals(1, relay.rootCalls);
        assertTrue(relay.requests.isEmpty());
        assertTrue(relay.isFinishing());
        assertEquals(Boolean.TRUE, Prefs.lastRequestAccepted(app));
    }

    @Test
    public void deniedRootWaitsForForegroundThenRecordsAcceptedAssistantRequest() {
        Prefs.setUseRoot(app, true);
        controller.setup().pause();
        relay.rootResult.complete(false);
        shadowOf(Looper.getMainLooper()).idle();
        assertTrue(relay.requests.isEmpty());
        controller.resume();
        assertEquals(1, relay.rootCalls);
        assertEquals(1, relay.requests.size());
        assertTrue(Prefs.getLastLog(app).contains("System assistant requested"));
        assertEquals(Boolean.TRUE, Prefs.lastRequestAccepted(app));
    }

    @Test
    public void unavailableAssistantOpensSelectedLaunchablePackage() {
        Prefs.setTarget(app, app.getPackageName());
        relay.rejectAssistant = true;
        controller.setup();
        assertEquals(2, relay.requests.size());
        assertEquals(app.getPackageName(), relay.requests.get(1).getComponent().getPackageName());
        assertEquals(Boolean.TRUE, Prefs.lastRequestAccepted(app));
    }

    @Test
    public void recordsFailureWhenSelectedPackageCannotBeLaunched() {
        Prefs.setTarget(app, app.getPackageName());
        relay.rejectAssistant = true;
        relay.rejectFallback = true;
        controller.setup();
        assertEquals(2, relay.requests.size());
        assertEquals(Boolean.FALSE, Prefs.lastRequestAccepted(app));
        assertTrue(relay.isFinishing());
    }
}
