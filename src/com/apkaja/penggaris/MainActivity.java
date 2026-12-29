package com.apkaja.penggaris;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

/**
 * Penggaris Layar - APK Aja (com.apkaja.penggarislayar)
 * Penggaris cm/inci dengan kalibrasi + panduan kartu KTP/ATM, busur derajat interaktif 0-180,
 * dan pembanding diameter lingkaran. Tanpa iklan, tanpa izin, tanpa internet.
 */
public class MainActivity extends Activity {

    private static final int BG = 0xFF081426;
    private static final int CARD = 0xFF10233D;
    private static final int PANEL = 0xFF0A1A30;
    private static final int ACCENT = 0xFF4CC9F0;
    private static final int GOLD = 0xFFF5CD69;
    private static final int TEXT = 0xFFF2F8FF;
    private static final int MUTED = 0xFF93AFCF;
    private static final int GREEN = 0xFF4ADE80;

    private SharedPreferences prefs;
    private boolean inch = false;
    private int calib = 100;
    private boolean showCard = true;
    private int diaTenths = 50; // 5,0 cm

    private RulerView rulerView;
    private ProtractorView protractorView;
    private CircleView circleView;
    private TextView tvCalib, tvAngle, tvCircle, tvModeCm, tvModeIn, tvCardToggle;

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private GradientDrawable round(int fill, int stroke, float r) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(fill);
        g.setCornerRadius(dp(r));
        if (stroke != 0) g.setStroke(dp(1.2f), stroke);
        return g;
    }

    private TextView label(String s, int color, float size, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(color);
        t.setTextSize(size);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(round(CARD, 0, 22));
        c.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(12);
        c.setLayoutParams(lp);
        return c;
    }

    private double pxPerCm() {
        return RulerLogic.pxPerCm(getResources().getDisplayMetrics().xdpi, calib);
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("penggaris", MODE_PRIVATE);
        inch = prefs.getBoolean("inch", false);
        calib = prefs.getInt("calib", 100);
        showCard = prefs.getBoolean("card", true);
        diaTenths = prefs.getInt("dia", 50);

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(BG);
        sv.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(26), dp(16), dp(24));
        sv.addView(root);

        root.addView(label("Penggaris Layar", GOLD, 23, true));
        root.addView(label("Penggaris cm & inci + busur derajat + kalibrasi kartu \u2022 offline, tanpa izin", MUTED, 12, false));

        // ---- Kartu 1: penggaris ----
        LinearLayout c1 = card();
        root.addView(c1);
        c1.addView(label("1. Penggaris", GOLD, 15, true));

        LinearLayout modeRow = new LinearLayout(this);
        modeRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams mr = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mr.topMargin = dp(8);
        c1.addView(modeRow, mr);
        tvModeCm = label("cm", TEXT, 14, true);
        tvModeIn = label("inci", TEXT, 14, true);
        for (TextView m : new TextView[]{tvModeCm, tvModeIn}) {
            m.setGravity(Gravity.CENTER);
            m.setPadding(dp(4), dp(9), dp(4), dp(9));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            lp.rightMargin = dp(6);
            modeRow.addView(m, lp);
        }
        tvCardToggle = label("Panduan kartu: AKTIF", TEXT, 14, true);
        tvCardToggle.setGravity(Gravity.CENTER);
        tvCardToggle.setPadding(dp(4), dp(9), dp(4), dp(9));
        LinearLayout.LayoutParams ctlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.6f);
        modeRow.addView(tvCardToggle, ctlp);
        tvModeCm.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { setUnit(false); } });
        tvModeIn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { setUnit(true); } });
        tvCardToggle.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showCard = !showCard;
                prefs.edit().putBoolean("card", showCard).apply();
                updateModeButtons();
                rulerView.invalidate();
            }
        });

        rulerView = new RulerView();
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(290));
        rlp.topMargin = dp(10);
        c1.addView(rulerView, rlp);

        tvCalib = label("", MUTED, 12, false);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = dp(8);
        c1.addView(tvCalib, clp);

        SeekBar sbCalib = new SeekBar(this);
        sbCalib.setMax(40); // 80..120%
        sbCalib.setProgress(calib - 80);
        c1.addView(sbCalib);
        sbCalib.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                calib = 80 + p;
                prefs.edit().putInt("calib", calib).apply();
                updateCalibText();
                rulerView.invalidate();
                circleView.invalidate();
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        TextView tip = label("Kalibrasi: letakkan kartu KTP/ATM asli di atas kotak panduan, geser slider sampai ukurannya pas. Nilai kalibrasi disimpan otomatis.", MUTED, 11.5f, false);
        tip.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = dp(4);
        c1.addView(tip, tlp);

        // ---- Kartu 2: busur derajat ----
        LinearLayout c2 = card();
        root.addView(c2);
        c2.addView(label("2. Busur derajat (0\u2013180\u00B0)", GOLD, 15, true));
        tvAngle = label("Sudut: 45,0\u00B0", ACCENT, 20, true);
        tvAngle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        alp.topMargin = dp(6);
        c2.addView(tvAngle, alp);
        protractorView = new ProtractorView();
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(250));
        plp.topMargin = dp(6);
        c2.addView(protractorView, plp);
        TextView ptip = label("Sentuh dan geser di area busur untuk mengubah sudut. 0\u00B0 di kanan, 90\u00B0 di atas, 180\u00B0 di kiri.", MUTED, 11.5f, false);
        LinearLayout.LayoutParams ptlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ptlp.topMargin = dp(4);
        c2.addView(ptip, ptlp);

        // ---- Kartu 3: lingkaran ----
        LinearLayout c3 = card();
        root.addView(c3);
        c3.addView(label("3. Pembanding diameter lingkaran", GOLD, 15, true));
        circleView = new CircleView();
        LinearLayout.LayoutParams cylp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(210));
        cylp.topMargin = dp(8);
        c3.addView(circleView, cylp);
        tvCircle = label("", ACCENT, 13.5f, true);
        tvCircle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams cvlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cvlp.topMargin = dp(6);
        c3.addView(tvCircle, cvlp);
        SeekBar sbDia = new SeekBar(this);
        sbDia.setMax(145); // 0,5 .. 15,0 cm
        sbDia.setProgress(diaTenths - 5);
        LinearLayout.LayoutParams sblp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sblp.topMargin = dp(4);
        c3.addView(sbDia, sblp);
        sbDia.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                diaTenths = p + 5;
                prefs.edit().putInt("dia", diaTenths).apply();
                updateCircleText();
                circleView.invalidate();
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });

        // ---- Catatan ----
        LinearLayout c4 = card();
        root.addView(c4);
        c4.addView(label("Catatan", TEXT, 14, true));
        TextView n = label("\u2022 Skala awal memakai DPI layar yang dilaporkan sistem (xdpi \u00F7 2,54). Karena angka DPI pabrikan kadang tidak tepat, selalu kalibrasi dengan kartu KTP/ATM (ukuran standar 85,60 \u00D7 53,98 mm).\n"
                + "\u2022 Penggaris horizontal: angka 0 di kiri atas layar. Penggaris vertikal: angka 0 di kiri atas layar. Satuan bisa diganti cm atau inci.\n"
                + "\u2022 Hasil pengukuran adalah perkiraan visual \u2014 jangan dipakai untuk pekerjaan teknik yang menuntut presisi tinggi.\n"
                + "\u2022 Semua pengaturan (satuan, kalibrasi, diameter) hanya disimpan di HP ini.", MUTED, 12.5f, false);
        n.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = dp(6);
        c4.addView(n, nlp);

        TextView footer = label("APK Aja \u2022 apkaja.com \u2022 v1.0.0", 0xFF4F6E96, 11, false);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        flp.topMargin = dp(18);
        root.addView(footer, flp);

        setContentView(sv);
        updateModeButtons();
        updateCalibText();
        updateCircleText();
    }

    private void setUnit(boolean toInch) {
        inch = toInch;
        prefs.edit().putBoolean("inch", inch).apply();
        updateModeButtons();
        updateCalibText();
        updateCircleText();
        rulerView.invalidate();
        circleView.invalidate();
    }

    private void updateModeButtons() {
        tvModeCm.setBackground(round(inch ? PANEL : ACCENT, 0, 11));
        tvModeCm.setTextColor(inch ? MUTED : 0xFF06121F);
        tvModeIn.setBackground(round(inch ? ACCENT : PANEL, 0, 11));
        tvModeIn.setTextColor(inch ? 0xFF06121F : MUTED);
        tvCardToggle.setBackground(round(showCard ? 0xFF2B6CB0 : PANEL, 0, 11));
        tvCardToggle.setTextColor(showCard ? TEXT : MUTED);
        tvCardToggle.setText(showCard ? "Panduan kartu: AKTIF" : "Panduan kartu: NONAKTIF");
    }

    private void updateCalibText() {
        double cm = RulerLogic.pxPerCm(getResources().getDisplayMetrics().xdpi, calib);
        tvCalib.setText("Kalibrasi " + calib + "%  \u2022  1 cm = " + RulerLogic.num(cm, 1) + " px  \u2022  1 inci = " + RulerLogic.num(cm * 2.54, 1) + " px  \u2022  DPI sistem " + RulerLogic.num(getResources().getDisplayMetrics().xdpi, 0));
    }

    private void updateCircleText() {
        double cm = diaTenths / 10.0;
        String s = "\u00D8 " + RulerLogic.num(cm, 1) + " cm (" + RulerLogic.num(cm / 2.54, 2) + " inci)  \u2022  keliling " + RulerLogic.num(RulerLogic.circleCircumference(cm), 2) + " cm  \u2022  luas " + RulerLogic.num(RulerLogic.circleArea(cm), 2) + " cm\u00B2";
        tvCircle.setText(s);
    }

    // ======================= Penggaris =======================

    private class RulerView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rf = new RectF();

        RulerView() {
            super(MainActivity.this);
            t.setTypeface(Typeface.DEFAULT_BOLD);
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            float d = getResources().getDisplayMetrics().density;
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
            p.setColor(PANEL);
            c.drawRoundRect(new RectF(0, 0, w, h), dp(14), dp(14), p);

            double ppc = pxPerCm();
            double unitPx = inch ? ppc * 2.54 : ppc;
            int sub = inch ? 16 : 10;       // pembagian per satuan: 1/16 inci atau 1 mm
            int mid = inch ? 2 : 5;         // tanda tengah (1/2 inci atau 5 mm)

            // ---- penggaris horizontal ----
            float hy = 0; // menempel atas
            float rulerW = w;
            int total = (int) Math.floor(rulerW / unitPx);
            p.setColor(0xFF16304F);
            c.drawRect(0, hy, w, hy + 44 * d, p);
            p.setStrokeWidth(1.6f * d);
            for (int i = 0; i <= total * sub + sub; i++) {
                float x = (float) (i * unitPx / sub);
                if (x > w - 2 * d) break;
                boolean major = i % sub == 0;
                boolean half = !inch && (i % mid == 0);
                if (!inch && !major && i % 5 != 0 && i % 1 != 0) continue;
                float len = major ? 22 * d : (half ? 15 * d : (inch ? 9 * d : 11 * d));
                p.setColor(major ? ACCENT : 0xFF7FA6CF);
                c.drawLine(x, hy, x, hy + len, p);
                if (major) {
                    t.setColor(TEXT);
                    t.setTextSize(11 * d);
                    t.setTextAlign(Paint.Align.LEFT);
                    c.drawText("" + (i / sub), x + 3 * d, hy + 38 * d, t);
                }
            }
            // ---- penggaris vertikal ----
            p.setColor(0xFF16304F);
            c.drawRect(0, hy + 44 * d, 44 * d, h, p);
            int totalV = (int) Math.floor((h - 44 * d) / unitPx);
            for (int i = 0; i <= totalV * sub + sub; i++) {
                float y = (float) (hy + 44 * d + i * unitPx / sub);
                if (y > h - 2 * d) break;
                boolean major = i % sub == 0;
                boolean half = i % mid == 0;
                float len = major ? 22 * d : (half ? 15 * d : (inch ? 9 * d : 11 * d));
                p.setColor(major ? ACCENT : 0xFF7FA6CF);
                c.drawLine(0, y, len, y, p);
                if (major) {
                    c.save();
                    c.rotate(-90, 30 * d, y);
                    t.setColor(TEXT);
                    t.setTextSize(11 * d);
                    t.setTextAlign(Paint.Align.LEFT);
                    c.drawText("" + (i / sub), 30 * d, y - 3 * d, t);
                    c.restore();
                }
            }

            // ---- panduan kartu KTP/ATM ----
            if (showCard) {
                float cw = (float) RulerLogic.cardWidthPx(ppc);
                float chh = (float) RulerLogic.cardHeightPx(ppc);
                float ccx = w * 0.60f, ccy = h * 0.66f;
                float scale = 1f;
                float maxW = w - 44 * d - 24 * d;
                float maxH = h - 44 * d - 24 * d;
                if (cw > maxW) scale = Math.min(scale, maxW / cw);
                if (chh > maxH) scale = Math.min(scale, maxH / chh);
                cw *= scale; chh *= scale;
                rf.set(ccx - cw / 2, ccy - chh / 2, ccx + cw / 2, ccy + chh / 2);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2.2f * d);
                p.setColor(GOLD);
                c.drawRoundRect(rf, 12 * d * scale, 12 * d * scale, p);
                p.setStyle(Paint.Style.FILL);
                t.setColor(GOLD);
                t.setTextSize(11 * d);
                t.setTextAlign(Paint.Align.CENTER);
                c.drawText("Kartu KTP/ATM 85,6 \u00D7 53,98 mm" + (scale < 0.999f ? " (diperkecil)" : ""), ccx, rf.bottom + 16 * d, t);
                c.drawText("cocokkan dengan kartu asli \u2192 geser slider kalibrasi", ccx, rf.bottom + 31 * d, t);
            }

            // petunjuk satuan
            t.setColor(MUTED);
            t.setTextSize(11 * d);
            t.setTextAlign(Paint.Align.RIGHT);
            c.drawText(inch ? "satuan: inci (1/16\")" : "satuan: cm (1 mm)", w - 10 * d, h - 8 * d, t);
        }
    }

    // ======================= Busur derajat =======================

    private class ProtractorView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rf = new RectF();
        private float angle = 45f;

        ProtractorView() {
            super(MainActivity.this);
            t.setTypeface(Typeface.DEFAULT_BOLD);
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            float d = getResources().getDisplayMetrics().density;
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
            p.setColor(PANEL);
            c.drawRoundRect(new RectF(0, 0, w, h), dp(14), dp(14), p);

            float cx = w / 2f;
            float cy = h - 22 * d;
            float r = Math.min(w / 2f - 14 * d, h - 40 * d);

            // badan busur
            rf.set(cx - r, cy - r, cx + r, cy + r);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF142A46);
            c.drawArc(rf, 180, 180, true, p);

            // sisi luar
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2f * d);
            p.setColor(0xFF4C6FA0);
            c.drawArc(rf, 180, 180, false, p);

            // garis alas
            c.drawLine(cx - r, cy, cx + r, cy, p);

            // skala tiap 5 derajat
            for (int a = 0; a <= 180; a += 5) {
                double rad = Math.toRadians(a);
                float cos = (float) Math.cos(rad), sin = (float) Math.sin(rad);
                boolean major = a % 30 == 0;
                boolean mid = a % 10 == 0;
                float len = major ? 20 * d : (mid ? 13 * d : 8 * d);
                float x1 = cx + cos * r, y1 = cy - sin * r;
                float x2 = cx + cos * (r - len), y2 = cy - sin * (r - len);
                p.setColor(major ? 0xFFDCEBFF : 0xFF6C8DB6);
                p.setStrokeWidth((major ? 2f : 1.3f) * d);
                c.drawLine(x1, y1, x2, y2, p);
                if (a % 30 == 0) {
                    t.setColor(TEXT);
                    t.setTextSize(11.5f * d);
                    t.setTextAlign(Paint.Align.CENTER);
                    float tx = cx + cos * (r - 32 * d);
                    float ty = cy - sin * (r - 32 * d) + 4 * d;
                    c.drawText("" + a, tx, ty, t);
                }
            }

            // sektor sudut terpilih
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x334CC9F0);
            c.drawArc(rf, 0 - angle, angle, true, p);

            // lengan sudut
            double ar = Math.toRadians(angle);
            float ex = cx + (float) Math.cos(ar) * r;
            float ey = cy - (float) Math.sin(ar) * r;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(3f * d);
            p.setColor(GREEN);
            c.drawLine(cx, cy, ex, ey, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(GREEN);
            c.drawCircle(cx, cy, 6 * d, p);

            // bacaan sudut
            t.setColor(GREEN);
            t.setTextSize(15 * d);
            t.setTextAlign(Paint.Align.CENTER);
            c.drawText(RulerLogic.num(angle, 1) + "\u00B0", cx, cy - 14 * d, t);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            int act = e.getActionMasked();
            if (act == MotionEvent.ACTION_DOWN || act == MotionEvent.ACTION_MOVE) {
                float w = getWidth(), h = getHeight();
                float cx = w / 2f;
                float cy = h - 22 * getResources().getDisplayMetrics().density;
                float x = e.getX(), y = e.getY();
                // hanya tanggapi area atas setengah lingkaran
                double a = RulerLogic.protractorAngle(cx, cy, x, y);
                if (y <= cy + 12 * getResources().getDisplayMetrics().density) {
                    angle = (float) a;
                    tvAngle.setText("Sudut: " + RulerLogic.num(angle, 1) + "\u00B0");
                    invalidate();
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                return true;
            }
            if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL) {
                getParent().requestDisallowInterceptTouchEvent(false);
                return true;
            }
            return true;
        }
    }

    // ======================= Lingkaran =======================

    private class CircleView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);

        CircleView() {
            super(MainActivity.this);
            t.setTypeface(Typeface.DEFAULT_BOLD);
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            float d = getResources().getDisplayMetrics().density;
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
            p.setColor(PANEL);
            c.drawRoundRect(new RectF(0, 0, w, h), dp(14), dp(14), p);

            double ppc = pxPerCm();
            float diaPx = (float) (diaTenths / 10.0 * ppc);
            float maxDia = Math.min(w, h) - 30 * d;
            boolean scaled = false;
            if (diaPx > maxDia) { diaPx = maxDia; scaled = true; }
            float cx = w / 2f, cy = h / 2f, r = diaPx / 2f;

            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.5f * d);
            p.setColor(ACCENT);
            c.drawCircle(cx, cy, r, p);

            // garis diameter + panah
            p.setStrokeWidth(1.8f * d);
            p.setColor(GOLD);
            c.drawLine(cx - r, cy, cx + r, cy, p);
            p.setStyle(Paint.Style.FILL);
            pathArrow(c, cx - r, cy, 1, d);
            pathArrow(c, cx + r, cy, -1, d);
            p.setColor(0x334CC9F0);
            c.drawCircle(cx, cy, r, p);

            t.setColor(TEXT);
            t.setTextSize(13 * d);
            t.setTextAlign(Paint.Align.CENTER);
            String s = "\u00D8 " + RulerLogic.num(diaTenths / 10.0, 1) + " cm" + (scaled ? " (diperkecil)" : "");
            c.drawText(s, cx, cy - 6 * d, t);
            t.setColor(MUTED);
            t.setTextSize(10.5f * d);
            c.drawText(RulerLogic.num(diaTenths / 10.0 / 2.54, 2) + " inci", cx, cy + 12 * d, t);
        }

        private void pathArrow(Canvas c, float x, float y, int dir, float d) {
            android.graphics.Path pth = new android.graphics.Path();
            pth.moveTo(x, y);
            pth.lineTo(x + dir * 9 * d, y - 5 * d);
            pth.lineTo(x + dir * 9 * d, y + 5 * d);
            pth.close();
            c.drawPath(pth, p);
        }
    }
}