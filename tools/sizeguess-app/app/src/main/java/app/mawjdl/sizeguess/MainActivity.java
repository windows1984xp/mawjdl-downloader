package app.mawjdl.sizeguess;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.net.HttpURLConnection;
import java.net.URL;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Test app for the instant size guess. Same idea as inside MawjDl. */
public class MainActivity extends Activity {
    private static final long OVERHEAD = 40_000L;
    private static final Map<String, Double> START = new LinkedHashMap<>();
    static {
        START.put("1080", 3300.0); START.put("720", 1800.0); START.put("480", 900.0);
        START.put("360", 560.0); START.put("240", 380.0); START.put("144", 230.0);
        START.put("m4a", 130.0); START.put("mp3", 160.0);
    }

    private SharedPreferences prefs;
    private EditText urlBox, qualityBox, actualBox;
    private TextView out;
    private long seconds = 0;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("guess", MODE_PRIVATE);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad * 2, pad, pad);

        urlBox = new EditText(this);
        urlBox.setHint("Paste a YouTube link");
        root.addView(urlBox);

        Button paste = new Button(this);
        paste.setText("Paste from clipboard");
        paste.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData d = cm.getPrimaryClip();
            if (d != null && d.getItemCount() > 0 && d.getItemAt(0).getText() != null) {
                urlBox.setText(d.getItemAt(0).getText().toString().trim());
            }
        });
        root.addView(paste);

        Button go = new Button(this);
        go.setText("Guess the sizes");
        go.setOnClickListener(v -> estimate());
        root.addView(go);

        TextView teachTitle = new TextView(this);
        teachTitle.setText("\nTeach it: after a real download, type the quality (1080, 720, 480, 360, 240, 144, m4a, mp3) and the real size in MB");
        root.addView(teachTitle);

        qualityBox = new EditText(this);
        qualityBox.setHint("Quality, e.g. 720");
        root.addView(qualityBox);
        actualBox = new EditText(this);
        actualBox.setHint("Real size in MB, e.g. 85");
        actualBox.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        root.addView(actualBox);

        Button teach = new Button(this);
        teach.setText("Teach it this result");
        teach.setOnClickListener(v -> teach());
        root.addView(teach);

        out = new TextView(this);
        out.setTextSize(15);
        out.setTypeface(android.graphics.Typeface.MONOSPACE);
        root.addView(out);

        ScrollView sv = new ScrollView(this);
        sv.addView(root);
        setContentView(sv);
        show();
    }

    private double rate(String key) {
        return prefs.getFloat("kbps:" + key, START.get(key).floatValue());
    }

    private int count(String key) {
        return prefs.getInt("n:" + key, 0);
    }

    private String mb(long bytes) {
        return String.format(Locale.US, "%.1f MB", bytes / 1048576.0);
    }

    private void show() {
        StringBuilder sb = new StringBuilder();
        if (seconds > 0) {
            sb.append(String.format(Locale.US, "Video length: %d:%02d\n\n", seconds / 60, seconds % 60));
            for (String k : START.keySet()) {
                long g = (long) (rate(k) * 1000.0 / 8.0 * seconds) + OVERHEAD;
                sb.append(String.format(Locale.US, "%-5s ~ %s   (learned from %d)\n",
                        k.matches("\\d+") ? k + "p" : k, mb(g), count(k)));
            }
        } else {
            sb.append("\nPaste a link and press the button.\n");
        }
        out.setText(sb.toString());
    }

    private void estimate() {
        final String url = urlBox.getText().toString().trim();
        out.setText("Looking up the video length...");
        new Thread(() -> {
            long s = 0;
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                c.setConnectTimeout(8000);
                c.setReadTimeout(10000);
                c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/124 Mobile Safari/537.36");
                c.setRequestProperty("Accept-Language", "en-US,en;q=0.9");
                c.setRequestProperty("Cookie", "CONSENT=YES+1; SOCS=CAI");
                java.io.InputStream in = c.getInputStream();
                java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
                Matcher m = Pattern.compile("\"lengthSeconds\":\"(\\d+)\"").matcher(bo.toString("UTF-8"));
                if (m.find()) s = Long.parseLong(m.group(1));
            } catch (Exception ignored) {
            }
            final long result = s;
            runOnUiThread(() -> {
                seconds = result;
                if (result <= 0) out.setText("Could not read the video length. Check the link and your internet.");
                else show();
            });
        }).start();
    }

    private void teach() {
        String key = qualityBox.getText().toString().trim().toLowerCase(Locale.ROOT).replace("p", "");
        if (!START.containsKey(key) || seconds < 20) {
            out.setText("First guess a video, then type a quality like 720 or m4a.");
            return;
        }
        double real;
        try {
            real = Double.parseDouble(actualBox.getText().toString().trim());
        } catch (Exception e) {
            out.setText("Type the real size in MB.");
            return;
        }
        long bytes = (long) (real * 1048576.0);
        double realRate = Math.max(1, bytes - OVERHEAD) * 8.0 / 1000.0 / seconds;
        int n = count(key);
        double weight = 1.0 / Math.min(n + 1, 8);
        double updated = rate(key) + (realRate - rate(key)) * weight;
        prefs.edit().putFloat("kbps:" + key, (float) updated).putInt("n:" + key, n + 1).apply();
        show();
    }
}
