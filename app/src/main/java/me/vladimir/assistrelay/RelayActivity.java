package me.vladimir.assistrelay;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import java.io.File;
import java.io.IOException;
import java.text.DateFormat;
import java.util.Date;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/** Receives the headset gesture and hands it to the assistant while the relay is visible. */
public class RelayActivity extends Activity {
    private CompletableFuture<Boolean> rootRequest;
    private boolean started;
    private boolean resumed;

    @Override
    @SuppressWarnings("unchecked")
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        rootRequest = (CompletableFuture<Boolean>) getLastNonConfigurationInstance();
        if (rootRequest != null) {
            started = true;
            observeRootRequest();
        } else if (state != null) {
            // The process died. Restoring its task is not a new headset gesture.
            finish();
        }
    }

    @Override
    public Object onRetainNonConfigurationInstance() {
        return rootRequest;
    }

    @Override
    protected void onPostResume() {
        super.onPostResume();
        resumed = true;
        if (isFinishing()) return;
        if (started) {
            handleRootResult();
            return;
        }

        started = true;
        if (Prefs.getChime(this)) ChimePlayer.play(Prefs.getLead(this));
        if (Prefs.getUseRoot(this)) {
            rootRequest = requestRootAssistant();
            observeRootRequest();
        } else {
            launchAssistant("");
        }
    }

    @Override
    protected void onPause() {
        resumed = false;
        super.onPause();
    }

    private void observeRootRequest() {
        rootRequest.thenRun(() -> runOnUiThread(this::handleRootResult));
    }

    private void handleRootResult() {
        if (rootRequest == null || !rootRequest.isDone() || isFinishing()
                || isDestroyed() || isChangingConfigurations()) return;
        if (Boolean.TRUE.equals(rootRequest.getNow(false))) {
            complete(true, "Root command accepted");
        } else if (resumed) {
            launchAssistant("Root unavailable. ");
        }
    }

    CompletableFuture<Boolean> requestRootAssistant() {
        return CompletableFuture.supplyAsync(() -> {
            Process process = null;
            try {
                process = new ProcessBuilder("su", "-c", "cmd voiceinteraction show")
                        .redirectErrorStream(true)
                        .redirectOutput(new File("/dev/null"))
                        .start();
                return process.waitFor(5, TimeUnit.SECONDS) && process.exitValue() == 0;
            } catch (IOException | SecurityException e) {
                return false;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            } finally {
                if (process != null && process.isAlive()) process.destroyForcibly();
            }
        });
    }

    private void launchAssistant(String prefix) {
        if (tryLaunch(new Intent(Intent.ACTION_ASSIST))) {
            complete(true, prefix + "System assistant requested");
            return;
        }

        String target = Prefs.getTarget(this);
        Intent fallback = getPackageManager().getLaunchIntentForPackage(target);
        if (fallback != null && tryLaunch(fallback)) {
            complete(true, prefix + "Fallback app requested (" + target + ")");
        } else {
            String message = "Could not open the assistant or fallback app.";
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
            complete(false, prefix + message);
        }
    }

    private boolean tryLaunch(Intent intent) {
        try {
            startActivity(intent);
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            return false;
        }
    }

    private void complete(boolean accepted, String message) {
        String time = DateFormat.getTimeInstance().format(new Date());
        Prefs.setLastResult(this, time + " · " + message, accepted);
        finish();
        overridePendingTransition(0, 0);
    }
}
