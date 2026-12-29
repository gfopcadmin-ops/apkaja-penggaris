package com.apkaja.penggaris;

import java.util.Locale;

/** Perhitungan penggaris layar & busur derajat (murni Java, tanpa Android). */
public class RulerLogic {

    public static final double CARD_W_MM = 85.6;   // ISO/IEC 7810 ID-1 (KTP/ATM)
    public static final double CARD_H_MM = 53.98;

    /** piksel per cm dari xdpi; fallback 160 dpi bila nilai aneh. */
    public static double defaultPxPerCm(float xdpi) {
        double v = xdpi / 2.54;
        if (xdpi < 60f || xdpi > 1200f || Double.isNaN(v)) v = 420.0 / 2.54;
        return v;
    }

    public static double pxPerCm(float xdpi, int calibPercent) {
        return defaultPxPerCm(xdpi) * calibPercent / 100.0;
    }

    public static double pxPerInch(float xdpi, int calibPercent) {
        return pxPerCm(xdpi, calibPercent) * 2.54;
    }

    public static double cm(double px, double pxPerCm) { return px / pxPerCm; }

    public static double inch(double px, double pxPerCm) { return px / pxPerCm / 2.54; }

    public static double cardWidthPx(double pxPerCm) { return CARD_W_MM / 10.0 * pxPerCm; }

    public static double cardHeightPx(double pxPerCm) { return CARD_H_MM / 10.0 * pxPerCm; }

    /** sudut busur derajat 0..180 dari titik sentuh relatif pusat (0 = kanan, 90 = atas, 180 = kiri). */
    public static double protractorAngle(float cx, float cy, float x, float y) {
        double dx = x - cx;
        double dy = cy - y; // layar: y ke bawah, ubah ke atas
        double a = Math.toDegrees(Math.atan2(dy, dx));
        if (a < 0) a = 0;
        if (a > 180) a = 180;
        return a;
    }

    public static double circleCircumference(double diameterCm) { return Math.PI * diameterCm; }

    public static double circleArea(double diameterCm) {
        double r = diameterCm / 2.0;
        return Math.PI * r * r;
    }

    public static String num(double v, int decimals) {
        return String.format(new Locale("id", "ID"), "%." + decimals + "f", v);
    }
}