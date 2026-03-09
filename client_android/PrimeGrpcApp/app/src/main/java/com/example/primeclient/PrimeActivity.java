package com.example.primeclient;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Single-activity UI.
 * Three card sections, one per RPC. Results displayed in a scrollable TextView.
 * All gRPC calls are dispatched to a background thread pool; results are posted
 * back to the main thread via runOnUiThread().
 */
public class PrimeActivity extends AppCompatActivity {

    // ── Background executor (replaces deprecated AsyncTask) ───────
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    // ── Views: CheckPrime section ─────────────────────────────────
    private EditText  etCheckNumber;
    private Button    btnCheckPrime;

    // ── Views: GetFirstPrimes section ─────────────────────────────
    private EditText  etCount;
    private Button    btnFirstPrimes;

    // ── Views: GetPrimesInRange section ───────────────────────────
    private EditText  etMin, etMax;
    private Button    btnRange;

    // ── Views: shared result area ─────────────────────────────────
    private TextView    tvResult;
    private ProgressBar progressBar;

    // ── Lifecycle ─────────────────────────────────────────────────

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_prime);

        bindViews();
        setListeners();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        GrpcClient.get().shutdown();
        executor.shutdown();
    }

    // ── View binding ──────────────────────────────────────────────

    private void bindViews() {
        etCheckNumber  = findViewById(R.id.etCheckNumber);
        btnCheckPrime  = findViewById(R.id.btnCheckPrime);

        etCount        = findViewById(R.id.etCount);
        btnFirstPrimes = findViewById(R.id.btnFirstPrimes);

        etMin          = findViewById(R.id.etMin);
        etMax          = findViewById(R.id.etMax);
        btnRange       = findViewById(R.id.btnRange);

        tvResult       = findViewById(R.id.tvResult);
        progressBar    = findViewById(R.id.progressBar);
    }

    // ── Listeners ─────────────────────────────────────────────────

    private void setListeners() {

        // --- 1. CheckPrime ---
        btnCheckPrime.setOnClickListener(v -> {
            String raw = etCheckNumber.getText().toString().trim();
            if (TextUtils.isEmpty(raw)) { toast("Enter a number"); return; }
            long n;
            try { n = Long.parseLong(raw); } catch (NumberFormatException e) { toast("Invalid number"); return; }

            runGrpc("Checking " + n + "...", () -> {
                GrpcClient.CheckPrimeResult res = GrpcClient.get().checkPrime(n);
                if (res.isPrime) {
                    return "✓ " + n + " is PRIME";
                } else {
                    return "✗ " + n + " is NOT prime\n\nFactorization:\n  " + res.factorization;
                }
            });
        });

        // --- 2. GetFirstPrimes ---
        btnFirstPrimes.setOnClickListener(v -> {
            String raw = etCount.getText().toString().trim();
            if (TextUtils.isEmpty(raw)) { toast("Enter a count"); return; }
            int count;
            try { count = Integer.parseInt(raw); } catch (NumberFormatException e) { toast("Invalid count"); return; }
            if (count <= 0) { toast("Count must be > 0"); return; }
            if (count > 10000) { toast("Max 10 000 to avoid timeout"); return; }

            final int c = count;
            runGrpc("Fetching first " + c + " primes...", () -> {
                List<Long> primes = GrpcClient.get().getFirstPrimes(c);
                StringBuilder sb = new StringBuilder("First " + c + " prime(s):\n\n");
                for (int i = 0; i < primes.size(); i++) {
                    sb.append(primes.get(i));
                    if (i < primes.size() - 1) sb.append(",  ");
                    if ((i + 1) % 8 == 0) sb.append("\n");
                }
                return sb.toString();
            });
        });

        // --- 3. GetPrimesInRange (streaming) ---
        btnRange.setOnClickListener(v -> {
            String rawMin = etMin.getText().toString().trim();
            String rawMax = etMax.getText().toString().trim();
            if (TextUtils.isEmpty(rawMin) || TextUtils.isEmpty(rawMax)) { toast("Enter min and max"); return; }
            long min, max;
            try {
                min = Long.parseLong(rawMin);
                max = Long.parseLong(rawMax);
            } catch (NumberFormatException e) { toast("Invalid range values"); return; }
            if (min > max)  { toast("Min must be ≤ max"); return; }
            if (max - min > 1_000_000) { toast("Range too large (max 1 000 000)"); return; }

            final long lo = min, hi = max;
            runGrpc("Streaming primes in [" + lo + ", " + hi + "]...", () -> {
                List<Long> primes = GrpcClient.get().getPrimesInRange(lo, hi);
                if (primes.isEmpty()) {
                    return "No primes found in [" + lo + ", " + hi + "]";
                }
                StringBuilder sb = new StringBuilder(
                        "Primes in [" + lo + ", " + hi + "]  (" + primes.size() + " found):\n\n");
                for (int i = 0; i < primes.size(); i++) {
                    sb.append(primes.get(i));
                    if (i < primes.size() - 1) sb.append(",  ");
                    if ((i + 1) % 8 == 0) sb.append("\n");
                }
                return sb.toString();
            });
        });
    }

    // ── gRPC dispatcher ───────────────────────────────────────────

    /** Callable that may throw (used for gRPC calls). */
    interface GrpcCallable { String call() throws Exception; }

    /**
     * Shows a loading state, runs {@code callable} on the background executor,
     * then posts the result (or error) to tvResult on the main thread.
     */
    private void runGrpc(String loadingMsg, GrpcCallable callable) {
        setLoading(true, loadingMsg);
        executor.submit(() -> {
            String result;
            try {
                result = callable.call();
            } catch (Exception e) {
                result = "⚠ Error: " + e.getMessage();
            }
            final String finalResult = result;
            runOnUiThread(() -> {
                setLoading(false, null);
                tvResult.setText(finalResult);
            });
        });
    }

    // ── UI helpers ────────────────────────────────────────────────

    private void setLoading(boolean loading, String msg) {
        progressBar.setVisibility(loading ? View.VISIBLE  : View.GONE);
        btnCheckPrime .setEnabled(!loading);
        btnFirstPrimes.setEnabled(!loading);
        btnRange      .setEnabled(!loading);
        if (loading && msg != null) tvResult.setText(msg);
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}
