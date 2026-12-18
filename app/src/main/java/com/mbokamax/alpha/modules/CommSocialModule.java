package com.mbokamax.alpha.modules;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.ContactsContract;
import android.telephony.SmsManager;
import androidx.core.content.ContextCompat;
import com.mbokamax.alpha.core.SovereignMemoryDB;
import com.mbokamax.alpha.services.AlphaCallPilotService;
import java.util.ArrayList;
import java.util.Locale;

public class CommSocialModule {

    private final Context context;
    private final SovereignMemoryDB memoryDB;

    public CommSocialModule(Context context, SovereignMemoryDB memoryDB) {
        this.context = context.getApplicationContext();
        this.memoryDB = memoryDB;
    }

    public String tryExecuteCommunicationCommand(String raw) {
        String lower = raw.toLowerCase(Locale.ROOT);
        if (lower.contains("décroche")) return AlphaCallPilotService.answerIncomingCallAuto();
        if (lower.contains("raccroche")) return AlphaCallPilotService.hangUpCall();

        if (lower.contains("envoie un sms") || lower.contains("écris un message") || lower.contains("message à")) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
                return "Permission d'envoi de SMS non accordée, Maître.";
            }
            String target = lower.contains("frère") ? "Frère" : (lower.contains("maman") ? "Maman" : "Contact");
            String msg = lower.contains("dire ") ? raw.substring(lower.indexOf("dire ") + 5).trim() : "Bonjour !";
            String phone = findPhone(target);
            if (phone != null) {
                SmsManager smsManager;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    smsManager = context.getSystemService(SmsManager.class);
                } else {
                    @SuppressWarnings("deprecation")
                    SmsManager legacySms = SmsManager.getDefault();
                    smsManager = legacySms;
                }
                if (smsManager != null) {
                    ArrayList<String> parts = smsManager.divideMessage(msg);
                    smsManager.sendMultipartTextMessage(phone, null, parts, null, null);
                    String style = memoryDB.getContactStyle(target);
                    return "SMS envoyé à " + target + " (" + phone + ") [Style: " + style + "] : " + msg;
                }
                return "Module SMS indisponible sur cet appareil.";
            }
            return "Contact introuvable : " + target;
        }

        if (lower.startsWith("appelle ")) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
                return "Permission d'appel téléphonique non accordée, Maître.";
            }
            String target = raw.substring(8).trim();
            String phone = findPhone(target);
            if (phone != null) {
                Intent i = new Intent(Intent.ACTION_CALL, Uri.parse("tel:" + phone));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(i);
                return "Appel en cours vers " + target;
            }
            return "Contact introuvable pour l'appel : " + target;
        }

        if (raw.contains("*") && raw.contains("#")) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
                return "Permission d'appel requise pour exécuter le code USSD.";
            }
            String ussd = raw.replaceAll("[^0-9*#]", "").replace("#", Uri.encode("#"));
            Intent i = new Intent(Intent.ACTION_CALL, Uri.parse("tel:" + ussd));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(i);
            return "Code USSD exécuté.";
        }
        return null;
    }

    private String findPhone(String name) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            return null;
        }
        try (Cursor c = context.getContentResolver().query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                new String[]{ContactsContract.CommonDataKinds.Phone.NUMBER},
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " LIKE ?",
                new String[]{"%" + name + "%"}, null)) {
            if (c != null && c.moveToFirst()) return c.getString(0);
        } catch (Exception ignored) {}
        return null;
    }
}
