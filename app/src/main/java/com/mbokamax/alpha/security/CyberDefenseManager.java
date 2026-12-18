package com.mbokamax.alpha.security;

import android.content.Context;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.media.AudioRecordingConfiguration;
import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import androidx.annotation.NonNull;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.List;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

public class CyberDefenseManager {

    private static final String KEY_ALIAS = "ALPHA_SOVEREIGN_MASTER_KEY";
    private SecretKey hardwareAesKey;
    private final CameraManager cameraManager;
    private final CameraManager.AvailabilityCallback cameraCallback;
    private final AudioManager audioManager;
    private AudioManager.AudioRecordingCallback audioCallback;

    public CyberDefenseManager(Context context) {
        Context appCtx = context.getApplicationContext();
        initHardwareKeystore();

        cameraManager = (CameraManager) appCtx.getSystemService(Context.CAMERA_SERVICE);
        cameraCallback = new CameraManager.AvailabilityCallback() {
            @Override
            public void onCameraUnavailable(@NonNull String cameraId) {}
        };
        if (cameraManager != null) {
            cameraManager.registerAvailabilityCallback(cameraCallback, null);
        }

        audioManager = (AudioManager) appCtx.getSystemService(Context.AUDIO_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && audioManager != null) {
            audioCallback = new AudioManager.AudioRecordingCallback() {
                @Override
                public void onRecordingConfigChanged(List<AudioRecordingConfiguration> configs) {}
            };
            audioManager.registerAudioRecordingCallback(audioCallback, null);
        }
    }
    private void initHardwareKeystore() {
        try {
            KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
            ks.load(null);
            if (!ks.containsAlias(KEY_ALIAS)) {
                KeyGenerator kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
                kg.init(new KeyGenParameterSpec.Builder(
                        KEY_ALIAS,
                        KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                        .setKeySize(256)
                        .build());
                hardwareAesKey = kg.generateKey();
            } else {
                KeyStore.Entry entry = ks.getEntry(KEY_ALIAS, null);
                if (entry instanceof KeyStore.SecretKeyEntry) {
                    hardwareAesKey = ((KeyStore.SecretKeyEntry) entry).getSecretKey();
                }
            }
        } catch (Exception ignored) {}
    }
    public String encryptAES(String plainText) {
        if (plainText == null || hardwareAesKey == null) return plainText;
        try {
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, hardwareAesKey);
            byte[] iv = c.getIV();
            byte[] enc = c.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
            return Base64.encodeToString(iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(enc, Base64.NO_WRAP);
        } catch (Exception e) {
            return plainText;
        }
    }

    public String decryptAES(String cipherPayload) {
        if (cipherPayload == null || hardwareAesKey == null) return "[ACCÈS REFUSÉ]";
        try {
            String[] parts = cipherPayload.split(":");
            if (parts.length != 2) return "[ACCÈS REFUSÉ]";
            byte[] iv = Base64.decode(parts[0], Base64.NO_WRAP);
            byte[] enc = Base64.decode(parts[1], Base64.NO_WRAP);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, hardwareAesKey, new GCMParameterSpec(128, iv));
            return new String(c.doFinal(enc), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "[ACCÈS REFUSÉ]";
        }
    }

    public void release() {
        if (cameraManager != null && cameraCallback != null) {
            cameraManager.unregisterAvailabilityCallback(cameraCallback);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && audioManager != null && audioCallback != null) {
            audioManager.unregisterAudioRecordingCallback(audioCallback);
        }
    }
}
