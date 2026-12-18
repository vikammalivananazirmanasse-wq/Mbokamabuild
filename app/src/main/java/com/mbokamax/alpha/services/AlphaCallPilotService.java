package com.mbokamax.alpha.services;

import android.os.Build;
import android.telecom.Call;
import android.telecom.InCallService;
import android.telecom.VideoProfile;
import androidx.annotation.RequiresApi;
import java.lang.ref.WeakReference;

@RequiresApi(api = Build.VERSION_CODES.M)
public class AlphaCallPilotService extends InCallService {

    // Utilisation de WeakReference pour éviter les fuites mémoire (Memory Leaks)
    private static WeakReference<Call> activeCallRef;

    @Override
    public void onCallAdded(Call call) {
        super.onCallAdded(call);
        activeCallRef = new WeakReference<>(call);
    }

    @Override
    public void onCallRemoved(Call call) {
        super.onCallRemoved(call);
        if (activeCallRef != null && activeCallRef.get() == call) {
            activeCallRef.clear();
            activeCallRef = null;
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (activeCallRef != null) {
            activeCallRef.clear();
            activeCallRef = null;
        }
    }

    public static String answerIncomingCallAuto() {
        Call currentCall = (activeCallRef != null) ? activeCallRef.get() : null;

        if (currentCall != null) {
            // Vérifie que l'appel est bien en train de sonner avant de décrocher
            if (getCallState(currentCall) == Call.STATE_RINGING) {
                currentCall.answer(VideoProfile.STATE_AUDIO_ONLY);
                return "Appel décroché automatiquement par ALPHA.";
            } else {
                return "L'appel n'est pas en attente de réponse.";
            }
        }
        return "Aucun appel entrant détecté.";
    }

    public static String hangUpCall() {
        Call currentCall = (activeCallRef != null) ? activeCallRef.get() : null;

        if (currentCall != null) {
            int state = getCallState(currentCall);
            if (state != Call.STATE_DISCONNECTED && state != Call.STATE_DISCONNECTING) {
                currentCall.disconnect();
                return "Appel terminé.";
            }
        }
        return "Aucun appel actif.";
    }

    // Compatibilité pour récupérer l'état de l'appel selon la version d'Android
    @SuppressWarnings("deprecation")
    private static int getCallState(Call call) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return call.getDetails().getState();
        } else {
            return call.getState();
        }
    }
}
