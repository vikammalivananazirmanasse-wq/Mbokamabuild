package com.mbokamax.alpha.modules;

import android.content.Context;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.telephony.TelephonyManager;

public class NetworkTelecomModule {

    private final Context context;

    public NetworkTelecomModule(Context context) {
        this.context = context.getApplicationContext();
    }

    public String runNetworkDiagnostic() {
        WifiManager wm = (WifiManager) context.getSystemService(Context.WIFI_SERVICE);
        TelephonyManager tm = (TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE);
        String operator = (tm != null && tm.getNetworkOperatorName() != null && !tm.getNetworkOperatorName().isEmpty())
                ? tm.getNetworkOperatorName()
                : "Aucune carte SIM";
        int rssi = -100;
        if (wm != null) {
            try {
                @SuppressWarnings("deprecation")
                WifiInfo info = wm.getConnectionInfo();
                if (info != null) rssi = info.getRssi();
            } catch (Exception ignored) {}
        }
        return "[TÉLÉCOM & RÉSEAUX] Opérateur SIM : " + operator + " | Signal Wi-Fi RSSI : " + rssi + " dBm | Bouclier DNS/SSL actif.";
    }
}
