package com.mbokamax.alpha.services;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Intent;
import android.graphics.Path;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.List;

public class AlphaAccessibility extends AccessibilityService {

    private static AlphaAccessibility instance;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public static AlphaAccessibility getInstance() {
        return instance;
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
    }

    @Override
    public boolean onUnbind(Intent intent) {
        instance = null;
        return super.onUnbind(intent);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {}

    @Override
    public void onInterrupt() {}

    public String dumpScreenText() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return "Écran inaccessible.";
        StringBuilder sb = new StringBuilder();
        scanNode(root, sb);
        return sb.toString();
    }

    private void scanNode(AccessibilityNodeInfo node, StringBuilder sb) {
        if (node == null) return;
        if (node.getText() != null) sb.append(node.getText()).append(" | ");
        else if (node.getContentDescription() != null) sb.append("[").append(node.getContentDescription()).append("] | ");
        for (int i = 0; i < node.getChildCount(); i++) {
            scanNode(node.getChild(i), sb);
        }
    }
    public boolean clickByTextOrDescription(String target) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null || target == null) return false;
        List<AccessibilityNodeInfo> nodes = root.findAccessibilityNodeInfosByText(target);
        if (nodes == null) return false;
        for (AccessibilityNodeInfo node : nodes) {
            if (node.isClickable()) return node.performAction(AccessibilityNodeInfo.ACTION_CLICK);
            if (node.getParent() != null && node.getParent().isClickable()) {
                return node.getParent().performAction(AccessibilityNodeInfo.ACTION_CLICK);
            }
        }
        return false;
    }

    public void executeAutonomousWorkflow(List<String> steps, int index) {
        if (steps == null || index >= steps.size()) return;
        String currentStep = steps.get(index);
        String screenBefore = dumpScreenText();

        boolean clicked = clickByTextOrDescription(currentStep);
        mainHandler.postDelayed(() -> {
            String screenAfter = dumpScreenText();
            if (!clicked && screenBefore.equals(screenAfter)) {
                swipeGesture(500, 1400, 500, 500, 300);
                mainHandler.postDelayed(() -> {
                    clickByTextOrDescription(currentStep);
                    executeAutonomousWorkflow(steps, index + 1);
                }, 800);
            } else {
                executeAutonomousWorkflow(steps, index + 1);
            }
        }, 1200);
    }
    public boolean typeInFocusedField(String text) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return false;
        AccessibilityNodeInfo focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (focused != null) {
            Bundle args = new Bundle();
            args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text);
            return focused.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args);
        }
        return false;
    }

    public void swipeGesture(float x1, float y1, float x2, float y2, long ms) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            Path path = new Path();
            path.moveTo(x1, y1);
            path.lineTo(x2, y2);
            dispatchGesture(new GestureDescription.Builder()
                    .addStroke(new GestureDescription.StrokeDescription(path, 0, ms)).build(), null, null);
        }
    }

    public boolean tapAtCoordinates(float x, float y) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            Path path = new Path();
            path.moveTo(x, y);
            return dispatchGesture(new GestureDescription.Builder()
                    .addStroke(new GestureDescription.StrokeDescription(path, 0, 50)).build(), null, null);
        }
        return false;
    }
}
