package com.minimal.mono;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private TextView status;
    private TextView hint;
    private Button action;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.main);
        status = findViewById(R.id.status);
        hint = findViewById(R.id.hint);
        action = findViewById(R.id.action);
        action.setOnClickListener(v -> onAction());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void onAction() {
        if (!Mono.isReady(this)) {
            startActivity(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
            return;
        }
        boolean target = !Mono.isOn(this);
        Mono.set(this, target);
        if (Mono.isOn(this) != target) {
            Toast.makeText(this, R.string.failed, Toast.LENGTH_LONG).show();
        }
        refresh();
    }

    private void refresh() {
        if (Mono.isReady(this)) {
            boolean on = Mono.isOn(this);
            status.setText(on ? R.string.status_on : R.string.status_off);
            hint.setText(R.string.hint_tile);
            action.setText(on ? R.string.turn_off : R.string.turn_on);
            action.setVisibility(View.VISIBLE);
        } else {
            status.setText(R.string.status_setup);
            hint.setText(Mono.supportsMode() ? R.string.hint_access : R.string.hint_adb);
            action.setText(R.string.allow);
            action.setVisibility(Mono.supportsMode() ? View.VISIBLE : View.GONE);
        }
    }
}
