package me.vladimir.assistrelay;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * Receives ACTION_VOICE_COMMAND from LibrePods and closes its window immediately.
 * A worker thread plays the chime and runs
 * `cmd voiceinteraction show` with root, retrying on failure.
 * If the commands fail, try ACTION_ASSIST and then the fallback app.
 */
public class RelayActivity extends Activity {

    private static final String COMMAND = "cmd voiceinteraction show";
    private static final int ATTEMPTS = 3;
    private static final int SECOND_COMMAND_DELAY_MS = 400;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final Context app = getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                work(app);
            }
        }).start();
        finish();
        overridePendingTransition(0, 0);
    }

    private static void work(final Context app) {
        // Let Bluetooth wake up before playing the two tones.
        if (Prefs.getChime(app)) {
            int lead = Prefs.getLead(app);
            ChimePlayer.play(lead);
            sleep(lead);
        }

        Result r = null;
        int used = 0;
        for (int i = 1; i <= ATTEMPTS; i++) {
            used = i;
            r = runAsRoot(COMMAND);
            if (r.exit == 0) break;
            sleep(250);
        }

        // Send a follow-up command after 400 ms.
        sleep(SECOND_COMMAND_DELAY_MS);
        Result r2 = runAsRoot(COMMAND);

        String stamp = new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date());
        Prefs.setLastLog(app, stamp + " | exit code " + r.exit + " | attempts " + used
                + (r.out.isEmpty() ? "" : " | " + r.out)
                + " | second exit code " + r2.exit);

        // Use the fallback only if both command results indicate failure.
        if (r.exit != 0 && r2.exit != 0) {
            new Handler(Looper.getMainLooper()).post(new Runnable() {
                @Override
                public void run() {
                    fallback(app);
                }
            });
        }
    }

    private static final class Result {
        final int exit;
        final String out;

        Result(int exit, String out) {
            this.exit = exit;
            this.out = out;
        }
    }

    /** Run the command via su with a five-second timeout. */
    private static Result runAsRoot(String cmd) {
        Process p = null;
        try {
            p = new ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start();
            if (!p.waitFor(5, TimeUnit.SECONDS)) {
                p.destroy();
                return new Result(-2, "timed out");
            }
            StringBuilder sb = new StringBuilder();
            BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String line;
            while ((line = br.readLine()) != null && sb.length() < 200) {
                sb.append(line).append(' ');
            }
            return new Result(p.exitValue(), sb.toString().trim());
        } catch (Exception e) {
            return new Result(-1, String.valueOf(e.getMessage()));
        } finally {
            if (p != null) p.destroy();
        }
    }

    private static void sleep(int ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ignored) {
            // Continue without waiting.
        }
    }

    private static void fallback(Context app) {
        // Android resolves ACTION_ASSIST because the relay does not register for it.
        try {
            app.startActivity(new Intent(Intent.ACTION_ASSIST).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return;
        } catch (ActivityNotFoundException | SecurityException ignored) {
            // Try opening the selected app.
        }
        Intent launch = app.getPackageManager().getLaunchIntentForPackage(Prefs.getTarget(app));
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            app.startActivity(launch);
        } else {
            Toast.makeText(app, "Could not open the assistant or find the fallback app.", Toast.LENGTH_LONG).show();
        }
    }
}
