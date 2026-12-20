package com.bkggds.denimg;

import android.Manifest;
import android.app.Activity;
import android.app.Dialog;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.media.ExifInterface;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.Parcelable;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class MainActivity extends Activity {

    private static final int REQ_PICK = 1001;
    private static final int REQ_PERM = 1002;
    private static final int REQ_TREE = 1003;
    private static final int BG_TRANSPARENT = 0;
    private static final int[] BG_COLORS = {
            BG_TRANSPARENT, 0xFFFFFFFF, 0xFF09090B, 0xFF00C853, 0xFFF472B6
    };
    private static final String[] BG_NAMES_VI = {
            "Trong suốt", "Trắng", "Đen", "Xanh lá (chroma)", "Hồng"
    };
    private static final String[] BG_NAMES_EN = {
            "Transparent", "White", "Black", "Green (chroma)", "Pink"
    };

    // Soft, easy-on-the-eyes palettes: dark soft-zinc is the default, light is a warm off-white.
    private boolean darkTheme = true;
    private int C_BG, C_CARD, C_FG, C_MUTED, C_SUBTLE, C_BORDER, C_MUTED_BG, C_PRIMARY, C_PRIMARY_FG,
            C_SUCCESS, C_WARNING, C_ERROR, C_CHECKER, C_CHECKER_ALT, C_SEGMENT, C_ELEVATED, C_DOT_STROKE,
            C_RIPPLE, C_RIPPLE_SOFT, C_RIPPLE_PRIMARY, C_SCRIM;
    private static final int TONE_MUTED = 0;
    private static final int TONE_SUCCESS = 1;
    private static final int TONE_WARNING = 2;
    private static final int TONE_ERROR = 3;
    private static final int TONE_FG = 4;

    private volatile boolean vi;

    // root + drawer
    private FrameLayout rootView;
    private View drawerLayer;
    private View drawerScrim;
    private LinearLayout drawerPanel;
    private boolean drawerOpen = false;
    private int drawerWidth;
    private ImageView btnMenu;

    // views
    private ZoomImageView previewImage;
    private FrameLayout previewFrame;
    private LinearLayout placeholderBox;
    private TextView overlayLabel;
    private ImageView btnResetZoom;
    private TextView zoomHint;
    private LinearLayout toggleRow;
    private TextView toggleOriginal;
    private TextView toggleResult;
    private LinearLayout bgRow;
    private TextView bgCaption;
    private final List<View> bgDots = new ArrayList<>();
    private LinearLayout modeRow;
    private TextView modeRemove;
    private TextView modeBlur;
    private TextView modeEnhance;
    private TextView aiLabel;
    private LinearLayout scaleRow;
    private TextView scale2;
    private TextView scale4;
    private TextView scale6;
    private LinearLayout blurRow;
    private TextView blurLight;
    private TextView blurMedium;
    private TextView blurStrong;
    private ScanOverlayView scanOverlay;
    private TextView scanStatus;
    private LinearLayout modelSelect;
    private TextView modelSelectName;
    private TextView modelDesc;
    private LinearLayout btnPick;
    private LinearLayout btnRemove;
    private LinearLayout resultButtons;
    private LinearLayout btnSave;
    private LinearLayout btnShare;
    private LinearLayout btnEnhanceResult;
    private TextView statusText;

    // state
    private Bitmap originalBitmap;
    private Bitmap resultBitmap;
    private byte[] originalBytes;
    private String originalName = "image.jpg";
    private String originalMime = "image/jpeg";
    private boolean showingResult = false;
    private boolean resultIsEnhanced = false;
    private boolean resultIsBlurred = false;
    private boolean busy = false;
    private static final int MODE_REMOVE = 0;
    private static final int MODE_ENHANCE = 1;
    private static final int MODE_BLUR = 2;
    private static final int ENHANCE_MAX_SIDE = 600;
    private int workMode = MODE_REMOVE;
    private int enhanceScale = 4;
    private int blurStrength = 1;
    private int pendingRunMode = -1;
    private int bgMode = BG_TRANSPARENT;
    private Bitmap blurPreviewCache;
    private Bitmap blurPreviewCutout;
    private Bitmap blurPreviewOriginal;
    private int blurPreviewStrength = -1;
    private int pendingAction = 0;
    private Uri lastSavedUri;
    private String modelKey = "auto";
    private String enhanceKey = EnhanceClient.X4V3.key;

    private String statusVi = "";
    private String statusEn = "";
    private int statusTone = TONE_MUTED;

    // dialogs
    private Dialog progressDialog;
    private TextView pmTitle;
    private TextView pmStage;
    private TextView pmElapsed;
    private long pmStart;

    // inline scanning progress (remove / blur / enhance jobs)
    private boolean inlineRunning = false;
    private String inlineTitleVi = "";
    private String inlineTitleEn = "";
    private String inlineStageText = "";
    private int inlineTone = TONE_MUTED;

    private Dialog modelDialog;
    private Object backCallback; // android.window.OnBackInvokedCallback on API 33+

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    private final Runnable pmTicker = new Runnable() {
        @Override
        public void run() {
            long sec = Math.max(0, (System.currentTimeMillis() - pmStart) / 1000);
            if (progressDialog != null && progressDialog.isShowing() && pmElapsed != null) {
                pmElapsed.setText(vi ? ("Đã chờ " + sec + " giây") : ("Waiting " + sec + "s"));
            }
            if (inlineRunning) {
                if (scanStatus != null) {
                    scanStatus.setText(s(inlineTitleVi, inlineTitleEn) + " • " + inlineStageText + " • " + sec + "s");
                    scanStatus.setTextColor(inlineTone == TONE_WARNING ? 0xFFF0C36A : Color.WHITE);
                }
            }
            main.removeCallbacks(this);
            if ((progressDialog != null && progressDialog.isShowing()) || inlineRunning) {
                main.postDelayed(this, 500);
            }
        }
    };

    // ------------------------------------------------------------------ lifecycle

    @Override
    protected void onCreate(Bundle saved) {
        setTheme(L.isDarkTheme(this) ? R.style.AppTheme : R.style.AppThemeLight);
        super.onCreate(saved);
        setupWindow();
        registerBackHandler();
        buildUi();
        handleIntent(getIntent());
    }

    private void applyPalette(boolean dark) {
        darkTheme = dark;
        if (dark) {
            C_BG = 0xFF0E0E10;
            C_CARD = 0xFF161619;
            C_FG = 0xFFF1F1F4;
            C_MUTED = 0xFFB4B4BE;
            C_SUBTLE = 0xFF9C9CA8;
            C_BORDER = 0xFF2A2A2F;
            C_MUTED_BG = 0xFF232328;
            C_PRIMARY = 0xFF2B2B31;
            C_PRIMARY_FG = 0xFFF4F4F5;
            C_SUCCESS = 0xFF8CD9A6;
            C_WARNING = 0xFFF0C36A;
            C_ERROR = 0xFFF29A9A;
            C_CHECKER = 0xFF1E1E22;
            C_CHECKER_ALT = 0xFF26262B;
            C_SEGMENT = 0xFF34343A;
            C_ELEVATED = 0xFF1D1D21;
            C_DOT_STROKE = 0xFF4A4A52;
            C_RIPPLE = 0x24FFFFFF;
            C_RIPPLE_SOFT = 0x16FFFFFF;
            C_RIPPLE_PRIMARY = 0x2EFFFFFF;
            C_SCRIM = 0x99000000;
        } else {
            C_BG = 0xFFF1F1EE;
            C_CARD = 0xFFFAFAF7;
            C_FG = 0xFF232322;
            C_MUTED = 0xFF51514C;
            C_SUBTLE = 0xFF64645E;
            C_BORDER = 0xFFDCDCD6;
            C_MUTED_BG = 0xFFE9E9E4;
            C_PRIMARY = 0xFF2F2F2C;
            C_PRIMARY_FG = 0xFFF7F7F4;
            C_SUCCESS = 0xFF2F6B45;
            C_WARNING = 0xFF94600A;
            C_ERROR = 0xFFB4443D;
            C_CHECKER = 0xFFFAFAF7;
            C_CHECKER_ALT = 0xFFEAEAE5;
            C_SEGMENT = 0xFFFDFDFB;
            C_ELEVATED = 0xFFFDFDFB;
            C_DOT_STROKE = 0xFFBDBDB6;
            C_RIPPLE = 0x1A000000;
            C_RIPPLE_SOFT = 0x0F000000;
            C_RIPPLE_PRIMARY = 0x24FFFFFF;
            C_SCRIM = 0x66000000;
        }
    }

    private int colorForTone(int tone) {
        switch (tone) {
            case TONE_SUCCESS:
                return C_SUCCESS;
            case TONE_WARNING:
                return C_WARNING;
            case TONE_ERROR:
                return C_ERROR;
            case TONE_FG:
                return C_FG;
            default:
                return C_MUTED;
        }
    }

    private void registerBackHandler() {
        if (Build.VERSION.SDK_INT >= 33) {
            OnBackInvokedCallback cb = () -> {
                if (!handleBackPress()) finish();
            };
            backCallback = cb;
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT, cb);
        }
    }

    private void unregisterBackHandler() {
        if (Build.VERSION.SDK_INT >= 33 && backCallback instanceof OnBackInvokedCallback) {
            getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback((OnBackInvokedCallback) backCallback);
        }
        backCallback = null;
    }

    /** Returns true when the back press was consumed by the drawer or a dialog. */
    private boolean handleBackPress() {
        if (drawerOpen) {
            closeDrawer();
            return true;
        }
        if (modelDialog != null && modelDialog.isShowing()) {
            modelDialog.dismiss();
            return true;
        }
        return false;
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (busy) return;
        boolean langChanged = "system".equals(L.langPref(this)) && L.isVi(this) != vi;
        boolean themeChanged = "system".equals(L.themePref(this)) && L.isDarkTheme(this) != darkTheme;
        if (langChanged || themeChanged) {
            setupWindow();
            buildUi();
        }
    }

    @Override
    public void onBackPressed() {
        if (handleBackPress()) return;
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        unregisterBackHandler();
        main.removeCallbacksAndMessages(null);
        dismissDialogs();
        executor.shutdownNow();
        super.onDestroy();
    }

    private void dismissDialogs() {
        try {
            if (progressDialog != null && progressDialog.isShowing()) progressDialog.dismiss();
        } catch (Exception ignored) {
        }
        progressDialog = null;
        pmTitle = null;
        pmStage = null;
        pmElapsed = null;
        try {
            if (modelDialog != null && modelDialog.isShowing()) modelDialog.dismiss();
        } catch (Exception ignored) {
        }
        modelDialog = null;
    }

    private void setupWindow() {
        Window w = getWindow();
        View decor = w.getDecorView();
        w.setStatusBarColor(Color.TRANSPARENT);
        w.setNavigationBarColor(Color.TRANSPARENT);
        boolean dark = L.isDarkTheme(this);
        if (Build.VERSION.SDK_INT >= 30) {
            w.setDecorFitsSystemWindows(false);
            WindowInsetsController c = decor.getWindowInsetsController();
            if (c != null) {
                int light = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                c.setSystemBarsAppearance(dark ? 0 : light, light);
            }
        } else {
            int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
            if (!dark) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                        | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
            w.getDecorView().setSystemUiVisibility(flags);
        }
        if (Build.VERSION.SDK_INT >= 29) {
            w.setStatusBarContrastEnforced(false);
            w.setNavigationBarContrastEnforced(false);
        }
    }

    // ------------------------------------------------------------------ helpers

    private String s(String v, String e) {
        return vi ? v : e;
    }

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private TextView tv(String text, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private GradientDrawable gd(int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private GradientDrawable gdStroke(int fill, int stroke, float radiusDp, float strokeDp) {
        GradientDrawable g = gd(fill, radiusDp);
        g.setStroke(dp(strokeDp), stroke);
        return g;
    }

    private LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    private LinearLayout.LayoutParams lpMargins(int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        return p;
    }

    private ImageView iconView(int res, int sizeDp, int tint) {
        ImageView iv = new ImageView(this);
        iv.setImageResource(res);
        iv.setImageTintList(ColorStateList.valueOf(tint));
        iv.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        return iv;
    }

    private Drawable ripple(int rippleColor, Drawable content, float radiusDp) {
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), content, gd(0xFFFFFFFF, radiusDp));
    }

    // ------------------------------------------------------------------ UI

    private void buildUi() {
        vi = L.isVi(this);
        applyPalette(L.isDarkTheme(this));
        drawerOpen = false;
        bgDots.clear();

        rootView = new FrameLayout(this);
        rootView.setBackgroundColor(C_BG);

        ScrollView sc = new ScrollView(this);
        sc.setFillViewport(true);
        sc.setClipToPadding(false);
        sc.setVerticalScrollBarEnabled(false);
        rootView.addView(sc, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        sc.setOnApplyWindowInsetsListener((v, insets) -> {
            int top, bottom;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets i = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                top = i.top;
                bottom = i.bottom;
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
            }
            v.setPadding(0, top, 0, bottom);
            return insets;
        });

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(6), dp(16), dp(28));
        sc.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ---------- top bar ----------
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setMinimumHeight(dp(52));

        btnMenu = iconView(R.drawable.ic_menu, 22, C_FG);
        btnMenu.setPadding(dp(9), dp(9), dp(9), dp(9));
        btnMenu.setBackground(ripple(C_RIPPLE, gd(0x00000000, 8), 8));
        btnMenu.setClickable(true);
        btnMenu.setFocusable(true);
        btnMenu.setContentDescription(s("Mở cài đặt", "Open settings"));
        btnMenu.setOnClickListener(v -> {
            if (!busy) openDrawer();
        });
        topBar.addView(btnMenu, lp(dp(40), dp(40)));

        TextView title = tv("DenIMG", 18, C_FG, true);
        title.setLetterSpacing(-0.01f);
        LinearLayout.LayoutParams tlp = lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.setMarginStart(dp(8));
        topBar.addView(title, tlp);

        topBar.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));

        TextView badge = tv(s("Miễn phí", "Free"), 11, C_MUTED, true);
        badge.setLetterSpacing(0.02f);
        badge.setPadding(dp(9), dp(4), dp(9), dp(4));
        badge.setBackground(gdStroke(0x00000000, C_BORDER, 999, 1));
        topBar.addView(badge, lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        content.addView(topBar, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ---------- preview card ----------
        LinearLayout previewCard = new LinearLayout(this);
        previewCard.setOrientation(LinearLayout.VERTICAL);
        previewCard.setBackground(gdStroke(C_CARD, C_BORDER, 14, 1));
        previewCard.setPadding(dp(10), dp(10), dp(10), dp(12));
        content.addView(previewCard, lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 10, 0, 0));

        previewFrame = new FrameLayout(this);
        previewFrame.setClipToOutline(true);
        previewFrame.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(8));
            }
        });
        previewFrame.setClickable(true);
        previewFrame.setFocusable(true);
        previewFrame.setForeground(ripple(C_RIPPLE_SOFT, gd(0x00000000, 8), 8));
        previewFrame.setContentDescription(s("Chọn ảnh để thêm vào", "Tap to choose an image"));
        previewFrame.setOnClickListener(v -> {
            if (!busy && originalBitmap == null) {
                pendingRunMode = -1;
                openPicker();
            }
        });
        previewCard.addView(previewFrame, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(320)));

        previewImage = new ZoomImageView(this);
        previewImage.setOnZoomChangedListener(zoomed -> {
            updateZoomButton(zoomed);
            if (btnResetZoom != null) {
                btnResetZoom.setVisibility(previewImage.getDrawable() != null ? View.VISIBLE : View.GONE);
            }
        });
        previewFrame.addView(previewImage, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        placeholderBox = new LinearLayout(this);
        placeholderBox.setOrientation(LinearLayout.VERTICAL);
        placeholderBox.setGravity(Gravity.CENTER);
        ImageView phIcon = iconView(R.drawable.ic_image, 34, C_MUTED);
        placeholderBox.addView(phIcon, lp(dp(34), dp(34)));
        TextView phTitle = tv(s("Chọn ảnh để bắt đầu", "Choose an image to start"), 14.5f, C_FG, true);
        LinearLayout.LayoutParams pht = lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pht.topMargin = dp(10);
        placeholderBox.addView(phTitle, pht);
        TextView phSub = tv(s("Tách nền hoặc nâng cao ảnh bằng AI", "Remove backgrounds or enhance photos with AI"), 12, C_MUTED, false);
        LinearLayout.LayoutParams phs = lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        phs.topMargin = dp(4);
        placeholderBox.addView(phSub, phs);
        TextView phTap = tv(s("Chạm để chọn ảnh", "Tap to choose an image"), 12.5f, C_FG, true);
        phTap.setGravity(Gravity.CENTER);
        phTap.setPadding(dp(16), dp(8), dp(16), dp(8));
        phTap.setBackground(gdStroke(C_CARD, C_BORDER, 999, 1));
        LinearLayout.LayoutParams phtap = lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        phtap.topMargin = dp(14);
        placeholderBox.addView(phTap, phtap);
        previewFrame.addView(placeholderBox, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        overlayLabel = tv(s("Kết quả", "Result"), 11, Color.WHITE, true);
        overlayLabel.setPadding(dp(8), dp(4), dp(8), dp(4));
        overlayLabel.setBackground(gd(0xE609090B, 6));
        overlayLabel.setVisibility(View.GONE);
        FrameLayout.LayoutParams olp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        olp.gravity = Gravity.TOP | Gravity.START;
        olp.setMargins(dp(10), dp(10), 0, 0);
        previewFrame.addView(overlayLabel, olp);

        btnResetZoom = iconView(R.drawable.ic_fit, 18, C_FG);
        btnResetZoom.setPadding(dp(8), dp(8), dp(8), dp(8));
        btnResetZoom.setBackground(ripple(C_RIPPLE, gdStroke(C_ELEVATED, C_BORDER, 8, 1), 8));
        btnResetZoom.setClickable(true);
        btnResetZoom.setFocusable(true);
        btnResetZoom.setElevation(dp(2));
        btnResetZoom.setContentDescription(s("Phóng to ảnh", "Zoom in"));
        btnResetZoom.setVisibility(View.GONE);
        btnResetZoom.setOnClickListener(v -> {
            if (previewImage.isZoomed()) previewImage.resetZoom();
            else previewImage.zoomToCenter();
        });
        FrameLayout.LayoutParams rlp = new FrameLayout.LayoutParams(dp(34), dp(34));
        rlp.gravity = Gravity.TOP | Gravity.END;
        rlp.setMargins(0, dp(10), dp(10), 0);
        previewFrame.addView(btnResetZoom, rlp);

        // top-to-bottom scanning animation + compact progress pill while a job runs
        scanOverlay = new ScanOverlayView(this);
        scanOverlay.setVisibility(View.GONE);
        previewFrame.addView(scanOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        scanStatus = tv("", 11.5f, Color.WHITE, true);
        scanStatus.setGravity(Gravity.CENTER);
        scanStatus.setMaxLines(2);
        scanStatus.setEllipsize(TextUtils.TruncateAt.END);
        scanStatus.setPadding(dp(12), dp(6), dp(12), dp(6));
        scanStatus.setBackground(gd(0xE609090B, 999));
        scanStatus.setVisibility(View.GONE);
        FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        slp.setMargins(dp(14), 0, dp(14), dp(12));
        previewFrame.addView(scanStatus, slp);

        // original / result toggle
        toggleRow = new LinearLayout(this);
        toggleRow.setOrientation(LinearLayout.HORIZONTAL);
        toggleRow.setBackground(gd(C_MUTED_BG, 9));
        toggleRow.setPadding(dp(3), dp(3), dp(3), dp(3));
        toggleRow.setVisibility(View.GONE);
        toggleOriginal = makeSegment(s("Ảnh gốc", "Original"));
        toggleOriginal.setOnClickListener(v -> setShowingResult(false));
        toggleRow.addView(toggleOriginal, new LinearLayout.LayoutParams(0, dp(32), 1f));
        toggleResult = makeSegment(s("Kết quả", "Result"));
        toggleResult.setOnClickListener(v -> setShowingResult(true));
        toggleRow.addView(toggleResult, new LinearLayout.LayoutParams(0, dp(32), 1f));
        previewCard.addView(toggleRow, lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 10, 0, 0));

        // export background row
        bgRow = new LinearLayout(this);
        bgRow.setOrientation(LinearLayout.HORIZONTAL);
        bgRow.setGravity(Gravity.CENTER_VERTICAL);
        bgRow.setPadding(dp(4), dp(2), dp(4), 0);
        TextView bgLabel = tv(s("Nền xuất", "Export background"), 12.5f, C_MUTED, false);
        bgRow.addView(bgLabel);
        for (int i = 0; i < bgCount(); i++) {
            final int idx = i;
            View dot = new View(this);
            LinearLayout.LayoutParams dlp = lp(dp(24), dp(24));
            dlp.setMargins(dp(7), 0, 0, 0);
            dot.setLayoutParams(dlp);
            dot.setContentDescription(bgName(i));
            dot.setOnClickListener(v -> selectBg(idx));
            bgRow.addView(dot);
            bgDots.add(dot);
        }
        bgRow.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        bgCaption = tv(bgName(0), 12.5f, C_FG, true);
        bgRow.addView(bgCaption);

        zoomHint = tv(s("Chạm đúp, chụm 2 ngón hoặc nhấn nút để phóng to ảnh", "Double-tap, pinch or tap the button to zoom the image"), 11.5f, C_SUBTLE, false);
        zoomHint.setGravity(Gravity.CENTER);
        previewCard.addView(zoomHint, lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 8, 0, 0));

        // ---------- model card ----------
        LinearLayout modelCard = new LinearLayout(this);
        modelCard.setOrientation(LinearLayout.VERTICAL);
        modelCard.setBackground(gdStroke(C_CARD, C_BORDER, 14, 1));
        modelCard.setPadding(dp(14), dp(14), dp(14), dp(14));
        content.addView(modelCard, lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 12, 0, 0));

        // Compact function selector: background removal, background blur, or AI enhancement on the main screen.
        modeRow = new LinearLayout(this);
        modeRow.setOrientation(LinearLayout.HORIZONTAL);
        modeRow.setBackground(gd(C_MUTED_BG, 10));
        modeRow.setPadding(dp(3), dp(3), dp(3), dp(3));
        modeRemove = makeSegment(s("Tách nền", "Remove bg"));
        modeRemove.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        modeRemove.setOnClickListener(v -> setWorkMode(MODE_REMOVE));
        modeRow.addView(modeRemove, new LinearLayout.LayoutParams(0, dp(36), 1f));
        modeBlur = makeSegment(s("Làm mờ nền", "Blur bg"));
        modeBlur.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        modeBlur.setOnClickListener(v -> setWorkMode(MODE_BLUR));
        modeRow.addView(modeBlur, new LinearLayout.LayoutParams(0, dp(36), 1f));
        modeEnhance = makeSegment(s("Nâng cao AI", "Enhance"));
        modeEnhance.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        modeEnhance.setOnClickListener(v -> setWorkMode(MODE_ENHANCE));
        modeRow.addView(modeEnhance, new LinearLayout.LayoutParams(0, dp(36), 1f));
        modelCard.addView(modeRow, lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 12));

        aiLabel = tv(s("MODEL AI", "AI MODEL"), 11, C_MUTED, true);
        aiLabel.setLetterSpacing(0.08f);
        modelCard.addView(aiLabel);

        modelSelect = new LinearLayout(this);
        modelSelect.setOrientation(LinearLayout.HORIZONTAL);
        modelSelect.setGravity(Gravity.CENTER_VERTICAL);
        modelSelect.setPadding(dp(12), 0, dp(10), 0);
        modelSelect.setBackground(ripple(C_RIPPLE_SOFT, gdStroke(C_CARD, C_BORDER, 8, 1), 8));
        modelSelect.setClickable(true);
        modelSelect.setFocusable(true);
        modelSelect.setOnClickListener(v -> {
            if (!busy) showAiDialog();
        });
        modelSelectName = tv("", 14, C_FG, true);
        modelSelectName.setSingleLine(true);
        modelSelectName.setEllipsize(TextUtils.TruncateAt.END);
        modelSelect.addView(modelSelectName, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        modelSelect.addView(iconView(R.drawable.ic_chevron_down, 18, C_MUTED), lp(dp(18), dp(18)));
        modelCard.addView(modelSelect, lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, dp(46), 0, 8, 0, 0));

        modelDesc = tv("", 12.5f, C_MUTED, false);
        modelDesc.setLineSpacing(dp(2), 1f);
        modelDesc.setMinLines(3);
        modelDesc.setMaxLines(3);
        modelDesc.setEllipsize(TextUtils.TruncateAt.END);
        modelCard.addView(modelDesc, lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 2, 10, 2, 0));

        // upscale level selector for AI enhance mode: 2× / 4× / 6×
        scaleRow = new LinearLayout(this);
        scaleRow.setOrientation(LinearLayout.HORIZONTAL);
        scaleRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView scaleLabel = tv(s("MỨC PHÓNG TO", "UPSCALE"), 11, C_MUTED, true);
        scaleLabel.setLetterSpacing(0.08f);
        scaleRow.addView(scaleLabel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout scaleSeg = new LinearLayout(this);
        scaleSeg.setOrientation(LinearLayout.HORIZONTAL);
        scaleSeg.setBackground(gd(C_MUTED_BG, 9));
        scaleSeg.setPadding(dp(3), dp(3), dp(3), dp(3));
        scale2 = makeSegment("2×");
        scale2.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        scale2.setOnClickListener(v -> setEnhanceScale(2));
        scaleSeg.addView(scale2, new LinearLayout.LayoutParams(dp(46), dp(30)));
        scale4 = makeSegment("4×");
        scale4.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        scale4.setOnClickListener(v -> setEnhanceScale(4));
        scaleSeg.addView(scale4, new LinearLayout.LayoutParams(dp(46), dp(30)));
        scale6 = makeSegment("6×");
        scale6.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        scale6.setOnClickListener(v -> setEnhanceScale(6));
        scaleSeg.addView(scale6, new LinearLayout.LayoutParams(dp(46), dp(30)));
        scaleRow.addView(scaleSeg, lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // blur strength selector for blur-background mode: light / medium / strong
        blurRow = new LinearLayout(this);
        blurRow.setOrientation(LinearLayout.HORIZONTAL);
        blurRow.setGravity(Gravity.CENTER_VERTICAL);
        blurRow.setVisibility(View.GONE);
        TextView blurLabel = tv(s("ĐỘ MẠNH LÀM MỜ", "BLUR STRENGTH"), 11, C_MUTED, true);
        blurLabel.setLetterSpacing(0.08f);
        blurRow.addView(blurLabel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout blurSeg = new LinearLayout(this);
        blurSeg.setOrientation(LinearLayout.HORIZONTAL);
        blurSeg.setBackground(gd(C_MUTED_BG, 9));
        blurSeg.setPadding(dp(3), dp(3), dp(3), dp(3));
        blurLight = makeSegment(s("Nhẹ", "Light"));
        blurLight.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        blurLight.setOnClickListener(v -> setBlurStrength(0));
        blurSeg.addView(blurLight, new LinearLayout.LayoutParams(dp(58), dp(30)));
        blurMedium = makeSegment(s("Vừa", "Medium"));
        blurMedium.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        blurMedium.setOnClickListener(v -> setBlurStrength(1));
        blurSeg.addView(blurMedium, new LinearLayout.LayoutParams(dp(58), dp(30)));
        blurStrong = makeSegment(s("Mạnh", "Strong"));
        blurStrong.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        blurStrong.setOnClickListener(v -> setBlurStrength(2));
        blurSeg.addView(blurStrong, new LinearLayout.LayoutParams(dp(58), dp(30)));
        blurRow.addView(blurSeg, lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Fixed-height options area: export background / blur strength / upscale level.
        // Keeping it the same height in every mode stops the cards below from jumping when switching.
        FrameLayout optionsBox = new FrameLayout(this);
        FrameLayout.LayoutParams optLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER_VERTICAL);
        bgRow.setVisibility(View.VISIBLE);
        scaleRow.setVisibility(View.GONE);
        blurRow.setVisibility(View.GONE);
        optionsBox.addView(bgRow, optLp);
        optionsBox.addView(scaleRow, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER_VERTICAL));
        optionsBox.addView(blurRow, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER_VERTICAL));
        modelCard.addView(optionsBox, lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, dp(40), 0, 12, 0, 0));

        // ---------- main action buttons ----------
        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        content.addView(actionRow, lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 14, 0, 0));

        btnPick = makeButton(R.drawable.ic_image, s("Chọn ảnh", "Choose image"), false);
        btnPick.setOnClickListener(v -> {
            pendingRunMode = -1;
            openPicker();
        });
        actionRow.addView(btnPick, new LinearLayout.LayoutParams(0, dp(48), 1f));

        btnRemove = makeButton(R.drawable.ic_sparkles, s("Tách nền", "Remove background"), true);
        btnRemove.setOnClickListener(v -> runPrimaryAction());
        LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(0, dp(48), 1.3f);
        p2.setMarginStart(dp(10));
        actionRow.addView(btnRemove, p2);

        // ---------- save / share ----------
        resultButtons = new LinearLayout(this);
        resultButtons.setOrientation(LinearLayout.HORIZONTAL);
        resultButtons.setVisibility(View.GONE);
        content.addView(resultButtons, lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 10, 0, 0));

        btnSave = makeButton(R.drawable.ic_download, s("Lưu PNG", "Save PNG"), false);
        btnSave.setOnClickListener(v -> requestSave(false));
        resultButtons.addView(btnSave, new LinearLayout.LayoutParams(0, dp(44), 1f));

        btnShare = makeButton(R.drawable.ic_share, s("Chia sẻ", "Share"), false);
        btnShare.setOnClickListener(v -> requestSave(true));
        LinearLayout.LayoutParams p4 = new LinearLayout.LayoutParams(0, dp(44), 1f);
        p4.setMarginStart(dp(10));
        resultButtons.addView(btnShare, p4);

        btnEnhanceResult = makeButton(R.drawable.ic_cpu, s("Nâng cao", "Enhance"), false);
        btnEnhanceResult.setOnClickListener(v -> startEnhanceResult());
        LinearLayout.LayoutParams p5 = new LinearLayout.LayoutParams(0, dp(44), 1f);
        p5.setMarginStart(dp(10));
        resultButtons.addView(btnEnhanceResult, p5);

        // ---------- status ----------
        statusText = tv("", 12.5f, C_MUTED, false);
        statusText.setLineSpacing(dp(2), 1f);
        content.addView(statusText, lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 2, 14, 2, 0));

        // ---------- footer ----------
        TextView footer = tv(s(
                "DenIMG tách nền, làm mờ nền (chức năng riêng) và nâng cao ảnh 2×/4×/6× bằng RealESRGAN x4 v3 / RealESRGAN x4 Plus Anime trên Hugging Face Spaces (cần Internet). Hỗ trợ Android 8–17, cả máy 32-bit.",
                "DenIMG removes backgrounds, blurs backgrounds (its own mode), and enhances photos 2×/4×/6× with RealESRGAN x4 v3 / RealESRGAN x4 Plus Anime on Hugging Face Spaces (Internet required). Supports Android 8–17, including 32-bit devices."),
                11.5f, C_SUBTLE, false);
        footer.setGravity(Gravity.CENTER);
        footer.setLineSpacing(dp(2), 1f);
        content.addView(footer, lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 6, 18, 6, 0));

        TextView credit = tv("Build with ❤️ by BKggDs", 12.5f, C_MUTED, true);
        credit.setGravity(Gravity.CENTER);
        content.addView(credit, lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 6, 8, 6, 0));

        // ---------- sidebar drawer ----------
        int screenW = getResources().getDisplayMetrics().widthPixels;
        drawerWidth = Math.min(dp(320), screenW - dp(52));

        FrameLayout dl = new FrameLayout(this);
        dl.setVisibility(View.GONE);
        drawerLayer = dl;

        drawerScrim = new View(this);
        drawerScrim.setBackgroundColor(C_SCRIM);
        drawerScrim.setAlpha(0f);
        drawerScrim.setOnClickListener(v -> closeDrawer());
        dl.addView(drawerScrim, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        drawerPanel = new LinearLayout(this);
        drawerPanel.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable drawerBg = new GradientDrawable();
        drawerBg.setShape(GradientDrawable.RECTANGLE);
        drawerBg.setColor(C_CARD);
        float dr = dp(18);
        drawerBg.setCornerRadii(new float[]{0, 0, dr, dr, dr, dr, 0, 0});
        drawerPanel.setBackground(drawerBg);
        drawerPanel.setElevation(dp(16));
        drawerPanel.setClickable(true);
        FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(drawerWidth, ViewGroup.LayoutParams.MATCH_PARENT);
        plp.gravity = Gravity.START;
        dl.addView(drawerPanel, plp);
        drawerPanel.setTranslationX(-drawerWidth);
        drawerPanel.setOnApplyWindowInsetsListener((v, insets) -> {
            int top, bottom;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets i = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                top = i.top;
                bottom = i.bottom;
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
            }
            v.setPadding(0, top, 0, bottom);
            return insets;
        });

        LinearLayout dHeader = new LinearLayout(this);
        dHeader.setOrientation(LinearLayout.HORIZONTAL);
        dHeader.setGravity(Gravity.CENTER_VERTICAL);
        dHeader.setPadding(dp(20), dp(10), dp(10), dp(10));
        TextView dTitle = tv(s("Cài đặt", "Settings"), 18, C_FG, true);
        dHeader.addView(dTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        ImageView dClose = iconView(R.drawable.ic_x, 20, C_FG);
        dClose.setPadding(dp(9), dp(9), dp(9), dp(9));
        dClose.setBackground(ripple(C_RIPPLE, gd(0x00000000, 8), 8));
        dClose.setClickable(true);
        dClose.setFocusable(true);
        dClose.setContentDescription(s("Đóng", "Close"));
        dClose.setOnClickListener(v -> closeDrawer());
        dHeader.addView(dClose, lp(dp(38), dp(38)));
        drawerPanel.addView(dHeader, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        View dDivider = new View(this);
        dDivider.setBackgroundColor(C_BORDER);
        drawerPanel.addView(dDivider, lp(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1))));

        ScrollView dScroll = new ScrollView(this);
        dScroll.setVerticalScrollBarEnabled(false);
        dScroll.setFillViewport(true);
        drawerPanel.addView(dScroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout dContent = new LinearLayout(this);
        dContent.setOrientation(LinearLayout.VERTICAL);
        dContent.setPadding(dp(12), dp(8), dp(12), dp(20));
        dScroll.addView(dContent, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView langLabel = tv(s("NGÔN NGỮ", "LANGUAGE"), 11, C_MUTED, true);
        langLabel.setLetterSpacing(0.08f);
        dContent.addView(langLabel, lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 8, 12, 8, 6));
        dContent.addView(makeSelectField(langCurrentLabel(), this::showLanguageDialog),
                lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, dp(46), 8, 0, 8, 8));

        TextView themeLabel = tv(s("GIAO DIỆN", "APPEARANCE"), 11, C_MUTED, true);
        themeLabel.setLetterSpacing(0.08f);
        dContent.addView(themeLabel, lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 8, 18, 8, 6));
        dContent.addView(makeSelectField(themeCurrentLabel(), this::showThemeDialog),
                lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, dp(46), 8, 0, 8, 8));

        TextView saveLabel = tv(s("LƯU ẢNH", "SAVING"), 11, C_MUTED, true);
        saveLabel.setLetterSpacing(0.08f);
        dContent.addView(saveLabel, lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 8, 18, 8, 6));
        dContent.addView(makeSelectField(saveFolderLabel(), this::showSaveFolderDialog),
                lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, dp(46), 8, 0, 8, 8));
        dContent.addView(makeSelectField(autoSaveLabel(), this::showAutoSaveDialog),
                lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, dp(46), 8, 0, 8, 8));

        View dDivider2 = new View(this);
        dDivider2.setBackgroundColor(C_BORDER);
        dContent.addView(dDivider2, lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, dp(1), 8, 18, 8, 14));

        TextView aboutLabel = tv(s("ỨNG DỤNG", "ABOUT"), 11, C_MUTED, true);
        aboutLabel.setLetterSpacing(0.08f);
        dContent.addView(aboutLabel, lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0, 8, 6));
        TextView about = tv(s(
                "DenIMG tách nền, làm mờ nền (chức năng riêng) và nâng cao ảnh 2×/4×/6× bằng 2 model RealESRGAN x4 v3 / RealESRGAN x4 Plus Anime trên Hugging Face Spaces miễn phí (cần Internet). Hỗ trợ Android 8–17, cả thiết bị 32-bit.",
                "DenIMG removes backgrounds, blurs backgrounds (its own mode), and enhances photos 2×/4×/6× with 2 RealESRGAN models, x4 v3 and x4 Plus Anime, on free public Hugging Face Spaces (Internet required). Supports Android 8–17, including 32-bit devices."),
                12, C_MUTED, false);
        about.setLineSpacing(dp(2), 1f);
        dContent.addView(about, lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 8, 0, 8, 0));
        TextView ver = tv(s("Phiên bản 1.11.0", "Version 1.11.0"), 11.5f, C_SUBTLE, false);
        dContent.addView(ver, lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 8, 12, 8, 0));

        rootView.addView(dl, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        setContentView(rootView);

        if (statusVi.isEmpty() && statusEn.isEmpty()) {
            statusVi = "Chọn một ảnh để bắt đầu.";
            statusEn = "Pick an image to get started.";
            statusTone = TONE_MUTED;
        }
        restoreModelChoice();
        restoreEnhanceChoice();
        restoreEnhanceScale();
        restoreBlurStrength();
        restoreWorkMode();
        renderBgDots();
        if (bgCaption != null) bgCaption.setText(bgName(bgIndex()));
        updateWorkModeUi();
        styleSegments();
        refreshPreview();
        updateButtons();
        if (!busy) {
            statusText.setText(s(statusVi, statusEn));
            statusText.setTextColor(colorForTone(statusTone));
            statusText.setVisibility(View.VISIBLE);
        } else {
            statusText.setVisibility(View.INVISIBLE);
        }
    }

    private TextView makeSegment(String text) {
        TextView t = tv(text, 13.5f, C_MUTED, true);
        t.setGravity(Gravity.CENTER);
        t.setClickable(true);
        t.setFocusable(true);
        return t;
    }

    private LinearLayout makeButton(int iconRes, String label, boolean primary) {
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(LinearLayout.HORIZONTAL);
        b.setGravity(Gravity.CENTER);
        b.setClickable(true);
        b.setFocusable(true);
        int bg = primary ? C_PRIMARY : C_BG;
        int fg = primary ? C_PRIMARY_FG : C_FG;
        int stroke = primary ? C_PRIMARY : C_BORDER;
        int rippleColor = primary ? C_RIPPLE_PRIMARY : C_RIPPLE_SOFT;
        b.setBackground(ripple(rippleColor, gdStroke(bg, stroke, 8, 1), 8));
        b.addView(iconView(iconRes, 18, fg), lp(dp(18), dp(18)));
        TextView t = tv(label, 14, fg, true);
        LinearLayout.LayoutParams tlp = lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.setMarginStart(dp(8));
        b.addView(t, tlp);
        return b;
    }

    /** Easy-to-tap select box: current value on the left, chevron on the right. */
    private LinearLayout makeSelectField(String value, Runnable onClick) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setPadding(dp(12), 0, dp(10), 0);
        box.setBackground(ripple(C_RIPPLE_SOFT, gdStroke(C_CARD, C_BORDER, 8, 1), 8));
        box.setClickable(true);
        box.setFocusable(true);
        TextView val = tv(value, 14, C_FG, true);
        val.setSingleLine(true);
        val.setEllipsize(TextUtils.TruncateAt.END);
        box.addView(val, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        box.addView(iconView(R.drawable.ic_chevron_down, 18, C_MUTED), lp(dp(18), dp(18)));
        box.setOnClickListener(v -> onClick.run());
        return box;
    }

    private String langCurrentLabel() {
        String code = L.langPref(this);
        if ("vi".equals(code)) return "Tiếng Việt";
        if ("en".equals(code)) return "English";
        return s("Theo hệ thống", "System default");
    }

    private String themeCurrentLabel() {
        String code = L.themePref(this);
        if ("dark".equals(code)) return s("Tối (dịu mắt)", "Dark (soft)");
        if ("light".equals(code)) return s("Sáng (dịu mắt)", "Light (soft)");
        return s("Theo hệ thống", "System default");
    }

    // ------------------------------------------------------------------ save location + auto-save

    private boolean hasCustomFolder() {
        String uri = getSharedPreferences("denimg", MODE_PRIVATE).getString("saveFolderUri", null);
        return uri != null && !uri.isEmpty();
    }

    private String customFolderName() {
        String name = getSharedPreferences("denimg", MODE_PRIVATE).getString("saveFolderName", null);
        return (name == null || name.isEmpty()) ? s("Thư mục đã chọn", "Chosen folder") : name;
    }

    private String saveLocationLabel() {
        return hasCustomFolder() ? customFolderName() : "Downloads/DenIMG";
    }

    private String saveFolderLabel() {
        return hasCustomFolder() ? customFolderName()
                : s("Downloads/DenIMG (mặc định)", "Downloads/DenIMG (default)");
    }

    private String autoSaveLabel() {
        boolean on = getSharedPreferences("denimg", MODE_PRIVATE).getBoolean("autoSave", false);
        return on ? s("Tự động lưu: Bật", "Auto-save: On") : s("Tự động lưu: Tắt", "Auto-save: Off");
    }

    private void showSaveFolderDialog() {
        if (busy || (modelDialog != null && modelDialog.isShowing())) return;
        vi = L.isVi(this);
        boolean custom = hasCustomFolder();
        showChoiceDialog(s("Thư mục lưu ảnh", "Save folder"),
                new String[]{
                        s("Mặc định – Downloads/DenIMG", "Default – Downloads/DenIMG"),
                        s("Chọn thư mục khác…", "Choose another folder…")},
                new String[]{
                        s("Ảnh lưu trong thư mục Downloads của máy", "Images are saved in the phone's Downloads folder"),
                        custom ? customFolderName() : s("Mở trình chọn thư mục của Android", "Opens Android's folder picker")},
                new String[]{"default", "pick"},
                custom ? "pick" : "default",
                this::onSaveFolderPicked);
    }

    private void onSaveFolderPicked(String code) {
        if ("default".equals(code)) {
            getSharedPreferences("denimg", MODE_PRIVATE).edit()
                    .remove("saveFolderUri").remove("saveFolderName").apply();
            closeDrawerImmediate();
            buildUi();
            setStatus("Ảnh sẽ lưu vào Downloads/DenIMG.", "Images will be saved to Downloads/DenIMG.", TONE_SUCCESS);
            return;
        }
        closeDrawerImmediate();
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
        try {
            startActivityForResult(i, REQ_TREE);
        } catch (Exception e) {
            String msg = s("Không mở được trình chọn thư mục: ", "Could not open the folder picker: ") + e.getMessage();
            setStatus("⚠ " + msg, "⚠ " + msg, TONE_ERROR);
        }
    }

    private void showAutoSaveDialog() {
        if (busy || (modelDialog != null && modelDialog.isShowing())) return;
        vi = L.isVi(this);
        boolean on = getSharedPreferences("denimg", MODE_PRIVATE).getBoolean("autoSave", false);
        showChoiceDialog(s("Tự động lưu ảnh", "Auto-save images"),
                new String[]{s("Bật", "On"), s("Tắt", "Off")},
                new String[]{
                        s("Tự lưu sau khi tách nền hoặc nâng cao xong", "Save automatically after removing a background or enhancing"),
                        s("Chỉ lưu khi bạn bấm “Lưu PNG”", "Only save when you tap “Save PNG”")},
                new String[]{"on", "off"},
                on ? "on" : "off",
                code -> {
                    boolean enable = "on".equals(code);
                    getSharedPreferences("denimg", MODE_PRIVATE).edit()
                            .putBoolean("autoSave", enable).apply();
                    closeDrawerImmediate();
                    buildUi();
                    setStatus(enable
                                    ? "Đã bật tự động lưu vào " + saveLocationLabel() + "."
                                    : "Đã tắt tự động lưu.",
                            enable
                                    ? "Auto-save to " + saveLocationLabel() + " is on."
                                    : "Auto-save is off.",
                            TONE_SUCCESS);
                });
    }

    private String folderDisplayName(Uri tree) {
        try {
            String docId = DocumentsContract.getTreeDocumentId(tree);
            int idx = docId.indexOf(':');
            String path = idx >= 0 ? docId.substring(idx + 1) : docId;
            if (path.isEmpty()) {
                String root = idx >= 0 ? docId.substring(0, idx) : docId;
                return root.isEmpty() ? s("Bộ nhớ máy", "Phone storage") : root;
            }
            return path;
        } catch (Exception e) {
            String last = tree.getLastPathSegment();
            return last == null ? s("Thư mục đã chọn", "Chosen folder") : last;
        }
    }

    private interface ChoiceCallback {
        void onPick(String code);
    }

    private void showLanguageDialog() {
        if (busy || (modelDialog != null && modelDialog.isShowing())) return;
        vi = L.isVi(this);
        showChoiceDialog(s("Chọn ngôn ngữ", "Choose language"),
                new String[]{s("Theo hệ thống", "System default"), "English", "Tiếng Việt"},
                new String[]{
                        s("Theo ngôn ngữ của máy", "Follows your device language"),
                        s("Giao diện tiếng Anh", "English interface"),
                        s("Giao diện tiếng Việt", "Vietnamese interface")},
                new String[]{"system", "en", "vi"},
                L.langPref(this), this::onLanguagePicked);
    }

    private void showThemeDialog() {
        if (busy || (modelDialog != null && modelDialog.isShowing())) return;
        vi = L.isVi(this);
        showChoiceDialog(s("Chọn giao diện", "Choose appearance"),
                new String[]{
                        s("Tối (dịu mắt)", "Dark (easy on the eyes)"),
                        s("Sáng (dịu mắt)", "Light (soft)"),
                        s("Theo hệ thống", "System default")},
                new String[]{
                        s("Nền xám tối dịu, mặc định", "Soft dark zinc, default"),
                        s("Nền trắng ngà, không chói", "Warm off-white, low glare"),
                        s("Đổi theo chế độ sáng/tối của máy", "Follows the device light/dark mode")},
                new String[]{"dark", "light", "system"},
                L.themePref(this), this::onThemePicked);
    }

    private void showChoiceDialog(String title, final String[] labels, final String[] subs,
                                  final String[] codes, String selectedCode, final ChoiceCallback cb) {
        final Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        d.setCancelable(true);
        modelDialog = d;

        FrameLayout wrap = new FrameLayout(this);
        wrap.setPadding(dp(6), dp(6), dp(6), dp(6));
        wrap.setBackgroundColor(Color.TRANSPARENT);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(gdStroke(C_CARD, C_BORDER, 14, 1));
        card.setElevation(dp(12));
        card.setPadding(dp(8), dp(8), dp(8), dp(10));
        wrap.addView(card, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(10), dp(6), dp(2), dp(6));
        header.addView(tv(title, 16, C_FG, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        ImageView close = iconView(R.drawable.ic_x, 18, C_MUTED);
        close.setPadding(dp(9), dp(9), dp(9), dp(9));
        close.setBackground(ripple(C_RIPPLE, gd(0x00000000, 8), 8));
        close.setClickable(true);
        close.setFocusable(true);
        close.setContentDescription(s("Đóng", "Close"));
        close.setOnClickListener(v -> d.dismiss());
        header.addView(close, lp(dp(36), dp(36)));
        card.addView(header, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        for (int i = 0; i < codes.length; i++) {
            final String code = codes[i];
            boolean sel = code.equals(selectedCode);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(10), dp(10), dp(10), dp(10));
            row.setBackground(ripple(C_RIPPLE_SOFT, gd(sel ? C_MUTED_BG : 0x00000000, 8), 8));
            row.setClickable(true);
            row.setFocusable(true);

            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.addView(tv(labels[i], 14, C_FG, sel));
            if (subs != null && i < subs.length && subs[i] != null) {
                TextView st = tv(subs[i], 12, C_MUTED, false);
                st.setPadding(0, dp(2), 0, 0);
                texts.addView(st);
            }
            row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            ImageView check = iconView(R.drawable.ic_check, 18, C_FG);
            check.setVisibility(sel ? View.VISIBLE : View.INVISIBLE);
            LinearLayout.LayoutParams clp = lp(dp(18), dp(18));
            clp.setMarginStart(dp(10));
            row.addView(check, clp);

            row.setOnClickListener(v -> {
                d.dismiss();
                cb.onPick(code);
            });
            card.addView(row, lpMargins(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 0, i == 0 ? 4 : 2, 0, 0));
        }

        d.setContentView(wrap);
        d.setOnDismissListener(di -> {
            if (modelDialog == d) modelDialog = null;
        });
        Window w = d.getWindow();
        if (w != null) w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        d.show();
        if (w != null) {
            int screenW = getResources().getDisplayMetrics().widthPixels;
            w.setLayout(Math.min(dp(380), screenW - dp(24)), ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    // ------------------------------------------------------------------ drawer

    private void openDrawer() {
        if (drawerOpen || busy || drawerLayer == null) return;
        drawerOpen = true;
        drawerLayer.animate().cancel();
        drawerPanel.animate().cancel();
        drawerScrim.animate().cancel();
        drawerLayer.setVisibility(View.VISIBLE);
        // The panel sits at the left edge. Its hidden position is one panel width to the LEFT.
        float tx = drawerPanel.getTranslationX();
        if (tx >= 0f || tx < -drawerWidth) {
            drawerPanel.setTranslationX(-drawerWidth);
        }
        drawerPanel.animate().translationX(0f).setDuration(240)
                .setInterpolator(new DecelerateInterpolator(2f)).start();
        drawerScrim.animate().alpha(1f).setDuration(220).start();
    }

    private void closeDrawer() {
        if (!drawerOpen || drawerLayer == null) return;
        drawerOpen = false;
        drawerPanel.animate().cancel();
        drawerScrim.animate().cancel();
        drawerPanel.animate().translationX(-drawerWidth).setDuration(200)
                .setInterpolator(new AccelerateInterpolator(1.6f))
                .withEndAction(() -> {
                    if (!drawerOpen && drawerLayer != null) drawerLayer.setVisibility(View.GONE);
                }).start();
        drawerScrim.animate().alpha(0f).setDuration(180).start();
    }

    private void closeDrawerImmediate() {
        drawerOpen = false;
        if (drawerLayer != null) {
            drawerLayer.animate().cancel();
            drawerPanel.animate().cancel();
            drawerScrim.animate().cancel();
            drawerPanel.setTranslationX(-drawerWidth);
            drawerScrim.setAlpha(0f);
            drawerLayer.setVisibility(View.GONE);
        }
    }

    private void onLanguagePicked(String code) {
        if (busy) return;
        if (code.equals(L.langPref(this))) {
            closeDrawer();
            return;
        }
        L.setLangPref(this, code);
        closeDrawerImmediate();
        if (modelDialog != null && modelDialog.isShowing()) modelDialog.dismiss();
        buildUi();
    }

    private void onThemePicked(String code) {
        if (busy) return;
        if (code.equals(L.themePref(this))) {
            closeDrawer();
            return;
        }
        L.setThemePref(this, code);
        closeDrawerImmediate();
        if (modelDialog != null && modelDialog.isShowing()) modelDialog.dismiss();
        setupWindow();
        buildUi();
    }

    // ------------------------------------------------------------------ model choice

    private void selectModel(Models.Model m) {
        modelKey = m.key;
        getSharedPreferences("denimg", MODE_PRIVATE).edit().putString("model", m.key).apply();
        updateModelLabels();
    }

    private Models.Model selectedModel() {
        return Models.byKey(modelKey);
    }

    private void updateModelLabels() {
        if (workMode == MODE_ENHANCE) {
            EnhanceClient.Choice c = selectedEnhance();
            if (modelSelectName != null) modelSelectName.setText(c.name(vi));
            if (modelDesc != null) modelDesc.setText(c.desc(vi));
            if (aiLabel != null) aiLabel.setText(s("AI NÂNG CAO " + enhanceScale + "×", enhanceScale + "× ENHANCE AI"));
        } else {
            Models.Model m = selectedModel();
            if (modelSelectName != null) modelSelectName.setText(m.name(vi));
            if (modelDesc != null) modelDesc.setText(m.desc(vi));
            if (aiLabel != null) aiLabel.setText(s("MODEL AI", "AI MODEL"));
        }
    }

    private void restoreModelChoice() {
        SharedPreferences sp = getSharedPreferences("denimg", MODE_PRIVATE);
        String key = sp.getString("model", "auto");
        modelKey = Models.ALL.get(0).key;
        for (Models.Model m : Models.ALL) {
            if (m.key.equals(key)) {
                modelKey = key;
                break;
            }
        }
        updateModelLabels();
    }

    // ------------------------------------------------------------------ work mode + enhance AI choice

    private void restoreWorkMode() {
        int m = getSharedPreferences("denimg", MODE_PRIVATE).getInt("workMode", MODE_REMOVE);
        workMode = (m == MODE_ENHANCE) ? MODE_ENHANCE : (m == MODE_BLUR ? MODE_BLUR : MODE_REMOVE);
    }

    private void setWorkMode(int m) {
        if (busy || (m != MODE_REMOVE && m != MODE_BLUR && m != MODE_ENHANCE)) return;
        if (workMode == m) return;
        workMode = m;
        pendingRunMode = -1;
        getSharedPreferences("denimg", MODE_PRIVATE).edit().putInt("workMode", m).apply();
        updateWorkModeUi();
        refreshPreview();
    }

    private void restoreEnhanceChoice() {
        String key = getSharedPreferences("denimg", MODE_PRIVATE)
                .getString("enhanceModel", EnhanceClient.X4V3.key);
        enhanceKey = EnhanceClient.byKey(key).key;
        updateModelLabels();
    }

    private EnhanceClient.Choice selectedEnhance() {
        return EnhanceClient.byKey(enhanceKey);
    }

    private void selectEnhance(EnhanceClient.Choice c) {
        enhanceKey = c.key;
        getSharedPreferences("denimg", MODE_PRIVATE).edit().putString("enhanceModel", c.key).apply();
        updateModelLabels();
    }

    private void restoreEnhanceScale() {
        int s = getSharedPreferences("denimg", MODE_PRIVATE).getInt("enhanceScale", 4);
        enhanceScale = (s == 2 || s == 4 || s == 6) ? s : 4;
        styleScaleSegments();
        updateModelLabels();
    }

    private void setEnhanceScale(int s) {
        if (busy || (s != 2 && s != 4 && s != 6)) return;
        if (enhanceScale == s) return;
        enhanceScale = s;
        getSharedPreferences("denimg", MODE_PRIVATE).edit().putInt("enhanceScale", s).apply();
        styleScaleSegments();
        updateModelLabels();
        updatePrimaryButton();
        updateButtons();
    }

    private void styleScaleSegments() {
        styleOneSegment(scale2, enhanceScale == 2);
        styleOneSegment(scale4, enhanceScale == 4);
        styleOneSegment(scale6, enhanceScale == 6);
    }

    private void restoreBlurStrength() {
        int s = getSharedPreferences("denimg", MODE_PRIVATE).getInt("blurStrength", 1);
        blurStrength = (s == 0 || s == 1 || s == 2) ? s : 1;
        styleBlurSegments();
    }

    private void setBlurStrength(int s) {
        if (busy || (s != 0 && s != 1 && s != 2)) return;
        if (blurStrength == s) return;
        blurStrength = s;
        getSharedPreferences("denimg", MODE_PRIVATE).edit().putInt("blurStrength", s).apply();
        styleBlurSegments();
        refreshPreview();
    }

    private void styleBlurSegments() {
        styleOneSegment(blurLight, blurStrength == 0);
        styleOneSegment(blurMedium, blurStrength == 1);
        styleOneSegment(blurStrong, blurStrength == 2);
    }

    private void updateWorkModeUi() {
        if (modeRemove != null) {
            styleOneSegment(modeRemove, workMode == MODE_REMOVE);
            styleOneSegment(modeBlur, workMode == MODE_BLUR);
            styleOneSegment(modeEnhance, workMode == MODE_ENHANCE);
        }
        if (bgRow != null) bgRow.setVisibility(workMode == MODE_REMOVE ? View.VISIBLE : View.GONE);
        if (scaleRow != null) scaleRow.setVisibility(workMode == MODE_ENHANCE ? View.VISIBLE : View.GONE);
        if (blurRow != null) blurRow.setVisibility(workMode == MODE_BLUR ? View.VISIBLE : View.GONE);
        styleScaleSegments();
        styleBlurSegments();
        updateModelLabels();
        updatePrimaryButton();
        updateButtons();
    }

    private void updatePrimaryButton() {
        if (btnRemove == null) return;
        View icon = btnRemove.getChildCount() > 0 ? btnRemove.getChildAt(0) : null;
        if (icon instanceof ImageView) {
            int iconRes = workMode == MODE_ENHANCE ? R.drawable.ic_cpu
                    : (workMode == MODE_BLUR ? R.drawable.ic_sliders : R.drawable.ic_sparkles);
            ((ImageView) icon).setImageResource(iconRes);
        }
        View label = btnRemove.getChildCount() > 1 ? btnRemove.getChildAt(1) : null;
        if (label instanceof TextView) {
            String text;
            if (workMode == MODE_ENHANCE) {
                text = s("Nâng cao AI " + enhanceScale + "×", "Enhance " + enhanceScale + "×");
            } else if (workMode == MODE_BLUR) {
                text = s("Làm mờ nền", "Blur background");
            } else {
                text = s("Tách nền", "Remove background");
            }
            ((TextView) label).setText(text);
        }
    }

    private void runPrimaryAction() {
        if (busy) return;
        if (originalBytes == null || originalBitmap == null) {
            pendingRunMode = workMode;
            openPicker();
            return;
        }
        if (workMode == MODE_ENHANCE) {
            startEnhanceSelected();
        } else if (workMode == MODE_BLUR) {
            startBlurSelected();
        } else {
            startRemove();
        }
    }

    private void showAiDialog() {
        if (workMode == MODE_ENHANCE) showEnhanceDialog();
        else showModelDialog();
    }

    private void showEnhanceDialog() {
        if (busy || (modelDialog != null && modelDialog.isShowing())) return;
        vi = L.isVi(this);
        final Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        d.setCancelable(true);
        modelDialog = d;

        FrameLayout wrap = new FrameLayout(this);
        wrap.setPadding(dp(6), dp(6), dp(6), dp(6));
        wrap.setBackgroundColor(Color.TRANSPARENT);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(gdStroke(C_CARD, C_BORDER, 14, 1));
        card.setElevation(dp(12));
        card.setPadding(dp(8), dp(8), dp(8), dp(8));
        wrap.addView(card, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(10), dp(6), dp(2), dp(6));
        header.addView(tv(s("Chọn AI nâng cao", "Choose enhancement AI"), 16, C_FG, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        ImageView close = iconView(R.drawable.ic_x, 18, C_MUTED);
        close.setPadding(dp(9), dp(9), dp(9), dp(9));
        close.setBackground(ripple(C_RIPPLE, gd(0x00000000, 8), 8));
        close.setClickable(true);
        close.setFocusable(true);
        close.setContentDescription(s("Đóng", "Close"));
        close.setOnClickListener(v -> d.dismiss());
        header.addView(close, lp(dp(36), dp(36)));
        card.addView(header, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView sub = tv(s("Model Real-ESRGAN chạy miễn phí trên Hugging Face Spaces (cần Internet). Chọn mức phóng to 2×/4×/6× trên thẻ chính. Ảnh lớn hơn 600px được thu gọn để xử lý nhanh; kết quả tối đa 3600px.",
                        "Real-ESRGAN models run free on public Hugging Face Spaces (Internet required). Pick 2×/4×/6× on the main card. Photos larger than 600px are shrunk for speed; results are up to 3600px."),
                12, C_MUTED, false);
        sub.setPadding(dp(10), 0, dp(10), dp(8));
        sub.setLineSpacing(dp(1), 1f);
        card.addView(sub, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        int listH = Math.min(EnhanceClient.ALL.length * dp(118), dp(400));
        card.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, listH));

        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        String currentKey = selectedEnhance().key;
        for (final EnhanceClient.Choice c : EnhanceClient.ALL) {
            boolean sel = c.key.equals(currentKey);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(10), dp(9), dp(10), dp(9));
            row.setBackground(ripple(C_RIPPLE_SOFT, gd(sel ? C_MUTED_BG : 0x00000000, 8), 8));
            row.setClickable(true);
            row.setFocusable(true);

            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.addView(tv(c.name(vi), 14, C_FG, true));
            TextView ds = tv(c.desc(vi), 12, C_MUTED, false);
            ds.setLineSpacing(dp(1), 1f);
            LinearLayout.LayoutParams dslp = lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            dslp.topMargin = dp(2);
            texts.addView(ds, dslp);
            row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            ImageView check = iconView(R.drawable.ic_check, 18, C_FG);
            check.setVisibility(sel ? View.VISIBLE : View.INVISIBLE);
            LinearLayout.LayoutParams clp = lp(dp(18), dp(18));
            clp.setMarginStart(dp(10));
            row.addView(check, clp);

            row.setOnClickListener(v -> {
                selectEnhance(c);
                d.dismiss();
            });
            list.addView(row, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        d.setContentView(wrap);
        d.setOnDismissListener(di -> {
            if (modelDialog == d) modelDialog = null;
        });
        Window w = d.getWindow();
        if (w != null) w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        d.show();
        if (w != null) {
            int screenW = getResources().getDisplayMetrics().widthPixels;
            w.setLayout(Math.min(dp(380), screenW - dp(24)), ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    private void showModelDialog() {
        if (busy || (modelDialog != null && modelDialog.isShowing())) return;
        vi = L.isVi(this);
        final Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        d.setCancelable(true);
        modelDialog = d;

        FrameLayout wrap = new FrameLayout(this);
        wrap.setPadding(dp(6), dp(6), dp(6), dp(6));
        wrap.setBackgroundColor(Color.TRANSPARENT);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(gdStroke(C_CARD, C_BORDER, 14, 1));
        card.setElevation(dp(12));
        card.setPadding(dp(8), dp(8), dp(8), dp(8));
        wrap.addView(card, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(10), dp(6), dp(2), dp(6));
        header.addView(tv(s("Chọn model AI", "Choose an AI model"), 16, C_FG, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        ImageView close = iconView(R.drawable.ic_x, 18, C_MUTED);
        close.setPadding(dp(9), dp(9), dp(9), dp(9));
        close.setBackground(ripple(C_RIPPLE, gd(0x00000000, 8), 8));
        close.setClickable(true);
        close.setFocusable(true);
        close.setContentDescription(s("Đóng", "Close"));
        close.setOnClickListener(v -> d.dismiss());
        header.addView(close, lp(dp(36), dp(36)));
        card.addView(header, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView sub = tv(s("Model chạy miễn phí trên Hugging Face Spaces.", "Models run free on public Hugging Face Spaces."), 12, C_MUTED, false);
        sub.setPadding(dp(10), 0, dp(10), dp(8));
        card.addView(sub, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        int listH = Math.min(Models.ALL.size() * dp(64), dp(400));
        card.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, listH));

        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        String currentKey = selectedModel().key;
        for (final Models.Model m : Models.ALL) {
            boolean sel = m.key.equals(currentKey);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(10), dp(9), dp(10), dp(9));
            row.setBackground(ripple(C_RIPPLE_SOFT, gd(sel ? C_MUTED_BG : 0x00000000, 8), 8));
            row.setClickable(true);
            row.setFocusable(true);

            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.addView(tv(m.name(vi), 14, C_FG, true));
            TextView ds = tv(m.desc(vi), 12, C_MUTED, false);
            ds.setLineSpacing(dp(1), 1f);
            LinearLayout.LayoutParams dslp = lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            dslp.topMargin = dp(2);
            texts.addView(ds, dslp);
            row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            ImageView check = iconView(R.drawable.ic_check, 18, C_FG);
            check.setVisibility(sel ? View.VISIBLE : View.INVISIBLE);
            LinearLayout.LayoutParams clp = lp(dp(18), dp(18));
            clp.setMarginStart(dp(10));
            row.addView(check, clp);

            row.setOnClickListener(v -> {
                selectModel(m);
                d.dismiss();
            });
            list.addView(row, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        d.setContentView(wrap);
        d.setOnDismissListener(di -> {
            if (modelDialog == d) modelDialog = null;
        });
        Window w = d.getWindow();
        if (w != null) w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        d.show();
        if (w != null) {
            int screenW = getResources().getDisplayMetrics().widthPixels;
            w.setLayout(Math.min(dp(380), screenW - dp(24)), ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    // ------------------------------------------------------------------ preview + bg

    private String bgName(int idx) {
        return vi ? BG_NAMES_VI[idx] : BG_NAMES_EN[idx];
    }

    private int bgCount() {
        return BG_COLORS.length;
    }

    private int bgValue(int idx) {
        return (idx >= 0 && idx < BG_COLORS.length) ? BG_COLORS[idx] : BG_TRANSPARENT;
    }

    private int bgIndex() {
        int count = bgCount();
        for (int i = 0; i < count; i++) {
            if (bgValue(i) == bgMode) return i;
        }
        return 0;
    }

    private void selectBg(int idx) {
        if (busy || workMode != MODE_REMOVE || resultIsEnhanced || resultIsBlurred) return;
        if (idx < 0 || idx >= bgCount()) return;
        bgMode = bgValue(idx);
        if (bgCaption != null) {
            bgCaption.setText(bgName(idx));
            bgCaption.setTextColor(C_FG);
        }
        renderBgDots();
        refreshPreview();
    }

    private void renderBgDots() {
        int unselStroke = C_DOT_STROKE;
        int count = bgCount();
        for (int i = 0; i < bgDots.size() && i < count; i++) {
            View dot = bgDots.get(i);
            int value = bgValue(i);
            boolean sel = value == bgMode;
            int size = sel ? dp(26) : dp(22);
            LinearLayout.LayoutParams p = (LinearLayout.LayoutParams) dot.getLayoutParams();
            p.width = size;
            p.height = size;
            dot.setLayoutParams(p);
            if (value == BG_TRANSPARENT) {
                dot.setBackground(new CheckerDrawable(dp(5), size / 2f, false, dp(sel ? 2.5f : 1.2f),
                        sel ? C_FG : unselStroke, C_CHECKER, C_CHECKER_ALT));
            } else {
                GradientDrawable g = new GradientDrawable();
                g.setShape(GradientDrawable.OVAL);
                g.setColor(value);
                g.setStroke(dp(sel ? 2.5f : 1.2f), sel ? C_FG : unselStroke);
                dot.setBackground(g);
            }
        }
    }

    private void setShowingResult(boolean result) {
        if (resultBitmap == null && result) return;
        if (showingResult == result) return;
        showingResult = result;
        styleSegments();
        refreshPreview();
    }

    private void styleSegments() {
        styleOneSegment(toggleOriginal, !showingResult);
        styleOneSegment(toggleResult, showingResult);
    }

    private void styleOneSegment(TextView t, boolean selected) {
        if (t == null) return;
        if (selected) {
            t.setBackground(gdStroke(C_SEGMENT, C_BORDER, 7, 1));
            t.setTextColor(C_FG);
            t.setElevation(dp(1));
        } else {
            t.setBackground(null);
            t.setTextColor(C_MUTED);
            t.setElevation(0);
        }
    }

    private void refreshPreview() {
        if (previewImage == null) return;
        boolean resultShown = showingResult && resultBitmap != null;
        Bitmap base = resultShown ? resultBitmap : originalBitmap;
        Bitmap shown = base;
        if (resultShown && resultIsBlurred && originalBitmap != null) {
            Bitmap comp = getBlurPreviewComposite();
            if (comp != null) shown = comp;
        }
        previewImage.setImageBitmapKeepState(shown);
        if (previewFrame != null) {
            previewFrame.setClickable(base == null);
            previewFrame.setFocusable(base == null);
        }
        if (placeholderBox != null) placeholderBox.setVisibility(base == null ? View.VISIBLE : View.GONE);
        if (overlayLabel != null) {
            String ov;
            if (resultIsEnhanced) ov = s("Đã nâng cao", "Enhanced");
            else if (resultIsBlurred) ov = s("Làm mờ nền", "Blurred");
            else ov = s("Kết quả", "Result");
            overlayLabel.setText(ov);
            overlayLabel.setVisibility(resultShown ? View.VISIBLE : View.GONE);
        }
        if (zoomHint != null) zoomHint.setVisibility(base == null ? View.GONE : View.VISIBLE);
        boolean zoomed = previewImage.isZoomed();
        updateZoomButton(zoomed);
        if (btnResetZoom != null) btnResetZoom.setVisibility(base == null ? View.GONE : View.VISIBLE);

        if (previewFrame != null) {
            boolean neutral = base == null || !resultShown || resultIsEnhanced || resultIsBlurred
                    || bgMode == BG_TRANSPARENT;
            if (neutral) {
                previewFrame.setBackground(new CheckerDrawable(dp(16), dp(8), true, dp(1), C_BORDER, C_CHECKER, C_CHECKER_ALT));
            } else {
                previewFrame.setBackground(gd(bgMode, 8));
            }
        }
        previewImage.setAlpha(1f);
    }

    // ------------------------------------------------------------------ blurred background (blur mode)

    private void recycleBlurPreviewCache() {
        if (blurPreviewCache != null && !blurPreviewCache.isRecycled()) blurPreviewCache.recycle();
        blurPreviewCache = null;
        blurPreviewCutout = null;
        blurPreviewOriginal = null;
        blurPreviewStrength = -1;
    }

    /** Draws a soft, dimmed, cover-cropped blur of the photo across the whole canvas. */
    private void drawBlurredPhoto(Canvas c, int w, int h, Bitmap src, int strength, int dimColor) {
        if (src == null || src.isRecycled() || w <= 0 || h <= 0) return;
        Bitmap tiny = null;
        Bitmap mid = null;
        try {
            int longSide = strength == 0 ? 64 : (strength == 1 ? 32 : 16);
            tiny = blurThumb(src, longSide);
            if (tiny == null) return;
            float sw = tiny.getWidth(), sh = tiny.getHeight();
            float scale = Math.max(w / sw, h / sh);
            float dw = sw * scale, dh = sh * scale;
            float left = (w - dw) / 2f, top = (h - dh) / 2f;
            int midW = Math.max(2, Math.round(dw / 3f));
            int midH = Math.max(2, Math.round(dh / 3f));
            mid = Bitmap.createScaledBitmap(tiny, midW, midH, true);
            Paint p = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
            p.setFilterBitmap(true);
            c.drawBitmap(mid, new Rect(0, 0, mid.getWidth(), mid.getHeight()),
                    new RectF(left, top, left + dw, top + dh), p);
            // subtle darkening so the sharp subject in front stands out
            c.drawColor(dimColor);
        } catch (OutOfMemoryError oom) {
            c.drawColor(0xFF24242A);
        } catch (Exception ignored) {
            c.drawColor(0xFF24242A);
        } finally {
            if (tiny != null && !tiny.isRecycled()) tiny.recycle();
            if (mid != null && !mid.isRecycled()) mid.recycle();
        }
    }

    /** Small smoothed thumbnail of the photo; when stretched back up it reads as a strong blur. */
    private Bitmap blurThumb(Bitmap src, int longSide) {
        if (src == null || src.isRecycled()) return null;
        int w = src.getWidth(), h = src.getHeight();
        if (w <= 0 || h <= 0) return null;
        float sc = longSide / (float) Math.max(w, h);
        int tw = Math.max(2, Math.round(w * sc));
        int th = Math.max(2, Math.round(h * sc));
        Bitmap small = Bitmap.createScaledBitmap(src, tw, th, true);
        if (small == src) small = src.copy(Bitmap.Config.ARGB_8888, false);
        if (small == null) return null;
        Bitmap blurred = boxBlurTiny(small, 2);
        if (blurred != null) small.recycle();
        return blurred != null ? blurred : small;
    }

    private static Bitmap boxBlurTiny(Bitmap src, int radius) {
        int w = src.getWidth(), h = src.getHeight();
        if (w <= 0 || h <= 0) return null;
        int[] px = new int[w * h];
        src.getPixels(px, 0, w, 0, 0, w, h);
        int[] tmp = new int[w * h];
        for (int pass = 0; pass < 2; pass++) {
            for (int y = 0; y < h; y++) {
                int row = y * w;
                for (int x = 0; x < w; x++) {
                    int a = 0, r = 0, g = 0, b = 0, n = 0;
                    for (int k = -radius; k <= radius; k++) {
                        int xx = x + k;
                        if (xx < 0) xx = 0;
                        else if (xx >= w) xx = w - 1;
                        int c = px[row + xx];
                        a += (c >>> 24) & 0xFF;
                        r += (c >> 16) & 0xFF;
                        g += (c >> 8) & 0xFF;
                        b += c & 0xFF;
                        n++;
                    }
                    tmp[row + x] = ((a / n) << 24) | ((r / n) << 16) | ((g / n) << 8) | (b / n);
                }
            }
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int a = 0, r = 0, g = 0, b = 0, n = 0;
                    for (int k = -radius; k <= radius; k++) {
                        int yy = y + k;
                        if (yy < 0) yy = 0;
                        else if (yy >= h) yy = h - 1;
                        int c = tmp[yy * w + x];
                        a += (c >>> 24) & 0xFF;
                        r += (c >> 16) & 0xFF;
                        g += (c >> 8) & 0xFF;
                        b += c & 0xFF;
                        n++;
                    }
                    px[y * w + x] = ((a / n) << 24) | ((r / n) << 16) | ((g / n) << 8) | (b / n);
                }
            }
        }
        return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888);
    }

    /** Cached preview composite of the cut-out over a blurred copy of the original photo (max side 1600px). */
    private Bitmap getBlurPreviewComposite() {
        if (resultBitmap == null || originalBitmap == null
                || resultBitmap.isRecycled() || originalBitmap.isRecycled()) return null;
        if (blurPreviewCache != null && !blurPreviewCache.isRecycled()
                && blurPreviewCutout == resultBitmap && blurPreviewOriginal == originalBitmap
                && blurPreviewStrength == blurStrength) {
            return blurPreviewCache;
        }
        recycleBlurPreviewCache();
        try {
            int w = resultBitmap.getWidth(), h = resultBitmap.getHeight();
            float sc = Math.min(1f, 1600f / Math.max(w, h));
            int cw = sc < 1f ? Math.max(1, Math.round(w * sc)) : w;
            int ch = sc < 1f ? Math.max(1, Math.round(h * sc)) : h;
            Bitmap out = Bitmap.createBitmap(cw, ch, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(out);
            drawBlurredPhoto(c, cw, ch, originalBitmap, blurStrength, 0x22000000);
            Paint p = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
            c.drawBitmap(resultBitmap, new Rect(0, 0, w, h), new RectF(0, 0, cw, ch), p);
            blurPreviewCache = out;
            blurPreviewCutout = resultBitmap;
            blurPreviewOriginal = originalBitmap;
            blurPreviewStrength = blurStrength;
            return out;
        } catch (OutOfMemoryError oom) {
            recycleBlurPreviewCache();
            return null;
        }
    }

    private void updateZoomButton(boolean zoomed) {
        if (btnResetZoom == null) return;
        btnResetZoom.setImageResource(zoomed ? R.drawable.ic_fit : R.drawable.ic_zoom_in);
        btnResetZoom.setImageTintList(ColorStateList.valueOf(C_FG));
        btnResetZoom.setContentDescription(zoomed
                ? s("Đặt lại thu phóng", "Reset zoom")
                : s("Phóng to ảnh", "Zoom in"));
    }

    private void updateButtons() {
        boolean hasImg = originalBytes != null;
        boolean hasResult = resultBitmap != null;
        setEnabledLook(btnPick, !busy);
        setEnabledLook(btnRemove, !busy);
        setEnabledLook(btnSave, !busy && hasResult);
        setEnabledLook(btnShare, !busy && hasResult);
        boolean canEnhanceResult = hasResult && !resultIsBlurred && !resultIsEnhanced;
        if (btnEnhanceResult != null) {
            btnEnhanceResult.setVisibility(canEnhanceResult ? View.VISIBLE : View.GONE);
            setEnabledLook(btnEnhanceResult, !busy && canEnhanceResult);
            if (canEnhanceResult) {
                setButtonLabel(btnEnhanceResult, s("Nâng cao " + enhanceScale + "×", "Enhance " + enhanceScale + "×"));
            }
        }
        setEnabledLook(modelSelect, !busy);
        if (modeRow != null) modeRow.setAlpha(busy ? 0.42f : 1f);
        if (scaleRow != null) scaleRow.setAlpha(busy ? 0.42f : 1f);
        if (blurRow != null) blurRow.setAlpha(busy ? 0.42f : 1f);
        if (btnMenu != null) btnMenu.setAlpha(busy ? 0.4f : 1f);
        if (resultButtons != null) resultButtons.setVisibility(hasResult ? View.VISIBLE : View.GONE);
        if (toggleRow != null) toggleRow.setVisibility(hasResult ? View.VISIBLE : View.GONE);
        if (bgRow != null) {
            // Always occupies its slot in the options box; dim it when export backgrounds do not apply.
            boolean bgApplicable = workMode == MODE_REMOVE && !resultIsEnhanced && !resultIsBlurred;
            bgRow.setAlpha(bgApplicable ? 1f : 0.35f);
            for (View dot : bgDots) dot.setEnabled(bgApplicable && !busy);
        }
    }

    private void setButtonLabel(LinearLayout b, String text) {
        if (b == null || b.getChildCount() < 2) return;
        View v = b.getChildAt(1);
        if (v instanceof TextView) ((TextView) v).setText(text);
    }

    private void setEnabledLook(View v, boolean enabled) {
        if (v == null) return;
        v.setEnabled(enabled);
        v.setAlpha(enabled ? 1f : 0.42f);
    }

    private void setStatus(String viText, String enText, int tone) {
        statusVi = viText;
        statusEn = enText;
        statusTone = tone;
        if (statusText != null && !busy) {
            statusText.setText(s(viText, enText));
            statusText.setTextColor(colorForTone(tone));
            statusText.setVisibility(View.VISIBLE);
        }
    }

    // ------------------------------------------------------------------ progress modal

    private void showProgressModal(String title) {
        hideProgressModal();
        Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        d.setCancelable(false);
        d.setCanceledOnTouchOutside(false);
        progressDialog = d;

        FrameLayout wrap = new FrameLayout(this);
        wrap.setPadding(dp(6), dp(6), dp(6), dp(6));
        wrap.setBackgroundColor(Color.TRANSPARENT);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(gdStroke(C_CARD, C_BORDER, 14, 1));
        card.setElevation(dp(12));
        card.setPadding(dp(20), dp(20), dp(20), dp(18));
        wrap.addView(card, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        ProgressBar spinner = new ProgressBar(this, null, android.R.attr.progressBarStyleSmall);
        spinner.setIndeterminate(true);
        spinner.setIndeterminateTintList(ColorStateList.valueOf(C_FG));
        head.addView(spinner, lp(dp(24), dp(24)));
        pmTitle = tv(title, 15.5f, C_FG, true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(dp(12));
        head.addView(pmTitle, tlp);
        card.addView(head, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        pmStage = tv("", 13, C_MUTED, false);
        pmStage.setLineSpacing(dp(2), 1f);
        card.addView(pmStage, lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 14, 0, 0));

        pmElapsed = tv("", 12, C_SUBTLE, false);
        card.addView(pmElapsed, lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 4, 0, 0));

        ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setIndeterminate(true);
        bar.setIndeterminateTintList(ColorStateList.valueOf(C_FG));
        card.addView(bar, lpMargins(ViewGroup.LayoutParams.MATCH_PARENT, dp(4), 0, 16, 0, 0));

        d.setContentView(wrap);
        Window w = d.getWindow();
        if (w != null) w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        d.show();
        if (w != null) {
            int screenW = getResources().getDisplayMetrics().widthPixels;
            w.setLayout(Math.min(dp(360), screenW - dp(40)), ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        pmStart = System.currentTimeMillis();
        if (pmElapsed != null) pmElapsed.setText(vi ? "Đã chờ 0 giây" : "Waiting 0s");
        main.removeCallbacks(pmTicker);
        main.postDelayed(pmTicker, 500);
    }

    /** Inline scanning animation over the preview with a compact progress pill (no blocking dialog). */
    private void startInlineProgress(String titleVi, String titleEn) {
        hideProgressModal();
        vi = L.isVi(this);
        inlineRunning = true;
        inlineTitleVi = titleVi;
        inlineTitleEn = titleEn;
        inlineStageText = s("Đang chuẩn bị…", "Getting ready…");
        inlineTone = TONE_MUTED;
        pmStart = System.currentTimeMillis();
        if (scanOverlay != null) scanOverlay.setScanning(true);
        if (scanStatus != null) {
            scanStatus.setVisibility(View.VISIBLE);
            scanStatus.setText(s(titleVi, titleEn) + " • " + inlineStageText + " • 0s");
            scanStatus.setTextColor(Color.WHITE);
        }
        main.removeCallbacks(pmTicker);
        main.postDelayed(pmTicker, 500);
    }

    private void stopInlineProgress() {
        if (!inlineRunning) return;
        inlineRunning = false;
        if (scanOverlay != null) scanOverlay.setScanning(false);
        if (scanStatus != null) {
            scanStatus.setVisibility(View.GONE);
            scanStatus.setText("");
        }
        main.removeCallbacks(pmTicker);
    }

    private void updateProgress(String stageText, int tone) {
        if (pmStage != null) {
            pmStage.setText(stageText);
            pmStage.setTextColor(colorForTone(tone));
        }
        if (inlineRunning) {
            inlineStageText = stageText;
            inlineTone = tone;
            if (scanStatus != null) {
                long sec = Math.max(0, (System.currentTimeMillis() - pmStart) / 1000);
                scanStatus.setText(s(inlineTitleVi, inlineTitleEn) + " • " + inlineStageText + " • " + sec + "s");
                scanStatus.setTextColor(tone == TONE_WARNING ? 0xFFF0C36A : Color.WHITE);
            }
        }
    }

    private void hideProgressModal() {
        main.removeCallbacks(pmTicker);
        Dialog d = progressDialog;
        progressDialog = null;
        pmTitle = null;
        pmStage = null;
        pmElapsed = null;
        if (d != null) {
            try {
                if (d.isShowing()) d.dismiss();
            } catch (Exception ignored) {
            }
        }
        stopInlineProgress();
    }

    // ------------------------------------------------------------------ busy + stage

    private void setBusy(boolean b) {
        busy = b;
        if (b) {
            if (statusText != null) statusText.setVisibility(View.INVISIBLE);
        } else {
            hideProgressModal();
        }
        updateButtons();
    }

    private void onStageFromWorker(int s, boolean blur) {
        main.post(() -> {
            if (!busy) return;
            if (s == GradioClient.STAGE_UPLOAD) {
                updateProgress(s("Đang tải ảnh lên máy chủ AI…", "Uploading the image to the AI server…"), TONE_MUTED);
            } else if (s == GradioClient.STAGE_AI) {
                if (blur) {
                    updateProgress(s("AI đang tách chủ thể khỏi nền…", "The AI is separating the subject from the background…"), TONE_MUTED);
                } else {
                    updateProgress(s("AI đang tách nền…", "The AI is removing the background…"), TONE_MUTED);
                }
            } else {
                updateProgress(s("Đang tải ảnh kết quả…", "Downloading the result image…"), TONE_MUTED);
            }
        });
    }

    private void runBg(Runnable r) {
        executor.execute(() -> {
            try {
                r.run();
            } catch (Throwable t) {
                final String msg = t.getMessage() == null ? t.toString() : t.getMessage();
                main.post(() -> onError(msg));
            }
        });
    }

    private void onError(String msg) {
        hideProgressModal();
        if (busy) setBusy(false);
        setStatus("⚠ " + msg, "⚠ " + msg, TONE_ERROR);
        updateButtons();
    }

    // ------------------------------------------------------------------ picking images

    private void openPicker() {
        if (busy) return;
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("image/*");
        i.addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(Intent.createChooser(i, s("Chọn ảnh", "Choose image")), REQ_PICK);
        } catch (Exception e) {
            String msg = s("Không mở được trình chọn ảnh: ", "Could not open the image picker: ") + e.getMessage();
            setStatus("⚠ " + msg, "⚠ " + msg, TONE_ERROR);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK) {
            if (resultCode == RESULT_OK && data != null) {
                Uri uri = data.getData();
                if (uri != null) loadImageUri(uri);
            } else {
                pendingRunMode = -1;
            }
        } else if (requestCode == REQ_TREE) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                Uri tree = data.getData();
                int flags = data.getFlags()
                        & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                try {
                    getContentResolver().takePersistableUriPermission(tree, flags);
                } catch (Exception ignored) {
                }
                String name = folderDisplayName(tree);
                getSharedPreferences("denimg", MODE_PRIVATE).edit()
                        .putString("saveFolderUri", tree.toString())
                        .putString("saveFolderName", name)
                        .apply();
                vi = L.isVi(this);
                buildUi();
                setStatus("Ảnh sẽ lưu vào " + name + ".", "Images will be saved to " + name + ".", TONE_SUCCESS);
            }
        }
    }

    private void handleIntent(Intent intent) {
        if (intent == null) return;
        pendingRunMode = -1;
        String action = intent.getAction();
        Uri uri = null;
        if (Intent.ACTION_SEND.equals(action)) {
            if (Build.VERSION.SDK_INT >= 33) {
                Parcelable p = intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri.class);
                if (p instanceof Uri) uri = (Uri) p;
            }
            if (uri == null) {
                Parcelable p = intent.getParcelableExtra(Intent.EXTRA_STREAM);
                if (p instanceof Uri) uri = (Uri) p;
            }
            if (uri == null && intent.getClipData() != null && intent.getClipData().getItemCount() > 0) {
                uri = intent.getClipData().getItemAt(0).getUri();
            }
            String type = intent.getType();
            if (uri != null && (type == null || type.startsWith("image/"))) {
                loadImageUri(uri);
            }
        } else if (Intent.ACTION_VIEW.equals(action)) {
            uri = intent.getData();
            String type = intent.getType();
            if (uri != null && (type == null || type.startsWith("image/"))) {
                loadImageUri(uri);
            }
        }
    }

    private void loadImageUri(final Uri uri) {
        if (busy || uri == null) return;
        vi = L.isVi(this);
        setBusy(true);
        showProgressModal(s("Đang đọc ảnh", "Reading image"));
        updateProgress(s("Đang giải mã ảnh…", "Decoding the image…"), TONE_MUTED);
        runBg(() -> {
            try {
                byte[] raw = readBytes(uri, 80 * 1024 * 1024);
                final Prepared p = prepareImage(raw);
                main.post(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    hideProgressModal();
                    setBusy(false);
                    recycleIfNotOriginal(originalBitmap);
                    originalBitmap = p.bitmap;
                    originalBytes = p.bytes;
                    originalName = p.name;
                    originalMime = p.mime;
                    recycleBlurPreviewCache();
                    if (resultBitmap != null && resultBitmap != originalBitmap) {
                        resultBitmap.recycle();
                    }
                    resultBitmap = null;
                    resultIsEnhanced = false;
                    resultIsBlurred = false;
                    showingResult = false;
                    lastSavedUri = null;
                    if (previewImage != null) previewImage.resetZoom();
                    refreshPreview();
                    updateButtons();
                    int auto = pendingRunMode;
                    pendingRunMode = -1;
                    if (auto == MODE_ENHANCE) {
                        startEnhanceSelected();
                        return;
                    }
                    if (auto == MODE_BLUR) {
                        startBlurSelected();
                        return;
                    }
                    if (auto == MODE_REMOVE) {
                        startRemove();
                        return;
                    }
                    setStatus("Đã chọn ảnh " + p.bitmap.getWidth() + "×" + p.bitmap.getHeight()
                                    + ". Chọn chế độ và AI ở thẻ phía trên rồi nhấn nút chính để bắt đầu.",
                            "Image selected " + p.bitmap.getWidth() + "×" + p.bitmap.getHeight()
                                    + ". Pick a mode and AI in the card above, then tap the main button to start.",
                            TONE_MUTED);
                });
            } catch (Exception e) {
                final String msg = e.getMessage() == null
                        ? s("Không đọc được ảnh.", "Could not read the image.") : e.getMessage();
                main.post(() -> {
                    pendingRunMode = -1;
                    onError(msg);
                });
            }
        });
    }

    private void recycleIfNotOriginal(Bitmap old) {
        if (old != null && old != resultBitmap && !old.isRecycled()) old.recycle();
    }

    private static final class Prepared {
        Bitmap bitmap;
        byte[] bytes;
        String name;
        String mime;

        Prepared(Bitmap bitmap, byte[] bytes, String name, String mime) {
            this.bitmap = bitmap;
            this.bytes = bytes;
            this.name = name;
            this.mime = mime;
        }
    }

    private byte[] readBytes(Uri uri, int cap) throws IOException {
        InputStream in = getContentResolver().openInputStream(uri);
        if (in == null) throw new IOException(s("Không mở được ảnh đã chọn.", "Could not open the selected image."));
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n, total = 0;
            while ((n = in.read(buf)) != -1) {
                total += n;
                if (total > cap) throw new IOException(s(
                        "Ảnh quá lớn (trên 80MB). Hãy chọn ảnh nhỏ hơn.",
                        "The image is too large (over 80 MB). Please choose a smaller image."));
                bos.write(buf, 0, n);
            }
            if (total == 0) throw new IOException(s("Tệp ảnh rỗng.", "The image file is empty."));
            return bos.toByteArray();
        } finally {
            try {
                in.close();
            } catch (IOException ignored) {
            }
        }
    }

    private Prepared prepareImage(byte[] raw) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(raw, 0, raw.length, bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw new IOException(s("Tệp đã chọn không phải ảnh hợp lệ.", "The selected file is not a valid image."));
        }
        int maxSide = 2048;
        int sample = 1;
        while (Math.max(bounds.outWidth, bounds.outHeight) / sample > maxSide) sample *= 2;

        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
        Bitmap bmp = BitmapFactory.decodeByteArray(raw, 0, raw.length, opts);
        if (bmp == null) throw new IOException(s("Không giải mã được ảnh.", "Could not decode the image."));

        int orientation = ExifInterface.ORIENTATION_NORMAL;
        try {
            ExifInterface exif = new ExifInterface(new ByteArrayInputStream(raw));
            orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
        } catch (Throwable ignored) {
        }
        Matrix m = new Matrix();
        switch (orientation) {
            case ExifInterface.ORIENTATION_ROTATE_90:
                m.postRotate(90);
                break;
            case ExifInterface.ORIENTATION_ROTATE_180:
                m.postRotate(180);
                break;
            case ExifInterface.ORIENTATION_ROTATE_270:
                m.postRotate(270);
                break;
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL:
                m.postScale(-1, 1);
                break;
            case ExifInterface.ORIENTATION_FLIP_VERTICAL:
                m.postScale(1, -1);
                break;
            case ExifInterface.ORIENTATION_TRANSPOSE:
                m.postRotate(90);
                m.postScale(-1, 1);
                break;
            case ExifInterface.ORIENTATION_TRANSVERSE:
                m.postRotate(270);
                m.postScale(-1, 1);
                break;
            default:
                break;
        }
        float sc = Math.min(1f, maxSide / (float) Math.max(bmp.getWidth(), bmp.getHeight()));
        if (sc < 1f) m.postScale(sc, sc);
        if (!m.isIdentity()) {
            Bitmap nb = Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), m, true);
            if (nb != bmp) bmp.recycle();
            bmp = nb;
        }

        if (bmp.getConfig() == Bitmap.Config.HARDWARE) {
            Bitmap nb = bmp.copy(Bitmap.Config.ARGB_8888, true);
            if (nb != null) {
                bmp.recycle();
                bmp = nb;
            }
        }

        boolean hasAlpha = bmp.hasAlpha();
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        String name, mime;
        if (hasAlpha) {
            if (!bmp.compress(Bitmap.CompressFormat.PNG, 100, bos)) {
                throw new IOException(s("Không nén được ảnh.", "Could not compress the image."));
            }
            name = "image.png";
            mime = "image/png";
        } else {
            if (!bmp.compress(Bitmap.CompressFormat.JPEG, 93, bos)) {
                throw new IOException(s("Không nén được ảnh.", "Could not compress the image."));
            }
            name = "image.jpg";
            mime = "image/jpeg";
        }
        return new Prepared(bmp, bos.toByteArray(), name, mime);
    }

    // ------------------------------------------------------------------ remove background

    private String fallbackVi;
    private String fallbackEn;

    private void startRemove() {
        if (busy || originalBytes == null) return;
        vi = L.isVi(this);
        fallbackVi = null;
        fallbackEn = null;
        final Models.Model chosen = selectedModel();
        final long t0 = System.currentTimeMillis();
        setBusy(true);
        showingResult = false;
        styleSegments();
        refreshPreview();
        startInlineProgress("Đang tách nền", "Removing background");
        updateProgress(s("Đang chuẩn bị…", "Getting ready…"), TONE_MUTED);
        runBg(() -> {
            try {
                Models.Model used = chosen;
                byte[] out;
                try {
                    out = GradioClient.removeBackground(chosen, originalBytes, originalName, originalMime,
                            vi, (s, elapsed) -> onStageFromWorker(s, false));
                } catch (GradioClient.QuotaException qe) {
                    Models.Model fb = Models.fallbackFor(chosen);
                    if (fb == null) throw qe;
                    used = fb;
                    final Models.Model fbFinal = fb;
                    main.post(() -> {
                        if (!busy) return;
                        fallbackVi = "GPU miễn phí đang hết hạn mức — tự động chuyển sang " + fbFinal.name(true) + "…";
                        fallbackEn = "Free GPU quota is used up — automatically switching to " + fbFinal.name(false) + "…";
                        updateProgress(s(fallbackVi, fallbackEn), TONE_WARNING);
                    });
                    out = GradioClient.removeBackground(fb, originalBytes, originalName, originalMime,
                            vi, (s, elapsed) -> onStageFromWorker(s, false));
                }
                long dur = System.currentTimeMillis() - t0;
                Bitmap bmp = BitmapFactory.decodeByteArray(out, 0, out.length);
                if (bmp == null) {
                    throw new IOException(vi ? "Không đọc được ảnh kết quả từ model."
                            : "Could not read the result image from the model.");
                }
                int[] stats = alphaStats(bmp);
                final Models.Model usedFinal = used;
                final boolean fellBack = used != chosen;
                main.post(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    onResult(bmp, usedFinal, dur, stats, fellBack);
                });
            } catch (Exception e) {
                final String msg = (e.getMessage() == null || e.getMessage().trim().isEmpty())
                        ? s("Có lỗi không xác định. Hãy thử lại.", "An unknown error occurred. Please try again.")
                        : e.getMessage();
                main.post(() -> onError(msg));
            }
        });
    }

    /** returns {hasTransparentPixel (1/0), allTransparent (1/0)} */
    private int[] alphaStats(Bitmap bmp) {
        int w = bmp.getWidth(), h = bmp.getHeight();
        int[] row = new int[w];
        long transparent = 0, total = (long) w * h;
        for (int y = 0; y < h; y++) {
            bmp.getPixels(row, 0, w, 0, y, w, 1);
            for (int x = 0; x < w; x++) {
                int a = (row[x] >>> 24) & 0xFF;
                if (a < 16) transparent++;
            }
        }
        int[] out = new int[2];
        out[0] = (transparent > 0) ? 1 : 0;
        out[1] = (transparent >= total) ? 1 : 0;
        return out;
    }

    private void onResult(Bitmap bmp, Models.Model model, long durMs, int[] stats, boolean fellBack) {
        hideProgressModal();
        setBusy(false);
        recycleBlurPreviewCache();
        if (resultBitmap != null && resultBitmap != originalBitmap) resultBitmap.recycle();
        resultBitmap = bmp;
        resultIsEnhanced = false;
        resultIsBlurred = false;
        showingResult = true;
        lastSavedUri = null;
        styleSegments();
        refreshPreview();
        updateButtons();

        String secs = String.format(Locale.US, "%.1f", durMs / 1000.0);
        if (secs.endsWith(".0")) secs = secs.substring(0, secs.length() - 2);
        if (stats[1] == 1) {
            setStatus("Model không tìm thấy chủ thể trong ảnh này (vùng kết quả trong suốt hoàn toàn). "
                            + "Hãy thử model khác, ví dụ “Tự động – BiRefNet V2”.",
                    "The model found no subject in this image (the result is fully transparent). "
                            + "Try another model, e.g. “Auto – BiRefNet V2”.",
                    TONE_WARNING);
        } else if (stats[0] == 0) {
            setStatus("Đã xử lý trong " + secs + "s nhưng model không tạo được vùng trong suốt. "
                            + "Hãy thử model khác.",
                    "Finished in " + secs + "s but the model produced no transparency. Try another model.",
                    TONE_WARNING);
        } else {
            String fbVi = fellBack ? " (GPU hết hạn mức nên đã tự chuyển sang model này)" : "";
            String fbEn = fellBack ? " (GPU quota was used up, so it switched to this model)" : "";
            setStatus("Xong sau " + secs + "s với " + model.name(true) + fbVi + ". Chạm “Lưu PNG” để lưu ảnh.",
                    "Done in " + secs + "s with " + model.name(false) + fbEn + ". Tap “Save PNG” to save the image.",
                    TONE_SUCCESS);
        }
        maybeAutoSave();
    }

    // ------------------------------------------------------------------ blur background (separate mode)

    private void startBlurSelected() {
        if (busy || originalBytes == null) return;
        vi = L.isVi(this);
        fallbackVi = null;
        fallbackEn = null;
        final Models.Model chosen = selectedModel();
        final long t0 = System.currentTimeMillis();
        setBusy(true);
        showingResult = false;
        styleSegments();
        refreshPreview();
        startInlineProgress("Đang làm mờ nền", "Blurring background");
        updateProgress(s("Đang chuẩn bị…", "Getting ready…"), TONE_MUTED);
        runBg(() -> {
            try {
                Models.Model used = chosen;
                byte[] out;
                try {
                    out = GradioClient.removeBackground(chosen, originalBytes, originalName, originalMime,
                            vi, (s, elapsed) -> onStageFromWorker(s, true));
                } catch (GradioClient.QuotaException qe) {
                    Models.Model fb = Models.fallbackFor(chosen);
                    if (fb == null) throw qe;
                    used = fb;
                    final Models.Model fbFinal = fb;
                    main.post(() -> {
                        if (!busy) return;
                        fallbackVi = "GPU miễn phí đang hết hạn mức — tự động chuyển sang " + fbFinal.name(true) + "…";
                        fallbackEn = "Free GPU quota is used up — automatically switching to " + fbFinal.name(false) + "…";
                        updateProgress(s(fallbackVi, fallbackEn), TONE_WARNING);
                    });
                    out = GradioClient.removeBackground(fb, originalBytes, originalName, originalMime,
                            vi, (s, elapsed) -> onStageFromWorker(s, true));
                }
                long dur = System.currentTimeMillis() - t0;
                Bitmap bmp = BitmapFactory.decodeByteArray(out, 0, out.length);
                if (bmp == null) {
                    throw new IOException(vi ? "Không đọc được ảnh kết quả từ model."
                            : "Could not read the result image from the model.");
                }
                int[] stats = alphaStats(bmp);
                final Models.Model usedFinal = used;
                final boolean fellBack = used != chosen;
                main.post(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    onBlurResult(bmp, usedFinal, dur, stats, fellBack);
                });
            } catch (Exception e) {
                final String msg = (e.getMessage() == null || e.getMessage().trim().isEmpty())
                        ? s("Có lỗi không xác định. Hãy thử lại.", "An unknown error occurred. Please try again.")
                        : e.getMessage();
                main.post(() -> onError(msg));
            }
        });
    }

    private void onBlurResult(Bitmap cutout, Models.Model model, long durMs, int[] stats, boolean fellBack) {
        hideProgressModal();
        setBusy(false);
        recycleBlurPreviewCache();
        if (resultBitmap != null && resultBitmap != originalBitmap) resultBitmap.recycle();
        resultBitmap = cutout;
        resultIsEnhanced = false;
        resultIsBlurred = true;
        showingResult = true;
        lastSavedUri = null;
        styleSegments();
        refreshPreview();
        updateButtons();

        String secs = String.format(Locale.US, "%.1f", durMs / 1000.0);
        if (secs.endsWith(".0")) secs = secs.substring(0, secs.length() - 2);
        if (stats[1] == 1) {
            setStatus("Model không tìm thấy chủ thể trong ảnh này (không có gì để làm mờ). "
                            + "Hãy thử model khác, ví dụ “Tự động – BiRefNet V2”.",
                    "The model found no subject in this image (nothing to blur). "
                            + "Try another model, e.g. “Auto – BiRefNet V2”.",
                    TONE_WARNING);
        } else if (stats[0] == 0) {
            setStatus("Đã xử lý trong " + secs + "s nhưng model không tách được chủ thể khỏi nền. "
                            + "Hãy thử model khác.",
                    "Finished in " + secs + "s but the model could not separate the subject from the background. "
                            + "Try another model.",
                    TONE_WARNING);
        } else {
            String fbVi = fellBack ? " (GPU hết hạn mức nên đã tự chuyển sang model này)" : "";
            String fbEn = fellBack ? " (GPU quota was used up, so it switched to this model)" : "";
            setStatus("Đã làm mờ nền sau " + secs + "s với " + model.name(true) + fbVi + ". Chạm “Lưu PNG” để lưu ảnh.",
                    "Background blurred in " + secs + "s with " + model.name(false) + fbEn + ". Tap “Save PNG” to save the image.",
                    TONE_SUCCESS);
        }
    }

    // ------------------------------------------------------------------ image enhancement

    private static final class EnhanceInput {
        final byte[] bytes;
        final String name;
        final String mime;
        final int width;
        final int height;

        EnhanceInput(byte[] bytes, String name, String mime, int width, int height) {
            this.bytes = bytes;
            this.name = name;
            this.mime = mime;
            this.width = width;
            this.height = height;
        }
    }

    private void startEnhanceSelected() {
        if (busy || originalBitmap == null) return;
        vi = L.isVi(this);
        final EnhanceClient.Choice choice = selectedEnhance();
        final int scale = enhanceScale;
        final long t0 = System.currentTimeMillis();
        setBusy(true);
        showingResult = false;
        styleSegments();
        refreshPreview();
        startInlineProgress("Đang nâng cao " + scale + "×", "Enhancing " + scale + "×");
        updateProgress(s("Đang chuẩn bị ảnh…", "Getting the image ready…"), TONE_MUTED);
        runBg(() -> {
            Bitmap bmp = null;
            try {
                EnhanceInput input = buildEnhanceInput();
                EnhanceClient.Result res = EnhanceClient.enhance(choice, scale, input.bytes, input.name, input.mime,
                        vi, stage -> onEnhanceStageFromWorker(stage, choice, scale));
                final long dur = System.currentTimeMillis() - t0;
                try {
                    bmp = decodeEnhanced(res.bytes);
                    // Final size is always upload-size x chosen scale (6x = 4x from the AI + 1.5x local resize).
                    int tw = input.width * scale, th = input.height * scale;
                    if (bmp.getWidth() != tw || bmp.getHeight() != th) {
                        Bitmap scaled = Bitmap.createScaledBitmap(bmp, tw, th, true);
                        if (scaled != bmp) {
                            bmp.recycle();
                            bmp = scaled;
                        }
                    }
                } catch (OutOfMemoryError oom) {
                    if (bmp != null && !bmp.isRecycled()) bmp.recycle();
                    final String msg = s("Ảnh kết quả quá lớn để hiển thị trên máy. Hãy thử mức phóng to nhỏ hơn hoặc ảnh nhỏ hơn.",
                            "The result image is too large for this device. Try a smaller upscale level or a smaller image.");
                    main.post(() -> onError(msg));
                    return;
                }
                final Bitmap out = bmp;
                main.post(() -> {
                    if (isFinishing() || isDestroyed()) {
                        if (!out.isRecycled()) out.recycle();
                        return;
                    }
                    onEnhancedResult(out, res, dur, scale, input.width, input.height);
                });
            } catch (Exception e) {
                if (bmp != null && !bmp.isRecycled()) bmp.recycle();
                final String msg = (e.getMessage() == null || e.getMessage().trim().isEmpty())
                        ? s("Có lỗi không xác định. Hãy thử lại.", "An unknown error occurred. Please try again.")
                        : e.getMessage();
                main.post(() -> onError(msg));
            }
        });
    }

    /** Builds a compact (max side 600 px) upload from the loaded image, in any EXIF-fixed orientation. */
    private EnhanceInput buildEnhanceInput() throws IOException {
        Bitmap src = originalBitmap;
        if (src == null) throw new IOException(s("Chưa có ảnh.", "No image loaded."));
        return buildEnhanceInput(src);
    }

    /** Builds a compact (max side 600 px) upload from the given bitmap (keeps alpha as PNG). */
    private EnhanceInput buildEnhanceInput(Bitmap src) throws IOException {
        if (src == null || src.isRecycled()) throw new IOException(s("Chưa có ảnh.", "No image loaded."));
        int w = src.getWidth(), h = src.getHeight();
        float sc = Math.min(1f, ENHANCE_MAX_SIDE / (float) Math.max(w, h));
        Bitmap b = src;
        if (sc < 1f) {
            int nw = Math.max(1, Math.round(w * sc));
            int nh = Math.max(1, Math.round(h * sc));
            b = Bitmap.createScaledBitmap(src, nw, nh, true);
        }
        boolean alpha = b.hasAlpha();
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        boolean ok;
        int bw = b.getWidth(), bh = b.getHeight();
        try {
            ok = alpha ? b.compress(Bitmap.CompressFormat.PNG, 100, bos)
                    : b.compress(Bitmap.CompressFormat.JPEG, 94, bos);
        } finally {
            if (b != src) b.recycle();
        }
        if (!ok) throw new IOException(s("Không nén được ảnh để gửi đi.", "Could not compress the image for upload."));
        return alpha
                ? new EnhanceInput(bos.toByteArray(), "image.png", "image/png", bw, bh)
                : new EnhanceInput(bos.toByteArray(), "image.jpg", "image/jpeg", bw, bh);
    }

    private Bitmap decodeEnhanced(byte[] out) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(out, 0, out.length, bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw new IOException(s("Không đọc được ảnh kết quả từ model.",
                    "Could not read the result image from the model."));
        }
        int sample = 1;
        while (Math.max(bounds.outWidth, bounds.outHeight) / sample > 4096) sample *= 2;
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
        Bitmap bmp = BitmapFactory.decodeByteArray(out, 0, out.length, opts);
        if (bmp == null) {
            throw new IOException(s("Không đọc được ảnh kết quả từ model.",
                    "Could not read the result image from the model."));
        }
        return bmp;
    }

    private void onEnhanceStageFromWorker(int stage, EnhanceClient.Choice choice, int scale) {
        main.post(() -> {
            if (!busy) return;
            if (stage == EnhanceClient.STAGE_UPLOAD) {
                updateProgress(s("Đang tải ảnh lên máy chủ AI…", "Uploading the image to the AI server…"), TONE_MUTED);
            } else if (stage == EnhanceClient.STAGE_AI) {
                updateProgress(s("AI " + choice.nameVi + " đang phóng to " + scale + "× và làm nét ảnh…",
                        "The " + choice.nameEn + " AI is upscaling " + scale + "× and sharpening the image…"), TONE_MUTED);
            } else if (stage == EnhanceClient.STAGE_FALLBACK) {
                updateProgress(s("Model chính đang bận — đang thử máy chủ dự phòng…",
                        "The main model is busy — trying a backup server…"), TONE_WARNING);
            } else {
                updateProgress(s("Đang tải ảnh kết quả…", "Downloading the result image…"), TONE_MUTED);
            }
        });
    }

    private void onEnhancedResult(Bitmap bmp, EnhanceClient.Result res, long durMs, int scale, int inW, int inH) {
        hideProgressModal();
        setBusy(false);
        recycleBlurPreviewCache();
        if (resultBitmap != null && resultBitmap != originalBitmap) resultBitmap.recycle();
        resultBitmap = bmp;
        resultIsEnhanced = true;
        resultIsBlurred = false;
        showingResult = true;
        lastSavedUri = null;
        styleSegments();
        refreshPreview();
        updateButtons();

        String secs = String.format(Locale.US, "%.1f", durMs / 1000.0);
        if (secs.endsWith(".0")) secs = secs.substring(0, secs.length() - 2);
        String fbVi = res.usedFallback ? " (đã tự chuyển sang máy chủ dự phòng)" : "";
        String fbEn = res.usedFallback ? " (switched to a backup server)" : "";
        int w = bmp.getWidth(), h = bmp.getHeight();
        int sw = originalBitmap != null ? originalBitmap.getWidth() : 0;
        int sh = originalBitmap != null ? originalBitmap.getHeight() : 0;
        boolean shrunk = sw > 0 && Math.max(sw, sh) > ENHANCE_MAX_SIDE;
        String detailVi, detailEn;
        if (sw > 0) {
            String extraVi = "", extraEn = "";
            if (shrunk) {
                if (scale == 6) {
                    extraVi = ", bản " + ENHANCE_MAX_SIDE + "px: AI 4× + nội suy 1,5×";
                    extraEn = ", " + ENHANCE_MAX_SIDE + "px copy: AI 4× + local 1.5× interpolation";
                } else {
                    extraVi = ", AI phóng to " + scale + "× bản " + ENHANCE_MAX_SIDE + "px";
                    extraEn = ", AI upscaled a " + ENHANCE_MAX_SIDE + "px copy " + scale + "×";
                }
            }
            detailVi = " (" + sw + "×" + sh + " → " + w + "×" + h + extraVi + ")";
            detailEn = " (" + sw + "×" + sh + " → " + w + "×" + h + extraEn + ")";
        } else {
            detailVi = " (" + w + "×" + h + ")";
            detailEn = " (" + w + "×" + h + ")";
        }
        String howVi = scale == 6 ? " (AI 4× + nội suy 1,5×)" : "";
        String howEn = scale == 6 ? " (AI 4× + local 1.5× interpolation)" : "";
        setStatus("Đã nâng cao " + scale + "×" + howVi + " trong " + secs + "s bằng " + res.modelNameVi + fbVi + detailVi
                        + ". Chạm “Lưu PNG” để lưu ảnh.",
                "Enhanced " + scale + "×" + howEn + " in " + secs + "s with " + res.modelNameEn + fbEn + detailEn
                        + ". Tap “Save PNG” to save the image.",
                TONE_SUCCESS);
        maybeAutoSave();
    }

    // ------------------------------------------------------------------ enhance the cut-out result

    /** Enhances the current background-removed cut-out, keeping its transparent alpha mask. */
    private void startEnhanceResult() {
        if (busy || resultBitmap == null) return;
        vi = L.isVi(this);
        final EnhanceClient.Choice choice = selectedEnhance();
        final int scale = enhanceScale;
        final Bitmap src = resultBitmap;
        final long t0 = System.currentTimeMillis();
        setBusy(true);
        styleSegments();
        updateButtons();
        startInlineProgress("Đang nâng cao " + scale + "×", "Enhancing " + scale + "×");
        updateProgress(s("Đang chuẩn bị ảnh…", "Getting the image ready…"), TONE_MUTED);
        runBg(() -> {
            Bitmap bmp = null;
            try {
                EnhanceInput input = buildEnhanceInput(src);
                EnhanceClient.Result res = EnhanceClient.enhance(choice, scale, input.bytes, input.name, input.mime,
                        vi, stage -> onEnhanceStageFromWorker(stage, choice, scale));
                final long dur = System.currentTimeMillis() - t0;
                try {
                    bmp = decodeEnhanced(res.bytes);
                    int tw = input.width * scale, th = input.height * scale;
                    if (bmp.getWidth() != tw || bmp.getHeight() != th) {
                        Bitmap scaled = Bitmap.createScaledBitmap(bmp, tw, th, true);
                        if (scaled != bmp) {
                            bmp.recycle();
                            bmp = scaled;
                        }
                    }
                    // The AI returns opaque RGB; re-apply the cut-out's alpha so transparency survives.
                    Bitmap mask = Bitmap.createScaledBitmap(src, bmp.getWidth(), bmp.getHeight(), true);
                    Bitmap withAlpha = applyAlphaMask(bmp, mask);
                    if (mask != src && !mask.isRecycled()) mask.recycle();
                    if (withAlpha != bmp && !bmp.isRecycled()) bmp.recycle();
                    bmp = withAlpha;
                } catch (OutOfMemoryError oom) {
                    if (bmp != null && !bmp.isRecycled()) bmp.recycle();
                    final String msg = s("Ảnh kết quả quá lớn để hiển thị trên máy. Hãy thử mức phóng to nhỏ hơn hoặc ảnh nhỏ hơn.",
                            "The result image is too large for this device. Try a smaller upscale level or a smaller image.");
                    main.post(() -> onError(msg));
                    return;
                }
                final Bitmap out = bmp;
                main.post(() -> {
                    if (isFinishing() || isDestroyed()) {
                        if (!out.isRecycled()) out.recycle();
                        return;
                    }
                    onEnhancedCutoutResult(out, res, dur, scale);
                });
            } catch (Exception e) {
                if (bmp != null && !bmp.isRecycled()) bmp.recycle();
                final String msg = (e.getMessage() == null || e.getMessage().trim().isEmpty())
                        ? s("Có lỗi không xác định. Hãy thử lại.", "An unknown error occurred. Please try again.")
                        : e.getMessage();
                main.post(() -> onError(msg));
            }
        });
    }

    /** Copies RGB from rgb and the alpha channel from mask (same size) into a fresh ARGB bitmap. */
    private Bitmap applyAlphaMask(Bitmap rgb, Bitmap mask) {
        int w = rgb.getWidth(), h = rgb.getHeight();
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        int[] row = new int[w];
        int[] mrow = new int[w];
        for (int y = 0; y < h; y++) {
            rgb.getPixels(row, 0, w, 0, y, w, 1);
            mask.getPixels(mrow, 0, w, 0, y, w, 1);
            for (int x = 0; x < w; x++) {
                row[x] = (row[x] & 0x00FFFFFF) | (mrow[x] & 0xFF000000);
            }
            out.setPixels(row, 0, w, 0, y, w, 1);
        }
        return out;
    }

    private void onEnhancedCutoutResult(Bitmap bmp, EnhanceClient.Result res, long durMs, int scale) {
        hideProgressModal();
        setBusy(false);
        recycleBlurPreviewCache();
        if (resultBitmap != null && resultBitmap != originalBitmap) resultBitmap.recycle();
        resultBitmap = bmp;
        resultIsEnhanced = true;
        resultIsBlurred = false;
        showingResult = true;
        lastSavedUri = null;
        styleSegments();
        refreshPreview();
        updateButtons();

        String secs = String.format(Locale.US, "%.1f", durMs / 1000.0);
        if (secs.endsWith(".0")) secs = secs.substring(0, secs.length() - 2);
        String fbVi = res.usedFallback ? " (đã tự chuyển sang máy chủ dự phòng)" : "";
        String fbEn = res.usedFallback ? " (switched to a backup server)" : "";
        int w = bmp.getWidth(), h = bmp.getHeight();
        setStatus("Đã nâng cao ảnh đã tách nền " + scale + "× (" + w + "×" + h + ") trong " + secs + "s bằng "
                        + res.modelNameVi + fbVi + ", giữ nguyên nền trong suốt. Chạm “Lưu PNG” để lưu ảnh.",
                "Enhanced the cut-out " + scale + "× (" + w + "×" + h + ") in " + secs + "s with " + res.modelNameEn
                        + fbEn + ", keeping the transparent background. Tap “Save PNG” to save the image.",
                TONE_SUCCESS);
        maybeAutoSave();
    }

    // ------------------------------------------------------------------ save + share

    private void requestSave(boolean share) {
        if (busy || resultBitmap == null) return;
        if (Build.VERSION.SDK_INT < 29 && !hasCustomFolder()
                && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            pendingAction = share ? 2 : 1;
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQ_PERM);
            return;
        }
        doSave(share, false);
    }

    /** Saves automatically after a finished remove / enhance job when the setting is on. */
    private void maybeAutoSave() {
        if (busy || resultBitmap == null) return;
        if (!getSharedPreferences("denimg", MODE_PRIVATE).getBoolean("autoSave", false)) return;
        if (Build.VERSION.SDK_INT < 29 && !hasCustomFolder()
                && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            setStatus("⚠ Chưa có quyền lưu tệp nên chưa tự động lưu được ảnh. Hãy bấm “Lưu PNG” để cấp quyền.",
                    "⚠ Storage permission is missing, so the image could not be auto-saved. Tap “Save PNG” to grant it.",
                    TONE_WARNING);
            return;
        }
        doSave(false, true);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_PERM) {
            int action = pendingAction;
            pendingAction = 0;
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                if (action == 1) doSave(false, false);
                else if (action == 2) doSave(true, false);
            } else {
                setStatus("⚠ Cần quyền lưu tệp để lưu ảnh vào Downloads.",
                        "⚠ Storage permission is needed to save the image to Downloads.", TONE_ERROR);
            }
        }
    }

    private Bitmap composeForExport() {
        if (resultBitmap == null) return null;
        if (resultIsEnhanced || (!resultIsBlurred && bgMode == BG_TRANSPARENT)) return resultBitmap;
        Bitmap out = Bitmap.createBitmap(resultBitmap.getWidth(), resultBitmap.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        if (resultIsBlurred) {
            Bitmap src = (originalBitmap != null && !originalBitmap.isRecycled()) ? originalBitmap : resultBitmap;
            drawBlurredPhoto(c, out.getWidth(), out.getHeight(), src, blurStrength, 0x22000000);
        } else {
            c.drawColor(bgMode);
        }
        c.drawBitmap(resultBitmap, 0, 0, null);
        return out;
    }

    private void doSave(final boolean share, final boolean auto) {
        if (busy || resultBitmap == null) return;
        vi = L.isVi(this);
        final Bitmap bmp = composeForExport();
        final boolean temporary = bmp != resultBitmap;
        fallbackVi = null;
        fallbackEn = null;
        setBusy(true);
        if (!auto) {
            showProgressModal(s("Đang lưu ảnh", "Saving image"));
            updateProgress(share
                            ? s("Đang lưu ảnh và mở bảng chia sẻ…", "Saving the image and opening the share sheet…")
                            : s("Đang lưu ảnh vào " + saveLocationLabel() + "…", "Saving the image to " + saveLocationLabel() + "…"),
                    TONE_MUTED);
        }
        runBg(() -> {
            try {
                final Uri uri;
                try {
                    uri = writeToGallery(bmp);
                } finally {
                    if (temporary && !bmp.isRecycled()) bmp.recycle();
                }
                final String locVi = saveLocationLabel();
                main.post(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    hideProgressModal();
                    setBusy(false);
                    lastSavedUri = uri;
                    if (share) {
                        setStatus("Đã lưu vào " + locVi + " • Đang mở bảng chia sẻ…",
                                "Saved to " + locVi + " • Opening the share sheet…", TONE_SUCCESS);
                        startShare(uri);
                    } else if (auto) {
                        setStatus("Đã tự động lưu vào " + locVi + ".",
                                "Auto-saved to " + locVi + ".", TONE_SUCCESS);
                    } else {
                        setStatus("Đã lưu vào " + locVi + ".", "Saved to " + locVi + ".", TONE_SUCCESS);
                    }
                });
            } catch (Exception e) {
                final String msg = e.getMessage() == null
                        ? s("Không ghi được tệp.", "Could not write the file.") : e.getMessage();
                main.post(() -> {
                    if (temporary && !bmp.isRecycled()) bmp.recycle();
                    onError((auto ? s("Tự động lưu thất bại: ", "Auto-save failed: ")
                            : s("Lưu ảnh thất bại: ", "Saving failed: ")) + msg);
                });
            }
        });
    }

    private Uri writeToGallery(Bitmap bmp) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        if (!bmp.compress(Bitmap.CompressFormat.PNG, 100, bos)) {
            throw new IOException(s("Không nén được ảnh PNG.", "Could not compress the PNG image."));
        }
        byte[] png = bos.toByteArray();
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        String name = "denimg_" + stamp + ".png";

        String treeStr = getSharedPreferences("denimg", MODE_PRIVATE).getString("saveFolderUri", null);
        if (treeStr != null && !treeStr.isEmpty()) {
            return writeToTree(Uri.parse(treeStr), png, name);
        }

        if (Build.VERSION.SDK_INT >= 29) {
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
            v.put(MediaStore.MediaColumns.MIME_TYPE, "image/png");
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/DenIMG");
            v.put(MediaStore.MediaColumns.IS_PENDING, 1);
            Uri uri = getContentResolver().insert(
                    MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), v);
            if (uri == null) {
                throw new IOException(s("Không tạo được tệp trong Downloads.", "Could not create a file in Downloads."));
            }
            OutputStream os = getContentResolver().openOutputStream(uri);
            if (os == null) {
                throw new IOException(s("Không mở được tệp để ghi.", "Could not open the file for writing."));
            }
            try {
                os.write(png);
                os.flush();
            } finally {
                os.close();
            }
            ContentValues done = new ContentValues();
            done.put(MediaStore.MediaColumns.IS_PENDING, 0);
            getContentResolver().update(uri, done, null, null);
            return uri;
        } else {
            File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "DenIMG");
            if (!dir.exists() && !dir.mkdirs()) {
                throw new IOException(s("Không tạo được thư mục lưu ảnh.", "Could not create the save folder."));
            }
            File f = new File(dir, name);
            FileOutputStream fos = new FileOutputStream(f);
            try {
                fos.write(png);
                fos.flush();
            } finally {
                fos.close();
            }
            final Uri[] holder = new Uri[1];
            final CountDownLatch latch = new CountDownLatch(1);
            MediaScannerConnection.scanFile(getApplicationContext(),
                    new String[]{f.getAbsolutePath()}, new String[]{"image/png"},
                    (path, uri) -> {
                        holder[0] = uri;
                        latch.countDown();
                    });
            try {
                latch.await(8, TimeUnit.SECONDS);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            return holder[0] != null ? holder[0] : Uri.fromFile(f);
        }
    }

    /** Writes the PNG into a user-picked folder (Storage Access Framework tree). */
    private Uri writeToTree(Uri tree, byte[] png, String name) throws IOException {
        try {
            String treeDocId = DocumentsContract.getTreeDocumentId(tree);
            Uri parent = DocumentsContract.buildDocumentUriUsingTree(tree, treeDocId);
            Uri doc = DocumentsContract.createDocument(getContentResolver(), parent, "image/png", name);
            if (doc == null) {
                throw new IOException(s("Không tạo được tệp trong thư mục đã chọn.",
                        "Could not create a file in the chosen folder."));
            }
            OutputStream os = getContentResolver().openOutputStream(doc, "w");
            if (os == null) {
                throw new IOException(s("Không mở được tệp để ghi.", "Could not open the file for writing."));
            }
            try {
                os.write(png);
                os.flush();
            } finally {
                os.close();
            }
            return doc;
        } catch (IOException e) {
            throw new IOException(s("Không ghi được vào thư mục đã chọn. Hãy chọn lại thư mục khác trong Cài đặt.",
                    "Could not write to the chosen folder. Pick another folder in Settings."), e);
        } catch (Exception e) {
            throw new IOException(s("Không ghi được vào thư mục đã chọn. Hãy chọn lại thư mục khác trong Cài đặt.",
                    "Could not write to the chosen folder. Pick another folder in Settings."), e);
        }
    }

    private void startShare(Uri uri) {
        try {
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("image/png");
            send.putExtra(Intent.EXTRA_STREAM, uri);
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(send, resultIsEnhanced
                    ? s("Chia sẻ ảnh đã nâng cao", "Share enhanced image")
                    : (resultIsBlurred
                    ? s("Chia sẻ ảnh đã làm mờ nền", "Share blurred-background image")
                    : s("Chia sẻ ảnh đã tách nền", "Share cut-out image"))));
        } catch (Exception e) {
            String msg = s("Không mở được bảng chia sẻ: ", "Could not open the share sheet: ") + e.getMessage();
            setStatus("⚠ " + msg, "⚠ " + msg, TONE_ERROR);
        }
    }

    // ------------------------------------------------------------------ scanning animation

    /** Lightweight top-to-bottom scanner drawn over the preview while a job is running. */
    private static final class ScanOverlayView extends View {
        private static final long PERIOD_MS = 2200L;
        private static final int[] GLOW_COLORS = {0x0000E5FF, 0x2238E8FF, 0x775BE3FF};
        private static final float[] GLOW_STOPS = {0f, 0.55f, 1f};
        private static final int[] EDGE_COLORS = {0x665BE3FF, 0x0000E5FF};

        private boolean scanning = false;
        private long startTime = 0L;
        private final Paint dimPaint = new Paint();
        private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint edgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF band = new RectF();

        ScanOverlayView(Context context) {
            super(context);
            setClickable(false);
            setFocusable(false);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            dimPaint.setColor(0x52000000);
            linePaint.setColor(0xFF7CEBFF);
        }

        void setScanning(boolean on) {
            if (scanning == on) return;
            scanning = on;
            if (on) {
                startTime = System.currentTimeMillis();
                setVisibility(VISIBLE);
                invalidate();
            } else {
                setVisibility(GONE);
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int w = getWidth(), h = getHeight();
            if (!scanning || w <= 0 || h <= 0) return;
            canvas.drawRect(0, 0, w, h, dimPaint);

            float density = getResources().getDisplayMetrics().density;
            float bandH = Math.max(48f * density, h * 0.16f);
            float lineH = Math.max(2.5f * density, 3f);
            long elapsed = (System.currentTimeMillis() - startTime) % PERIOD_MS;
            float p = elapsed / (float) PERIOD_MS;
            float eased = p < 0.5f ? 2f * p * p : 1f - 2f * (1f - p) * (1f - p);
            float head = -bandH * 0.35f + eased * (h + bandH * 0.7f);

            // soft trailing glow above the leading line
            float top = Math.max(0f, head - bandH);
            float bottom = Math.min((float) h, head);
            if (bottom > top) {
                band.set(0f, top, w, bottom);
                glowPaint.setShader(new LinearGradient(0f, top, 0f, bottom,
                        GLOW_COLORS, GLOW_STOPS, Shader.TileMode.CLAMP));
                canvas.drawRect(band, glowPaint);
            }

            // bright leading scan line + faint halo and downward bleed
            if (head >= 0f && head <= h) {
                linePaint.setStyle(Paint.Style.STROKE);
                linePaint.setAlpha(64);
                linePaint.setStrokeWidth(lineH * 4.5f);
                canvas.drawLine(0f, head, w, head, linePaint);

                linePaint.setAlpha(255);
                linePaint.setStrokeWidth(lineH);
                canvas.drawLine(0f, head, w, head, linePaint);

                float gb = Math.min((float) h, head + bandH * 0.28f);
                if (gb > head) {
                    band.set(0f, head, w, gb);
                    edgePaint.setShader(new LinearGradient(0f, head, 0f, gb,
                            EDGE_COLORS, null, Shader.TileMode.CLAMP));
                    canvas.drawRect(band, edgePaint);
                }
            }

            // small corner brackets framing the scan
            float m = 10f * density;
            float len = 16f * density;
            linePaint.setAlpha(190);
            linePaint.setStrokeWidth(Math.max(2f, 2f * density));
            canvas.drawLine(m, m, m + len, m, linePaint);
            canvas.drawLine(m, m, m, m + len, linePaint);
            canvas.drawLine(w - m, m, w - m - len, m, linePaint);
            canvas.drawLine(w - m, m, w - m, m + len, linePaint);
            canvas.drawLine(m, h - m, m + len, h - m, linePaint);
            canvas.drawLine(m, h - m, m, h - m - len, linePaint);
            canvas.drawLine(w - m, h - m, w - m - len, h - m, linePaint);
            canvas.drawLine(w - m, h - m, w - m, h - m - len, linePaint);

            if (isAttachedToWindow()) postInvalidateOnAnimation();
        }
    }

    // ------------------------------------------------------------------ checkerboard drawable

    private static final class CheckerDrawable extends Drawable {
        private final int square;
        private final float radius;
        private final boolean rect;
        private final float strokeWidth;
        private final int strokeColor;
        private final int baseColor;
        private final int altColor;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF r = new RectF();

        CheckerDrawable(int squarePx, float radiusPx, boolean rect, float strokePx,
                        int strokeColor, int baseColor, int altColor) {
            this.square = Math.max(2, squarePx);
            this.radius = radiusPx;
            this.rect = rect;
            this.strokeWidth = strokePx;
            this.strokeColor = strokeColor;
            this.baseColor = baseColor;
            this.altColor = altColor;
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            if (b.width() <= 0 || b.height() <= 0) return;
            path.reset();
            if (rect) {
                r.set(b);
                path.addRoundRect(r, radius, radius, Path.Direction.CW);
            } else {
                int d = Math.min(b.width(), b.height());
                float cx = b.exactCenterX(), cy = b.exactCenterY();
                r.set(cx - d / 2f, cy - d / 2f, cx + d / 2f, cy + d / 2f);
                path.addOval(r, Path.Direction.CW);
            }
            int save = canvas.save();
            canvas.clipPath(path);
            canvas.drawColor(baseColor);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(altColor);
            int w = b.width(), h = b.height();
            for (int y = 0; y < h; y += square) {
                for (int x = 0; x < w; x += square) {
                    if (((x / square) + (y / square)) % 2 == 1) {
                        canvas.drawRect(b.left + x, b.top + y,
                                b.left + Math.min(x + square, w), b.top + Math.min(y + square, h), paint);
                    }
                }
            }
            canvas.restoreToCount(save);
            if (strokeWidth > 0) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(strokeWidth);
                paint.setColor(strokeColor);
                canvas.drawPath(path, paint);
            }
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
