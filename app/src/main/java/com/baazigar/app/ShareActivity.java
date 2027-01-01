package com.baazigar.app;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.baazigar.app.databinding.ActivityShareBinding;
import com.google.android.material.snackbar.Snackbar;

public class ShareActivity extends AppCompatActivity {

    private static final String SHARE_LINK = "https://github.com/satyamsk05/baazigar/releases/latest";
    private ActivityShareBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        binding = ActivityShareBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        boolean isNight = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(!isNight);
        controller.setAppearanceLightNavigationBars(!isNight);

        ViewCompat.setOnApplyWindowInsetsListener(binding.root, (view, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(sys.left, sys.top, sys.right, sys.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        binding.inviteIconBg.setBackgroundTintList(
                ColorStateList.valueOf(ContextCompat.getColor(this, R.color.tone_lavender_bg)));

        String code = getString(R.string.referral_code_value);
        String shareText = "Join Baazigar with code " + code + ": " + SHARE_LINK;

        binding.btnBack.setOnClickListener(v -> AnimUtils.finishSlide(this));
        binding.cardReferralCode.setOnClickListener(v -> copyToClipboard("Referral code", code));
        AnimUtils.attachPressScale(
                binding.btnBack, binding.cardReferralCode, binding.btnInviteNow,
                binding.shareWhatsApp, binding.shareTelegram, binding.shareSms, binding.shareCopyLink,
                binding.btnSupport247
        );
        binding.shareCopyLink.setOnClickListener(v -> copyToClipboard("Link", SHARE_LINK));
        binding.shareWhatsApp.setOnClickListener(v -> shareText(shareText));
        binding.shareTelegram.setOnClickListener(v -> shareText(shareText));
        binding.shareSms.setOnClickListener(v -> {
            Intent sms = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:"));
            sms.putExtra("sms_body", shareText);
            try {
                startActivity(sms);
            } catch (Exception ignored) {
                shareText(shareText);
            }
        });
        binding.btnInviteNow.setOnClickListener(v -> shareText(shareText));
        binding.btnSupport247.setOnClickListener(v -> SupportSheetHelper.show(this, binding.root));
    }

    private void copyToClipboard(String label, String value) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText(label, value));
            Snackbar.make(binding.root, label + " copied", Snackbar.LENGTH_SHORT).show();
        }
    }

    private void shareText(String text) {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, text);
        startActivity(Intent.createChooser(intent, getString(R.string.share_title)));
    }
}
