package com.axclient;

public class Settings {
    public static boolean killAura = false;
    public static double reach = 3.0;      // 3.0 - 6.0
    public static boolean jump = false;    // önce zıpla, kritik vur
    public static boolean target = false;  // crosshair en yakın oyuncuyu takip eder
    public static int distance = 10;       // 10 - 20 (20 = chunk / render distance modu)
    public static boolean targetEsp = false;

    public static boolean aimAssist = false;  // çok yumuşak nişan yardımı
    public static boolean aimAssist3d = false; // 3. görüş: kamera döner, oyuncu sabit kalır
    public static int aimSpeed = 20;          // 1 - 100 dönüş hızı

    public static boolean triggerBot = false; // crosshair'in üstündeki oyuncuya anında vurur
}
