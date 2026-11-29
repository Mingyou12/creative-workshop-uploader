package com.gmod.workshop;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import android.text.InputType;
import android.text.Editable;
import android.text.TextWatcher;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.Gravity;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.concurrent.CountDownLatch;
import java.util.Collections;
import java.util.Comparator;
import java.util.concurrent.TimeUnit;

import in.dragonbra.javasteam.steam.steamclient.SteamClient;
import in.dragonbra.javasteam.steam.steamclient.callbackmgr.CallbackManager;
import in.dragonbra.javasteam.steam.steamclient.callbackmgr.CallbackMsg;
import in.dragonbra.javasteam.steam.handlers.steamfriends.SteamFriends;
import in.dragonbra.javasteam.steam.handlers.steamuser.SteamUser;
import in.dragonbra.javasteam.steam.handlers.steamuser.LogOnDetails;
import in.dragonbra.javasteam.steam.handlers.steamuser.callback.LoggedOnCallback;
import in.dragonbra.javasteam.steam.handlers.steamuser.callback.LoggedOffCallback;
import in.dragonbra.javasteam.steam.discovery.ServerRecord;
import in.dragonbra.javasteam.steam.discovery.IServerListProvider;
import in.dragonbra.javasteam.steam.steamclient.configuration.SteamConfiguration;
import in.dragonbra.javasteam.networking.steam3.ProtocolTypes;
import in.dragonbra.javasteam.util.compat.Consumer;
import in.dragonbra.javasteam.steam.authentication.SteamAuthentication;
import in.dragonbra.javasteam.steam.authentication.AuthSessionDetails;
import in.dragonbra.javasteam.steam.authentication.CredentialsAuthSession;
import in.dragonbra.javasteam.steam.authentication.AuthPollResult;
import in.dragonbra.javasteam.steam.authentication.AuthenticationException;
import in.dragonbra.javasteam.protobufs.steamclient.SteammessagesAuthSteamclient.EAuthSessionGuardType;
import in.dragonbra.javasteam.protobufs.steamclient.SteammessagesAuthSteamclient.EAuthTokenPlatformType;
import in.dragonbra.javasteam.protobufs.steamclient.SteammessagesAuthSteamclient.CAuthentication_AllowedConfirmation;
import in.dragonbra.javasteam.enums.EOSType;
import in.dragonbra.javasteam.types.AsyncJobSingle;
import in.dragonbra.javasteam.rpc.service.Cloud;
import in.dragonbra.javasteam.steam.handlers.steamunifiedmessages.UnifiedService;
import in.dragonbra.javasteam.base.PacketClientMsgProtobuf;
import kotlinx.coroutines.CoroutineScope;
import kotlinx.coroutines.CoroutineScopeKt;
import kotlinx.coroutines.Dispatchers;
import kotlinx.coroutines.SupervisorKt;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import in.dragonbra.javasteam.steam.steamclient.callbacks.ConnectedCallback;
import in.dragonbra.javasteam.steam.steamclient.callbacks.DisconnectedCallback;
import in.dragonbra.javasteam.enums.EResult;
import in.dragonbra.javasteam.steam.handlers.steamunifiedmessages.SteamUnifiedMessages;
import in.dragonbra.javasteam.steam.handlers.steamunifiedmessages.callback.ServiceMethodResponse;
import in.dragonbra.javasteam.protobufs.steamclient.SteammessagesCloudSteamclient.*;
import in.dragonbra.javasteam.protobufs.steamclient.SteammessagesPublishedfileSteamclient.*;
import in.dragonbra.javasteam.protobufs.steamclient.SteammessagesCommunitySteamclient.*;
import in.dragonbra.javasteam.protobufs.steamclient.SteammessagesPlayerSteamclient.*;
import in.dragonbra.javasteam.protobufs.steamclient.Enums;
import in.dragonbra.javasteam.protobufs.steamclient.EnumsProductinfo;

public class MainActivity extends Activity {
    private EditText user, pass, guard, title, desc;
    private TextView gmaPath, iconPath;
    private String gmaFile = "", iconFile = "";
    private Spinner visibility;
    private TextView logView;
    private Button loginBtn, pickGma, pickIcon, uploadBtn;
    private LinearLayout modsBox;
    private ScrollView uploadScroll, manageScroll;
    private TextView manageStatus, navUpload, navManage;
    private List<ModItem> allMods = new ArrayList<>();
    private List<TextView> filterChips = new ArrayList<>();
    private int modFilter = -1;
    private String modQuery = "";
    private String modSort = "lastupdated";
    private int selectedAppId = 4000;
    private String selectedAppName = "Garry's Mod";
    private TextView gameSelected, publishSub;
    private EditText gameQuery;
    private LinearLayout gameResults, gameChipRow;
    private final List<TextView> gameFilterChips = new ArrayList<>();
    private int gameFilter = -1;
    private volatile boolean loggedOn = false;
    private volatile String guardDomain = "";
    private volatile String lastError = "";
    private SteamClient client;
    private CallbackManager manager;
    private Thread callbackThread;
    private final Object sessionLock = new Object();
    private volatile CountDownLatch loginLatch;
    private volatile CredentialsAuthSession authSession;
    private volatile EAuthSessionGuardType guardType;
    private volatile boolean authPolling;
    private volatile CoroutineScope authScope;
    private SharedPreferences prefs;
    private volatile long authClientID = 0;
    private final Map<Long, String> personaNameCache = new HashMap<>();

    private static final int REQ_GMA = 1001;
    private static final int REQ_ICON = 1002;
    private static final int REQ_UPDATE_FILE = 1004;
    private static final int REQ_UPDATE_ICON = 1005;
    private static final int REQ_UPDATE_TREE = 1006;

    private ModItem updateTarget;
    private String updateFilePath = "";
    private String updateIconPath = "";
    private TextView updateFileView, updateIconView, updateStatusView;

    @Override
    protected void onCreate(Bundle b) {
        setTheme(android.R.style.Theme_Material_Light_NoActionBar);
        super.onCreate(b);
        getWindow().setStatusBarColor(0xFFF5F6F8);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        Thread.setDefaultUncaughtExceptionHandler((th, ex) -> {
            try {
                java.io.PrintWriter pw = new java.io.PrintWriter(new java.io.File(getFilesDir(), "crash.log"));
                ex.printStackTrace(pw); pw.close();
                append("程序异常：" + loginReason(null, ex) + "。日志已存到应用目录 crash.log。");
            } catch (Throwable ignored) {}
        });

        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(0xFFF5F6F8);

        uploadScroll = new ScrollView(this);
        uploadScroll.setClipToPadding(false);
        uploadScroll.setPadding(0, 0, 0, dp(64));
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(16), dp(20), dp(24));
        uploadScroll.addView(page);
        frame.addView(uploadScroll, new FrameLayout.LayoutParams(-1, -1));

        buildUploadPage(page);
        buildManagePage(frame);
        buildBottomBar(frame);
        setContentView(frame);

        pickGma.setOnClickListener(v -> pickFile(REQ_GMA, "*/*"));
        pickIcon.setOnClickListener(v -> pickFile(REQ_ICON, "image/*"));
        loginBtn.setOnClickListener(v -> startLogin());
        uploadBtn.setOnClickListener(v -> startUpload());

        append("提示：上传走 Steam 云端 + PublishedFile.Publish，不需要 Steam 客户端或模拟器。");
        prefs = getSharedPreferences("gmod_account", MODE_PRIVATE);
        selectedAppId = prefs.getInt("selected_appid", 4000);
        selectedAppName = prefs.getString("selected_appname", "Garry's Mod");
        updateGameLabel();
        String savedName = prefs.getString("username", "");
        if (!savedName.isEmpty()) user.setText(savedName);
        String savedToken = prefs.getString("refresh_token", "");
        if (!savedToken.isEmpty()) {
            append("发现已保存的登录信息，正在自动登录...");
            startTokenLogin(savedToken, savedName);
        }
    }

    private void buildUploadPage(LinearLayout page) {
        LinearLayout headRow = new LinearLayout(this);
        headRow.setOrientation(LinearLayout.HORIZONTAL);
        headRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView headTitle = new TextView(this);
        headTitle.setText("创意工坊上传器");
        headTitle.setTextSize(26);
        headTitle.setTextColor(0xFF101820);
        headTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        headRow.addView(headTitle, new LinearLayout.LayoutParams(0, -2, 1));
        page.addView(headRow);

        TextView sub = new TextView(this);
        sub.setText("多游戏创意工坊上传 · 管理");
        sub.setTextSize(13);
        sub.setTextColor(0xFF7A8490);
        sub.setPadding(0, dp(2), 0, dp(18));
        page.addView(sub);

        LinearLayout loginCard = card(page);
        section(loginCard, "Steam 登录", "一次登录后自动保存");
        user = field(loginCard, "账号", false);
        pass = field(loginCard, "密码", true);
        guard = field(loginCard, "邮箱验证码 / 手机令牌（按需）", false);
        loginBtn = action("登录 Steam", true);
        loginCard.addView(loginBtn, fullLp(0));

        LinearLayout gameCard = card(page);
        section(gameCard, "目标游戏", "登录后搜索游戏 ID 或名称，选择一个支持创意工坊的游戏");
        gameSelected = new TextView(this);
        gameSelected.setTextSize(14);
        gameSelected.setTextColor(0xFF101820);
        gameSelected.setTypeface(null, android.graphics.Typeface.BOLD);
        gameSelected.setPadding(dp(12), dp(10), dp(12), dp(10));
        gameSelected.setBackground(bg(0xFFEAF2FF, 10));
        gameCard.addView(gameSelected, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout gameSearchRow = row(gameCard);
        gameSearchRow.setPadding(0, dp(8), 0, dp(2));
        gameQuery = new EditText(this);
        gameQuery.setHint("输入游戏 ID 或名称，如 4000 / Garry's Mod");
        gameQuery.setSingleLine(true);
        gameQuery.setTextSize(13);
        gameQuery.setHintTextColor(0xFFADB5BD);
        gameQuery.setPadding(dp(12), 0, dp(12), 0);
        gameQuery.setBackground(bg(0xFFF3F5F7, 10));
        gameSearchRow.addView(gameQuery, new LinearLayout.LayoutParams(0, dp(42), 1));
        Button gameSearch = action("搜索", false);
        LinearLayout.LayoutParams gslp = new LinearLayout.LayoutParams(dp(72), dp(40));
        gslp.leftMargin = dp(8);
        gameSearchRow.addView(gameSearch, gslp);
        gameResults = new LinearLayout(this);
        gameResults.setOrientation(LinearLayout.VERTICAL);
        gameCard.addView(gameResults);
        TextView gameHint = new TextView(this);
        gameHint.setText("提示：Steam 目前一般要求账号已拥有该游戏，且该游戏开启了创意工坊；没有游戏会发布失败。");
        gameHint.setTextSize(11);
        gameHint.setTextColor(0xFF8A949F);
        gameHint.setPadding(0, dp(6), 0, 0);
        gameCard.addView(gameHint);
        gameSearch.setOnClickListener(v -> searchGames(gameQuery.getText().toString().trim()));
        gameQuery.setOnEditorActionListener((v, actionId, event) -> {
            searchGames(gameQuery.getText().toString().trim());
            return true;
        });

        LinearLayout contentCard = card(page);
        section(contentCard, "模组内容", "选择游戏支持的文件；GMod 可用文件夹打包 .gma");

        LinearLayout gmaRow = row(contentCard);
        gmaPath = new TextView(this);
        gmaPath.setText("模组文件（.gma/.vpk/.zip 等）");
        gmaPath.setTextSize(14);
        gmaPath.setTextColor(0xFF8A949F);
        gmaPath.setSingleLine(true);
        gmaPath.setGravity(Gravity.CENTER_VERTICAL);
        gmaRow.addView(gmaPath, new LinearLayout.LayoutParams(0, dp(46), 1));
        pickGma = action("选择", false);
        LinearLayout.LayoutParams pickLp = new LinearLayout.LayoutParams(dp(76), dp(42));
        pickLp.leftMargin = dp(8);
        gmaRow.addView(pickGma, pickLp);

        Button pickFolder = action("选择文件夹并自动打包", false);
        contentCard.addView(pickFolder, fullLp(6));
        pickFolder.setOnClickListener(v -> {
            if (selectedAppId != 4000) {
                Toast.makeText(this, "文件夹打包 .gma 仅适用于 Garry's Mod；其他游戏请直接选择已打包好的文件。", Toast.LENGTH_LONG).show();
                return;
            }
            startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), 1003);
        });
        TextView packHint = new TextView(this);
        packHint.setText("提示：文件夹自动打包仅输出 GMA，只适用于 Garry's Mod。其他游戏请自行准备好对应格式的模组文件；本工具只负责上传，不打包、不转换格式。");
        packHint.setTextSize(11);
        packHint.setTextColor(0xFF8A949F);
        packHint.setPadding(0, dp(6), 0, 0);
        contentCard.addView(packHint);

        LinearLayout iconRow = row(contentCard);
        iconPath = new TextView(this);
        iconPath.setText("512×512 预览图（jpg/png）");
        iconPath.setTextSize(14);
        iconPath.setTextColor(0xFF8A949F);
        iconPath.setSingleLine(true);
        iconPath.setGravity(Gravity.CENTER_VERTICAL);
        iconRow.addView(iconPath, new LinearLayout.LayoutParams(0, dp(46), 1));
        pickIcon = action("选择", false);
        LinearLayout.LayoutParams pick2 = new LinearLayout.LayoutParams(dp(76), dp(42));
        pick2.leftMargin = dp(8);
        iconRow.addView(pickIcon, pick2);

        title = field(contentCard, "工坊标题", false);
        desc = field(contentCard, "工坊简介", false);
        desc.setSingleLine(false);
        desc.setMinLines(3);
        desc.setGravity(Gravity.TOP);
        desc.setPadding(dp(12), dp(10), dp(12), dp(10));
        desc.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        LinearLayout.LayoutParams dlp = (LinearLayout.LayoutParams) desc.getLayoutParams();
        dlp.height = dp(112);
        Button fullDesc = action("全屏编辑简介", false);
        contentCard.addView(fullDesc, fullLp(4));
        fullDesc.setOnClickListener(v -> openDescEditor());

        TextView vl = new TextView(this);
        vl.setText("可见性");
        vl.setTextSize(12);
        vl.setTextColor(0xFF7A8490);
        vl.setPadding(0, dp(10), 0, dp(2));
        contentCard.addView(vl);
        visibility = new Spinner(this);
        visibility.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{"公开", "仅好友", "私密"}));
        visibility.setPadding(dp(10), 0, dp(10), 0);
        visibility.setBackground(bg(0xFFF3F5F7, 10));
        contentCard.addView(visibility, new LinearLayout.LayoutParams(-1, dp(46)));

        LinearLayout publishCard = card(page);
        section(publishCard, "发布", null);
        publishSub = new TextView(this);
        publishSub.setTextSize(12);
        publishSub.setTextColor(0xFF8A949F);
        publishSub.setPadding(0, dp(2), 0, dp(8));
        publishCard.addView(publishSub);
        uploadBtn = action("上传到创意工坊", true);
        updateGameLabel();
        setUploadEnabled(false);
        publishCard.addView(uploadBtn, fullLp(2));
        Button clearBtn = action("清空上传队列", false);
        publishCard.addView(clearBtn, fullLp(8));
        clearBtn.setOnClickListener(v -> clearPendingBatches());

        LinearLayout logCard = card(page);
        section(logCard, "运行日志", null);
        logView = new TextView(this);
        logView.setTextSize(11);
        logView.setTextColor(0xFF5A6673);
        logView.setLineSpacing(dp(2), 1.15f);
        logView.setTextIsSelectable(true);
        logView.setPadding(dp(10), dp(8), dp(10), dp(8));
        logView.setBackground(bg(0xFFF3F5F7, 10));
        logCard.addView(logView);
    }

    private void updateGameLabel() {
        if (gameSelected != null) gameSelected.setText(selectedAppName + "  (" + selectedAppId + ")");
        if (uploadBtn != null) uploadBtn.setText("上传到 " + selectedAppName + " 创意工坊");
        if (publishSub != null) publishSub.setText("Steam 创意工坊 · 需账号拥有该游戏并支持工坊");
    }

    static class GameInfo {
        int id;
        String name;
    }

    private void searchGames(String q) {
        if (q.isEmpty()) {
            Toast.makeText(this, "请输入游戏 ID 或游戏名称", Toast.LENGTH_SHORT).show();
            return;
        }
        gameResults.removeAllViews();
        TextView loading = new TextView(this);
        loading.setText("正在搜索游戏...");
        loading.setTextSize(13);
        loading.setTextColor(0xFF8A949F);
        loading.setPadding(0, dp(8), 0, 0);
        gameResults.addView(loading);
        new Thread(() -> {
            List<GameInfo> out = new ArrayList<>();
            String err = null;
            try {
                if (q.matches("\\d+")) {
                    GameInfo g = fetchGameInfo(Integer.parseInt(q));
                    if (g != null) out.add(g);
                } else {
                    out = searchStoreGames(q);
                }
            } catch (Throwable t) {
                err = t.getClass().getSimpleName() + ": " + t.getMessage();
            }
            final List<GameInfo> fout = out;
            final String ferr = err;
            runOnUiThread(() -> renderGameResults(fout, ferr));
        }).start();
    }

    private List<GameInfo> searchStoreGames(String q) throws Exception {
        String html = httpGet("https://store.steampowered.com/search/?term=" + URLEncoder.encode(q, "UTF-8") + "&l=schinese&cc=CN");
        List<GameInfo> candidates = new ArrayList<>();
        Pattern row = Pattern.compile("<a[^>]*data-ds-appid=\"(\\d+)\"[^>]*>(.*?)</a>", Pattern.DOTALL);
        Matcher m = row.matcher(html);
        while (m.find() && candidates.size() < 8) {
            int id = Integer.parseInt(m.group(1));
            String body = m.group(2);
            Matcher t = Pattern.compile("<span class=\"title\">(.*?)</span>", Pattern.DOTALL).matcher(body);
            if (!t.find()) continue;
            String name = t.group(1).replace("&amp;", "&").replace("&#39;", "'").replace("&quot;", "\"");
            candidates.add(new GameInfo());
            candidates.get(candidates.size() - 1).id = id;
            candidates.get(candidates.size() - 1).name = name;
        }
        List<GameInfo> out = new ArrayList<>();
        for (GameInfo c : candidates) {
            GameInfo g = fetchGameInfo(c.id);
            if (g != null) {
                if (g.name == null || g.name.isEmpty()) g.name = c.name;
                out.add(g);
            }
        }
        return out;
    }

    private GameInfo fetchGameInfo(int appid) throws Exception {
        String json = httpGet("https://store.steampowered.com/api/appdetails?appids=" + appid + "&l=schinese&cc=CN");
        JSONObject root = new JSONObject(json);
        JSONObject obj = root.optJSONObject(String.valueOf(appid));
        if (obj == null || !obj.optBoolean("success")) return null;
        JSONObject d = obj.optJSONObject("data");
        if (d == null) return null;
        boolean workshop = false;
        JSONArray cats = d.optJSONArray("categories");
        if (cats != null) {
            for (int i = 0; i < cats.length(); i++) {
                String desc = cats.optJSONObject(i).optString("description", "");
                if (desc.toLowerCase().contains("steam workshop") || desc.contains("创意工坊")) { workshop = true; break; }
            }
        }
        if (!workshop) return null;
        GameInfo g = new GameInfo();
        g.id = appid;
        g.name = d.optString("name", String.valueOf(appid));
        return g;
    }

    private String httpGet(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(20000);
        c.setRequestProperty("User-Agent", "Mozilla/5.0 (Android) AppleWebKit/537.36");
        c.setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8");
        try (InputStream in = c.getInputStream()) {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] b = new byte[8192]; int n;
            while ((n = in.read(b)) > 0) bo.write(b, 0, n);
            return bo.toString("UTF-8");
        } finally {
            c.disconnect();
        }
    }

    private void renderGameResults(List<GameInfo> results, String err) {
        if (gameResults == null) return;
        gameResults.removeAllViews();
        if (err != null) {
            addGameMsg("搜索失败：" + err + "（请确认加速器可用，或直接输入游戏 ID）");
            return;
        }
        if (results.isEmpty()) {
            addGameMsg("没有找到支持 Steam 创意工坊的游戏。可以改用游戏 ID，或输入英文名。");
            return;
        }
        for (GameInfo g : results) {
            TextView row = new TextView(this);
            row.setText(g.name + "  ·  " + g.id);
            row.setTextSize(13);
            row.setTextColor(0xFF1B2838);
            row.setPadding(dp(12), dp(10), dp(12), dp(10));
            row.setBackground(bg(0xFFF5F7FA, 10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = dp(6);
            gameResults.addView(row, lp);
            row.setOnClickListener(v -> selectGame(g.id, g.name));
        }
    }

    private void addGameMsg(String msg) {
        TextView tv = new TextView(this);
        tv.setText(msg);
        tv.setTextSize(12);
        tv.setTextColor(0xFF8A949F);
        tv.setPadding(0, dp(8), 0, 0);
        gameResults.addView(tv);
    }

    private void selectGame(int appid, String name) {
        selectedAppId = appid;
        selectedAppName = name;
        if (prefs != null) prefs.edit().putInt("selected_appid", appid).putString("selected_appname", name).apply();
        updateGameLabel();
        gameResults.removeAllViews();
        Toast.makeText(this, "已选择：" + name + "（" + appid + "）", Toast.LENGTH_SHORT).show();
        append("目标游戏已切换为 " + name + "（appid=" + appid + "）。");
    }

    private LinearLayout card(LinearLayout parent) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(14), dp(14), dp(14), dp(16));
        c.setBackground(bg(Color.WHITE, 16));
        c.setElevation(dp(1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(14);
        parent.addView(c, lp);
        return c;
    }

    private void section(LinearLayout card, String title, String sub) {
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(16);
        t.setTextColor(0xFF101820);
        t.setTypeface(null, android.graphics.Typeface.BOLD);
        card.addView(t);
        if (sub != null) {
            TextView s = new TextView(this);
            s.setText(sub);
            s.setTextSize(12);
            s.setTextColor(0xFF8A949F);
            s.setPadding(0, dp(2), 0, dp(8));
            card.addView(s);
        }
    }

    private LinearLayout.LayoutParams fullLp(int top) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(46));
        lp.topMargin = dp(top);
        return lp;
    }

    private Button action(String text, boolean primary) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(14);
        b.setAllCaps(false);
        b.setMinHeight(0);
        b.setMinWidth(0);
        b.setPadding(dp(10), 0, dp(10), 0);
        b.setStateListAnimator(null);
        b.setElevation(0);
        b.setIncludeFontPadding(false);
        if (primary) {
            b.setBackground(bg(0xFF1B6EF3, 12));
            b.setTextColor(Color.WHITE);
            b.setTypeface(null, android.graphics.Typeface.BOLD);
        } else {
            GradientDrawable g = bg(0xFFF3F5F7, 10);
            g.setStroke(dp(1), 0xFFE3E8EE);
            b.setBackground(g);
            b.setTextColor(0xFF1B2838);
        }
        return b;
    }

    private void buildManagePage(FrameLayout frame) {
        manageScroll = new ScrollView(this);
        manageScroll.setClipToPadding(false);
        manageScroll.setPadding(0, 0, 0, dp(66));
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(16), dp(20), dp(24));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView h = new TextView(this);
        h.setText("我的模组");
        h.setTextSize(26);
        h.setTextColor(0xFF101820);
        h.setTypeface(null, android.graphics.Typeface.BOLD);
        head.addView(h, new LinearLayout.LayoutParams(0, -2, 1));
        Button refresh = action("刷新", false);
        head.addView(refresh, new LinearLayout.LayoutParams(dp(68), dp(38)));
        page.addView(head);

        TextView sub = new TextView(this);
        sub.setText("管理所有游戏的已发布创意工坊内容");
        sub.setTextSize(13);
        sub.setTextColor(0xFF7A8490);
        sub.setPadding(0, dp(2), 0, dp(14));
        page.addView(sub);

        EditText search = new EditText(this);
        search.setHint("搜索标题或模组 ID");
        search.setSingleLine(true);
        search.setTextSize(14);
        search.setPadding(dp(14), 0, dp(14), 0);
        search.setBackground(bg(Color.WHITE, 12));
        page.addView(search, new LinearLayout.LayoutParams(-1, dp(46)));
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) { modQuery = s.toString().trim(); applyModFilter(); }
            public void afterTextChanged(Editable s) {}
        });

        TextView gl = new TextView(this);
        gl.setText("游戏分类");
        gl.setTextSize(12);
        gl.setTextColor(0xFF7A8490);
        gl.setPadding(0, dp(10), 0, 0);
        page.addView(gl);
        HorizontalScrollView gameChips = new HorizontalScrollView(this);
        gameChips.setHorizontalScrollBarEnabled(false);
        gameChips.setPadding(0, dp(4), 0, dp(2));
        gameChipRow = new LinearLayout(this);
        gameChipRow.setOrientation(LinearLayout.HORIZONTAL);
        gameChips.addView(gameChipRow);
        page.addView(gameChips);
        gameChipRow.addView(gameChip("全部游戏", -1));

        TextView vl = new TextView(this);
        vl.setText("可见性分类");
        vl.setTextSize(12);
        vl.setTextColor(0xFF7A8490);
        vl.setPadding(0, dp(8), 0, 0);
        page.addView(vl);

        HorizontalScrollView chips = new HorizontalScrollView(this);
        chips.setHorizontalScrollBarEnabled(false);
        chips.setPadding(0, dp(4), 0, dp(2));
        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chips.addView(chipRow);
        page.addView(chips);
        chipRow.addView(chip("全部", -1));
        chipRow.addView(chip("公开", 0));
        chipRow.addView(chip("仅好友", 1));
        chipRow.addView(chip("私密", 2));

        LinearLayout sortRow = new LinearLayout(this);
        sortRow.setOrientation(LinearLayout.HORIZONTAL);
        sortRow.setGravity(Gravity.CENTER_VERTICAL);
        sortRow.setPadding(0, dp(6), 0, 0);
        TextView sl = new TextView(this);
        sl.setText("排序");
        sl.setTextSize(12);
        sl.setTextColor(0xFF7A8490);
        sl.setPadding(0, 0, dp(10), 0);
        sortRow.addView(sl);
        Spinner sort = new Spinner(this);
        ArrayAdapter<String> sa = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{"最近更新", "最近创建", "浏览最多", "订阅最多"});
        sort.setAdapter(sa);
        sort.setPadding(dp(8), 0, dp(8), 0);
        sort.setBackground(bg(0xFFF0F2F5, 10));
        sortRow.addView(sort, new LinearLayout.LayoutParams(dp(156), dp(42)));
        page.addView(sortRow);
        sort.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                modSort = pos == 0 ? "lastupdated" : pos == 1 ? "created" : pos == 2 ? "views" : "subscriptions";
                applyModFilter();
            }
            public void onNothingSelected(AdapterView<?> p) {}
        });

        manageStatus = new TextView(this);
        manageStatus.setTextSize(12);
        manageStatus.setTextColor(0xFF7A8490);
        manageStatus.setPadding(0, dp(10), 0, dp(8));
        page.addView(manageStatus);

        modsBox = new LinearLayout(this);
        modsBox.setOrientation(LinearLayout.VERTICAL);
        page.addView(modsBox);

        manageScroll.addView(page);
        frame.addView(manageScroll, new FrameLayout.LayoutParams(-1, -1));
        manageScroll.setVisibility(View.GONE);
        applyModFilter();
        refresh.setOnClickListener(v -> {
            if (loggedOn) loadMyMods();
            else manageStatus.setText("请先到上传页登录 Steam。");
        });
    }

    private TextView gameChip(String text, int appid) {
        TextView c = new TextView(this);
        c.setText(text);
        c.setTextSize(13);
        c.setGravity(Gravity.CENTER);
        c.setPadding(dp(12), 0, dp(12), 0);
        c.setLayoutParams(new LinearLayout.LayoutParams(-2, dp(34)));
        c.setTag(appid);
        c.setOnClickListener(v -> {
            gameFilter = (Integer) c.getTag();
            applyModFilter();
        });
        gameFilterChips.add(c);
        return c;
    }

    private TextView chip(String text, int filter) {
        TextView c = new TextView(this);
        c.setText(text);
        c.setTextSize(13);
        c.setGravity(Gravity.CENTER);
        c.setPadding(dp(14), 0, dp(14), 0);
        c.setLayoutParams(new LinearLayout.LayoutParams(-2, dp(34)));
        c.setOnClickListener(v -> {
            modFilter = filter;
            applyModFilter();
        });
        filterChips.add(c);
        return c;
    }

    private void buildBottomBar(FrameLayout frame) {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setBackgroundColor(Color.WHITE);
        bar.setElevation(dp(8));
        bar.setPadding(dp(8), dp(4), dp(8), dp(4));

        navUpload = navButton("上传模组");
        navManage = navButton("管理模组");
        bar.addView(navUpload, new LinearLayout.LayoutParams(0, dp(50), 1));
        bar.addView(navManage, new LinearLayout.LayoutParams(0, dp(50), 1));

        navUpload.setOnClickListener(v -> showTab(0));
        navManage.setOnClickListener(v -> {
            showTab(1);
            if (loggedOn) loadMyMods();
            else manageStatus.setText("请先到上传页登录 Steam。");
        });

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, dp(58));
        lp.gravity = Gravity.BOTTOM;
        frame.addView(bar, lp);
        showTab(0);
    }

    private TextView navButton(String text) {
        TextView v = new TextView(this);
        v.setText(text);
        v.setTextSize(15);
        v.setGravity(Gravity.CENTER);
        v.setPadding(0, 0, 0, 0);
        return v;
    }

    private void showTab(int tab) {
        uploadScroll.setVisibility(tab == 0 ? View.VISIBLE : View.GONE);
        manageScroll.setVisibility(tab == 1 ? View.VISIBLE : View.GONE);
        int on = 0xFF1B6EF3, off = 0xFF8A949F;
        navUpload.setTextColor(tab == 0 ? on : off);
        navManage.setTextColor(tab == 1 ? on : off);
        navUpload.getPaint().setFakeBoldText(tab == 0);
        navManage.getPaint().setFakeBoldText(tab == 1);
        navUpload.setBackground(tab == 0 ? bg(0xFFEAF2FF, 14) : bg(Color.TRANSPARENT, 0));
        navManage.setBackground(tab == 1 ? bg(0xFFEAF2FF, 14) : bg(Color.TRANSPARENT, 0));
        navUpload.invalidate();
        navManage.invalidate();
    }

    private GradientDrawable bg(int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radius));
        return g;
    }

    private void stylePrimary(Button b) {
        b.setBackground(bg(0xFF1B6EF3, 12));
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        b.setMinHeight(0);
        b.setMinWidth(0);
        b.setStateListAnimator(null);
        b.setElevation(0);
        b.setPadding(dp(10), 0, dp(10), 0);
        b.setIncludeFontPadding(false);
    }

    private void styleSecondary(Button b) {
        GradientDrawable g = bg(0xFFF3F5F7, 10);
        g.setStroke(dp(1), 0xFFE3E8EE);
        b.setBackground(g);
        b.setTextColor(0xFF1B2838);
        b.setAllCaps(false);
        b.setMinHeight(0);
        b.setMinWidth(0);
        b.setStateListAnimator(null);
        b.setElevation(0);
        b.setPadding(dp(10), 0, dp(10), 0);
        b.setIncludeFontPadding(false);
    }

    private void startTokenLogin(String token, String name) {
        if (token.isEmpty()) return;
        loginBtn.setEnabled(false);
        setUploadEnabled(false);
        loggedOn = false;
        loginLatch = new CountDownLatch(1);
        new Thread(() -> {
            final boolean[] authFailed = {false};
            try {
                final SteamClient c = createClient();
                client = c;
                manager = new CallbackManager(c);
                SteamUser steamUser = c.getHandler(SteamUser.class);
                append("正在连接 Steam...");
                manager.subscribe(ConnectedCallback.class, cb -> {
                    append("已连接 Steam，正在用保存的登录信息...");
                    LogOnDetails d = new LogOnDetails();
                    d.setUsername(name);
                    d.setAccessToken(token);
                    d.setShouldRememberPassword(true);
                    d.setLoginID(149);
                    steamUser.logOn(d);
                });
                manager.subscribe(LoggedOnCallback.class, cb -> {
                    if (cb.getResult() == EResult.OK) {
                        append("自动登录成功。");
                        loggedOn = true;
                        runOnUiThread(() -> { loginBtn.setEnabled(true); setUploadEnabled(true); });
                        loginLatch.countDown();
                    } else {
                        authFailed[0] = true;
                        append("自动登录失败：" + loginReason(cb.getResult()) + "。请手动输入密码登录。");
                        prefs.edit().remove("refresh_token").apply();
                        runOnUiThread(() -> loginBtn.setEnabled(true));
                        loginLatch.countDown();
                        c.disconnect();
                    }
                });
                manager.subscribe(LoggedOffCallback.class, cb -> append("已断开：" + cb.getResult()));
                c.connect();
                while (true) {
                    manager.runWaitCallbacks(1000L);
                    if (loggedOn) continue;
                    if (loginLatch.getCount() == 0 && !c.isConnected()) break;
                }
                if (!loggedOn) runOnUiThread(() -> loginBtn.setEnabled(true));
            } catch (Throwable t) {
                append("自动登录异常：" + loginReason(null, t));
                runOnUiThread(() -> loginBtn.setEnabled(true));
                if (loginLatch != null) loginLatch.countDown();
            }
        }).start();
    }

    private LinearLayout row(LinearLayout p) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        p.addView(r);
        return r;
    }
    private EditText field(LinearLayout p, String hint, boolean password) {
        TextView lab = new TextView(this);
        lab.setText(hint);
        lab.setTextSize(12);
        lab.setTextColor(0xFF7A8490);
        lab.setPadding(0, dp(9), 0, dp(3));
        p.addView(lab);
        EditText e = new EditText(this);
        e.setHint(password ? "必填" : "请填写");
        e.setSingleLine(true);
        e.setTextSize(14);
        e.setTextColor(0xFF101820);
        e.setHintTextColor(0xFFADB5BD);
        e.setPadding(dp(12), 0, dp(12), 0);
        e.setBackground(bg(0xFFF3F5F7, 10));
        e.setMinHeight(dp(46));
        if (password) e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        p.addView(e, new LinearLayout.LayoutParams(-1, dp(46)));
        return e;
    }
    private int dp(int v) { return (int)(v * getResources().getDisplayMetrics().density); }
    private void append(final String s) {
        runOnUiThread(() -> {
            if (logView != null) logView.append(s + "\n");
        });
    }

    private void pickFile(int req, String type) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType(type);
        startActivityForResult(i, req);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null) return;
        Uri uri = data.getData();
        if (req == 1003) { buildGmaFromTree(uri); return; }
        if (req == REQ_UPDATE_TREE) { buildGmaFromTree(uri, true); return; }
        if (req == REQ_UPDATE_FILE || req == REQ_UPDATE_ICON) {
            try {
                String name = displayName(uri);
                File dst = new File(getCacheDir(), (req == REQ_UPDATE_ICON ? "update_icon_" : "update_mod_")
                    + System.currentTimeMillis() + "_" + name);
                try (InputStream in = getContentResolver().openInputStream(uri);
                     FileOutputStream out = new FileOutputStream(dst)) {
                    byte[] buf = new byte[8192]; int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                }
                if (req == REQ_UPDATE_FILE) {
                    updateFilePath = dst.getAbsolutePath();
                    if (updateFileView != null) {
                        updateFileView.setText(name + " · " + dst.length() + " 字节");
                        updateFileView.setTextColor(0xFF39424D);
                    }
                } else {
                    updateIconPath = dst.getAbsolutePath();
                    if (updateIconView != null) {
                        updateIconView.setText(name + " · " + dst.length() + " 字节");
                        updateIconView.setTextColor(0xFF39424D);
                    }
                }
                Toast.makeText(this, "已选择：" + name, Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, "选择文件失败：" + e, Toast.LENGTH_SHORT).show();
            }
            return;
        }
        try {
            String name = displayName(uri);
            File dst = new File(getCacheDir(), (req == REQ_ICON ? "icon_" : "mod_") + System.currentTimeMillis() + "_" + name);
            try (InputStream in = getContentResolver().openInputStream(uri);
                 FileOutputStream out = new FileOutputStream(dst)) {
                byte[] buf = new byte[8192]; int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            }
            if (req == REQ_GMA) {
                gmaFile = dst.getAbsolutePath();
                gmaPath.setText(name);
                gmaPath.setTextColor(0xFF39424D);
            } else {
                iconFile = dst.getAbsolutePath();
                iconPath.setText(name);
                iconPath.setTextColor(0xFF39424D);
            }
            append("已选择：" + name + " (" + dst.length() + " 字节)");
        } catch (Exception e) { append("选择文件失败：" + e); }
    }

    private void buildGmaFromTree(Uri tree) {
        buildGmaFromTree(tree, false);
    }

    private void buildGmaFromTree(Uri tree, boolean forUpdate) {
        append("正在复制文件夹...");
        if (forUpdate && updateStatusView != null) updateStatusView.setText("正在复制文件夹...");
        new Thread(() -> {
            try {
                File temp = new File(getCacheDir(), "addon_" + System.currentTimeMillis());
                temp.mkdirs();
                copyTree(tree, DocumentsContract.getTreeDocumentId(tree), temp);
                append("正在打包 GMA...");
                if (forUpdate && updateStatusView != null) runOnUiThread(() -> updateStatusView.setText("正在打包 GMA..."));
                File out = new File(getCacheDir(), "addon_" + System.currentTimeMillis() + ".gma");
                String packTitle = forUpdate && updateTarget != null ? updateTarget.title : title.getText().toString();
                String packDesc = forUpdate && updateTarget != null ? updateTarget.desc : desc.getText().toString();
                GmaPacker.pack(temp, packTitle, packDesc, out);
                runOnUiThread(() -> {
                    if (forUpdate) {
                        updateFilePath = out.getAbsolutePath();
                        if (updateFileView != null) {
                            updateFileView.setText(out.getName() + " · " + out.length() + " 字节");
                            updateFileView.setTextColor(0xFF39424D);
                        }
                        if (updateStatusView != null) updateStatusView.setText("GMA 已打包，可以开始更新");
                        append("GMA 打包完成：" + out.length() + " 字节");
                    } else {
                        gmaFile = out.getAbsolutePath();
                        gmaPath.setText(out.getName());
                        gmaPath.setTextColor(0xFF39424D);
                        append("GMA 打包完成：" + out.length() + " 字节");
                    }
                });
            } catch (Throwable e) {
                append("打包失败：" + e);
                if (forUpdate && updateStatusView != null) runOnUiThread(() -> updateStatusView.setText("打包失败：" + e));
            }
        }).start();
    }

    private void copyTree(Uri tree, String docId, File dst) throws Exception {
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, docId);
        try (Cursor c = getContentResolver().query(children,
                new String[]{Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE},
                null, null, null)) {
            if (c == null) return;
            while (c.moveToNext()) {
                String id = c.getString(0), name = c.getString(1), mime = c.getString(2);
                if (name == null || name.equals(".") || name.equals("..")) continue;
                File f = new File(dst, name.replaceAll("[\\/]", "_"));
                if (Document.MIME_TYPE_DIR.equals(mime)) {
                    f.mkdirs();
                    copyTree(tree, id, f);
                } else {
                    Uri child = DocumentsContract.buildDocumentUriUsingTree(tree, id);
                    try (InputStream in = getContentResolver().openInputStream(child);
                         FileOutputStream out = new FileOutputStream(f)) {
                        byte[] b = new byte[8192]; int n;
                        while ((n = in.read(b)) > 0) out.write(b, 0, n);
                    }
                }
            }
        }
    }

    private String displayName(Uri uri) {
        String n = "file";
        try (Cursor c = getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) n = c.getString(idx);
            }
        } catch (Exception ignored) {}
        return n.replaceAll("[^A-Za-z0-9._\\-]", "_");
    }

    private void startLogin() {
        if (loggedOn) { append("已经登录，不需要重复登录。"); return; }
        if (user.getText().toString().trim().isEmpty() || pass.getText().toString().isEmpty()) {
            append("请先填写 Steam 账号和密码。密码框在账号框下面，必须填。"); return;
        }
        final String u = user.getText().toString().trim();
        final String p = pass.getText().toString();
        final String g = guard.getText().toString().trim();
        if (authSession != null && !loggedOn) {
            if (g.isEmpty()) {
                append(authPolling ? "登录请求已发送。请在手机 Steam 里同意，或把验证码填到验证码框再点登录。" : "正在等待 Steam 登录结果...");
                return;
            }
            if (guardType == null) { append("这个账号不需要验证码，直接等手机 Steam 同意即可。"); return; }
            append("提交 Steam 验证码...");
            new Thread(() -> sendGuard(g)).start();
            return;
        }
        loginBtn.setEnabled(false);
        setUploadEnabled(false);
        loggedOn = false;
        lastError = "";
        loginLatch = new CountDownLatch(1);
        append("连接 Steam...");
        new Thread(() -> doLogin(u, p)).start();
    }

    private SteamClient createClient() {
        return new SteamClient(SteamConfiguration.create(new Consumer<in.dragonbra.javasteam.steam.steamclient.configuration.ISteamConfigurationBuilder>() {
            public void accept(in.dragonbra.javasteam.steam.steamclient.configuration.ISteamConfigurationBuilder b) {
                b.withDirectoryFetch(false).withProtocolTypes(ProtocolTypes.TCP)
                 .withServerListProvider(new FixedServers());
            }
        }));
    }

    private void doLogin(String u, String p) {
        try {
            final SteamClient c = createClient();
            client = c;
            final boolean[] authFailed = {false};
            manager = new CallbackManager(c);
            SteamUser steamUser = client.getHandler(SteamUser.class);
            manager.subscribe(ConnectedCallback.class, cb -> {
                append("已连接 Steam，正在用账号密码认证...");
                new Thread(() -> beginAuth(u, p)).start();
            });
            manager.subscribe(LoggedOnCallback.class, cb -> {
                if (cb.getResult() == EResult.OK) {
                    append("登录成功，可以上传了。");
                    loggedOn = true;
                    authSession = null;
                    authPolling = false;
                    runOnUiThread(() -> { loginBtn.setEnabled(true); setUploadEnabled(true); });
                    loginLatch.countDown();
                } else {
                    authFailed[0] = true;
                    append("登录失败：" + loginReason(cb.getResult()));
                    lastError = cb.getResult().toString();
                    runOnUiThread(() -> loginBtn.setEnabled(true));
                    loginLatch.countDown();
                    c.disconnect();
                }
            });
            manager.subscribe(LoggedOffCallback.class, cb -> append("已断开：" + cb.getResult()));
            manager.subscribe(DisconnectedCallback.class, cb -> {
                if (!loggedOn && !authFailed[0]) loginLatch.countDown();
            });
            c.connect();
            while (true) {
                manager.runWaitCallbacks(1000L);
                if (loggedOn) continue;
                if (loginLatch.getCount() == 0 && !c.isConnected()) break;
            }
            if (!loggedOn) runOnUiThread(() -> loginBtn.setEnabled(true));
        } catch (Throwable t) {
            append("登录异常：" + loginReason(null, t));
            lastError = t.toString();
            runOnUiThread(() -> loginBtn.setEnabled(true));
            if (loginLatch != null) loginLatch.countDown();
        }
    }

    private void beginAuth(String u, String p) {
        try {
            append("正在向 Steam 发起认证...");
            SteamAuthentication auth = client.getAuthentication();
            AuthSessionDetails ds = new AuthSessionDetails();
            ds.username = u;
            ds.password = p;
            ds.setDeviceFriendlyName("创意工坊上传器 Android");
            ds.platformType = EAuthTokenPlatformType.k_EAuthTokenPlatformType_SteamClient;
            ds.clientOSType = EOSType.AndroidUnknown;
            ds.persistentSession = true;
            ds.websiteID = "Client";
            authScope = CoroutineScopeKt.CoroutineScope(Dispatchers.getIO().plus(SupervisorKt.SupervisorJob(null)));
            CredentialsAuthSession s = auth.beginAuthSessionViaCredentials(ds, authScope).get(30, TimeUnit.SECONDS);
            authSession = s;
            authClientID = s.getClientID();
            guardType = null;
            boolean needCode = false;
            for (CAuthentication_AllowedConfirmation c : s.getAllowedConfirmations()) {
                EAuthSessionGuardType type = c.getConfirmationType();
                if (type == EAuthSessionGuardType.k_EAuthSessionGuardType_DeviceConfirmation) {
                    append("Steam 已收到登录请求。请打开手机 Steam，在“登录请求”里点“确认登录”。");
                } else if (type == EAuthSessionGuardType.k_EAuthSessionGuardType_EmailCode) {
                    needCode = true; guardType = type;
                    append("Steam 要求邮箱验证码" + (c.getAssociatedMessage().isEmpty() ? "" : "（" + c.getAssociatedMessage() + "）") + "。收到后填到验证码框，再点登录。");
                } else if (type == EAuthSessionGuardType.k_EAuthSessionGuardType_DeviceCode) {
                    needCode = true; guardType = type;
                    append("Steam 要求手机令牌。打开 Steam 手机令牌填 5 位代码，再点登录。");
                }
            }
            if (needCode) {
                String g = guard.getText().toString().trim();
                if (!g.isEmpty()) {
                    append("提交验证码...");
                    s.sendSteamGuardCode(g, guardType).get(20, TimeUnit.SECONDS);
                    append("验证码已提交，等待 Steam 确认...");
                } else {
                    append("先等手机 Steam 同意，或填入验证码后再点登录。");
                }
            }
            authPolling = true;
            new Thread(() -> pollAuth(s)).start();
        } catch (Throwable t) {
            authSession = null;
            authPolling = false;
            append("认证失败：" + loginReason(null, t));
            append("错误详情：" + t.getClass().getSimpleName() + (t.getMessage() == null ? "" : "：" + t.getMessage()));
            runOnUiThread(() -> loginBtn.setEnabled(true));
            if (loginLatch != null) loginLatch.countDown();
        }
    }

    private void sendGuard(String g) {
        try {
            CredentialsAuthSession s = authSession;
            if (s == null || guardType == null) { append("登录会话已失效，请重新点登录。"); return; }
            s.sendSteamGuardCode(g, guardType).get(20, TimeUnit.SECONDS);
            append("验证码已提交，等待 Steam 确认...");
        } catch (Throwable t) {
            append("验证码提交失败：" + loginReason(null, t));
        }
    }

    private void pollAuth(CredentialsAuthSession s) {
        try {
            while (authSession == s && !loggedOn) {
                AuthPollResult r = s.pollAuthSessionStatus().get(30, TimeUnit.SECONDS);
                if (r != null && !r.getRefreshToken().isEmpty()) {
                    append("Steam 确认通过，正在登录...");
                    authPolling = false;
                    if (prefs != null && !r.getRefreshToken().isEmpty()) {
                        prefs.edit().putString("username", user.getText().toString().trim())
                             .putString("refresh_token", r.getRefreshToken())
                             .putString("web_access_token", r.getAccessToken()).apply();
                        append("已保存登录信息，下次打开自动登录。");
                    }
                    LogOnDetails d = new LogOnDetails();
                    d.setUsername(user.getText().toString().trim());
                    d.setAccessToken(r.getRefreshToken());
                    d.setShouldRememberPassword(true);
                    d.setLoginID(149);
                    client.getHandler(SteamUser.class).logOn(d);
                    return;
                }
                Thread.sleep(1500L);
            }
        } catch (Throwable t) {
            authPolling = false;
            authSession = null;
            append("等待确认出错：" + loginReason(null, t));
            runOnUiThread(() -> loginBtn.setEnabled(true));
        }
    }

    static class ModItem {
        long id; long creator; int appId; String title; String desc; String preview;
        int visibility; long updated; long created; long views; long subs; long favorites;
        long comments; long fileSize; long ups; long downs;
        String tags = "";
        List<String> previews = new ArrayList<>();
        List<Integer> descriptors = new ArrayList<>();
    }

    private void loadMyMods() {
        if (!loggedOn || client == null || client.getSteamID() == null) {
            manageStatus.setText("请先到上传页登录 Steam。");
            return;
        }
        manageStatus.setText("正在读取我发布的模组...");
        modsBox.removeAllViews();
        long steamId = client.getSteamID().convertToUInt64();
        new Thread(() -> {
            try {
                SteamUnifiedMessages um = client.getHandler(SteamUnifiedMessages.class);
                um.createService(PublishedFileService.class);
                CPublishedFile_GetUserFiles_Request.Builder q = CPublishedFile_GetUserFiles_Request.newBuilder();
                q.setSteamid(steamId).setAppid(0).setPage(1).setNumperpage(100)
                 .setType("myfiles").setSortmethod("lastupdated")
                 .setReturnShortDescription(false).setReturnPreviews(true).setReturnVoteData(true)
                 .setReturnTags(true).setReturnMetadata(true).setReturnChildren(true)
                 .setReturnApps(true);
                AsyncJobSingle<ServiceMethodResponse<CPublishedFile_GetUserFiles_Response.Builder>> job =
                    um.sendMessage(CPublishedFile_GetUserFiles_Response.Builder.class, "PublishedFile.GetUserFiles#1", q.build());
                job.setTimeout(60000L);
                ServiceMethodResponse<CPublishedFile_GetUserFiles_Response.Builder> r = job.runBlock();
                if (r.getResult() != EResult.OK) {
                    final String msg = "读取失败：" + r.getResult();
                    runOnUiThread(() -> manageStatus.setText(msg));
                    return;
                }
                CPublishedFile_GetUserFiles_Response resp = r.getBody().build();
                List<ModItem> items = new ArrayList<>();
                for (PublishedFileDetails d : resp.getPublishedfiledetailsList()) {
                    ModItem m = new ModItem();
                    m.id = d.getPublishedfileid();
                    m.appId = d.getConsumerAppid() != 0 ? d.getConsumerAppid() : d.getCreatorAppid();
                    m.creator = d.getCreator();
                    m.title = d.getTitle();
                    m.desc = d.getFileDescription();
                    m.preview = d.getPreviewUrl();
                    m.visibility = d.getVisibility();
                    m.updated = d.getTimeUpdated();
                    m.views = d.getViews();
                    m.subs = d.getSubscriptions();
                    m.favorites = d.getFavorited();
                    m.comments = d.getNumCommentsPublic() + d.getNumCommentsDeveloper();
                    m.fileSize = d.getFileSize();
                    m.created = d.getTimeCreated();
                    if (d.hasVoteData()) {
                        m.ups = d.getVoteData().getVotesUp();
                        m.downs = d.getVoteData().getVotesDown();
                    }
                    fillDetails(m, d);
                    items.add(m);
                }
                List<GameInfo> apps = new ArrayList<>();
                for (CPublishedFile_GetUserFiles_Response.App a : resp.getAppsList()) {
                    if (a.getAppid() == 0) continue;
                    GameInfo g = new GameInfo();
                    g.id = a.getAppid();
                    g.name = a.getName() == null || a.getName().isEmpty() ? ("App " + a.getAppid()) : a.getName();
                    apps.add(g);
                }
                final int total = resp.getTotal();
                final List<GameInfo> fapps = apps;
                runOnUiThread(() -> renderMyMods(items, total, fapps));
            } catch (Throwable t) {
                final String msg = "读取失败：" + t.getClass().getSimpleName() + " " + t.getMessage();
                runOnUiThread(() -> manageStatus.setText(msg));
            }
        }).start();
    }

    private void fillDetails(ModItem m, PublishedFileDetails d) {
        m.title = d.getTitle();
        m.desc = d.getFileDescription();
        m.preview = d.getPreviewUrl();
        m.visibility = d.getVisibility();
        m.updated = d.getTimeUpdated();
        m.created = d.getTimeCreated();
        m.views = d.getViews();
        m.subs = d.getSubscriptions();
        m.favorites = d.getFavorited();
        m.comments = d.getNumCommentsPublic() + d.getNumCommentsDeveloper();
        m.fileSize = d.getFileSize();
        if (d.hasVoteData()) {
            m.ups = d.getVoteData().getVotesUp();
            m.downs = d.getVoteData().getVotesDown();
        }
        m.previews.clear();
        if (d.getPreviewUrl() != null && !d.getPreviewUrl().isEmpty()) m.previews.add(d.getPreviewUrl());
        for (PublishedFileDetails.Preview p : d.getPreviewsList()) {
            if (p.getUrl() != null && !p.getUrl().isEmpty() && !m.previews.contains(p.getUrl())) m.previews.add(p.getUrl());
        }
        m.tags = "";
        for (PublishedFileDetails.Tag t : d.getTagsList()) {
            String n = t.getDisplayName() != null && !t.getDisplayName().isEmpty() ? t.getDisplayName() : t.getTag();
            if (n != null && !n.isEmpty()) m.tags += (m.tags.isEmpty() ? "" : " · ") + n;
        }
        m.descriptors.clear();
        for (EnumsProductinfo.EContentDescriptorID e : d.getContentDescriptoridsList()) {
            if (e != null) m.descriptors.add(e.getNumber());
        }
    }

    private void renderMyMods(List<ModItem> items, int total, List<GameInfo> apps) {
        allMods = new ArrayList<>(items);
        renderGameChips(apps);
        applyModFilter();
        manageStatus.setText("共 " + total + " 个已发布模组 · " + Math.max(1, apps.size()) + " 个游戏");
    }

    private void renderGameChips(List<GameInfo> apps) {
        if (gameChipRow == null) return;
        gameFilter = -1;
        gameFilterChips.clear();
        gameChipRow.removeAllViews();
        gameChipRow.addView(gameChip("全部游戏", -1));
        List<Integer> seen = new ArrayList<>();
        for (GameInfo g : apps) {
            if (seen.contains(g.id)) continue;
            seen.add(g.id);
            gameChipRow.addView(gameChip(g.name + " (" + g.id + ")", g.id));
        }
        if (!seen.contains(selectedAppId)) {
            gameChipRow.addView(gameChip(selectedAppName + " (" + selectedAppId + ")", selectedAppId));
        }
    }

    private void applyModFilter() {
        if (modsBox == null) return;
        for (TextView c : filterChips) {
            int f = c.getText().toString().equals("全部") ? -1 : c.getText().toString().equals("公开") ? 0 : c.getText().toString().equals("仅好友") ? 1 : 2;
            boolean on = f == modFilter;
            c.setBackground(bg(on ? 0xFF1B6EF3 : Color.WHITE, 17));
            c.setTextColor(on ? Color.WHITE : 0xFF5A6673);
            c.setTypeface(null, on ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        }
        for (TextView c : gameFilterChips) {
            int f = c.getTag() == null ? -1 : (Integer)c.getTag();
            boolean on = f == gameFilter;
            c.setBackground(bg(on ? 0xFF1B6EF3 : Color.WHITE, 17));
            c.setTextColor(on ? Color.WHITE : 0xFF5A6673);
            c.setTypeface(null, on ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        }
        List<ModItem> list = new ArrayList<>();
        for (ModItem m : allMods) {
            if (modFilter >= 0 && m.visibility != modFilter) continue;
            if (gameFilter >= 0 && m.appId != gameFilter) continue;
            if (modQuery.length() > 0) {
                String q = modQuery.toLowerCase();
                String mt = m.title == null ? "" : m.title.toLowerCase();
                if (!mt.contains(q) && !String.valueOf(m.id).contains(q)) continue;
            }
            list.add(m);
        }
        Collections.sort(list, new Comparator<ModItem>() {
            public int compare(ModItem a, ModItem b) {
                if (modSort.equals("created")) return Long.compare(b.created, a.created);
                if (modSort.equals("views")) return Long.compare(b.views, a.views);
                if (modSort.equals("subscriptions")) return Long.compare(b.subs, a.subs);
                return Long.compare(b.updated, a.updated);
            }
        });
        modsBox.removeAllViews();
        if (list.isEmpty()) {
            TextView tv = new TextView(this);
            tv.setText(allMods.isEmpty() ? "还没有发布模组，或 Steam 返回为空。" : "没有符合筛选条件的模组。");
            tv.setTextColor(0xFF6B7785);
            tv.setTextSize(14);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(0, dp(30), 0, dp(30));
            modsBox.addView(tv);
            return;
        }
        for (ModItem m : list) modsBox.addView(modCard(m));
    }

    private View modCard(ModItem m) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setPadding(dp(12), dp(12), dp(12), dp(12));
        card.setBackground(bg(Color.WHITE, 16));
        card.setElevation(dp(1));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
        clp.bottomMargin = dp(12);
        card.setLayoutParams(clp);

        ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setBackgroundColor(0xFFE8EBEF);
        card.addView(iv, new LinearLayout.LayoutParams(dp(88), dp(88)));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(12), 0, dp(4), 0);
        card.addView(col, new LinearLayout.LayoutParams(0, -2, 1));

        TextView t = new TextView(this);
        t.setText(m.title == null || m.title.isEmpty() ? ("未命名模组 #" + m.id) : m.title);
        t.setTextSize(16);
        t.setTextColor(0xFF101820);
        t.setMaxLines(2);
        t.setTypeface(null, android.graphics.Typeface.BOLD);
        col.addView(t);

        TextView rate = new TextView(this);
        rate.setText(stars(m.ups, m.downs) + "  " + ratingText(m.ups, m.downs));
        rate.setTextSize(12);
        rate.setTextColor(0xFFE6A23C);
        rate.setPadding(0, dp(4), 0, 0);
        col.addView(rate);

        TextView meta = new TextView(this);
        meta.setText(visibilityName(m.visibility) + " · " + m.views + " 浏览 · " + m.subs + " 订阅");
        meta.setTextSize(12);
        meta.setTextColor(0xFF7A8490);
        meta.setPadding(0, dp(3), 0, 0);
        col.addView(meta);

        TextView time = new TextView(this);
        time.setText("更新于 " + date(m.updated) + "  ·  ID " + m.id);
        time.setTextSize(11);
        time.setTextColor(0xFF9AA3AD);
        time.setPadding(0, dp(4), 0, 0);
        col.addView(time);

        TextView arrow = new TextView(this);
        arrow.setText("›");
        arrow.setTextSize(24);
        arrow.setTextColor(0xFFB0B8C1);
        arrow.setGravity(Gravity.CENTER);
        card.addView(arrow, new LinearLayout.LayoutParams(dp(22), -1));

        card.setOnClickListener(v -> openDetail(m));
        if (m.preview != null && !m.preview.isEmpty()) loadImage(m.preview, iv);
        return card;
    }

    private String date(long ts) {
        if (ts <= 0) return "未知";
        return new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.CHINA).format(new java.util.Date(ts * 1000L));
    }

    private void loadImage(String url, ImageView iv) {
        new Thread(() -> {
            try {
                java.net.HttpURLConnection c = (java.net.HttpURLConnection)new java.net.URL(url).openConnection();
                c.setConnectTimeout(15000); c.setReadTimeout(15000);
                c.setRequestProperty("User-Agent", "Mozilla/5.0");
                try (InputStream in = c.getInputStream()) {
                    Bitmap bm = BitmapFactory.decodeStream(in);
                    if (bm != null) runOnUiThread(() -> iv.setImageBitmap(bm));
                }
            } catch (Throwable ignored) {}
        }).start();
    }

    private void openDetail(ModItem m) {
        showDetailDialog(m, null);
    }

    private void refreshDetails(ModItem m, Dialog owner) {
        Toast.makeText(this, "正在刷新详情...", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            String err = null;
            boolean ok = false;
            try {
                SteamUnifiedMessages um = client.getHandler(SteamUnifiedMessages.class);
                um.createService(PublishedFileService.class);
                CPublishedFile_GetDetails_Request.Builder q = CPublishedFile_GetDetails_Request.newBuilder();
                q.addPublishedfileids(m.id).setAppid(m.appId != 0 ? m.appId : selectedAppId)
                 .setIncludetags(true).setIncludeadditionalpreviews(true)
                 .setIncludevotes(true).setIncludemetadata(true)
                 .setIncludechildren(true).setStripDescriptionBbcode(false);
                AsyncJobSingle<ServiceMethodResponse<CPublishedFile_GetDetails_Response.Builder>> job =
                    um.sendMessage(CPublishedFile_GetDetails_Response.Builder.class, "PublishedFile.GetDetails#1", q.build());
                job.setTimeout(15000L);
                ServiceMethodResponse<CPublishedFile_GetDetails_Response.Builder> r = job.runBlock();
                if (r.getResult() == EResult.OK && !r.getBody().getPublishedfiledetailsList().isEmpty()) {
                    fillDetails(m, r.getBody().getPublishedfiledetails(0));
                    ok = true;
                } else {
                    err = "刷新失败：" + r.getResult();
                }
            } catch (Throwable t) {
                err = "刷新超时或失败";
            }
            final boolean fok = ok;
            final String fe = err;
            runOnUiThread(() -> {
                if (!fok) Toast.makeText(this, fe == null ? "刷新失败" : fe, Toast.LENGTH_LONG).show();
                else {
                    try { owner.dismiss(); } catch (Throwable ignored) {}
                    showDetailDialog(m, null);
                }
            });
        }).start();
    }

    private void showDetailDialog(ModItem m, String loadError) {
        Dialog d = new Dialog(this);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFFF5F6F8);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(14), dp(8), dp(14), dp(8));
        top.setBackgroundColor(0xFFF5F6F8);
        TextView back = new TextView(this);
        back.setText("‹  返回");
        back.setTextSize(15);
        back.setTextColor(0xFF1B6EF3);
        back.setPadding(0, dp(2), dp(12), dp(2));
        back.setOnClickListener(v -> d.dismiss());
        top.addView(back);
        TextView ht = new TextView(this);
        ht.setText("模组详情");
        ht.setTextSize(16);
        ht.setTextColor(0xFF101820);
        ht.setTypeface(null, android.graphics.Typeface.BOLD);
        ht.setGravity(Gravity.CENTER);
        top.addView(ht, new LinearLayout.LayoutParams(0, -2, 1));
        TextView refresh = new TextView(this);
        refresh.setText("刷新");
        refresh.setTextSize(13);
        refresh.setTextColor(0xFF1B6EF3);
        refresh.setPadding(dp(12), dp(4), 0, dp(4));
        refresh.setOnClickListener(v -> refreshDetails(m, d));
        top.addView(refresh);
        root.addView(top, new FrameLayout.LayoutParams(-1, dp(48), Gravity.TOP));

        ScrollView sv = new ScrollView(this);
        sv.setClipToPadding(false);
        sv.setPadding(0, dp(48), 0, 0);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(20), dp(12), dp(20), dp(24));
        sv.addView(body);
        root.addView(sv, new FrameLayout.LayoutParams(-1, -1));

        ImageView cover = new ImageView(this);
        cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        cover.setBackgroundColor(0xFFE3E7EC);
        body.addView(cover, new LinearLayout.LayoutParams(-1, dp(190)));
        if (m.preview != null && !m.preview.isEmpty()) loadImage(m.preview, cover);
        cover.setOnClickListener(v -> { if (m.preview != null) showImage(m.preview); });

        if (m.previews.size() > 1) {
            HorizontalScrollView hs = new HorizontalScrollView(this);
            hs.setHorizontalScrollBarEnabled(false);
            hs.setPadding(0, dp(8), 0, 0);
            LinearLayout thumbs = new LinearLayout(this);
            thumbs.setOrientation(LinearLayout.HORIZONTAL);
            hs.addView(thumbs);
            for (String url : m.previews) {
                ImageView im = new ImageView(this);
                im.setScaleType(ImageView.ScaleType.CENTER_CROP);
                im.setBackgroundColor(0xFFE8EBEF);
                LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(92), dp(92));
                ilp.rightMargin = dp(8);
                thumbs.addView(im, ilp);
                loadImage(url, im);
                im.setOnClickListener(v -> showImage(url));
            }
            body.addView(hs);
        }

        TextView t = new TextView(this);
        t.setText(m.title == null || m.title.isEmpty() ? ("未命名模组 #" + m.id) : m.title);
        t.setTextSize(22);
        t.setTextColor(0xFF101820);
        t.setTypeface(null, android.graphics.Typeface.BOLD);
        t.setPadding(0, dp(14), 0, dp(2));
        body.addView(t);

        TextView rating = new TextView(this);
        rating.setText(stars(m.ups, m.downs) + "  " + ratingText(m.ups, m.downs));
        rating.setTextSize(14);
        rating.setTextColor(0xFFE6A23C);
        rating.setPadding(0, dp(5), 0, 0);
        body.addView(rating);

        TextView meta = new TextView(this);
        meta.setText("ID " + m.id + "  ·  " + visibilityName(m.visibility) + "  ·  更新于 " + date(m.updated));
        meta.setTextSize(12);
        meta.setTextColor(0xFF7A8490);
        meta.setPadding(0, dp(3), 0, dp(10));
        body.addView(meta);

        LinearLayout stats = card(body);
        stats.setPadding(dp(12), dp(10), dp(12), dp(10));
        statRow(stats, stat("浏览", String.valueOf(m.views)), stat("订阅", String.valueOf(m.subs)), stat("收藏", String.valueOf(m.favorites)));
        statRow(stats, stat("评论", String.valueOf(m.comments)), stat("文件", fileSize(m.fileSize)), stat("创建", date(m.created)));

        LinearLayout descCard = card(body);
        miniTitle(descCard, "简介");
        TextView desc = new TextView(this);
        desc.setText(m.desc == null || m.desc.isEmpty() ? "（没有简介）" : m.desc);
        desc.setTextSize(14);
        desc.setTextColor(0xFF39424D);
        desc.setLineSpacing(dp(3), 1.25f);
        desc.setTextIsSelectable(true);
        descCard.addView(desc);

        if (m.tags != null && !m.tags.isEmpty()) {
            LinearLayout tagCard = card(body);
            miniTitle(tagCard, "标签");
            TextView tags = new TextView(this);
            tags.setText(m.tags);
            tags.setTextSize(13);
            tags.setTextColor(0xFF1B6EF3);
            tags.setLineSpacing(dp(2), 1.2f);
            tagCard.addView(tags);
        }

        LinearLayout manage = card(body);
        miniTitle(manage, "所有者控制");
        actionRow(manage, "编辑标题与描述", "修改标题和简介", 0xFF1B2838, () -> showEditDialog(m, d));
        actionRow(manage, "更新模组内容", "向这个已有模组上传新版本，不会新建条目", 0xFF1B6EF3, () -> showUpdateDialog(m, d));
        actionRow(manage, "可见性", "当前：" + visibilityName(m.visibility), 0xFF1B2838, () -> chooseVisibility(m, d));
        actionRow(manage, "内容描述词", "标记成人 / 暴力等内容", 0xFF1B2838, () -> showDescriptorsDialog(m, d));
        actionRow(manage, "新增或编辑图片、视频", "Steam 网页端管理", 0xFF1B2838, () -> openSteamItem(m));
        actionRow(manage, "贡献者", "Steam 网页端管理", 0xFF1B2838, () -> openSteamItem(m));
        actionRow(manage, "相关链接", "Steam 网页端管理", 0xFF1B2838, () -> openSteamItem(m));
        actionRow(manage, "允许留言", "Steam 网页端管理", 0xFF1B2838, () -> openSteamItem(m));
        actionRow(manage, "关联 DLC / 必需物品", "Steam 网页端管理", 0xFF1B2838, () -> openSteamItem(m));
        actionRow(manage, "在浏览器打开创意工坊", "查看完整页面", 0xFF1B2838, () -> openSteamItem(m));
        actionRow(manage, "复制模组 ID", String.valueOf(m.id), 0xFF1B2838, () -> copyText(String.valueOf(m.id)));
        actionRow(manage, "删除模组", "永久删除，无法恢复", 0xFFD9534F, () -> confirmDelete(m, d));

        TextView ct = new TextView(this);
        ct.setText("评论");
        ct.setTextSize(18);
        ct.setTextColor(0xFF101820);
        ct.setTypeface(null, android.graphics.Typeface.BOLD);
        ct.setPadding(0, dp(18), 0, dp(4));
        body.addView(ct);

        TextView cstatus = new TextView(this);
        cstatus.setText(loadError == null ? "正在读取评论..." : loadError);
        cstatus.setTextSize(12);
        cstatus.setTextColor(loadError == null ? 0xFF7A8490 : 0xFFD9534F);
        body.addView(cstatus);

        LinearLayout comments = new LinearLayout(this);
        comments.setOrientation(LinearLayout.VERTICAL);
        body.addView(comments);

        LinearLayout replyRow = new LinearLayout(this);
        replyRow.setOrientation(LinearLayout.HORIZONTAL);
        replyRow.setPadding(0, dp(10), 0, 0);
        EditText reply = new EditText(this);
        reply.setHint("回复评论...");
        reply.setTextSize(14);
        reply.setSingleLine(true);
        reply.setPadding(dp(12), 0, dp(12), 0);
        reply.setBackground(bg(0xFFF0F2F5, 10));
        replyRow.addView(reply, new LinearLayout.LayoutParams(0, dp(44), 1));
        Button send = new Button(this);
        send.setText("发送");
        stylePrimary(send);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(dp(72), dp(44));
        slp.leftMargin = dp(8);
        replyRow.addView(send, slp);
        body.addView(replyRow);

        long[] parent = {0};
        String[] parentName = {""};
        send.setOnClickListener(v -> {
            String text = reply.getText().toString().trim();
            if (text.isEmpty()) return;
            send.setEnabled(false);
            postComment(m, text, parent[0], parentName[0], cstatus, () -> {
                reply.setText(""); parent[0] = 0; parentName[0] = ""; reply.setHint("回复评论...");
                send.setEnabled(true);
                loadComments(m, comments, cstatus, reply, parent, parentName);
            }, () -> send.setEnabled(true));
        });

        d.setContentView(root);
        d.show();
        android.view.Window w = d.getWindow();
        if (w != null) {
            w.setLayout(-1, -1);
            w.setBackgroundDrawable(bg(0xFFF5F6F8, 0));
        }
        loadComments(m, comments, cstatus, reply, parent, parentName);
    }

    private LinearLayout stat(String label, String value) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(0, dp(5), 0, dp(5));
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(15);
        v.setTextColor(0xFF101820);
        v.setTypeface(null, android.graphics.Typeface.BOLD);
        l.addView(v);
        TextView n = new TextView(this);
        n.setText(label);
        n.setTextSize(11);
        n.setTextColor(0xFF8A949F);
        n.setPadding(0, dp(1), 0, 0);
        l.addView(n);
        return l;
    }

    private void statRow(LinearLayout parent, View a, View b, View c) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.addView(a, new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(b, new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(c, new LinearLayout.LayoutParams(0, -2, 1));
        parent.addView(row);
    }

    private void miniTitle(LinearLayout card, String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(15);
        t.setTextColor(0xFF101820);
        t.setTypeface(null, android.graphics.Typeface.BOLD);
        t.setPadding(0, 0, 0, dp(8));
        card.addView(t);
    }

    private void actionRow(LinearLayout parent, String title, String sub, int color, Runnable run) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(10), 0, dp(10));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(14);
        t.setTextColor(color);
        t.setTypeface(null, android.graphics.Typeface.BOLD);
        col.addView(t);
        if (sub != null) {
            TextView s = new TextView(this);
            s.setText(sub);
            s.setTextSize(11);
            s.setTextColor(0xFF9AA3AD);
            s.setPadding(0, dp(2), 0, 0);
            col.addView(s);
        }
        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
        TextView arrow = new TextView(this);
        arrow.setText("›");
        arrow.setTextSize(20);
        arrow.setTextColor(0xFFB0B8C1);
        row.addView(arrow);
        row.setOnClickListener(v -> run.run());
        parent.addView(row);
    }

    private String fileSize(long bytes) {
        if (bytes <= 0) return "未知";
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format(java.util.Locale.CHINA, "%.1f KB", bytes / 1024.0);
        return String.format(java.util.Locale.CHINA, "%.1f MB", bytes / 1024.0 / 1024.0);
    }

    private void copyText(String text) {
        try {
            android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(android.content.ClipData.newPlainText("模组 ID", text));
            Toast.makeText(this, "已复制：" + text, Toast.LENGTH_SHORT).show();
        } catch (Throwable e) { Toast.makeText(this, "复制失败", Toast.LENGTH_SHORT).show(); }
    }

    private void openSteamItem(ModItem m) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW,
                Uri.parse("https://steamcommunity.com/sharedfiles/filedetails/?id=" + m.id)));
        } catch (Throwable e) { Toast.makeText(this, "打开失败", Toast.LENGTH_SHORT).show(); }
    }

    private void showImage(String url) {
        Dialog d = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        ImageView iv = new ImageView(this);
        iv.setAdjustViewBounds(true);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setBackgroundColor(Color.BLACK);
        iv.setOnClickListener(v -> d.dismiss());
        d.setContentView(iv);
        d.show();
        loadImage(url, iv);
    }

    private String stars(long up, long down) {
        long total = up + down;
        if (total == 0) return "☆☆☆☆☆";
        double score = 5.0 * up / total;
        int full = (int) Math.round(score);
        if (full < 1) full = 1;
        if (full > 5) full = 5;
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 5; i++) b.append(i < full ? '★' : '☆');
        return b.toString();
    }

    private String ratingText(long up, long down) {
        long total = up + down;
        if (total == 0) return "暂无评分";
        double score = 5.0 * up / total;
        return String.format(java.util.Locale.CHINA, "%.1f 星 · %d 好评 / %d 差评", score, up, down);
    }

    private String visibilityName(int v) {
        if (v == 0) return "公开";
        if (v == 1) return "仅好友";
        if (v == 2) return "私密";
        return "未知(" + v + ")";
    }

    private void chooseVisibility(ModItem m, Dialog owner) {
        String[] labels = {"公开", "仅好友", "私密"};
        new AlertDialog.Builder(this)
            .setTitle("可见性")
            .setSingleChoiceItems(labels, m.visibility < 3 ? m.visibility : 0, (dd, which) -> {
                dd.dismiss();
                updateFile(m, m.title, m.desc, which, () -> {
                    try { owner.dismiss(); } catch (Throwable ignored) {}
                    openDetail(m);
                });
            })
            .setNegativeButton("取消", null)
            .show();
    }

    private void showUpdateDialog(ModItem m, Dialog owner) {
        updateTarget = m;
        updateFilePath = "";
        updateIconPath = "";
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(20), dp(8), dp(20), dp(4));

        TextView tip = new TextView(this);
        tip.setText("更新不会新建条目，会直接把新文件传到当前模组 ID：" + m.id);
        tip.setTextSize(12);
        tip.setTextColor(0xFF6B7785);
        tip.setLineSpacing(dp(2), 1.2f);
        panel.addView(tip);

        TextView fl = new TextView(this);
        fl.setText("新版本文件（必选）");
        fl.setTextSize(13);
        fl.setTextColor(0xFF39424D);
        fl.setTypeface(null, android.graphics.Typeface.BOLD);
        fl.setPadding(0, dp(14), 0, dp(2));
        panel.addView(fl);

        updateFileView = new TextView(this);
        updateFileView.setText("尚未选择");
        updateFileView.setTextSize(12);
        updateFileView.setTextColor(0xFF9AA3AD);
        updateFileView.setPadding(0, dp(4), 0, dp(6));
        panel.addView(updateFileView);

        Button pick = action("选择新版本文件", false);
        pick.setOnClickListener(v -> pickFile(REQ_UPDATE_FILE, "*/*"));
        panel.addView(pick, fullLp(2));

        if (m.appId == 4000 || m.appId == 0) {
            Button pickFolder = action("选择文件夹并自动打包 GMA", false);
            pickFolder.setOnClickListener(v -> {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                startActivityForResult(i, REQ_UPDATE_TREE);
            });
            panel.addView(pickFolder, fullLp(6));
            TextView hint = new TextView(this);
            hint.setText("仅 Garry's Mod：选文件夹后自动打包 .gma 再更新；其他游戏请直接选文件。");
            hint.setTextSize(11);
            hint.setTextColor(0xFF9AA3AD);
            hint.setPadding(0, dp(2), 0, 0);
            panel.addView(hint);
        }

        TextView il = new TextView(this);
        il.setText("新预览图（可选，不选就保留原封面）");
        il.setTextSize(13);
        il.setTextColor(0xFF39424D);
        il.setTypeface(null, android.graphics.Typeface.BOLD);
        il.setPadding(0, dp(14), 0, dp(2));
        panel.addView(il);

        updateIconView = new TextView(this);
        updateIconView.setText("不更换");
        updateIconView.setTextSize(12);
        updateIconView.setTextColor(0xFF9AA3AD);
        updateIconView.setPadding(0, dp(4), 0, dp(6));
        panel.addView(updateIconView);

        Button pickIcon = action("选择新预览图", false);
        pickIcon.setOnClickListener(v -> pickFile(REQ_UPDATE_ICON, "image/*"));
        panel.addView(pickIcon, fullLp(2));

        updateStatusView = new TextView(this);
        updateStatusView.setText("");
        updateStatusView.setTextSize(12);
        updateStatusView.setTextColor(0xFF6B7785);
        updateStatusView.setPadding(0, dp(10), 0, dp(2));
        panel.addView(updateStatusView);

        AlertDialog dialog = new AlertDialog.Builder(this)
            .setTitle("更新模组内容")
            .setView(panel)
            .setPositiveButton("开始更新", null)
            .setNegativeButton("取消", null)
            .create();
        dialog.setOnShowListener(w -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (updateFilePath.isEmpty()) {
                Toast.makeText(this, "先选择新版本文件", Toast.LENGTH_SHORT).show();
                return;
            }
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
            updateStatusView.setText("正在上传新版本...");
            updateContent(m, updateFilePath, updateIconPath, updateStatusView, () -> {
                try { dialog.dismiss(); } catch (Throwable ignored) {}
                try { owner.dismiss(); } catch (Throwable ignored) {}
                openDetail(m);
            }, () -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true));
        }));
        dialog.show();
    }

    private void updateContent(ModItem m, String filePath, String iconPath, TextView status, Runnable done, Runnable fail) {
        if (!loggedOn || client == null) {
            status.setText("请先登录 Steam");
            return;
        }
        final int appid = m.appId != 0 ? m.appId : selectedAppId;
        new Thread(() -> {
            long batch = 0;
            try {
                File f = new File(filePath);
                if (!f.isFile() || f.length() == 0) throw new Exception("文件不存在或为空");
                if (f.length() > 2L * 1024 * 1024 * 1024) throw new Exception("文件超过 2GB");
                long stamp = System.currentTimeMillis();
                String ext = fileExt(f.getName());
                String cloudName = "workshop/" + appid + "_update_" + Long.toHexString(stamp) + ext;
                String iconName = null;
                File iconFileObj = null;
                if (iconPath != null && !iconPath.isEmpty()) {
                    iconFileObj = new File(iconPath);
                    if (!iconFileObj.isFile()) throw new Exception("预览图不存在");
                    iconName = "workshop/" + appid + "_update_" + Long.toHexString(stamp) + fileExt(iconFileObj.getName());
                }
                final String cloud = cloudName;
                final String iconCloud = iconName;
                batch = beginBatch(cloud, iconCloud, appid);
                runOnUiThread(() -> status.setText("上传文件中..."));
                uploadCloudFile(f, cloud, sha1(f), batch, appid);
                if (iconCloud != null) uploadCloudFile(iconFileObj, iconCloud, sha1(iconFileObj), batch, appid);
                runOnUiThread(() -> status.setText("提交更新到 Steam..."));
                SteamUnifiedMessages um = client.getHandler(SteamUnifiedMessages.class);
                um.createService(PublishedFileService.class);
                CPublishedFile_Update_Request.Builder q = CPublishedFile_Update_Request.newBuilder();
                q.setAppid(appid).setPublishedfileid(m.id).setFilename(cloud)
                 .setTitle(m.title == null ? "" : m.title)
                 .setFileDescription(m.desc == null ? "" : m.desc)
                 .setVisibility(m.visibility);
                if (iconCloud != null) q.setPreviewFilename(iconCloud);
                AsyncJobSingle<ServiceMethodResponse<CPublishedFile_Update_Response.Builder>> job =
                    um.sendMessage(CPublishedFile_Update_Response.Builder.class, "PublishedFile.Update#1", q.build());
                job.setTimeout(60000L);
                ServiceMethodResponse<CPublishedFile_Update_Response.Builder> r = job.runBlock();
                if (r.getResult() != EResult.OK) throw new Exception("Update: " + r.getResult());
                completeBatch(batch, EResult.OK, appid);
                batch = 0;
                runOnUiThread(() -> {
                    Toast.makeText(this, "模组已更新，ID 不变：" + m.id, Toast.LENGTH_LONG).show();
                    append("更新成功，原模组 ID：" + m.id);
                    loadMyMods();
                    done.run();
                });
            } catch (Throwable t) {
                if (batch != 0) completeBatch(batch, EResult.Fail, appid);
                final String msg = "更新失败：" + t.getClass().getSimpleName() + " " + t.getMessage();
                runOnUiThread(() -> {
                    status.setText(msg);
                    append(msg);
                    if (fail != null) fail.run();
                });
            }
        }).start();
    }

    private void showEditDialog(ModItem m, Dialog owner) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(20), dp(8), dp(20), dp(4));
        EditText nt = field(panel, "标题", false);
        nt.setText(m.title);
        EditText nd = field(panel, "简介", false);
        nd.setSingleLine(false);
        nd.setMinLines(6);
        nd.setGravity(Gravity.TOP);
        nd.setPadding(dp(12), dp(10), dp(12), dp(10));
        nd.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        LinearLayout.LayoutParams dlp = (LinearLayout.LayoutParams) nd.getLayoutParams();
        dlp.height = dp(150);
        nd.setText(m.desc);

        AlertDialog dialog = new AlertDialog.Builder(this)
            .setTitle("编辑标题与描述")
            .setView(panel)
            .setPositiveButton("保存", null)
            .setNegativeButton("取消", null)
            .create();
        dialog.setOnShowListener(w -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String t = nt.getText().toString().trim();
            if (t.isEmpty()) { Toast.makeText(this, "标题不能为空", Toast.LENGTH_SHORT).show(); return; }
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
            updateFile(m, t, nd.getText().toString(), m.visibility, () -> {
                try { dialog.dismiss(); } catch (Throwable ignored) {}
                try { owner.dismiss(); } catch (Throwable ignored) {}
                openDetail(m);
            });
        }));
        dialog.show();
    }

    private void updateFile(ModItem m, String newTitle, String newDesc, int newVis, Runnable after) {
        manageStatus.setText("正在保存修改...");
        new Thread(() -> {
            try {
                SteamUnifiedMessages um = client.getHandler(SteamUnifiedMessages.class);
                um.createService(PublishedFileService.class);
                CPublishedFile_Update_Request.Builder q = CPublishedFile_Update_Request.newBuilder();
                q.setAppid(m.appId != 0 ? m.appId : selectedAppId).setPublishedfileid(m.id).setVisibility(newVis)
                 .setTitle(newTitle == null ? "" : newTitle)
                 .setFileDescription(newDesc == null ? "" : newDesc);
                AsyncJobSingle<ServiceMethodResponse<CPublishedFile_Update_Response.Builder>> job =
                    um.sendMessage(CPublishedFile_Update_Response.Builder.class, "PublishedFile.Update#1", q.build());
                job.setTimeout(60000L);
                ServiceMethodResponse<CPublishedFile_Update_Response.Builder> r = job.runBlock();
                if (r.getResult() == EResult.OK) {
                    m.title = newTitle; m.desc = newDesc; m.visibility = newVis;
                    runOnUiThread(() -> {
                        Toast.makeText(this, "已保存", Toast.LENGTH_SHORT).show();
                        loadMyMods();
                        if (after != null) after.run();
                    });
                } else {
                    final String msg = "保存失败：" + r.getResult();
                    runOnUiThread(() -> manageStatus.setText(msg));
                }
            } catch (Throwable t) {
                final String msg = "保存失败：" + t.getClass().getSimpleName() + " " + t.getMessage();
                runOnUiThread(() -> manageStatus.setText(msg));
            }
        }).start();
    }

    private void showDescriptorsDialog(ModItem m, Dialog owner) {
        String[] labels = {"裸露或性内容", "频繁暴力或血腥", "仅限成人性内容", "过度性内容", "任何成人内容"};
        int[] ids = {1, 2, 3, 4, 5};
        boolean[] checked = new boolean[5];
        for (int i = 0; i < 5; i++) checked[i] = m.descriptors.contains(ids[i]);
        new AlertDialog.Builder(this)
            .setTitle("内容描述词")
            .setMultiChoiceItems(labels, checked, (dd, which, on) -> checked[which] = on)
            .setPositiveButton("保存", (dd, w) -> {
                new Thread(() -> {
                    try {
                        SteamUnifiedMessages um = client.getHandler(SteamUnifiedMessages.class);
                        um.createService(PublishedFileService.class);
                        CPublishedFile_UpdateContentDescriptors_Request.Builder q =
                            CPublishedFile_UpdateContentDescriptors_Request.newBuilder();
                        q.setPublishedfileid(m.id);
                        for (int i = 0; i < 5; i++) {
                            EnumsProductinfo.EContentDescriptorID id =
                                EnumsProductinfo.EContentDescriptorID.forNumber(ids[i]);
                            boolean had = m.descriptors.contains(ids[i]);
                            if (checked[i] && !had) q.addDescriptorsToAdd(id);
                            if (!checked[i] && had) q.addDescriptorsToRemove(id);
                        }
                        AsyncJobSingle<ServiceMethodResponse<CPublishedFile_UpdateContentDescriptors_Response.Builder>> job =
                            um.sendMessage(CPublishedFile_UpdateContentDescriptors_Response.Builder.class,
                                "PublishedFile.UpdateContentDescriptors#1", q.build());
                        job.setTimeout(60000L);
                        ServiceMethodResponse<CPublishedFile_UpdateContentDescriptors_Response.Builder> r = job.runBlock();
                        if (r.getResult() == EResult.OK) {
                            m.descriptors.clear();
                            for (int i = 0; i < 5; i++) if (checked[i]) m.descriptors.add(ids[i]);
                            runOnUiThread(() -> {
                                Toast.makeText(this, "内容描述词已更新", Toast.LENGTH_SHORT).show();
                                try { owner.dismiss(); } catch (Throwable ignored) {}
                                openDetail(m);
                            });
                        } else {
                            runOnUiThread(() -> Toast.makeText(this, "更新失败：" + r.getResult(), Toast.LENGTH_LONG).show());
                        }
                    } catch (Throwable t) {
                        runOnUiThread(() -> Toast.makeText(this, "更新失败：" + t.getClass().getSimpleName(), Toast.LENGTH_LONG).show());
                    }
                }).start();
            })
            .setNegativeButton("取消", null)
            .show();
    }

    private void confirmDelete(ModItem m, Dialog owner) {
        new AlertDialog.Builder(this)
            .setTitle("删除模组")
            .setMessage("确定从创意工坊删除《" + m.title + "》？\nID: " + m.id + "\n删除后无法恢复。")
            .setPositiveButton("删除", (d, w) -> deleteMod(m, owner))
            .setNegativeButton("取消", null)
            .show();
    }

    private void deleteMod(ModItem m, Dialog owner) {
        manageStatus.setText("正在删除：" + m.title);
        new Thread(() -> {
            try {
                SteamUnifiedMessages um = client.getHandler(SteamUnifiedMessages.class);
                um.createService(PublishedFileService.class);
                CPublishedFile_Delete_Request.Builder q = CPublishedFile_Delete_Request.newBuilder();
                q.setPublishedfileid(m.id).setAppid(m.appId != 0 ? m.appId : selectedAppId);
                AsyncJobSingle<ServiceMethodResponse<CPublishedFile_Delete_Response.Builder>> job =
                    um.sendMessage(CPublishedFile_Delete_Response.Builder.class, "PublishedFile.Delete#1", q.build());
                job.setTimeout(60000L);
                ServiceMethodResponse<CPublishedFile_Delete_Response.Builder> r = job.runBlock();
                if (r.getResult() == EResult.OK) {
                    runOnUiThread(() -> {
                        manageStatus.setText("已删除：" + m.title);
                        try { owner.dismiss(); } catch (Throwable ignored) {}
                        loadMyMods();
                    });
                } else {
                    final String msg = "删除失败：" + r.getResult();
                    runOnUiThread(() -> manageStatus.setText(msg));
                }
            } catch (Throwable t) {
                final String msg = "删除失败：" + t.getClass().getSimpleName() + " " + t.getMessage();
                runOnUiThread(() -> manageStatus.setText(msg));
            }
        }).start();
    }

    private interface Done { void run(); }

    private void loadComments(ModItem m, LinearLayout box, TextView status, EditText reply, long[] parent, String[] parentName) {
        box.removeAllViews();
        status.setText("正在读取评论...");
        long owner = m.creator != 0 ? m.creator : client.getSteamID().convertToUInt64();
        new Thread(() -> {
            try {
                SteamUnifiedMessages um = client.getHandler(SteamUnifiedMessages.class);
                um.createService(CommunityService.class);
                CCommunity_GetCommentThread_Request.Builder q = CCommunity_GetCommentThread_Request.newBuilder();
                q.setSteamid(owner)
                 .setCommentThreadType(Enums.ECommentThreadType.k_ECommentThreadTypePublishedFile_Public)
                 .setGidfeature(m.id).setGidfeature2(0).setStart(0).setCount(50).setOldestFirst(true);
                AsyncJobSingle<ServiceMethodResponse<CCommunity_GetCommentThread_Response.Builder>> job =
                    um.sendMessage(CCommunity_GetCommentThread_Response.Builder.class, "Community.GetCommentThread#1", q.build());
                job.setTimeout(15000L);
                ServiceMethodResponse<CCommunity_GetCommentThread_Response.Builder> r = job.runBlock();
                if (r.getResult() != EResult.OK) {
                    final String msg = "评论读取失败：" + r.getResult();
                    runOnUiThread(() -> status.setText(msg));
                    return;
                }
                CCommunity_GetCommentThread_Response resp = r.getBody().build();
                List<CCommunity_Comment> list = new ArrayList<>();
                for (CCommunity_Comment c : resp.getCommentsList()) {
                    if (!c.getDeleted() && !c.getHidden()) list.add(c);
                }
                final Set<Long> authorIds = new LinkedHashSet<>();
                for (CCommunity_Comment c : list) authorIds.add(c.getSteamid());
                final Map<Long, String> authorNames = personaNames(authorIds);
                final Map<Long, String> commentAuthors = new HashMap<>();
                for (CCommunity_Comment c : list) {
                    commentAuthors.put(c.getGidcomment(), authorNames.get(c.getSteamid()));
                }
                final int total = resp.getTotalCount();
                runOnUiThread(() -> {
                    status.setText("共 " + total + " 条评论" + (resp.getCanPost() ? "" : " · 当前不可评论"));
                    if (list.isEmpty()) {
                        TextView tv = new TextView(this);
                        tv.setText("还没有评论。");
                        tv.setTextColor(0xFF6B7785);
                        tv.setPadding(0, dp(10), 0, dp(10));
                        box.addView(tv);
                    }
                    for (CCommunity_Comment c : list) {
                        LinearLayout item = new LinearLayout(this);
                        item.setOrientation(LinearLayout.VERTICAL);
                        item.setPadding(dp(10), dp(8), dp(10), dp(8));
                        item.setBackground(bg(Color.WHITE, 10));
                        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(-1, -2);
                        ilp.bottomMargin = dp(8);
                        item.setLayoutParams(ilp);

                        String who = commentAuthors.get(c.getGidcomment());
                        if (who == null || who.isEmpty()) who = "用户 " + accountId(c.getSteamid());
                        final String authorName = who;
                        String when = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.CHINA)
                            .format(new java.util.Date(c.getTimestamp() * 1000L));
                        String rawText = c.getText() == null ? "" : c.getText();
                        String replyLine = null;
                        long parentId = c.getGidparentcomment();
                        if (parentId != 0) {
                            String parentWho = commentAuthors.get(parentId);
                            replyLine = parentWho == null ? "回复某条评论" : "回复 " + parentWho;
                        }
                        int firstBreak = rawText.indexOf('\n');
                        if (firstBreak > 0) {
                            String firstLine = rawText.substring(0, firstBreak).trim();
                            if (firstLine.startsWith("回复 ") && firstLine.endsWith("：")) {
                                replyLine = firstLine.substring(0, firstLine.length() - 1);
                                rawText = rawText.substring(firstBreak + 1);
                            }
                        }
                        TextView h = new TextView(this);
                        h.setText(who + " · " + when);
                        h.setTextSize(12);
                        h.setTextColor(0xFF6B7785);
                        item.addView(h);

                        if (replyLine != null && !replyLine.isEmpty()) {
                            TextView quote = new TextView(this);
                            quote.setText(replyLine);
                            quote.setTextSize(11);
                            quote.setTextColor(0xFF8A94A0);
                            quote.setPadding(0, dp(3), 0, dp(1));
                            item.addView(quote);
                        }

                        TextView text = new TextView(this);
                        text.setText(rawText);
                        text.setTextSize(14);
                        text.setTextColor(0xFF1B2838);
                        text.setPadding(0, dp(4), 0, dp(4));
                        text.setTextIsSelectable(true);
                        item.addView(text);

                        LinearLayout bar = new LinearLayout(this);
                        bar.setOrientation(LinearLayout.HORIZONTAL);
                        TextView rep = new TextView(this);
                        rep.setText("回复");
                        rep.setTextSize(12);
                        rep.setTextColor(0xFF1B6EF3);
                        rep.setPadding(0, dp(6), dp(18), dp(6));
                        TextView rm = new TextView(this);
                        rm.setText("删除");
                        rm.setTextSize(12);
                        rm.setTextColor(0xFFD9534F);
                        rm.setPadding(0, dp(6), 0, dp(6));
                        bar.addView(rep); bar.addView(rm);
                        item.addView(bar);

                        rep.setOnClickListener(v -> {
                            parent[0] = c.getGidcomment();
                            parentName[0] = authorName;
                            reply.setHint("回复 " + authorName + "...");
                            reply.requestFocus();
                        });
                        rm.setOnClickListener(v -> new AlertDialog.Builder(this)
                            .setTitle("删除评论")
                            .setMessage("删除这条评论？")
                            .setPositiveButton("删除", (dd, ww) -> deleteComment(m, c.getGidcomment(), () -> loadComments(m, box, status, reply, parent, parentName)))
                            .setNegativeButton("取消", null).show());

                        box.addView(item);
                    }
                });
            } catch (Throwable t) {
                final String msg = "评论读取失败：" + t.getClass().getSimpleName() + " " + t.getMessage();
                runOnUiThread(() -> status.setText(msg));
            }
        }).start();
    }

    private long accountId(long steamId64) {
        return steamId64 & 0xFFFFFFFFL;
    }

    private String personaName(long steamId64) {
        Long key = steamId64;
        synchronized (personaNameCache) {
            String cached = personaNameCache.get(key);
            if (cached != null && !cached.isEmpty()) return cached;
        }
        Map<Long, String> one = personaNames(Collections.singletonList(steamId64));
        String name = one.get(steamId64);
        if (name == null || name.isEmpty()) name = "用户 " + accountId(steamId64);
        return name;
    }

    /** Batch-fetch comment author names from Steam. */
    private Map<Long, String> personaNames(Collection<Long> ids) {
        Map<Long, String> names = new HashMap<>();
        Set<Long> missing = new LinkedHashSet<>();
        synchronized (personaNameCache) {
            for (Long id : ids) {
                String cached = personaNameCache.get(id);
                if (cached != null && !cached.isEmpty()) names.put(id, cached);
                else missing.add(id);
            }
        }
        if (missing.isEmpty()) return names;

        // Prefer the signed-in account's own name.
        try {
            if (client != null && client.getSteamID() != null) {
                long ownId = client.getSteamID().convertToUInt64();
                if (missing.contains(ownId)) {
                    SteamFriends friends = client.getHandler(SteamFriends.class);
                    String own = friends == null ? null : friends.getPersonaName();
                    if (own != null && !own.trim().isEmpty()) {
                        names.put(ownId, own.trim());
                        missing.remove(ownId);
                    }
                }
            }
        } catch (Throwable ignored) {}

        if (!missing.isEmpty()) {
            Map<Long, String> fetched = fetchPersonaNamesNative(missing);
            names.putAll(fetched);
            missing.removeAll(fetched.keySet());
        }

        // Fallback: public Steam profile XML.
        for (Long id : missing) {
            String name = fetchProfileName(id);
            if (name != null && !name.isEmpty()) names.put(id, name);
        }

        synchronized (personaNameCache) {
            for (Map.Entry<Long, String> e : names.entrySet()) {
                if (e.getValue() != null && !e.getValue().isEmpty()) {
                    personaNameCache.put(e.getKey(), e.getValue());
                }
            }
        }
        return names;
    }

    private Map<Long, String> fetchPersonaNamesNative(Collection<Long> ids) {
        Map<Long, String> names = new HashMap<>();
        Throwable lastError = null;
        for (int attempt = 0; attempt < 2 && !ids.isEmpty(); attempt++) {
            try {
                SteamUnifiedMessages um = client.getHandler(SteamUnifiedMessages.class);
                if (um == null) return names;
                um.createService(PlayerService.class);
                CPlayer_GetPlayerLinkDetails_Request.Builder q =
                    CPlayer_GetPlayerLinkDetails_Request.newBuilder();
                for (Long id : ids) q.addSteamids(id);
                AsyncJobSingle<ServiceMethodResponse<CPlayer_GetPlayerLinkDetails_Response.Builder>> job =
                    um.sendMessage(CPlayer_GetPlayerLinkDetails_Response.Builder.class,
                        "Player.GetPlayerLinkDetails#1", q.build());
                job.setTimeout(15000L);
                ServiceMethodResponse<CPlayer_GetPlayerLinkDetails_Response.Builder> r = job.runBlock();
                if (r.getResult() != EResult.OK) {
                    lastError = new IOException("Player.GetPlayerLinkDetails: " + r.getResult());
                } else {
                    CPlayer_GetPlayerLinkDetails_Response resp = r.getBody().build();
                    for (CPlayer_GetPlayerLinkDetails_Response.PlayerLinkDetails d : resp.getAccountsList()) {
                        if (!d.hasPublicData()) continue;
                        long id = d.getPublicData().getSteamid();
                        String name = d.getPublicData().getPersonaName();
                        if (name != null && !name.trim().isEmpty()) names.put(id, name.trim());
                    }
                    if (!names.isEmpty()) return names;
                }
            } catch (Throwable t) {
                lastError = t;
            }
            try { Thread.sleep(350L); } catch (InterruptedException ignored) {}
        }
        if (lastError != null) {
            // Caller falls back to 用户+ID.
        }
        return names;
    }

    private String fetchProfileName(long steamId64) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL("https://steamcommunity.com/profiles/" + steamId64 + "/?xml=1");
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(6000);
            conn.setReadTimeout(6000);
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36");
            conn.setRequestProperty("Accept", "application/xml,text/xml,*/*");
            if (conn.getResponseCode() != 200) return "";
            String body;
            try (InputStream in = conn.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[4096]; int n;
                while ((n = in.read(buf)) > 0 && out.size() < 512 * 1024) out.write(buf, 0, n);
                body = out.toString("UTF-8");
            }
            java.util.regex.Matcher m = java.util.regex.Pattern.compile(
                "<steamID>\\s*<!\\[CDATA\\[(.*?)\\]\\]>\\s*</steamID>",
                java.util.regex.Pattern.DOTALL).matcher(body);
            boolean found = m.find();
            if (!found) {
                m = java.util.regex.Pattern.compile("<steamID>\\s*(.*?)\\s*</steamID>",
                    java.util.regex.Pattern.DOTALL).matcher(body);
                found = m.find();
            }
            if (found) {
                String name = m.group(1).trim();
                name = name.replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
                           .replace("&quot;", "\"").replace("&#39;", "'");
                return name;
            }
        } catch (Throwable ignored) {
        } finally {
            if (conn != null) conn.disconnect();
        }
        return "";
    }

    private void postComment(ModItem m, String text, long parentId, String replyTo, TextView status, Done done, Done fail) {
        long owner = m.creator != 0 ? m.creator : client.getSteamID().convertToUInt64();
        status.setText("正在发送评论...");
        new Thread(() -> {
            try {
                SteamUnifiedMessages um = client.getHandler(SteamUnifiedMessages.class);
                um.createService(CommunityService.class);
                CCommunity_PostCommentToThread_Request.Builder q = CCommunity_PostCommentToThread_Request.newBuilder();
                String body = text;
                if (parentId != 0 && replyTo != null && !replyTo.trim().isEmpty()) {
                    body = "回复 " + replyTo.trim() + "：\n" + text;
                }
                q.setSteamid(owner)
                 .setCommentThreadType(Enums.ECommentThreadType.k_ECommentThreadTypePublishedFile_Public)
                 .setGidfeature(m.id).setGidfeature2(0).setText(body)
                 .setSuppressNotifications(false);
                if (parentId != 0) q.setGidparentcomment(parentId);
                AsyncJobSingle<ServiceMethodResponse<CCommunity_PostCommentToThread_Response.Builder>> job =
                    um.sendMessage(CCommunity_PostCommentToThread_Response.Builder.class, "Community.PostCommentToThread#1", q.build());
                job.setTimeout(60000L);
                ServiceMethodResponse<CCommunity_PostCommentToThread_Response.Builder> r = job.runBlock();
                if (r.getResult() == EResult.OK) {
                    runOnUiThread(() -> { status.setText("评论已发送"); done.run(); });
                } else {
                    final String msg = "发送失败：" + r.getResult();
                    runOnUiThread(() -> { status.setText(msg); fail.run(); });
                }
            } catch (Throwable t) {
                final String msg = "发送失败：" + t.getClass().getSimpleName() + " " + t.getMessage();
                runOnUiThread(() -> { status.setText(msg); fail.run(); });
            }
        }).start();
    }

    private void deleteComment(ModItem m, long commentId, Done done) {
        long owner = m.creator != 0 ? m.creator : client.getSteamID().convertToUInt64();
        new Thread(() -> {
            try {
                SteamUnifiedMessages um = client.getHandler(SteamUnifiedMessages.class);
                um.createService(CommunityService.class);
                CCommunity_DeleteCommentFromThread_Request.Builder q = CCommunity_DeleteCommentFromThread_Request.newBuilder();
                q.setSteamid(owner)
                 .setCommentThreadType(Enums.ECommentThreadType.k_ECommentThreadTypePublishedFile_Public)
                 .setGidfeature(m.id).setGidfeature2(0).setGidcomment(commentId);
                AsyncJobSingle<ServiceMethodResponse<CCommunity_DeleteCommentFromThread_Response.Builder>> job =
                    um.sendMessage(CCommunity_DeleteCommentFromThread_Response.Builder.class, "Community.DeleteCommentFromThread#1", q.build());
                job.setTimeout(60000L);
                ServiceMethodResponse<CCommunity_DeleteCommentFromThread_Response.Builder> r = job.runBlock();
                runOnUiThread(done::run);
            } catch (Throwable t) {
                append("删除评论失败：" + t.getClass().getSimpleName());
            }
        }).start();
    }

    private String loginReason(Object result) { return loginReason(result, null); }

    private String loginReason(Object result, Throwable t) {
        String r = result == null ? "" : result.toString();
        if (t != null) {
            if (t instanceof java.net.SocketTimeoutException || t instanceof java.net.ConnectException)
                return "连不上 Steam。请检查网络，或换一个加速器节点。";
            if (t instanceof javax.net.ssl.SSLException)
                return "和 Steam 的安全连接失败。请关闭代理的 HTTPS 拦截，或换节点。";
            if (t instanceof java.io.IOException)
                return "网络读写出错。请检查加速器是否稳定。";
            return "程序处理登录时出错：" + t.getClass().getSimpleName() + "。请把日志发给我。";
        }
        if (r.contains("InvalidPassword")) return "账号或密码错误。请检查：账号填的是 Steam 登录名（不是昵称）；密码没有多打空格；密码框确实填了。连续错太多次也会返回这个，先等 10 分钟再试。";
        if (r.contains("RateLimitExceeded") || r.contains("AccountLoginDeniedThrottle")) return "登录尝试太频繁，Steam 暂时限制。等 10 分钟再试。";
        if (r.contains("AccountLogonDenied")) return "需要邮箱验证码。去邮箱拿验证码，填到验证码框，再点一次登录。";
        if (r.contains("AccountLoginDeniedNeedTwoFactor")) return "需要手机令牌。打开 Steam 手机令牌，填 5 位代码，再点一次登录。";
        if (r.contains("InvalidLoginAuthCode") || r.contains("TwoFactorCodeMismatch")) return "验证码不对或已过期，重新获取后填。";
        if (r.contains("ExpiredLoginAuthCode")) return "验证码已过期，重新获取后填。";
        if (r.contains("LoggedInElsewhere") || r.contains("AlreadyLoggedInElsewhere")) return "账号在别的设备登录了。先在那边退出，或确认没有被顶号。";
        if (r.contains("ServiceUnavailable") || r.contains("TryAnotherCM") || r.contains("Busy")) return "Steam 服务器忙。换加速器节点，或过几分钟再试。";
        if (r.contains("NoConnection") || r.contains("Timeout") || r.contains("ConnectFailed")) return "连接 Steam 超时。检查网络和加速器。";
        if (r.contains("AccountDisabled") || r.contains("Banned") || r.contains("Suspended")) return "这个 Steam 账号被限制登录，去 Steam 客服查账号状态。";
        if (r.contains("AccessDenied")) return "Steam 拒绝访问。可能是加速器 IP 被风控，换节点再试。";
        return "登录失败（" + r + "）。先检查账号密码；还不行把日志发我。";
    }

    private void openDescEditor() {
        Dialog d = new Dialog(this, android.R.style.Theme_Material_Light_NoActionBar);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFF5F6F8);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(16), dp(8), dp(16), dp(8));
        TextView cancel = new TextView(this);
        cancel.setText("取消");
        cancel.setTextSize(15);
        cancel.setTextColor(0xFF7A8490);
        cancel.setPadding(0, dp(8), dp(12), dp(8));
        cancel.setOnClickListener(v -> d.dismiss());
        top.addView(cancel);
        TextView title = new TextView(this);
        title.setText("编辑工坊简介");
        title.setTextSize(16);
        title.setTextColor(0xFF101820);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        top.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        TextView done = new TextView(this);
        done.setText("完成");
        done.setTextSize(15);
        done.setTextColor(0xFF1B6EF3);
        done.setTypeface(null, android.graphics.Typeface.BOLD);
        done.setPadding(dp(12), dp(8), 0, dp(8));
        top.addView(done);
        root.addView(top, new LinearLayout.LayoutParams(-1, dp(54)));

        LinearLayout holder = new LinearLayout(this);
        holder.setOrientation(LinearLayout.VERTICAL);
        holder.setPadding(dp(16), dp(4), dp(16), dp(16));
        EditText editor = new EditText(this);
        editor.setText(desc.getText().toString());
        editor.setSelection(editor.getText().length());
        editor.setGravity(Gravity.TOP | Gravity.START);
        editor.setSingleLine(false);
        editor.setTextSize(15);
        editor.setTextColor(0xFF1B2838);
        editor.setHint("在这里输入工坊简介，可换行");
        editor.setHintTextColor(0xFFADB5BD);
        editor.setPadding(dp(16), dp(14), dp(16), dp(14));
        editor.setLineSpacing(dp(4), 1.3f);
        editor.setBackground(bg(Color.WHITE, 16));
        editor.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        holder.addView(editor, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(holder, new LinearLayout.LayoutParams(-1, 0, 1));

        d.setContentView(root);
        done.setOnClickListener(v -> { desc.setText(editor.getText().toString()); d.dismiss(); });
        d.setOnShowListener(x -> {
            android.view.Window w = d.getWindow();
            if (w != null) {
                w.setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT);
                w.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
                w.setBackgroundDrawable(bg(0xFFF5F6F8, 0));
            }
        });
        d.show();
        android.view.Window w = d.getWindow();
        if (w != null) w.setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT);
        editor.requestFocus();
    }

    private void setUploadEnabled(boolean on) {
        if (uploadBtn == null) return;
        uploadBtn.setEnabled(on);
        uploadBtn.setAlpha(on ? 1f : 0.45f);
    }

    private void startUpload() {
        String gma = gmaFile;
        String icon = iconFile;
        String t = title.getText().toString().trim();
        if (gma.isEmpty() || !new File(gma).isFile()) { append("请先选择模组文件"); return; }
        if (t.isEmpty()) { append("请填写标题"); return; }
        if (icon.isEmpty() || !new File(icon).isFile()) { append("请选择预览图（Steam 工坊需要）"); return; }
        if (!loggedOn) { append("请先登录 Steam"); return; }
        setUploadEnabled(false);
        final int vis = visibility.getSelectedItemPosition();
        final String d = desc.getText().toString();
        append("开始上传...");
        new Thread(() -> {
            try {
                upload(gma, icon, t, d, vis);
            } catch (Throwable e) {
                append("上传失败：" + e);
                e.printStackTrace();
            } finally {
                runOnUiThread(() -> setUploadEnabled(true));
            }
        }).start();
    }

    private String fileExt(String name) {
        if (name == null) return ".bin";
        int i = name.lastIndexOf('.');
        if (i < 0 || i == name.length() - 1) return ".bin";
        String e = name.substring(i).toLowerCase();
        return e.length() > 8 ? ".bin" : e;
    }

    private void upload(String gma, String icon, String title, String desc, int vis) throws Exception {
        File f = new File(gma);
        append("文件大小：" + f.length() + " 字节");
        if (f.length() > 2L * 1024 * 1024 * 1024) throw new Exception("文件超过 2GB");
        String ext = fileExt(f.getName());
        String cloudName = "workshop/" + selectedAppId + "_" + Long.toHexString(System.currentTimeMillis()) + ext;
        String iconName = "workshop/" + selectedAppId + "_" + Long.toHexString(System.currentTimeMillis()) + fileExt(icon);
        byte[] sha = sha1(f);
        if (!pendingBatches().isEmpty()) {
            append("发现上次未完成的上传批次，正在清理...");
            for (Long id : pendingBatches()) completeBatch(id, EResult.Fail);
        }
        long batch = beginBatch(cloudName, iconName);
        try {
            append("上传模组文件到 Steam 云端...");
            uploadCloudFile(f, cloudName, sha, batch);
            append("上传预览图...");
            uploadCloudFile(new File(icon), iconName, sha1(new File(icon)), batch);
            append("发布到创意工坊...");
            long id = publish(cloudName, iconName, title, desc, vis);
            completeBatch(batch, EResult.OK);
            append("成功！创意工坊 ID：" + id);
            append("链接：https://steamcommunity.com/sharedfiles/filedetails/?id=" + id);
        } catch (Throwable t) {
            completeBatch(batch, EResult.Fail);
            throw t;
        }
    }

    private byte[] sha1(File f) throws Exception {
        java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-1");
        try (FileInputStream in = new FileInputStream(f)) {
            byte[] b = new byte[8192]; int n;
            while ((n = in.read(b)) > 0) md.update(b, 0, n);
        }
        return md.digest();
    }

    private void uploadCloudFile(File f, String name, byte[] sha, long batch) throws Exception {
        uploadCloudFile(f, name, sha, batch, selectedAppId);
    }

    private void uploadCloudFile(File f, String name, byte[] sha, long batch, int appid) throws Exception {
        SteamUnifiedMessages um = client.getHandler(SteamUnifiedMessages.class);
        if (um == null) throw new Exception("SteamUnifiedMessages 不可用");
        um.createService(Cloud.class);
        int cell = client.getCellID() == null ? 0 : client.getCellID();
        CCloud_ClientBeginFileUpload_Request.Builder req = CCloud_ClientBeginFileUpload_Request.newBuilder();
        req.setAppid(appid).setFileSize((int)f.length()).setRawFileSize((int)f.length())
           .setFileSha(com.google.protobuf.ByteString.copyFrom(sha))
           .setTimeStamp(System.currentTimeMillis()/1000L).setFilename(name)
           .setPlatformsToSync(0xFFFFFFFF).setCellId(cell).setCanEncrypt(false)
           .setIsSharedFile(false).setUploadBatchId(batch);
        AsyncJobSingle<ServiceMethodResponse<CCloud_ClientBeginFileUpload_Response.Builder>> job =
            um.sendMessage(CCloud_ClientBeginFileUpload_Response.Builder.class, "Cloud.ClientBeginFileUpload#1", req.build());
        job.setTimeout(60000L);
        ServiceMethodResponse<CCloud_ClientBeginFileUpload_Response.Builder> r = job.runBlock();
        if (r.getResult() != EResult.OK) throw new Exception("BeginFileUpload: " + uploadReason(r.getResult()));
        CCloud_ClientBeginFileUpload_Response resp = r.getBody().build();
        java.util.List<ClientCloudFileUploadBlockDetails> blocks = resp.getBlockRequestsList();
        for (ClientCloudFileUploadBlockDetails b : blocks) {
            putBlock(f, b);
            append("块 " + b.getBlockOffset() + "/" + b.getBlockLength() + " 完成");
        }
        CCloud_ClientCommitFileUpload_Request.Builder c = CCloud_ClientCommitFileUpload_Request.newBuilder()
            .setTransferSucceeded(true).setAppid(appid).setFileSha(com.google.protobuf.ByteString.copyFrom(sha)).setFilename(name);
        AsyncJobSingle<ServiceMethodResponse<CCloud_ClientCommitFileUpload_Response.Builder>> cjob =
            um.sendMessage(CCloud_ClientCommitFileUpload_Response.Builder.class, "Cloud.ClientCommitFileUpload#1", c.build());
        cjob.setTimeout(60000L);
        ServiceMethodResponse<CCloud_ClientCommitFileUpload_Response.Builder> cr = cjob.runBlock();
        if (cr.getResult() != EResult.OK || !cr.getBody().getFileCommitted())
            throw new Exception("CommitFileUpload: " + cr.getResult() + " committed=" + cr.getBody().getFileCommitted());
    }

    private long beginBatch(String name, String iconName) {
        return beginBatch(name, iconName, selectedAppId);
    }

    private long beginBatch(String name, String iconName, int appid) {
        try {
            SteamUnifiedMessages um = client.getHandler(SteamUnifiedMessages.class);
            um.createService(Cloud.class);
            CCloud_BeginAppUploadBatch_Request.Builder q = CCloud_BeginAppUploadBatch_Request.newBuilder();
            q.setAppid(appid).setMachineName("Android").addFilesToUpload(name).setClientId(authClientID).setAppBuildId(0);
            if (iconName != null && !iconName.isEmpty()) q.addFilesToUpload(iconName);
            AsyncJobSingle<ServiceMethodResponse<CCloud_BeginAppUploadBatch_Response.Builder>> job =
                um.sendMessage(CCloud_BeginAppUploadBatch_Response.Builder.class, "Cloud.BeginAppUploadBatch#1", q.build());
            job.setTimeout(60000L);
            ServiceMethodResponse<CCloud_BeginAppUploadBatch_Response.Builder> r = job.runBlock();
            if (r.getResult() == EResult.OK && r.getBody().getBatchId() != 0) {
                append("上传批次：" + r.getBody().getBatchId());
                rememberBatch(r.getBody().getBatchId());
                return r.getBody().getBatchId();
            } else {
                append("批次创建失败：" + uploadReason(r.getResult()));
            }
        } catch (Throwable t) { append("批次创建跳过：" + t); }
        return 0;
    }

    private void completeBatch(long batch, EResult result) {
        completeBatch(batch, result, selectedAppId);
    }

    private void completeBatch(long batch, EResult result, int appid) {
        if (batch == 0) return;
        try {
            SteamUnifiedMessages um = client.getHandler(SteamUnifiedMessages.class);
            um.createService(Cloud.class);
            CCloud_CompleteAppUploadBatch_Request.Builder q = CCloud_CompleteAppUploadBatch_Request.newBuilder();
            q.setAppid(appid).setBatchId(batch).setBatchEresult(result.code());
            AsyncJobSingle<ServiceMethodResponse<CCloud_CompleteAppUploadBatch_Response.Builder>> job =
                um.sendMessage(CCloud_CompleteAppUploadBatch_Response.Builder.class, "Cloud.CompleteAppUploadBatchBlocking#1", q.build());
            job.setTimeout(60000L);
            ServiceMethodResponse<CCloud_CompleteAppUploadBatch_Response.Builder> r = job.runBlock();
            append("批次 " + batch + " 结束：" + r.getResult());
            forgetBatch(batch);
        } catch (Throwable t) {
            append("批次 " + batch + " 结束失败：" + t.getClass().getSimpleName());
        }
    }

    private void rememberBatch(long id) {
        if (prefs == null) return;
        String s = prefs.getString("pending_batches", "");
        prefs.edit().putString("pending_batches", s.isEmpty() ? String.valueOf(id) : s + "," + id).apply();
    }

    private void forgetBatch(long id) {
        if (prefs == null) return;
        String s = prefs.getString("pending_batches", "");
        String[] a = s.split(",");
        StringBuilder b = new StringBuilder();
        for (String x : a) if (!x.equals(String.valueOf(id)) && !x.isEmpty()) b.append(b.length()==0?"":",").append(x);
        prefs.edit().putString("pending_batches", b.toString()).apply();
    }

    private List<Long> pendingBatches() {
        List<Long> out = new ArrayList<>();
        if (prefs == null) return out;
        String s = prefs.getString("pending_batches", "");
        for (String x : s.split(",")) try { if (!x.isEmpty()) out.add(Long.parseLong(x)); } catch (Exception ignored) {}
        return out;
    }

    private void clearPendingBatches() {
        if (!loggedOn) { append("请先登录 Steam。"); return; }
        new Thread(() -> {
            List<Long> ids = pendingBatches();
            if (ids.isEmpty()) { append("没有本 App 记录的未完成批次。Steam 服务端旧队列需要等约 10 分钟自动过期。"); return; }
            append("正在清理 " + ids.size() + " 个未完成批次...");
            for (Long id : ids) completeBatch(id, EResult.Fail);
            append("清理完成。若仍提示 TooManyPending，等 10 分钟再试。");
        }).start();
    }

    private String uploadReason(EResult r) {
        String s = String.valueOf(r);
        if (s.contains("TooManyPending")) return "Steam 后台还有未完成的上传任务（TooManyPending）。先点“清空上传队列”，再等 10 分钟；不要连续点上传。";
        if (s.contains("AccessDenied")) return "Steam 拒绝上传（AccessDenied）。确认账号已拥有该游戏、该游戏支持创意工坊，且加速器节点没被风控。";
        if (s.contains("LimitExceeded")) return "Steam 云空间或上传次数超限。";
        if (s.contains("NotLoggedOn")) return "登录状态已失效，重新登录。";
        if (s.contains("Timeout")) return "Steam 云服务超时，换节点重试。";
        return "Steam 返回错误：" + s;
    }

    private void putBlock(File f, ClientCloudFileUploadBlockDetails b) throws Exception {
        String scheme = b.getUseHttps() ? "https" : "http";
        String host = b.getUrlHost();
        String path = b.getUrlPath();
        String url = scheme + "://" + host + (path.startsWith("/") ? path : "/" + path);
        int m = b.getHttpMethod();
        String primary = m == 2 ? "PUT" : (m == 3 ? "POST" : (m == 1 ? "GET" : "PUT"));
        byte[] explicit = b.getExplicitBodyData().toByteArray();
        byte[] body;
        if (explicit.length > 0) body = explicit;
        else {
            long off = b.getBlockOffset(); int len = b.getBlockLength();
            body = new byte[len];
            try (java.io.RandomAccessFile raf = new java.io.RandomAccessFile(f, "r")) {
                raf.seek(off); raf.readFully(body);
            }
        }
        append("块请求: http_method=" + m + ", 主方法=" + primary + ", 长度=" + body.length);
        String err = doPut(url, primary, body, b);
        if (err != null && err.startsWith("403")) {
            append("403 详情: " + err);
            String alt = primary.equals("PUT") ? "POST" : "PUT";
            append("尝试改用 " + alt + " 重传...");
            String err2 = doPut(url, alt, body, b);
            if (err2 == null) {
                append("改用 " + alt + " 成功");
                return;
            }
            append(alt + " 也失败: " + err2);
            throw new Exception(err);
        }
        if (err != null) throw new Exception(err);
    }

    private String doPut(String url, String method, byte[] body, ClientCloudFileUploadBlockDetails b) {
        java.net.HttpURLConnection conn = null;
        try {
            conn = (java.net.HttpURLConnection)new java.net.URL(url).openConnection();
            conn.setRequestMethod(method);
            conn.setConnectTimeout(30000);
            conn.setReadTimeout(90000);
            conn.setDoOutput(true);
            conn.setFixedLengthStreamingMode(body.length);
            boolean hasType = false;
            for (ClientCloudFileUploadBlockDetails.HTTPHeaders h : b.getRequestHeadersList()) {
                conn.setRequestProperty(h.getName(), h.getValue());
                if (h.getName() != null && h.getName().equalsIgnoreCase("Content-Type")) hasType = true;
            }
            if (!hasType) conn.setRequestProperty("Content-Type", "application/octet-stream");
            try (OutputStream out = conn.getOutputStream()) { out.write(body); }
            int code = conn.getResponseCode();
            if (code >= 200 && code < 300) return null;
            java.io.InputStream es = conn.getErrorStream();
            String txt = "";
            if (es != null) {
                java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[4096]; int n;
                while ((n = es.read(buf)) > 0 && bo.size() < 8192) bo.write(buf, 0, n);
                es.close();
                txt = bo.toString("UTF-8");
            }
            if (txt.length() > 800) txt = txt.substring(0, 800);
            return "HTTP " + code + " method=" + method + " body=" + txt;
        } catch (Throwable t) {
            return "网络错误 method=" + method + " " + t.getClass().getSimpleName() + ": " + t.getMessage();
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private long publish(String cloud, String icon, String title, String desc, int vis) throws Exception {
        SteamUnifiedMessages um = client.getHandler(SteamUnifiedMessages.class);
        um.createService(PublishedFileService.class);
        CPublishedFile_Publish_Request.Builder p = CPublishedFile_Publish_Request.newBuilder();
        p.setAppid(selectedAppId).setConsumerAppid(selectedAppId).setCloudfilename(cloud).setPreviewCloudfilename(icon)
         .setTitle(title).setFileDescription(desc).setFileType(0).setVisibility(vis).setLanguage(0);
        AsyncJobSingle<ServiceMethodResponse<CPublishedFile_Publish_Response.Builder>> pjob =
            um.sendMessage(CPublishedFile_Publish_Response.Builder.class, "PublishedFile.Publish#1", p.build());
        pjob.setTimeout(60000L);
        ServiceMethodResponse<CPublishedFile_Publish_Response.Builder> r = pjob.runBlock();
        if (r.getResult() != EResult.OK) throw new Exception("Publish: " + r.getResult());
        long id = r.getBody().getPublishedfileid();
        if (id == 0) throw new Exception("Publish 返回 id=0");
        return id;
    }

    public static class PublishedFileService extends UnifiedService {
        public PublishedFileService(SteamUnifiedMessages um) { super(um); }
        @Override public String getServiceName() { return "PublishedFile"; }
        @Override public void handleResponseMsg(String method, PacketClientMsgProtobuf packet) {
            if ("Publish".equals(method)) postResponseMsg(CPublishedFile_Publish_Response.class, packet);
            else if ("GetUserFiles".equals(method)) postResponseMsg(CPublishedFile_GetUserFiles_Response.class, packet);
            else if ("Update".equals(method)) postResponseMsg(CPublishedFile_Update_Response.class, packet);
            else if ("Delete".equals(method)) postResponseMsg(CPublishedFile_Delete_Response.class, packet);
        }
        @Override public void handleNotificationMsg(String method, PacketClientMsgProtobuf packet) { }
    }

    public static class CommunityService extends UnifiedService {
        public CommunityService(SteamUnifiedMessages um) { super(um); }
        @Override public String getServiceName() { return "Community"; }
        @Override public void handleResponseMsg(String method, PacketClientMsgProtobuf packet) {
            if ("GetCommentThread".equals(method)) postResponseMsg(CCommunity_GetCommentThread_Response.class, packet);
            else if ("PostCommentToThread".equals(method)) postResponseMsg(CCommunity_PostCommentToThread_Response.class, packet);
            else if ("DeleteCommentFromThread".equals(method)) postResponseMsg(CCommunity_DeleteCommentFromThread_Response.class, packet);
        }
        @Override public void handleNotificationMsg(String method, PacketClientMsgProtobuf packet) { }
    }

    public static class PlayerService extends UnifiedService {
        public PlayerService(SteamUnifiedMessages um) { super(um); }
        @Override public String getServiceName() { return "Player"; }
        @Override public void handleResponseMsg(String method, PacketClientMsgProtobuf packet) {
            if ("GetPlayerLinkDetails".equals(method)) {
                postResponseMsg(CPlayer_GetPlayerLinkDetails_Response.class, packet);
            }
        }
        @Override public void handleNotificationMsg(String method, PacketClientMsgProtobuf packet) { }
    }

    static class FixedServers implements IServerListProvider {
        private final List<ServerRecord> list = new ArrayList<>();
        FixedServers() {
            String[] hosts = {
                "ext1-sea1.steamserver.net:27017",
                "ext2-sea1.steamserver.net:27017",
                "ext1-hkg1.steamserver.net:27017",
                "ext1-tyo1.steamserver.net:27017",
                "ext1-lax1.steamserver.net:27017",
                "ext2-lax1.steamserver.net:27017"
            };
            for (String h : hosts) {
                ServerRecord r = ServerRecord.tryCreateSocketServer(h);
                if (r != null) list.add(r);
            }
        }
        public Instant getLastServerListRefresh() { return Instant.now(); }
        public List<ServerRecord> fetchServerList() { return list; }
        public void updateServerList(List<ServerRecord> endpoints) { }
    }

}
