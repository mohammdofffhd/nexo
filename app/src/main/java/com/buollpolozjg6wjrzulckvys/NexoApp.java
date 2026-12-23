package com.buollpolozjg6wjrzulckvys;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.media.MediaRecorder;
import android.media.MediaPlayer;
import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.ByteArrayOutputStream;
import android.util.Base64;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class NexoApp {

    public static final String DB_URL = "https://nexo-3ee16-default-rtdb.asia-southeast1.firebasedatabase.app/";
    private static final String AUTH_API_KEY = "AIzaSyD-Dh_yysm9kbxhyx5fJ3KE-e95Tt8F478";
    public static final String OWNER_PHONE = "+972567370955";
    public static final String[] SUPPORT = {
            "+218921386573", "+972567370955", "+967713418438", "+963940509392"
    };

    // ألوان واتساب الداكن
    private static final int COLOR_BG = 0xFF090711;
    private static final int COLOR_BAR = 0xFF171326;
    private static final int COLOR_GREEN = 0xFF9B4DFF;
    private static final int COLOR_PURPLE_DARK = 0xFF5420A8;
    private static final int COLOR_PURPLE_LIGHT = 0xFFC18AFF;
    private static final int COLOR_TEXT = 0xFFE9EDEF;
    private static final int COLOR_SUB = 0xFF8696A0;

    private Activity act;
    private SharedPreferences prefs;
    private Handler ui = new Handler(Looper.getMainLooper());
    private String currentPhone = "";
    private String currentName = "";
    private String currentStatus = "متاح";
    private String currentBio = "";
    private String currentAvatarBase64 = "";
    private String currentWhatsapp = "";
    private String currentTelegram = "";
    private String appName = "Nexo";
    private String pendingMediaChatId = null;
    private String pendingStatusType = null;
    private MediaRecorder voiceRecorder;
    private File voiceFile;
    private boolean recordingVoice = false;
    private static final int PICK_PROFILE_IMAGE = 7101;
    private static final int PICK_LISTING_IMAGE = 7301;
    private String pendingListingImageBase64 = "";
    private String pendingProfileImageBase64 = "";
    private String activeVoiceChat = null;

    public NexoApp(Activity activity) {
        this.act = activity;
        this.prefs = activity.getSharedPreferences("nexo_prefs", Context.MODE_PRIVATE);
    }

    public void build() {
        currentPhone = prefs.getString("username", "");
        appName = prefs.getString("appName", "Nexo");
        if (currentPhone.isEmpty() || prefs.getString("idToken", "").isEmpty()) {
            showLoginScreen();
        } else {
            loadProfileThenMain(currentPhone);
        }
    }


    // التحقق من وجود إصدار أحدث منشور على GitHub
    private void checkForUpdates() {
        new Thread(new Runnable() {
            @Override public void run() {
                HttpURLConnection connection = null;
                try {
                    URL url = new URL("https://api.github.com/repos/mohammdofffhd/nexo/releases?per_page=1");
                    connection = (HttpURLConnection) url.openConnection();
                    connection.setRequestMethod("GET");
                    connection.setConnectTimeout(10000);
                    connection.setReadTimeout(10000);
                    connection.setRequestProperty("Accept", "application/vnd.github+json");
                    connection.setRequestProperty("User-Agent", "Nexo-Android-App");
                    BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), "UTF-8"));
                    StringBuilder body = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) body.append(line);
                    reader.close();
                    org.json.JSONArray releases = new org.json.JSONArray(body.toString());
                    if (releases.length() == 0) return;
                    JSONObject release = releases.getJSONObject(0);
                    String tag = release.optString("tag_name", "");
                    String releaseUrl = release.optString("html_url", "");
                    String digits = tag.replaceAll("[^0-9]", "");
                    if (digits.isEmpty() || releaseUrl.isEmpty()) return;
                    long latestVersion = Long.parseLong(digits);
                    long installedVersion = 1;
                    try {
                        installedVersion = act.getPackageManager().getPackageInfo(act.getPackageName(), 0).versionCode;
                    } catch (Exception ignored) { }
                    if (latestVersion > installedVersion) {
                        final String targetUrl = releaseUrl;
                        final String releaseName = release.optString("name", tag);
                        act.runOnUiThread(new Runnable() {
                            @Override public void run() {
                                if (act.isFinishing()) return;
                                new AlertDialog.Builder(act)
                                    .setTitle("تحديث جديد من Nexo")
                                    .setMessage("يتوفر إصدار أحدث: " + releaseName + "\nافتح صفحة التحديث لتنزيل النسخة الجديدة.")
                                    .setNegativeButton("لاحقاً", null)
                                    .setPositiveButton("عرض التحديث", new DialogInterface.OnClickListener() {
                                        @Override public void onClick(DialogInterface dialog, int which) {
                                            try {
                                                act.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)));
                                            } catch (Exception e) {
                                                Toast.makeText(act, "تعذر فتح صفحة التحديث", Toast.LENGTH_SHORT).show();
                                            }
                                        }
                                    }).show();
                            }
                        });
                    }
                } catch (Exception ignored) {
                    // فشل الاتصال لا يمنع تشغيل التطبيق
                } finally {
                    if (connection != null) connection.disconnect();
                }
            }
        }).start();
    }

    private void routeIncomingLink() {
        Uri data=act.getIntent()==null?null:act.getIntent().getData();
        if(data==null || !"nexo".equals(data.getScheme())) return;
        String host=data.getHost();
        String path=data.getLastPathSegment();
        if("store".equals(host) && path!=null) showStorefront(path);
        else if("group".equals(host) && path!=null) joinGroupById(path);
    }

    private void joinGroupById(final String groupId) {
        dbGet("chats/"+groupId,new Callback(){@Override public void done(String raw){
            try { if(raw==null||"null".equals(raw)){Toast.makeText(act,"رابط المجموعة غير صالح",Toast.LENGTH_SHORT).show();return;}
                final JSONObject group=new JSONObject(raw);
                if(!"group".equals(group.optString("type"))){Toast.makeText(act,"هذا الرابط ليس لمجموعة",Toast.LENGTH_SHORT).show();return;}
                dbPut("members/"+groupId+"/"+enc(currentPhone),"true",new Callback(){@Override public void done(String r){if(r==null||r.contains("error"))Toast.makeText(act,"تعذر الانضمام للمجموعة",Toast.LENGTH_SHORT).show();else showChatRoom(groupId,group.optString("title","مجموعة"));}});
            } catch(Exception e){Toast.makeText(act,"تعذر فتح رابط المجموعة",Toast.LENGTH_SHORT).show();}
        }});
    }

    private GradientDrawable roundBg(int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radius);
        return g;
    }

    private void loadProfileThenMain(final String phone) {
        dbGet("users/" + enc(phone), new Callback() {
            @Override public void done(String res) {
                try {
                    if (res != null && !res.equals("null") && !res.isEmpty()) {
                        JSONObject u = new JSONObject(res);
                        if (u.optBoolean("banned", false)) {
                            Toast.makeText(act, "تم حظرك من الإدارة", Toast.LENGTH_LONG).show();
                            prefs.edit().remove("phone").apply();
                            showLoginScreen();
                            return;
                        }
                        currentName = u.optString("name", phone);
                        currentStatus = u.optString("status", "متاح");
                        currentBio = u.optString("bio", currentStatus);
                        currentAvatarBase64 = u.optString("avatarBase64", "");
                        currentWhatsapp = u.optString("whatsapp", "");
                        currentTelegram = u.optString("telegram", "");
                    } else {
                        currentName = phone;
                        currentStatus = "متاح";
                        currentBio = "";
                        currentAvatarBase64 = "";
                        currentWhatsapp = "";
                        currentTelegram = "";
                    }
                } catch (Exception e) {
                    currentName = phone;
                }
                showWhatsAppHome();
                routeIncomingLink();
                checkForUpdates();
            }
        });
    }

    // ================= تسجيل الدخول باسم المستخدم =================
    private void showLoginScreen() {
        final LinearLayout root = new LinearLayout(act);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(28, 34, 28, 28);
        root.setBackgroundColor(COLOR_BG);

        TextView brand = new TextView(act);
        brand.setText("NEXO");
        brand.setTextColor(COLOR_GREEN);
        brand.setTextSize(34);
        brand.setLetterSpacing(0.12f);
        brand.setTypeface(null, Typeface.BOLD);
        brand.setGravity(Gravity.CENTER);
        root.addView(brand, new LinearLayout.LayoutParams(-1, -2));

        TextView welcome = new TextView(act);
        welcome.setText("مرحباً بعودتك");
        welcome.setTextColor(COLOR_TEXT);
        welcome.setTextSize(23);
        welcome.setTypeface(null, Typeface.BOLD);
        welcome.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams welcomeLp = new LinearLayout.LayoutParams(-1, -2);
        welcomeLp.topMargin = 34;
        root.addView(welcome, welcomeLp);

        TextView sub = new TextView(act);
        sub.setText("سجّل الدخول لمتابعة محادثاتك وأصدقائك");
        sub.setTextColor(COLOR_SUB);
        sub.setTextSize(14);
        sub.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(-1, -2);
        subLp.topMargin = 8;
        subLp.bottomMargin = 28;
        root.addView(sub, subLp);

        LinearLayout fields = new LinearLayout(act);
        fields.setOrientation(LinearLayout.VERTICAL);
        fields.setPadding(18, 20, 18, 20);
        fields.setBackground(roundBg(COLOR_BAR, 22));
        final EditText username = new EditText(act);
        username.setHint("اسم المستخدم");
        username.setSingleLine(true);
        username.setTextColor(COLOR_TEXT);
        username.setHintTextColor(COLOR_SUB);
        username.setPadding(18, 14, 18, 14);
        username.setBackground(roundBg(0xFF263640, 14));
        fields.addView(username);

        final EditText password = new EditText(act);
        password.setHint("كلمة المرور");
        password.setSingleLine(true);
        password.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        password.setTextColor(COLOR_TEXT);
        password.setHintTextColor(COLOR_SUB);
        password.setPadding(18, 14, 18, 14);
        password.setBackground(roundBg(0xFF263640, 14));
        LinearLayout.LayoutParams passwordLp = new LinearLayout.LayoutParams(-1, -2);
        passwordLp.topMargin = 14;
        fields.addView(password, passwordLp);
        root.addView(fields, new LinearLayout.LayoutParams(-1, -2));

        Button login = new Button(act);
        login.setText("تسجيل الدخول");
        login.setTextColor(Color.WHITE);
        login.setAllCaps(false);
        login.setTextSize(16);
        login.setBackground(roundBg(COLOR_GREEN, 16));
        LinearLayout.LayoutParams loginLp = new LinearLayout.LayoutParams(-1, -2);
        loginLp.topMargin = 22;
        root.addView(login, loginLp);

        final Button register = new Button(act);
        register.setText("إنشاء حساب جديد");
        register.setTextColor(COLOR_GREEN);
        register.setAllCaps(false);
        register.setBackground(roundBg(COLOR_BG, 16));
        root.addView(register, new LinearLayout.LayoutParams(-1, -2));

        final TextView status = new TextView(act);
        status.setTextColor(0xFFFF8A80);
        status.setTextSize(13);
        status.setGravity(Gravity.CENTER);
        status.setPadding(8, 14, 8, 8);
        root.addView(status);

        View.OnClickListener action = new View.OnClickListener() {
            @Override public void onClick(View v) {
                final String u = username.getText().toString().trim().toLowerCase(java.util.Locale.US);
                final String p = password.getText().toString();
                if (!u.matches("[a-z0-9_]{3,24}") || p.length() < 8) {
                    status.setText("اسم المستخدم 3-24 حرفًا إنجليزيًا/رقمًا أو _، وكلمة المرور 8 أحرف على الأقل.");
                    return;
                }
                final boolean create = v == register;
                status.setText(create ? "جارٍ إنشاء الحساب..." : "جارٍ تسجيل الدخول...");
                new Thread(new Runnable() {
                    @Override public void run() {
                        String result = authRequest(create ? "accounts:signUp" : "accounts:signInWithPassword",
                                "{\"email\":\"" + u + "@accounts.nexo.invalid\",\"password\":\"" + jsonEscape(p) + "\",\"returnSecureToken\":true}");
                        final String response = result;
                        ui.post(new Runnable() { @Override public void run() {
                            try {
                                JSONObject auth = new JSONObject(response == null ? "{}" : response);
                                if (auth.has("error")) {
                                    String msg = auth.getJSONObject("error").optString("message", "AUTH_FAILED");
                                    status.setText(authMessage(msg)); return;
                                }
                                final String token = auth.getString("idToken");
                                final String uid = auth.getString("localId");
                                final String device = prefs.getString("deviceId", java.util.UUID.randomUUID().toString());
                                prefs.edit().putString("deviceId", device).apply();
                                currentPhone = u;
                                prefs.edit().putString("username", u).putString("uid", uid)
                                        .putString("idToken", token).putString("refreshToken", auth.optString("refreshToken")).apply();
                                dbGet("users/" + enc(u), new Callback() {
                                    @Override public void done(String old) {
                                        try {
                                            JSONObject profile = old == null || old.equals("null") ? new JSONObject() : new JSONObject(old);
                                            // لا نفرض قفل جهاز واحد؛ تسجيل الدخول يعتمد على اسم المستخدم وكلمة المرور.
                                            profile.put("uid", uid); profile.put("deviceId", device);
                                            profile.put("username", u);
                                            if (!profile.has("name")) profile.put("name", u);
                                            if (!profile.has("status")) profile.put("status", "متاح");
                                            if (!profile.has("createdAt")) profile.put("createdAt", System.currentTimeMillis());
                                            if (!profile.has("banned")) profile.put("banned", false);
                                            dbPut("users/" + enc(u), profile.toString(), new Callback() {
                                                @Override public void done(String saved) {
                                                    currentName = u; currentStatus = "متاح";
                                                    loadProfileThenMain(u);
                                                }
                                            });
                                        } catch (Exception e) { clearSession(); status.setText("تعذر قراءة ملف الحساب."); }
                                    }
                                });
                            } catch (Exception e) { status.setText("تعذر الاتصال بخدمة تسجيل الدخول."); }
                        }});
                    }
                }).start();
            }
        };
        login.setOnClickListener(action); register.setOnClickListener(action);
        ScrollView sv = new ScrollView(act); sv.setBackgroundColor(COLOR_BG); sv.addView(root); act.setContentView(sv);
    }

    private void clearSession() {
        prefs.edit().remove("username").remove("uid").remove("idToken").remove("refreshToken").apply();
        currentPhone = "";
    }

    private String jsonEscape(String value) {
        try { return JSONObject.quote(value).substring(1, JSONObject.quote(value).length() - 1); }
        catch (Exception e) { return value.replace("\\", "\\\\").replace("\"", "\\\""); }
    }

    private String authMessage(String code) {
        if (code.contains("EMAIL_EXISTS")) return "اسم المستخدم مستخدم بالفعل.";
        if (code.contains("INVALID_PASSWORD") || code.contains("INVALID_LOGIN_CREDENTIALS")) return "اسم المستخدم أو كلمة المرور غير صحيحة.";
        if (code.contains("WEAK_PASSWORD")) return "كلمة المرور ضعيفة.";
        if (code.contains("TOO_MANY_ATTEMPTS")) return "محاولات كثيرة، حاول لاحقًا.";
        return "فشل تسجيل الدخول: " + code;
    }

    private String authRequest(String endpoint, String body) {
        HttpURLConnection c = null;
        try {
            URL url = new URL("https://identitytoolkit.googleapis.com/v1/" + endpoint + "?key=" + AUTH_API_KEY);
            c = (HttpURLConnection) url.openConnection();
            c.setRequestMethod("POST"); c.setConnectTimeout(20000); c.setReadTimeout(20000);
            c.setDoOutput(true); c.setRequestProperty("Content-Type", "application/json");
            OutputStream os = c.getOutputStream(); os.write(body.getBytes("UTF-8")); os.close();
            java.io.InputStream in = c.getResponseCode() < 400 ? c.getInputStream() : c.getErrorStream();
            BufferedReader br = new BufferedReader(new InputStreamReader(in));
            StringBuilder out = new StringBuilder(); String line;
            while ((line = br.readLine()) != null) out.append(line);
            br.close(); return out.toString();
        } catch (Exception e) { return null; }
        finally { if (c != null) c.disconnect(); }
    }

    // ================= الواجهة الرئيسية مثل واتساب =================
    // واجهة Nexo الرئيسية: شريط واحد، محتوى واضح، وتنقل سفلي ثابت.
    private void showWhatsAppHome() {
        final LinearLayout root = new LinearLayout(act);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(COLOR_BG);
        LinearLayout top = new LinearLayout(act);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(18), dp(12), dp(18), dp(12));
        top.setBackgroundColor(COLOR_BAR);
        TextView brand = new TextView(act);
        brand.setText("NEXO");
        brand.setTextColor(COLOR_PURPLE_LIGHT);
        brand.setTextSize(24);
        brand.setTypeface(null, Typeface.BOLD);
        top.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        TextView profile = new TextView(act);
        profile.setText("ملفي");
        profile.setTextColor(COLOR_TEXT);
        profile.setTextSize(15);
        profile.setPadding(dp(12), dp(10), dp(8), dp(10));
        profile.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){showProfileScreen();}});
        top.addView(profile);
        root.addView(top);

        LinearLayout intro = new LinearLayout(act);
        intro.setOrientation(LinearLayout.VERTICAL);
        intro.setPadding(dp(18), dp(14), dp(18), dp(8));
        TextView heading = pageText("اكتشف ما يُعرض للبيع");
        heading.setTextSize(21); heading.setTypeface(null, Typeface.BOLD);
        intro.addView(heading);
        TextView hint = pageText("تصفّح الإعلانات وتواصل مع البائع مباشرة.");
        hint.setTextColor(COLOR_SUB); intro.addView(hint);
        Button create = pageButton("＋ أضف إعلانك");
        create.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){showStoreListingEditor(null,null);}});
        intro.addView(create);
        root.addView(intro);

        ScrollView scroll = new ScrollView(act);
        final LinearLayout feed = new LinearLayout(act);
        feed.setOrientation(LinearLayout.VERTICAL);
        feed.setPadding(dp(14), dp(4), dp(14), dp(12));
        scroll.addView(feed);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        loadMarketplaceFeed(feed);

        LinearLayout nav = new LinearLayout(act);
        nav.setGravity(Gravity.CENTER);
        nav.setBackgroundColor(COLOR_BAR);
        String[] labels={"الرئيسية","＋ إعلان","ملفي"};
        for(int i=0;i<labels.length;i++){
            final int index=i;
            TextView item=new TextView(act);item.setText(labels[i]);item.setTextSize(14);
            item.setGravity(Gravity.CENTER);item.setTextColor(i==0?COLOR_PURPLE_LIGHT:COLOR_SUB);
            item.setPadding(dp(8),dp(14),dp(8),dp(14));
            nav.addView(item,new LinearLayout.LayoutParams(0,-2,1));
            item.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){
                if(index==0)showWhatsAppHome();else if(index==1)showStoreListingEditor(null,null);else showProfileScreen();
            }});
        }
        root.addView(nav);
        act.setContentView(root);
    }

    private boolean isMarketplaceOwner() {
        return "__a".equalsIgnoreCase(currentPhone);
    }

    private void loadMarketplaceFeed(final LinearLayout feed) {
        dbGet("storeListings",new Callback(){@Override public void done(String raw){
            feed.removeAllViews();
            try {
                if(raw!=null && !"null".equals(raw) && !isDbError(raw)){
                    JSONObject all=new JSONObject(raw);
                    final ArrayList<JSONObject> posts=new ArrayList<>();
                    Iterator<String> it=all.keys();
                    while(it.hasNext()){String listingKey=it.next();JSONObject item=all.optJSONObject(listingKey);if(item!=null){item.put("_listingKey",listingKey);posts.add(item);}}
                    java.util.Collections.sort(posts,new java.util.Comparator<JSONObject>(){@Override public int compare(JSONObject a,JSONObject b){return Long.compare(b.optLong("createdAt"),a.optLong("createdAt"));}});
                    for(final JSONObject post:posts){
                        LinearLayout card=new LinearLayout(act);card.setOrientation(LinearLayout.VERTICAL);
                        card.setPadding(dp(16),dp(12),dp(16),dp(12));card.setBackground(roundBg(COLOR_BAR,20));
                        TextView who=pageText(post.optString("sellerName",post.optString("seller","مستخدم"))+"  ·  @"+post.optString("seller",""));
                        who.setTextColor(COLOR_PURPLE_LIGHT);who.setTextSize(13);
                        TextView title=pageText(post.optString("title","إعلان"));title.setTextSize(19);title.setTypeface(null,Typeface.BOLD);
                        TextView price=pageText(post.optString("price","السعر عند التواصل"));price.setTextColor(0xFF75D6A3);price.setTextSize(16);
                        TextView desc=pageText(post.optString("description",""));desc.setTextSize(15);
                        card.addView(who);card.addView(title);card.addView(price);
                        String imageData=post.optString("imageBase64","");
                        if(!imageData.isEmpty()){
                            try{byte[] bytes=Base64.decode(imageData,Base64.DEFAULT);Bitmap bitmap=BitmapFactory.decodeByteArray(bytes,0,bytes.length);
                                if(bitmap!=null){ImageView photoView=new ImageView(act);photoView.setImageBitmap(bitmap);photoView.setScaleType(ImageView.ScaleType.CENTER_CROP);
                                    LinearLayout.LayoutParams photoLp=new LinearLayout.LayoutParams(-1,dp(210));photoLp.bottomMargin=dp(8);card.addView(photoView,photoLp);}
                            }catch(Exception ignored){}
                        }
                        card.addView(desc);
                        Button contact=pageButton("تواصل مع البائع");
                        final String wa=post.optString("whatsapp",""),tg=post.optString("telegram","");
                        contact.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){showStoreProductContact(post.optString("seller"),post.optString("title","الإعلان"),wa,tg);}});
                        card.addView(contact);
                        final String listingKey=post.optString("_listingKey","");
                        if(currentPhone.equalsIgnoreCase(post.optString("seller",""))){
                            Button edit=pageButton("✎ تعديل إعلاني");
                            edit.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){showStoreListingEditor(listingKey,post);}});
                            card.addView(edit);
                        }
                        if(isMarketplaceOwner()){
                            Button remove=pageButton("حذف الإعلان");
                            remove.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){
                                new AlertDialog.Builder(act).setTitle("حذف الإعلان").setMessage("هل تريد حذف هذا الإعلان نهائيًا؟")
                                    .setNegativeButton("إلغاء",null).setPositiveButton("حذف",new DialogInterface.OnClickListener(){@Override public void onClick(DialogInterface d,int w){
                                        dbDelete("storeListings/"+listingKey,new Callback(){@Override public void done(String result){
                                            if(isDbError(result))Toast.makeText(act,"تعذر حذف الإعلان: "+result,Toast.LENGTH_LONG).show();
                                            else{Toast.makeText(act,"تم حذف الإعلان",Toast.LENGTH_SHORT).show();loadMarketplaceFeed(feed);}
                                        }});
                                    }}).show();
                            }});
                            card.addView(remove);
                        }
                        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(12);feed.addView(card,lp);
                    }
                }
            }catch(Exception e){feed.addView(pageText("تعذر تحميل الإعلانات."));}
            if(feed.getChildCount()==0)feed.addView(pageText("لا توجد إعلانات بعد. كن أول من ينشر إعلانًا!"));
        }});
    }    private void showUpdatesScreen() {
        LinearLayout root=pageRoot("الحالات","شارك نصًا أو صورة أو فيديو يختفي بعد 24 ساعة");
        Button textStatus=pageButton("＋ حالة نصية");
        textStatus.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){
            final EditText input=new EditText(act);input.setHint("بماذا تفكر؟");input.setTextColor(COLOR_TEXT);
            new AlertDialog.Builder(act).setTitle("حالة نصية").setView(input).setNegativeButton("إلغاء",null).setPositiveButton("نشر",new DialogInterface.OnClickListener(){@Override public void onClick(DialogInterface d,int w){String value=input.getText().toString().trim();if(value.isEmpty())return;publishStatus("text",value,"");}}).show();
        }});root.addView(textStatus);
        Button photo=pageButton("＋ حالة بصورة");photo.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){pickStatusMedia("image/*","image");}});root.addView(photo);
        Button video=pageButton("＋ حالة فيديو");video.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){pickStatusMedia("video/*","video");}});root.addView(video);
        final LinearLayout feed=new LinearLayout(act);feed.setOrientation(LinearLayout.VERTICAL);root.addView(feed,new LinearLayout.LayoutParams(-1,0,1));
        dbGet("statuses",new Callback(){@Override public void done(String raw){feed.removeAllViews();try{
            if(raw!=null&&!raw.equals("null")&&!isDbError(raw)){JSONObject all=new JSONObject(raw);java.util.ArrayList<JSONObject> items=new java.util.ArrayList<>();Iterator<String> it=all.keys();while(it.hasNext()){JSONObject item=all.optJSONObject(it.next());if(item!=null&&System.currentTimeMillis()-item.optLong("createdAt")<86400000L)items.add(item);}
            java.util.Collections.sort(items,new java.util.Comparator<JSONObject>(){@Override public int compare(JSONObject x,JSONObject y){return Long.compare(y.optLong("createdAt"),x.optLong("createdAt"));}});
            for(final JSONObject item:items){LinearLayout card=new LinearLayout(act);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(14),dp(12),dp(14),dp(12));card.setBackground(roundBg(COLOR_BAR,18));
                TextView owner=pageText(item.optString("name",item.optString("owner","مستخدم Nexo")));owner.setTextColor(COLOR_GREEN);owner.setTypeface(null,Typeface.BOLD);card.addView(owner);
                String kind=item.optString("kind","text");String body=item.optString("text","");if(!body.isEmpty()){TextView tv=pageText(body);tv.setTextSize(17);card.addView(tv);}
                if("image".equals(kind)&&!item.optString("mediaBase64").isEmpty()){try{byte[] bytes=Base64.decode(item.optString("mediaBase64"),Base64.DEFAULT);ImageView image=new ImageView(act);image.setAdjustViewBounds(true);image.setScaleType(ImageView.ScaleType.FIT_CENTER);image.setImageBitmap(BitmapFactory.decodeByteArray(bytes,0,bytes.length));card.addView(image,new LinearLayout.LayoutParams(-1,dp(240)));}catch(Exception ignored){card.addView(pageText("تعذر عرض الصورة"));}}
                if("video".equals(kind)){Button play=pageButton("▶ تشغيل الحالة المصورة");play.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){playStatusVideo(item.optString("mediaBase64"));}});card.addView(play);}
                TextView age=pageText("تنتهي بعد 24 ساعة من النشر");age.setTextColor(COLOR_SUB);card.addView(age);feed.addView(card,new LinearLayout.LayoutParams(-1,-2));
            }}
        }catch(Exception ignored){}if(feed.getChildCount()==0)feed.addView(pageText("لا توجد حالات نشطة الآن."));}});
        addBack(root);act.setContentView(root);
    }

    private void pickStatusMedia(String mime,String kind){pendingStatusType=kind;Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType(mime);act.startActivityForResult(i,7201);}

    private void publishStatus(String kind,String text,String media){try{JSONObject status=new JSONObject();status.put("owner",currentPhone);status.put("name",currentName);status.put("kind",kind);status.put("text",text);status.put("mediaBase64",media);status.put("createdAt",System.currentTimeMillis());dbPost("statuses",status.toString(),new Callback(){@Override public void done(String r){if(r==null||r.contains("error")){Toast.makeText(act,"تعذر نشر الحالة: "+r,Toast.LENGTH_LONG).show();}else{Toast.makeText(act,"تم نشر الحالة",Toast.LENGTH_SHORT).show();showUpdatesScreen();}}});}catch(Exception e){Toast.makeText(act,"تعذر تجهيز الحالة",Toast.LENGTH_SHORT).show();}}

    private void playStatusVideo(String encoded){try{byte[] data=Base64.decode(encoded,Base64.DEFAULT);File file=new File(act.getCacheDir(),"nexo_status_"+System.currentTimeMillis()+".mp4");FileOutputStream out=new FileOutputStream(file);out.write(data);out.close();android.widget.VideoView player=new android.widget.VideoView(act);player.setVideoPath(file.getAbsolutePath());new AlertDialog.Builder(act).setTitle("حالة فيديو").setView(player).setPositiveButton("إغلاق",null).show();player.start();}catch(Exception e){Toast.makeText(act,"تعذر تشغيل الفيديو",Toast.LENGTH_SHORT).show();}}
    private void showCommunitiesScreen() {
        final LinearLayout root=pageRoot("المجموعات","أنشئ مجموعاتك وشارك رابط الدعوة");
        Button group=pageButton("＋ إنشاء مجموعة جديدة");group.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){promptCreateChat("group");}});root.addView(group);
        Button channel=pageButton("＋ إنشاء قناة");channel.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){promptCreateChat("channel");}});root.addView(channel);
        final ListView list=new ListView(act);list.setDivider(null);final List<String> ids=new ArrayList<>(),names=new ArrayList<>();
        final ArrayAdapter<String> adapter=new ArrayAdapter<String>(act,android.R.layout.simple_list_item_1,names){@Override public View getView(int position,View convertView,ViewGroup parent){TextView tv=new TextView(act);tv.setText("👥  "+names.get(position)+"\nاضغط لفتح المجموعة");tv.setTextColor(COLOR_TEXT);tv.setTextSize(15);tv.setPadding(18,18,18,18);tv.setBackground(roundBg(COLOR_BAR,16));return tv;}};
        list.setAdapter(adapter);root.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        dbGet("members",new Callback(){@Override public void done(String mres){try{final JSONObject memberships=new JSONObject(mres==null||"null".equals(mres)?"{}":mres);dbGet("chats",new Callback(){@Override public void done(String cres){ids.clear();names.clear();try{JSONObject chats=new JSONObject(cres==null||"null".equals(cres)?"{}":cres);Iterator<String>it=chats.keys();while(it.hasNext()){String id=it.next();JSONObject c=chats.optJSONObject(id);JSONObject members=memberships.optJSONObject(id);if(c!=null&&"group".equals(c.optString("type"))&&members!=null&&members.optBoolean(enc(currentPhone),false)){ids.add(id);names.add(c.optString("title","مجموعة"));}}}catch(Exception ignored){}adapter.notifyDataSetChanged();if(names.isEmpty())Toast.makeText(act,"لا توجد مجموعات بعد، أنشئ مجموعة وشارك رابطها",Toast.LENGTH_SHORT).show();}});}catch(Exception ignored){}}});
        list.setOnItemClickListener(new AdapterView.OnItemClickListener(){@Override public void onItemClick(AdapterView<?> p,View v,int pos,long id){if(pos>=0&&pos<ids.size())showChatRoom(ids.get(pos),names.get(pos));}});
        addBack(root);act.setContentView(root);
    }

    private void showCallsScreen() {
        LinearLayout root = pageRoot("المكالمات", "سجل المكالمات");
        TextView info = pageText("لا توجد مكالمات بعد. الاتصال الصوتي والمرئي الحقيقي يحتاج خدمة WebRTC وإعداد خادم إشارات؛ لم أضع أزرار اتصال وهمية.");
        root.addView(info);
        addBack(root);
        act.setContentView(root);
    }

    private void showProfileScreen() {
        final LinearLayout root=pageRoot("ملفي الشخصي","حسابك على Nexo");
        ScrollView scroll=new ScrollView(act);
        LinearLayout content=new LinearLayout(act); content.setOrientation(LinearLayout.VERTICAL);
        LinearLayout hero=new LinearLayout(act); hero.setOrientation(LinearLayout.VERTICAL); hero.setGravity(Gravity.CENTER);
        hero.setPadding(dp(20),dp(24),dp(20),dp(24)); hero.setBackground(roundBg(COLOR_BAR,26));
        ImageView avatar=new ImageView(act); avatar.setScaleType(ImageView.ScaleType.CENTER_CROP); avatar.setBackground(roundBg(COLOR_PURPLE_DARK,100)); avatar.setClipToOutline(true);
        if(!currentAvatarBase64.isEmpty()){try{byte[] data=Base64.decode(currentAvatarBase64,Base64.DEFAULT);avatar.setImageBitmap(BitmapFactory.decodeByteArray(data,0,data.length));}catch(Exception ignored){}}
        hero.addView(avatar,new LinearLayout.LayoutParams(dp(112),dp(112)));
        TextView name=pageText(currentName); name.setTextSize(23); name.setTypeface(null,Typeface.BOLD); name.setGravity(Gravity.CENTER); hero.addView(name);
        TextView username=pageText("@"+currentPhone); username.setTextColor(COLOR_PURPLE_LIGHT); username.setTextSize(16); username.setGravity(Gravity.CENTER); hero.addView(username);
        TextView bio=pageText(currentBio.isEmpty()?"أضف نبذة عنك":currentBio); bio.setGravity(Gravity.CENTER); bio.setTextSize(15); hero.addView(bio);
        content.addView(hero);
        Button edit=pageButton("✎  تعديل الملف الشخصي"); edit.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){showEditProfileDialog();}}); content.addView(edit);
        LinearLayout store=new LinearLayout(act); store.setOrientation(LinearLayout.VERTICAL); store.setPadding(dp(16),dp(14),dp(16),dp(14)); store.setBackground(roundBg(COLOR_BAR,22));
        TextView st=pageText("متجري على Nexo"); st.setTextSize(18); st.setTypeface(null,Typeface.BOLD); store.addView(st);
        TextView link=pageText("nexo://store/"+currentPhone); link.setTextColor(COLOR_PURPLE_LIGHT); store.addView(link);
        final TextView count=pageText("جارٍ تحميل منتجات متجرك..."); store.addView(count);
        dbGet("storeListings",new Callback(){@Override public void done(String raw){int total=0;try{if(raw!=null&&!raw.equals("null")&&!isDbError(raw)){JSONObject all=new JSONObject(raw);Iterator<String> it=all.keys();while(it.hasNext()){JSONObject p=all.optJSONObject(it.next());if(p!=null&&currentPhone.equals(p.optString("seller")))total++;}}count.setText("عدد المنتجات والخدمات: "+total);}catch(Exception e){count.setText("تعذر تحميل عدد المنتجات");}}});
        Button open=pageButton("فتح وإدارة متجري"); open.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){showMyStoreScreen();}}); store.addView(open);
        Button share=pageButton("مشاركة المتجر"); share.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){shareText("متجر @"+currentPhone+" على Nexo","nexo://store/"+currentPhone);}}); store.addView(share); content.addView(store);
        Button settings=pageButton("الإعدادات والخصوصية"); settings.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){showSettingsScreen();}}); content.addView(settings);
        scroll.addView(content); root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1)); addBack(root); act.setContentView(root);
    }

    private void shareText(String title, String value) {
        Intent send=new Intent(Intent.ACTION_SEND); send.setType("text/plain"); send.putExtra(Intent.EXTRA_SUBJECT,title); send.putExtra(Intent.EXTRA_TEXT,value);
        act.startActivity(Intent.createChooser(send,"مشاركة"));
    }

    public void handleImagePicked(int requestCode, Intent data) {
        if (data == null || data.getData() == null) return;
        if(requestCode==PICK_LISTING_IMAGE){
            try {
                Bitmap bitmap=BitmapFactory.decodeStream(act.getContentResolver().openInputStream(data.getData()));
                if(bitmap==null)throw new Exception("image");
                int w=bitmap.getWidth(),h=bitmap.getHeight();float scale=Math.min(1f,900f/Math.max(w,h));
                Bitmap small=Bitmap.createScaledBitmap(bitmap,Math.max(1,(int)(w*scale)),Math.max(1,(int)(h*scale)),true);
                ByteArrayOutputStream out=new ByteArrayOutputStream();small.compress(Bitmap.CompressFormat.JPEG,62,out);
                byte[] bytes=out.toByteArray();
                if(bytes.length>480000){out.reset();small.compress(Bitmap.CompressFormat.JPEG,48,out);bytes=out.toByteArray();}
                if(bytes.length>480000){Toast.makeText(act,"الصورة كبيرة، اختر صورة أصغر",Toast.LENGTH_LONG).show();return;}
                pendingListingImageBase64=Base64.encodeToString(bytes,Base64.NO_WRAP);
                Toast.makeText(act,"تم اختيار صورة الإعلان",Toast.LENGTH_SHORT).show();
            }catch(Exception e){Toast.makeText(act,"تعذر قراءة الصورة",Toast.LENGTH_SHORT).show();}
            return;
        }
        if(requestCode != PICK_PROFILE_IMAGE) return;
        try {
            Bitmap bitmap=BitmapFactory.decodeStream(act.getContentResolver().openInputStream(data.getData()));
            if(bitmap==null) return;
            int w=bitmap.getWidth(),h=bitmap.getHeight(); float scale=Math.min(1f,512f/Math.max(w,h));
            Bitmap small=Bitmap.createScaledBitmap(bitmap,Math.max(1,(int)(w*scale)),Math.max(1,(int)(h*scale)),true);
            ByteArrayOutputStream out=new ByteArrayOutputStream(); small.compress(Bitmap.CompressFormat.JPEG,72,out);
            pendingProfileImageBase64=Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP);
            Toast.makeText(act,"تم اختيار الصورة، اضغط حفظ لإضافتها لملفك",Toast.LENGTH_SHORT).show();
        } catch(Exception e) { Toast.makeText(act,"تعذر قراءة الصورة",Toast.LENGTH_SHORT).show(); }
    }

    private int dp(float value) { return (int)(value * act.getResources().getDisplayMetrics().density + 0.5f); }

    private LinearLayout pageRoot(String title, String subtitle) {
        LinearLayout root = new LinearLayout(act);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(20, 18, 20, 18);
        root.setBackgroundColor(COLOR_BG);
        TextView heading = pageText(title);
        heading.setTextSize(23);
        heading.setTypeface(null, Typeface.BOLD);
        root.addView(heading);
        TextView sub = pageText(subtitle);
        sub.setPadding(0, 5, 0, 18);
        root.addView(sub);
        return root;
    }

    private TextView pageText(String value) {
        TextView tv = new TextView(act);
        tv.setText(value);
        tv.setTextColor(COLOR_TEXT);
        tv.setTextSize(15);
        tv.setPadding(10, 12, 10, 12);
        return tv;
    }

    private Button pageButton(String value) {
        Button b = new Button(act);
        b.setText(value);
        b.setTextColor(COLOR_TEXT);
        b.setAllCaps(false);
        b.setBackground(roundBg(COLOR_BAR, 18));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 7, 0, 7);
        b.setLayoutParams(lp);
        return b;
    }

    private void addBack(LinearLayout root) {
        Button back = pageButton("رجوع");
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showWhatsAppHome(); }
        });
        root.addView(back);
    }

    private void showChatsListDialog() {
        showWhatsAppHome();
    }

    private void showCreateMenuDialog() {
        new AlertDialog.Builder(act)
                .setTitle("إنشاء جديد")
                .setItems(new String[]{"محادثة خاصة", "مجموعة جديدة", "قناة جديدة", "المتجر"}, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        if (w == 0) promptPrivateChat();
                        else if (w == 1) promptCreateChat("group");
                        else if (w == 2) promptCreateChat("channel");
                        else showStoreScreen();
                    }
                }).show();
    }

    // ================= قائمة الثلاث نقاط =================
    private void showMainMenu(View anchor) {
        PopupMenu pm = new PopupMenu(act, anchor);
        pm.getMenu().add(1, 1, 1, "الإعدادات");
        pm.getMenu().add(1, 2, 2, "فريق الدعم");
        if (OWNER_PHONE.equals(currentPhone)) {
            pm.getMenu().add(1, 3, 3, "ملكية التطبيق (المالك)");
        }
        pm.getMenu().add(1, 4, 4, "نسخ احتياطية");
        pm.getMenu().add(1, 5, 5, "قفل الدردشات");
        pm.getMenu().add(1, 6, 6, "أرشفة الدردشات");
        pm.getMenu().add(1, 8, 8, "تسجيل خروج");
        pm.getMenu().add(1, 9, 9, "تغيير كلمة المرور");
        pm.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
            @Override public boolean onMenuItemClick(android.view.MenuItem item) {
                switch (item.getItemId()) {
                    case 1: showSettingsScreen(); return true;
                    case 2: showSupportScreen(); return true;
                    case 3: showOwnerScreen(); return true;
                    case 4: showBackupScreen(); return true;
                    case 5: showLockListScreen(); return true;
                    case 6: showArchiveListScreen(); return true;
                    case 8: clearSession(); showLoginScreen(); return true;
                    case 9: showChangePasswordDialog(); return true;
                }
                return false;
            }
        });
        pm.show();
    }

    // ================= الملصقات =================
    private void showStickerScreen() {
        LinearLayout l = new LinearLayout(act);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackgroundColor(COLOR_BG);
        l.setPadding(30, 30, 30, 30);

        TextView tv = new TextView(act);
        tv.setText("إنشاء ملصقات");
        tv.setTextColor(COLOR_TEXT);
        tv.setTextSize(22);
        l.addView(tv);

        String[] opts = {"ملصقات ثابتة", "ملصقات متحركة", "ملصقات صوتية"};
        final String[] types = {"static", "animated", "voice"};
        for (int i = 0; i < opts.length; i++) {
            Button b = new Button(act);
            b.setText(opts[i]);
            b.setTextColor(Color.BLACK);
            b.setBackground(roundBg(COLOR_GREEN, 40));
            final String t = types[i];
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { showCreateStickerDialog(t); }
            });
            l.addView(b);
        }

        Button back = new Button(act);
        back.setText("رجوع");
        back.setTextColor(COLOR_TEXT);
        back.setBackgroundColor(COLOR_BAR);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showWhatsAppHome(); }
        });
        l.addView(back);
        act.setContentView(l);
    }

    private void showCreateStickerDialog(final String type) {
        final EditText e = new EditText(act);
        e.setHint(type.equals("static") ? "نص الملصق الثابت" : type.equals("animated") ? "رابط/رمز الملصق المتحرك" : "نص الملصق الصوتي");
        new AlertDialog.Builder(act).setTitle("إنشاء ملصق جديد").setView(e)
                .setPositiveButton("حفظ", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        String val = e.getText().toString().trim();
                        if (val.isEmpty()) return;
                        String id = "stk_" + System.currentTimeMillis();
                        String json = "{\"type\":\"" + type + "\",\"content\":\"" + val.replace("\"", "'") + "\",\"owner\":\"" + currentPhone + "\",\"createdAt\":" + System.currentTimeMillis() + "}";
                        dbPut("stickers/" + id, json, new Callback() {
                            @Override public void done(String r) {
                                Toast.makeText(act, "تم حفظ الملصق", Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                }).show();
    }

    private void showLockListScreen() {
        Toast.makeText(act, "اضغط مطولاً على المحادثة لقفلها", Toast.LENGTH_LONG).show();
        showWhatsAppHome();
    }

    private void showArchiveListScreen() {
        Toast.makeText(act, "اضغط مطولاً على المحادثة لأرشفتها", Toast.LENGTH_LONG).show();
        showWhatsAppHome();
    }

    private void promptLockChat(final String chatId) {
        final EditText e = new EditText(act);
        e.setHint("رمز قفل المحادثة (PIN)");
        e.setInputType(InputType.TYPE_CLASS_NUMBER);
        new AlertDialog.Builder(act).setTitle("قفل المحادثة").setView(e)
                .setPositiveButton("قفل", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        String pin = e.getText().toString().trim();
                        if (pin.isEmpty()) return;
                        dbPut("locks/" + chatId + "/" + enc(currentPhone), pin, new Callback() {
                            @Override public void done(String r) {
                                Toast.makeText(act, "تم القفل", Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                }).show();
    }

    private void showSupportScreen() {
        LinearLayout l = new LinearLayout(act);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackgroundColor(COLOR_BG);
        l.setPadding(30, 30, 30, 30);

        TextView tv = new TextView(act);
        tv.setText("فريق الدعم");
        tv.setTextColor(COLOR_TEXT);
        tv.setTextSize(22);
        l.addView(tv);

        for (final String num : SUPPORT) {
            Button b = new Button(act);
            b.setText("واتساب: " + num);
            b.setTextColor(Color.BLACK);
            b.setBackground(roundBg(COLOR_GREEN, 40));
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { openWhatsApp(num, ""); }
            });
            l.addView(b);
        }

        Button back = new Button(act);
        back.setText("رجوع");
        back.setTextColor(COLOR_TEXT);
        back.setBackgroundColor(COLOR_BAR);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showWhatsAppHome(); }
        });
        l.addView(back);
        act.setContentView(l);
    }

    private void showBackupScreen() {
        LinearLayout l = new LinearLayout(act);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackgroundColor(COLOR_BG);
        l.setPadding(30, 30, 30, 30);

        TextView tv = new TextView(act);
        tv.setText("النسخ الاحتياطية");
        tv.setTextColor(COLOR_TEXT);
        tv.setTextSize(22);
        l.addView(tv);

        Button bExport = new Button(act);
        bExport.setText("عرض نسخة احتياطية");
        bExport.setTextColor(Color.BLACK);
        bExport.setBackground(roundBg(COLOR_GREEN, 40));
        bExport.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                dbGet("users/" + enc(currentPhone), new Callback() {
                    @Override public void done(String res) {
                        new AlertDialog.Builder(act).setTitle("النسخة").setMessage(res).show();
                    }
                });
            }
        });
        l.addView(bExport);

        Button back = new Button(act);
        back.setText("رجوع");
        back.setTextColor(COLOR_TEXT);
        back.setBackgroundColor(COLOR_BAR);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showWhatsAppHome(); }
        });
        l.addView(back);
        act.setContentView(l);
    }

    private void openWhatsApp(String number, String text) {
        try {
            String wa = number.replace("+", "").replace(" ", "").replace("-", "");
            String url = "https://wa.me/" + wa + (text.isEmpty() ? "" : "?text=" + URLEncoder.encode(text, "UTF-8"));
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.setPackage("com.whatsapp");
            act.startActivity(i);
        } catch (Exception e) {
            try {
                String wa = number.replace("+", "").replace(" ", "").replace("-", "");
                act.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/" + wa)));
            } catch (Exception ex) {}
        }
    }

    private void showChangePasswordDialog() {
        final EditText password = new EditText(act);
        password.setHint("كلمة المرور الجديدة (8 أحرف أو أرقام على الأقل)");
        password.setSingleLine(true);
        password.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        new AlertDialog.Builder(act)
                .setTitle("تغيير كلمة المرور")
                .setView(password)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        final String next = password.getText().toString();
                        if (next.length() < 8) {
                            Toast.makeText(act, "كلمة المرور يجب أن تكون 8 أحرف أو أرقام على الأقل", Toast.LENGTH_LONG).show();
                            return;
                        }
                        final String token = prefs.getString("idToken", "");
                        if (token.isEmpty()) {
                            Toast.makeText(act, "انتهت الجلسة، سجّل الدخول مجددًا", Toast.LENGTH_LONG).show();
                            clearSession();
                            showLoginScreen();
                            return;
                        }
                        Toast.makeText(act, "جارٍ تحديث كلمة المرور...", Toast.LENGTH_SHORT).show();
                        new Thread(new Runnable() {
                            @Override public void run() {
                                final String response = authRequest("accounts:update", "{\"idToken\":\"" + jsonEscape(token) + "\",\"password\":\"" + jsonEscape(next) + "\",\"returnSecureToken\":true}");
                                ui.post(new Runnable() {
                                    @Override public void run() {
                                        try {
                                            JSONObject result = new JSONObject(response == null ? "{}" : response);
                                            if (result.has("error")) {
                                                String code = result.getJSONObject("error").optString("message", "UPDATE_FAILED");
                                                Toast.makeText(act, authMessage(code), Toast.LENGTH_LONG).show();
                                                return;
                                            }
                                            prefs.edit()
                                                    .putString("idToken", result.optString("idToken", token))
                                                    .putString("refreshToken", result.optString("refreshToken", prefs.getString("refreshToken", "")))
                                                    .apply();
                                            Toast.makeText(act, "تم تغيير كلمة المرور بنجاح", Toast.LENGTH_LONG).show();
                                        } catch (Exception e) {
                                            Toast.makeText(act, "تعذر تحديث كلمة المرور", Toast.LENGTH_LONG).show();
                                        }
                                    }
                                });
                            }
                        }).start();
                    }
                }).show();
    }

    private void showEditProfileDialog() {
        final LinearLayout form=new LinearLayout(act); form.setOrientation(LinearLayout.VERTICAL); form.setPadding(24,16,24,12); form.setBackground(roundBg(COLOR_BAR,20));
        final EditText name=new EditText(act); name.setSingleLine(true); name.setHint("الاسم الظاهر"); name.setText(currentName); name.setTextColor(COLOR_TEXT); form.addView(name);
        final EditText bio=new EditText(act); bio.setHint("نبذة عنك"); bio.setText(currentBio); bio.setTextColor(COLOR_TEXT); form.addView(bio);
        final EditText whatsapp=new EditText(act); whatsapp.setHint("رقم واتساب للتواصل (اختياري)"); whatsapp.setText(currentWhatsapp); whatsapp.setTextColor(COLOR_TEXT); whatsapp.setInputType(InputType.TYPE_CLASS_PHONE); form.addView(whatsapp);
        final EditText telegram=new EditText(act); telegram.setHint("اسم مستخدم تيليجرام بدون @"); telegram.setText(currentTelegram); telegram.setTextColor(COLOR_TEXT); form.addView(telegram);
        Button photo=pageButton("📷  اختيار صورة شخصية"); form.addView(photo);
        photo.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT);pick.addCategory(Intent.CATEGORY_OPENABLE);pick.setType("image/*");pick.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);act.startActivityForResult(pick,PICK_PROFILE_IMAGE);}});
        final AlertDialog editDialog=new AlertDialog.Builder(act).setTitle("تعديل الملف الشخصي").setView(form)
            .setNegativeButton("إلغاء",null).setPositiveButton("حفظ",new DialogInterface.OnClickListener(){@Override public void onClick(DialogInterface d,int w){
                final String n=name.getText().toString().trim(), b=bio.getText().toString().trim(), wa=whatsapp.getText().toString().trim(), tg=telegram.getText().toString().trim();
                if(n.isEmpty()){Toast.makeText(act,"اكتب اسمك",Toast.LENGTH_SHORT).show();return;}
                dbGet("users/"+enc(currentPhone),new Callback(){@Override public void done(String old){
                    try{JSONObject p=(old==null||"null".equals(old))?new JSONObject():new JSONObject(old);p.put("phone",currentPhone);p.put("username",currentPhone);if(!p.has("uid"))p.put("uid",prefs.getString("uid",""));p.put("name",n);p.put("status",b);p.put("bio",b);p.put("whatsapp",wa);p.put("telegram",tg);p.put("banned",p.optBoolean("banned",false));if(!pendingProfileImageBase64.isEmpty())p.put("avatarBase64",pendingProfileImageBase64);
                        dbPut("users/"+enc(currentPhone),p.toString(),new Callback(){@Override public void done(String r){if(r==null||r.contains("error")){Toast.makeText(act,"تعذر حفظ الملف الشخصي: "+r,Toast.LENGTH_LONG).show();return;}currentName=n;currentStatus=b;currentBio=b;currentWhatsapp=wa;currentTelegram=tg;if(!pendingProfileImageBase64.isEmpty())currentAvatarBase64=pendingProfileImageBase64;pendingProfileImageBase64="";showProfileScreen();}});
                    }catch(Exception ex){Toast.makeText(act,"تعذر حفظ البيانات",Toast.LENGTH_SHORT).show();}
                }});
            }}).create();
        editDialog.setOnShowListener(new DialogInterface.OnShowListener(){@Override public void onShow(DialogInterface dialog){if(editDialog.getWindow()!=null)editDialog.getWindow().setBackgroundDrawable(roundBg(COLOR_BAR,24));editDialog.getButton(-1).setTextColor(COLOR_PURPLE_LIGHT);editDialog.getButton(-2).setTextColor(COLOR_SUB);}});
        editDialog.show();
    }

    private void loadChats(final List<String> ids, final List<String> names, final ArrayAdapter<String> ad) {
        // نستخدم قائمتَي العضوية والمحادثات، ولا نعرض إلا المحادثات التي يملك المستخدم عضوية فعالة فيها.
        dbGet("members", new Callback() {
            @Override public void done(String membersJson) {
                final JSONObject memberships;
                try { memberships = (membersJson == null || membersJson.equals("null")) ? new JSONObject() : new JSONObject(membersJson); }
                catch (Exception e) { ids.clear(); names.clear(); ad.notifyDataSetChanged(); return; }
                dbGet("chats", new Callback() {
                    @Override public void done(String chatsJson) {
                        ids.clear(); names.clear();
                        try {
                            if (chatsJson != null && !chatsJson.equals("null")) {
                                JSONObject chats = new JSONObject(chatsJson);
                                Iterator<String> it = chats.keys();
                                while (it.hasNext()) {
                                    String id = it.next();
                                    JSONObject memberList = memberships.optJSONObject(id);
                                    if (memberList == null || !memberList.optBoolean(enc(currentPhone), false)) continue;
                                    JSONObject chat = chats.optJSONObject(id);
                                    if (chat == null) continue;
                                    ids.add(id);
                                    names.add(chat.optString("title", "محادثة"));
                                }
                            }
                        } catch (Exception ignored) { }
                        ad.notifyDataSetChanged();
                    }
                });
            }
        });
    }

    private void checkChatMembership(final String chatId, final Callback cb) {
        dbGet("members/" + chatId + "/" + enc(currentPhone), new Callback() {
            @Override public void done(String res) {
                if ("true".equalsIgnoreCase(res == null ? "" : res.trim())) {
                    cb.done("true");
                    return;
                }
                dbGet("chats/" + chatId, new Callback() {
                    @Override public void done(String raw) {
                        try {
                            JSONObject chat = new JSONObject(raw == null || "null".equals(raw) ? "{}" : raw);
                            String a = chat.optString("userA", "");
                            String b = chat.optString("userB", "");
                            boolean allowed = "private".equals(chat.optString("type"))
                                    && (currentPhone.equals(a) || currentPhone.equals(b));
                            cb.done(Boolean.toString(allowed));
                        } catch (Exception e) { cb.done("false"); }
                    }
                });
            }
        });
    }

    private void promptCreateChat(final String type) {
        LinearLayout l = new LinearLayout(act);
        l.setOrientation(LinearLayout.VERTICAL);
        final EditText e = new EditText(act);
        e.setHint("الاسم");
        final EditText eLink = new EditText(act);
        eLink.setHint("سيتم إنشاء رابط دعوة تلقائي للمجموعة");
        eLink.setEnabled(false);
        l.addView(e); l.addView(eLink);

        new AlertDialog.Builder(act).setTitle(type.equals("group") ? "مجموعة جديدة" : "قناة جديدة")
                .setView(l)
                .setPositiveButton("إنشاء", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        final String name = e.getText().toString().trim();
                        if (name.isEmpty()) return;
                        final String id = type + "_" + System.currentTimeMillis();
                        final String link = "group".equals(type) ? "nexo://group/" + id : "";
                        String json = "{\"type\":\"" + type + "\",\"title\":\"" + name + "\",\"link\":\"" + link + "\",\"createdBy\":\"" + currentPhone + "\",\"createdAt\":" + System.currentTimeMillis() + "}";
                        dbPut("chats/" + id, json, new Callback() {
                            @Override public void done(String r) {
                                dbPut("members/" + id + "/" + enc(currentPhone), "true", new Callback() {
                                    @Override public void done(String rr) { if ("group".equals(type)) shareText("رابط الانضمام إلى " + name, link); showWhatsAppHome(); }
                                });
                            }
                        });
                    }
                }).show();
    }

    private void promptPrivateChat() {
        final EditText e = new EditText(act);
        e.setSingleLine(true);
        e.setHint("اسم المستخدم للطرف الآخر");
        e.setInputType(InputType.TYPE_CLASS_TEXT);
        new AlertDialog.Builder(act).setTitle("محادثة خاصة").setView(e)
                .setPositiveButton("بدء", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        final String other = e.getText().toString().trim().replace("@", "").toLowerCase(java.util.Locale.US);
                        if (!other.matches("[a-z0-9_]{3,24}")) {
                            Toast.makeText(act, "اكتب اسم مستخدم صحيحًا", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        findUserProfile(other, new Callback() {
                            @Override public void done(String profile) {
                                try {
                                    if (profile == null || "null".equals(profile)) {
                                        Toast.makeText(act, "هذا المستخدم غير موجود", Toast.LENGTH_SHORT).show();
                                        return;
                                    }
                                    JSONObject user = new JSONObject(profile);
                                    openUserConversation(other, user.optString("name", other));
                                } catch (Exception ex) {
                                    Toast.makeText(act, "تعذر قراءة بيانات المستخدم", Toast.LENGTH_SHORT).show();
                                }
                            }
                        });
                    }
                }).show();
    }

    private void showChatRoom(final String chatId, final String titleStr) {
        checkChatMembership(chatId, new Callback() {
            @Override public void done(String allowed) {
                if ("true".equals(allowed)) { showChatRoomAuthorized(chatId,titleStr); return; }
                dbGet("chats/"+chatId,new Callback(){@Override public void done(String raw){
                    try {
                        if(raw==null||"null".equals(raw)){Toast.makeText(act,"المحادثة غير موجودة",Toast.LENGTH_SHORT).show();showWhatsAppHome();return;}
                        JSONObject chat=new JSONObject(raw);
                        String a=chat.optString("userA",""), b=chat.optString("userB","");
                        boolean participant=currentPhone.equals(a)||currentPhone.equals(b);
                        if(participant && "private".equals(chat.optString("type"))){
                            dbPut("members/"+chatId+"/"+enc(currentPhone),"true",new Callback(){@Override public void done(String saved){
                                if(saved==null||saved.contains("error")){Toast.makeText(act,"تعذر تسجيل عضويتك: "+saved,Toast.LENGTH_LONG).show();return;}
                                showChatRoomAuthorized(chatId,titleStr);
                            }});
                        } else {
                            Toast.makeText(act,"لا يمكن الوصول لهذه الدردشة: حسابك ليس ضمن أعضائها",Toast.LENGTH_LONG).show();
                            showWhatsAppHome();
                        }
                    } catch(Exception e){Toast.makeText(act,"تعذر التحقق من صلاحية الدردشة",Toast.LENGTH_SHORT).show();}
                }});
            }
        });
    }

    private void showChatRoomAuthorized(final String chatId, String titleStr) {
        LinearLayout root = new LinearLayout(act);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(COLOR_BG);

        LinearLayout top = new LinearLayout(act);
        top.setBackgroundColor(COLOR_BAR);
        top.setMinimumHeight(dp(64));
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(16), dp(12), dp(16), dp(12));
        TextView tvTitle = new TextView(act);
        tvTitle.setText(titleStr);
        tvTitle.setTextColor(COLOR_TEXT);
        tvTitle.setTextSize(18);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        top.addView(tvTitle);

        Button bInfo = new Button(act);
        bInfo.setText("👥");
        bInfo.setTextColor(COLOR_TEXT);
        bInfo.setBackgroundColor(Color.TRANSPARENT);
        bInfo.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showMembersAndLinkDialog(chatId); }
        });
        top.addView(bInfo);

        Button bAttach = new Button(act);
        bAttach.setText("📎");
        bAttach.setTextColor(COLOR_TEXT);
        bAttach.setBackgroundColor(Color.TRANSPARENT);
        bAttach.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showAttachDialog(chatId); }
        });
        top.addView(bAttach);

        root.addView(top);

        final ListView lv = new ListView(act);
        lv.setBackgroundColor(COLOR_BG);
        final List<String> msgs = new ArrayList<>();
        final ArrayAdapter<String> ad = new ArrayAdapter<String>(act, android.R.layout.simple_list_item_1, msgs) {
            @Override public View getView(int position, View convertView, ViewGroup parent) {
                String row = msgs.get(position);
                boolean mine = row.startsWith("MINE:") || row.startsWith("VOICE_MINE:") || row.startsWith("MEDIA_MINE:");
                String display;
                if (row.startsWith("VOICE_")) display = "🎙️ رسالة صوتية";
                else if (row.startsWith("MEDIA_")) display = "📎 صورة أو فيديو";
                else if (row.startsWith("MINE:")) display = row.substring(5);
                else if (row.startsWith("OTHER:")) display = row.substring(6);
                else display = row;
                LinearLayout line = new LinearLayout(act);
                line.setGravity(mine ? Gravity.RIGHT : Gravity.LEFT);
                line.setPadding(dp(10), dp(3), dp(10), dp(3));
                TextView tv = new TextView(act);
                tv.setText(display);
                tv.setTextColor(COLOR_TEXT); tv.setTextSize(16);
                tv.setPadding(dp(14),dp(10),dp(14),dp(10));
                tv.setMaxWidth((int)(act.getResources().getDisplayMetrics().widthPixels*0.82f));
                tv.setBackground(roundBg(mine ? 0xFF34204F : 0xFF20202B, 18));
                line.addView(tv,new LinearLayout.LayoutParams(-2,-2));
                return line;
            }
        };
        lv.setAdapter(ad);
        root.addView(lv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        loadMessages(chatId, msgs, ad);

        LinearLayout bottom = new LinearLayout(act);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setBackgroundColor(COLOR_BAR);
        bottom.setPadding(dp(10), dp(9), dp(10), dp(9));

        final EditText msg = new EditText(act);
        msg.setHint("اكتب رسالة..."); msg.setTextSize(16); msg.setMinHeight(dp(48));
        msg.setHintTextColor(COLOR_SUB);
        msg.setTextColor(COLOR_TEXT);
        msg.setBackground(roundBg(0xFF2A3942, 60));
        msg.setPadding(dp(18), dp(12), dp(18), dp(12));
        msg.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        bottom.addView(msg);

        Button send = new Button(act);
        send.setText("➤");
        send.setTextColor(COLOR_GREEN);
        send.setBackgroundColor(Color.TRANSPARENT);
        bottom.addView(send);

        final Button voice = new Button(act);
        voice.setText("🎙️");
        voice.setTextColor(COLOR_GREEN);
        voice.setBackgroundColor(Color.TRANSPARENT);
        bottom.addView(voice);
        voice.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { toggleVoiceRecording(chatId, voice, msgs, ad); }
        });
        root.addView(bottom);

        lv.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                if (position >= 0 && position < msgs.size()) {
                    String selected=msgs.get(position);
                    if(selected.startsWith("VOICE_MINE:")) playVoiceMessage(selected.substring(11));
                    else if(selected.startsWith("VOICE_OTHER:")) playVoiceMessage(selected.substring(12));
                    else if(selected.startsWith("MEDIA_MINE:")) showChatMedia(selected.substring(10));
                    else if(selected.startsWith("MEDIA_OTHER:")) showChatMedia(selected.substring(11));
                }
            }
        });

        send.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String t = msg.getText().toString().trim();
                if (t.isEmpty()) return;
                final String messageText = t;
                checkChatMembership(chatId, new Callback() {
                    @Override public void done(String allowed) {
                        if (!"true".equals(allowed)) {
                            Toast.makeText(act, "لم تعد عضوًا في هذه المحادثة", Toast.LENGTH_SHORT).show();
                            showWhatsAppHome();
                            return;
                        }
                        try {
                            JSONObject message = new JSONObject();
                            message.put("sender", currentName + " (" + currentPhone + ")");
                            message.put("senderPhone", currentPhone);
                            message.put("text", messageText);
                            message.put("time", System.currentTimeMillis());
                            dbPost("messages/" + chatId, message.toString(), new Callback() {
                                @Override public void done(String r) {
                                    if (r != null) msg.setText("");
                                    loadMessages(chatId, msgs, ad);
                                }
                            });
                        } catch (Exception ex) {
                            Toast.makeText(act, "تعذر تجهيز الرسالة", Toast.LENGTH_SHORT).show();
                        }
                    }
                });
            }
        });

        act.setContentView(root);
    }


    private void toggleVoiceRecording(final String chatId, final Button button, final List<String> msgs, final ArrayAdapter<String> ad) {
        if (recordingVoice) {
            stopAndSendVoice(chatId, button, msgs, ad);
            return;
        }
        if (Build.VERSION.SDK_INT >= 23 && act.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            activeVoiceChat = chatId;
            act.requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 7002);
            Toast.makeText(act, "اسمح باستخدام الميكروفون ثم اضغط 🎙️ مرة أخرى", Toast.LENGTH_LONG).show();
            return;
        }
        try {
            voiceFile = new File(act.getCacheDir(), "voice_" + System.currentTimeMillis() + ".m4a");
            voiceRecorder = new MediaRecorder();
            voiceRecorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            voiceRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            voiceRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            voiceRecorder.setAudioEncodingBitRate(48000);
            voiceRecorder.setAudioSamplingRate(22050);
            voiceRecorder.setOutputFile(voiceFile.getAbsolutePath());
            voiceRecorder.prepare();
            voiceRecorder.start();
            recordingVoice = true;
            button.setText("■");
            Toast.makeText(act, "بدأ التسجيل… اضغط ■ للإرسال", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            recordingVoice = false;
            if (voiceRecorder != null) { try { voiceRecorder.release(); } catch(Exception ignored){} voiceRecorder=null; }
            Toast.makeText(act, "تعذر بدء التسجيل. تحقق من الميكروفون.", Toast.LENGTH_LONG).show();
        }
    }

    private void stopAndSendVoice(final String chatId, final Button button, final List<String> msgs, final ArrayAdapter<String> ad) {
        try {
            voiceRecorder.stop();
            voiceRecorder.release();
            voiceRecorder = null;
            recordingVoice = false;
            button.setText("🎙️");
            if (voiceFile == null || !voiceFile.exists() || voiceFile.length() < 100) {
                Toast.makeText(act, "التسجيل قصير جدًا", Toast.LENGTH_SHORT).show(); return;
            }
            if (voiceFile.length() > 700000) {
                Toast.makeText(act, "الرسالة طويلة جدًا؛ سجّل مقطعًا أقصر", Toast.LENGTH_LONG).show(); voiceFile.delete(); return;
            }
            final ByteArrayOutputStream out = new ByteArrayOutputStream();
            FileInputStream in = new FileInputStream(voiceFile);
            byte[] buffer = new byte[8192]; int n;
            while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
            in.close();
            final String encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
            checkChatMembership(chatId, new Callback() {
                @Override public void done(String allowed) {
                    if (!"true".equals(allowed)) { Toast.makeText(act,"لم تعد عضوًا في المحادثة",Toast.LENGTH_SHORT).show(); return; }
                    try {
                        JSONObject message = new JSONObject();
                        message.put("sender", currentName + " (" + currentPhone + ")");
                        message.put("senderPhone", currentPhone);
                        message.put("text", "🎙️ رسالة صوتية");
                        message.put("voiceBase64", encoded);
                        message.put("voiceMime", "audio/mp4");
                        message.put("time", System.currentTimeMillis());
                        dbPost("messages/" + chatId, message.toString(), new Callback() {
                            @Override public void done(String result) {
                                Toast.makeText(act, result == null ? "تعذر إرسال التسجيل" : "تم إرسال الرسالة الصوتية", Toast.LENGTH_SHORT).show();
                                loadMessages(chatId, msgs, ad);
                                if (voiceFile != null) voiceFile.delete();
                            }
                        });
                    } catch(Exception e) { Toast.makeText(act,"تعذر تجهيز التسجيل",Toast.LENGTH_SHORT).show(); }
                }
            });
        } catch(Exception e) {
            recordingVoice = false;
            if (voiceRecorder != null) { try { voiceRecorder.release(); } catch(Exception ignored){} voiceRecorder=null; }
            button.setText("🎙️");
            Toast.makeText(act, "فشل التسجيل؛ حاول مرة أخرى", Toast.LENGTH_SHORT).show();
        }
    }

    private void playVoiceMessage(final String encoded) {
        try {
            byte[] bytes = Base64.decode(encoded, Base64.DEFAULT);
            final File f = new File(act.getCacheDir(), "play_voice_" + System.currentTimeMillis() + ".m4a");
            FileOutputStream out = new FileOutputStream(f); out.write(bytes); out.close();
            final MediaPlayer player = new MediaPlayer();
            player.setDataSource(f.getAbsolutePath());
            player.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override public void onCompletion(MediaPlayer mp) { mp.release(); f.delete(); }
            });
            player.prepare();
            player.start();
        } catch(Exception e) { Toast.makeText(act,"تعذر تشغيل الرسالة الصوتية",Toast.LENGTH_SHORT).show(); }
    }

    private void showAttachDialog(final String chatId) {
        checkChatMembership(chatId, new Callback() {
            @Override public void done(String allowed) {
                if (!"true".equals(allowed)) {
                    Toast.makeText(act, "ليس لديك صلاحية إرسال مرفقات هنا", Toast.LENGTH_SHORT).show();
                    return;
                }
                showAttachDialogAuthorized(chatId);
            }
        });
    }

    private void showAttachDialogAuthorized(final String chatId) {
        new AlertDialog.Builder(act)
                .setTitle("إرسال مرفق")
                .setItems(new String[]{"صورة", "فيديو", "ملف صوتي", "مستند", "ملصق"}, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        if (which < 4) {
                            pendingMediaChatId = chatId;
                            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                            i.addCategory(Intent.CATEGORY_OPENABLE);
                            if (which == 0) i.setType("image/*");
                            else if (which == 1) i.setType("video/*");
                            else if (which == 2) i.setType("audio/*");
                            else i.setType("*/*");
                            act.startActivityForResult(i, 6001);
                        } else {
                            final EditText e = new EditText(act);
                            e.setHint("نص الملصق");
                            new AlertDialog.Builder(act).setTitle("ملصق").setView(e)
                                    .setPositiveButton("إرسال", new DialogInterface.OnClickListener() {
                                        @Override public void onClick(DialogInterface d2, int w) {
                                            String t = e.getText().toString().trim();
                                            if (t.isEmpty()) return;
                                            final String stickerText = t;
                                            checkChatMembership(chatId, new Callback() {
                                                @Override public void done(String allowed) {
                                                    if (!"true".equals(allowed)) {
                                                        Toast.makeText(act, "لم تعد عضوًا في هذه المحادثة", Toast.LENGTH_SHORT).show();
                                                        return;
                                                    }
                                                    try {
                                                        JSONObject sticker = new JSONObject();
                                                        sticker.put("sender", currentName + " (" + currentPhone + ")");
                                                        sticker.put("senderPhone", currentPhone);
                                                        sticker.put("text", "[ملصق] " + stickerText);
                                                        sticker.put("time", System.currentTimeMillis());
                                                        dbPost("messages/" + chatId, sticker.toString(), new Callback() {
                                                            @Override public void done(String r) {
                                                                if (r == null) Toast.makeText(act, "تعذر إرسال الملصق", Toast.LENGTH_SHORT).show();
                                                                else showChatRoom(chatId, "المحادثة");
                                                            }
                                                        });
                                                    } catch (Exception ex) {
                                                        Toast.makeText(act, "تعذر تجهيز الملصق", Toast.LENGTH_SHORT).show();
                                                    }
                                                }
                                            });
                                        }
                                    }).show();
                        }
                    }
                }).show();
    }

    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        if(resultCode!=Activity.RESULT_OK||data==null||data.getData()==null)return;
        if(requestCode==7201 && pendingStatusType!=null){
            final String kind=pendingStatusType;pendingStatusType=null;
            try{
                java.io.InputStream input=act.getContentResolver().openInputStream(data.getData());if(input==null)throw new Exception("stream");
                ByteArrayOutputStream buffer=new ByteArrayOutputStream();byte[] chunk=new byte[8192];int n;int limit="image".equals(kind)?1500000:1100000;
                while((n=input.read(chunk))>0){if(buffer.size()+n>limit){input.close();Toast.makeText(act,"الملف كبير. اختر صورة أو فيديو أصغر",Toast.LENGTH_LONG).show();return;}buffer.write(chunk,0,n);}input.close();
                byte[] bytes=buffer.toByteArray();
                if("image".equals(kind)){Bitmap bitmap=BitmapFactory.decodeByteArray(bytes,0,bytes.length);if(bitmap==null)throw new Exception("image");int w=bitmap.getWidth(),h=bitmap.getHeight();float scale=Math.min(1f,1280f/Math.max(w,h));Bitmap small=Bitmap.createScaledBitmap(bitmap,Math.max(1,(int)(w*scale)),Math.max(1,(int)(h*scale)),true);ByteArrayOutputStream compressed=new ByteArrayOutputStream();small.compress(Bitmap.CompressFormat.JPEG,72,compressed);bytes=compressed.toByteArray();}
                publishStatus(kind,"",Base64.encodeToString(bytes,Base64.NO_WRAP));
            }catch(Exception e){Toast.makeText(act,"تعذر قراءة الملف المحدد",Toast.LENGTH_SHORT).show();}return;
        }
        if(requestCode==6001 && pendingMediaChatId!=null){
            final String chatId=pendingMediaChatId;pendingMediaChatId=null;
            try{java.io.InputStream input=act.getContentResolver().openInputStream(data.getData());if(input==null)throw new Exception("stream");ByteArrayOutputStream buffer=new ByteArrayOutputStream();byte[] chunk=new byte[8192];int n;while((n=input.read(chunk))>0){if(buffer.size()+n>650000){input.close();Toast.makeText(act,"المرفق كبير جدًا للإرسال حاليًا",Toast.LENGTH_LONG).show();return;}buffer.write(chunk,0,n);}input.close();
                final String encoded=Base64.encodeToString(buffer.toByteArray(),Base64.NO_WRAP);final String mime=act.getContentResolver().getType(data.getData());
                checkChatMembership(chatId,new Callback(){@Override public void done(String allowed){if(!"true".equals(allowed)){Toast.makeText(act,"لم تعد عضوًا في المحادثة",Toast.LENGTH_SHORT).show();return;}try{JSONObject message=new JSONObject();message.put("sender",currentName+" ("+currentPhone+")");message.put("senderPhone",currentPhone);message.put("text","مرفق");message.put("mediaBase64",encoded);message.put("mediaMime",mime==null?"application/octet-stream":mime);message.put("time",System.currentTimeMillis());dbPost("messages/"+chatId,message.toString(),new Callback(){@Override public void done(String r){Toast.makeText(act,r==null||r.contains("error")?"تعذر إرسال المرفق":"تم إرسال المرفق",Toast.LENGTH_SHORT).show();}});}catch(Exception e){Toast.makeText(act,"تعذر تجهيز المرفق",Toast.LENGTH_SHORT).show();}}});
            }catch(Exception e){Toast.makeText(act,"تعذر قراءة المرفق",Toast.LENGTH_SHORT).show();}
        }
    }

    private void showMembersAndLinkDialog(final String chatId) {
        // لا نعرض بيانات الأعضاء إلا بعد التحقق من عضوية المستخدم.
        checkChatMembership(chatId, new Callback() {
            @Override public void done(String allowed) {
                if (!"true".equals(allowed)) {
                    Toast.makeText(act, "ليس لديك صلاحية الوصول لهذه المجموعة", Toast.LENGTH_SHORT).show();
                    return;
                }
                dbGet("chats/" + chatId, new Callback() {
                    @Override public void done(String res) {
                        try {
                            if (res == null || "null".equals(res)) return;
                            final JSONObject c = new JSONObject(res);
                            final String link = c.optString("link", "لا يوجد رابط");
                            if ("private".equals(c.optString("type", ""))) {
                                Toast.makeText(act, "محادثة خاصة", Toast.LENGTH_SHORT).show();
                                return;
                            }
                            final boolean isCreator = currentPhone.equals(c.optString("createdBy", ""));
                            dbGet("members/" + chatId, new Callback() {
                                @Override public void done(String mres) {
                                    final List<String> members = new ArrayList<>();
                                    try {
                                        if (mres != null && !"null".equals(mres)) {
                                            JSONObject mo = new JSONObject(mres);
                                            Iterator<String> it = mo.keys();
                                            while (it.hasNext()) {
                                                String member = it.next();
                                                if (mo.optBoolean(member, false)) members.add(member);
                                            }
                                        }
                                    } catch (Exception ignored) { }
                                    if (members.isEmpty()) {
                                        Toast.makeText(act, "لا يوجد أعضاء لعرضهم", Toast.LENGTH_SHORT).show();
                                        return;
                                    }
                                    final String[] arr = members.toArray(new String[0]);
                                    new AlertDialog.Builder(act)
                                            .setTitle("الرابط: " + link + (isCreator ? "\nأنت منشئ المجموعة" : "\nيمكنك عرض الأعضاء فقط"))
                                            .setItems(arr, new DialogInterface.OnClickListener() {
                                                @Override public void onClick(DialogInterface d, int which) {
                                                    final String phone = arr[which];
                                                    if (!isCreator || phone.equals(currentPhone)) {
                                                        Toast.makeText(act, "إزالة الأعضاء متاحة لمنشئ المجموعة فقط", Toast.LENGTH_SHORT).show();
                                                        return;
                                                    }
                                                    new AlertDialog.Builder(act)
                                                            .setTitle("عضو: " + phone)
                                                            .setMessage("إزالة العضو من المجموعة؟")
                                                            .setPositiveButton("إزالة", new DialogInterface.OnClickListener() {
                                                                @Override public void onClick(DialogInterface d2, int w) {
                                                                    checkChatMembership(chatId, new Callback() {
                                                                        @Override public void done(String stillMember) {
                                                                            if (!"true".equals(stillMember)) {
                                                                                Toast.makeText(act, "فقدت صلاحية المجموعة", Toast.LENGTH_SHORT).show();
                                                                                return;
                                                                            }
                                                                            dbGet("chats/" + chatId, new Callback() {
                                                                                @Override public void done(String latest) {
                                                                                    try {
                                                                                        JSONObject latestChat = new JSONObject(latest);
                                                                                        if (!currentPhone.equals(latestChat.optString("createdBy", ""))) {
                                                                                            Toast.makeText(act, "ليست لديك صلاحية الإدارة", Toast.LENGTH_SHORT).show();
                                                                                            return;
                                                                                        }
                                                                                        dbPut("members/" + chatId + "/" + enc(phone), "false", new Callback() {
                                                                                            @Override public void done(String result) {
                                                                                                Toast.makeText(act, result == null ? "تعذرت إزالة العضو" : "تمت إزالة العضو", Toast.LENGTH_SHORT).show();
                                                                                            }
                                                                                        });
                                                                                    } catch (Exception ex) {
                                                                                        Toast.makeText(act, "تعذر التحقق من صلاحيات المجموعة", Toast.LENGTH_SHORT).show();
                                                                                    }
                                                                                }
                                                                            });
                                                                        }
                                                                    });
                                                                }
                                                            })
                                                            .setNegativeButton("إلغاء", null).show();
                                                }
                                            }).show();
                                }
                            });
                        } catch (Exception e) {
                            Toast.makeText(act, "تعذر تحميل بيانات المجموعة", Toast.LENGTH_SHORT).show();
                        }
                    }
                });
            }
        });
    }

    private void showChatMedia(String payload){try{int split=payload.indexOf(":");if(split<0)return;String mime=payload.substring(0,split);String encoded=payload.substring(split+1);byte[] data=Base64.decode(encoded,Base64.DEFAULT);if(mime.startsWith("image/")){Bitmap bitmap=BitmapFactory.decodeByteArray(data,0,data.length);if(bitmap==null)return;ImageView image=new ImageView(act);image.setAdjustViewBounds(true);image.setScaleType(ImageView.ScaleType.FIT_CENTER);image.setImageBitmap(bitmap);new AlertDialog.Builder(act).setView(image).setPositiveButton("إغلاق",null).show();}else if(mime.startsWith("video/")){File file=new File(act.getCacheDir(),"nexo_chat_"+System.currentTimeMillis()+".mp4");FileOutputStream out=new FileOutputStream(file);out.write(data);out.close();android.widget.VideoView player=new android.widget.VideoView(act);player.setVideoPath(file.getAbsolutePath());new AlertDialog.Builder(act).setView(player).setPositiveButton("إغلاق",null).show();player.start();}else Toast.makeText(act,"هذا المرفق محفوظ داخل الرسالة",Toast.LENGTH_SHORT).show();}catch(Exception e){Toast.makeText(act,"تعذر عرض المرفق",Toast.LENGTH_SHORT).show();}}

    private void loadMessages(final String chatId, final List<String> msgs, final ArrayAdapter<String> ad) {
        checkChatMembership(chatId, new Callback() {
            @Override public void done(String allowed) {
                if (!"true".equals(allowed)) {
                    msgs.clear();
                    ad.notifyDataSetChanged();
                    Toast.makeText(act, "تم رفض الوصول للمحادثة", Toast.LENGTH_SHORT).show();
                    return;
                }
                dbGet("messages/" + chatId, new Callback() {
                    @Override public void done(String res) {
                msgs.clear();
                try {
                    if (res != null && !res.equals("null")) {
                        JSONObject o = new JSONObject(res);
                        Iterator<String> it = o.keys();
                        while (it.hasNext()) {
                            JSONObject m = o.getJSONObject(it.next());
                            String senderPhone = m.optString("senderPhone", "");
                            if (senderPhone.isEmpty()) {
                                String legacySender = m.optString("sender", "");
                                int open = legacySender.lastIndexOf('(');
                                int close = legacySender.lastIndexOf(')');
                                if (open >= 0 && close > open) senderPhone = legacySender.substring(open + 1, close);
                            }
                            boolean mine = currentPhone.equals(senderPhone);
                            String side = mine ? "MINE:" : "OTHER:";
                            if (m.has("voiceBase64")) msgs.add((mine ? "VOICE_MINE:" : "VOICE_OTHER:") + m.optString("voiceBase64"));
                            else if(m.has("mediaBase64")) msgs.add((mine ? "MEDIA_MINE:" : "MEDIA_OTHER:") + m.optString("mediaMime","application/octet-stream")+":"+m.optString("mediaBase64"));
                            else msgs.add(side + m.optString("text"));
                        }
                    }
                    ad.notifyDataSetChanged();
                    } catch (Exception e) { }
                    }
                });
            }
        });
    }

    private void showStoreScreen() { showWhatsAppHome(); }    private void showStorefront(final String seller) {
        final LinearLayout root=pageRoot("متجر @"+seller,"منتجات وخدمات هذا المستخدم على Nexo");
        Button share=pageButton("مشاركة هذا المتجر");share.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){shareText("متجر @"+seller+" على Nexo","nexo://store/"+seller);}});root.addView(share);
        final LinearLayout list=new LinearLayout(act);list.setOrientation(LinearLayout.VERTICAL);root.addView(list);
        dbGet("storeListings",new Callback(){@Override public void done(String res){list.removeAllViews();try{if(res!=null&&!"null".equals(res)){JSONObject all=new JSONObject(res);Iterator<String>it=all.keys();while(it.hasNext()){final JSONObject item=all.optJSONObject(it.next());if(item==null||!seller.equals(item.optString("seller")))continue;LinearLayout card=new LinearLayout(act);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(16,12,16,12);card.setBackground(roundBg(COLOR_BAR,18));TextView t=pageText(item.optString("title"));t.setTypeface(null,Typeface.BOLD);TextView p=pageText("السعر: "+item.optString("price"));p.setTextColor(COLOR_PURPLE_LIGHT);TextView de=pageText(item.optString("description"));card.addView(t);card.addView(p);card.addView(de);card.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){showStoreProductContact(seller,item.optString("title"),item.optString("whatsapp"),item.optString("telegram"));}});list.addView(card,new LinearLayout.LayoutParams(-1,-2));}}}catch(Exception ignored){}if(list.getChildCount()==0)list.addView(pageText("هذا المتجر لا يحتوي منتجات منشورة حاليًا."));}});
        addBack(root);act.setContentView(root);
    }

    private void showStoreProductContact(final String seller,final String product,final String whatsapp,final String telegram) {
        boolean hasWa=whatsapp!=null&&!whatsapp.trim().isEmpty();
        boolean hasTg=telegram!=null&&!telegram.trim().isEmpty();
        if(!hasWa&&!hasTg){Toast.makeText(act,"البائع لم يضف وسيلة تواصل",Toast.LENGTH_SHORT).show();return;}
        if(hasWa&&!hasTg){openSellerWhatsApp(whatsapp);return;}
        if(hasTg&&!hasWa){openSellerTelegram(telegram);return;}
        new AlertDialog.Builder(act).setTitle("التواصل مع البائع").setItems(new String[]{"واتساب","تيليجرام"},new DialogInterface.OnClickListener(){@Override public void onClick(DialogInterface d,int which){if(which==0)openSellerWhatsApp(whatsapp);else openSellerTelegram(telegram);}}).show();
    }

    private void openSellerWhatsApp(String number) {
        try {String clean=number.replace("+","").replace(" ","").replace("-","");act.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://wa.me/"+clean)));}
        catch(Exception e){Toast.makeText(act,"تعذر فتح واتساب",Toast.LENGTH_SHORT).show();}
    }

    private void openSellerTelegram(String account) {
        try {String clean=account.trim();String url=clean.startsWith("http")?clean:"https://t.me/"+clean.replace("@","");act.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}
        catch(Exception e){Toast.makeText(act,"تعذر فتح تيليجرام",Toast.LENGTH_SHORT).show();}
    }    private void showUserSearchDialog() {
        final LinearLayout root=pageRoot("استكشاف","ابحث عن الأشخاص على Nexo");
        final EditText query=new EditText(act);
        query.setSingleLine(true);query.setHint("ابحث باسم المستخدم  @username");query.setTextColor(COLOR_TEXT);query.setHintTextColor(COLOR_SUB);query.setPadding(22,16,22,16);query.setBackground(roundBg(COLOR_BAR,22));
        root.addView(query,new LinearLayout.LayoutParams(-1,-2));
        Button search=pageButton("بحث عن مستخدم");root.addView(search);
        final LinearLayout result=new LinearLayout(act);result.setOrientation(LinearLayout.VERTICAL);root.addView(result);
        search.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){
            final String username=query.getText().toString().trim().replace("@","").toLowerCase(java.util.Locale.US);
            result.removeAllViews();
            if(!username.matches("[a-z0-9_]{3,24}")){result.addView(pageText("اكتب اسم مستخدم صحيحًا من 3 إلى 24 حرفًا."));return;}
            result.addView(pageText("جارٍ البحث..."));
            findUserProfile(username,new Callback(){@Override public void done(String res){
                result.removeAllViews();
                try{
                    if(res==null||"null".equals(res)){result.addView(pageText("لم نعثر على @"+username));return;}
                    final JSONObject user=new JSONObject(res);
                    LinearLayout card=new LinearLayout(act);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(18,18,18,18);card.setBackground(roundBg(COLOR_BAR,22));
                    TextView display=pageText(user.optString("name",username));display.setTextSize(20);display.setTypeface(null,Typeface.BOLD);
                    TextView handle=pageText("@"+username);handle.setTextColor(COLOR_PURPLE_LIGHT);
                    TextView bio=pageText(user.optString("bio",user.optString("status","متاح")));
                    card.addView(display);card.addView(handle);card.addView(bio);
                    Button open=pageButton("مراسلة");card.addView(open);
                    open.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){openUserConversation(username,user.optString("name",username));}});
                    result.addView(card,new LinearLayout.LayoutParams(-1,-2));
                }catch(Exception e){result.addView(pageText("تعذر قراءة بيانات الحساب."));}
            }});
        }});
        addBack(root);act.setContentView(root);
    }

    private void findUserProfile(final String username,final Callback callback) {
        dbGet("users/"+enc(username),new Callback(){@Override public void done(String direct){
            if(direct!=null && !"null".equals(direct) && !isDbError(direct)){callback.done(direct);return;}
            dbGet("users",new Callback(){@Override public void done(String allRaw){
                try {
                    if(allRaw==null || "null".equals(allRaw) || isDbError(allRaw)){callback.done(allRaw);return;}
                    JSONObject all=new JSONObject(allRaw); Iterator<String> keys=all.keys();
                    while(keys.hasNext()){
                        String key=keys.next(); JSONObject profile=all.optJSONObject(key);
                        if(profile==null) continue;
                        String stored=profile.optString("username",profile.optString("phone",key)).trim().replace("@","").toLowerCase(java.util.Locale.US);
                        if(username.equals(stored) || username.equals(key.toLowerCase(java.util.Locale.US))){callback.done(profile.toString());return;}
                    }
                    callback.done("null");
                } catch(Exception e){callback.done("null");}
            }});
        }});
    }

    private void openUserConversation(final String username,final String display) {
        if(username.equals(currentPhone)){Toast.makeText(act,"هذا حسابك أنت",Toast.LENGTH_SHORT).show();return;}
        final String left=currentPhone.compareTo(username)<0?currentPhone:username;
        final String right=currentPhone.compareTo(username)<0?username:currentPhone;
        final String chatId="dm3_"+java.util.UUID.nameUUIDFromBytes(("nexo:"+left+":"+right).getBytes(java.nio.charset.Charset.forName("UTF-8"))).toString().replace("-","");
        findUserProfile(username,new Callback(){@Override public void done(String profile){
            if(profile==null||"null".equals(profile)||isDbError(profile)){Toast.makeText(act,"لم نعثر على ملف @"+username+" في قاعدة المستخدمين",Toast.LENGTH_LONG).show();return;}
            dbGet("chats/"+chatId,new Callback(){@Override public void done(String existing){
                try {
                    if(isDbError(existing)){Toast.makeText(act,"Firebase رفض قراءة المحادثات: "+existing,Toast.LENGTH_LONG).show();return;}
                    JSONObject chat;
                    if(existing==null||"null".equals(existing)) {
                        chat=new JSONObject();
                        chat.put("type","private");
                        chat.put("title",display);
                        chat.put("createdBy",currentPhone);
                        chat.put("createdAt",System.currentTimeMillis());
                    } else {
                        chat=new JSONObject(existing);
                        if(!"private".equals(chat.optString("type"))) {
                            Toast.makeText(act,"تعارض قديم في سجل المحادثة؛ حاول مرة أخرى بعد تحديث التطبيق",Toast.LENGTH_LONG).show();
                            return;
                        }
                    }
                    chat.put("userA",left);
                    chat.put("userB",right);
                    if(!chat.has("createdAt")) chat.put("createdAt",System.currentTimeMillis());
                    dbPut("chats/"+chatId,chat.toString(),new Callback(){@Override public void done(String saved){
                        if(saved==null||saved.toLowerCase(java.util.Locale.US).contains("error")) {
                            Toast.makeText(act,"تعذر حفظ أطراف المحادثة: "+saved,Toast.LENGTH_LONG).show();
                            return;
                        }
                        addChatMembersAndOpen(chatId,username,display);
                    }});
                } catch(Exception e) {
                    Toast.makeText(act,"تعذر تجهيز المحادثة",Toast.LENGTH_SHORT).show();
                }
            }});
        }});
    }

    private void addChatMembersAndOpen(final String chatId,final String other,final String display) {
        // Private chat access is validated against the chat's userA/userB fields.
        // The membership index is only for listing chats; failure to write it must not block a valid participant.
        dbPut("members/"+chatId+"/"+enc(currentPhone),"true",new Callback(){@Override public void done(String mine){
            if(mine==null||mine.toLowerCase(java.util.Locale.US).contains("error")||mine.toLowerCase(java.util.Locale.US).contains("permission denied")){
                openPrivateChatForParticipant(chatId,display);
                return;
            }
            dbPut("members/"+chatId+"/"+enc(other),"true",new Callback(){@Override public void done(String theirs){
                openPrivateChatForParticipant(chatId,display);
            }});
        }});
    }

    private void openPrivateChatForParticipant(final String chatId,final String display) {
        dbGet("chats/"+chatId,new Callback(){@Override public void done(String raw){
            try {
                JSONObject chat=new JSONObject(raw==null||"null".equals(raw)?"{}":raw);
                String a=chat.optString("userA",""),b=chat.optString("userB","");
                if("private".equals(chat.optString("type"))&&(currentPhone.equals(a)||currentPhone.equals(b))){
                    showChatRoomAuthorized(chatId,display);
                } else {
                    Toast.makeText(act,"لا يمكن فتح المحادثة: لم يتم تأكيد أنك أحد طرفيها",Toast.LENGTH_LONG).show();
                }
            } catch(Exception e){Toast.makeText(act,"تعذر التحقق من أطراف المحادثة",Toast.LENGTH_SHORT).show();}
        }});
    }


    private void contactStoreSeller(final String product) {
        final String saved = prefs.getString("store_seller_nexo", "").trim();
        if (!saved.isEmpty()) {
            openStorePrivateChat(saved, product);
            return;
        }
        final EditText account = new EditText(act);
        account.setSingleLine(true);
        account.setInputType(InputType.TYPE_CLASS_PHONE);
        account.setHint("اسم مستخدم البائع في Nexo");
        account.setTextColor(COLOR_TEXT);
        account.setHintTextColor(COLOR_SUB);
        account.setPadding(22, 14, 22, 14);
        new AlertDialog.Builder(act)
                .setTitle("حساب البائع على Nexo")
                .setMessage("أدخل اسم مستخدم البائع في Nexo. ستُفتح محادثة داخل التطبيق.")
                .setView(account)
                .setPositiveButton("حفظ وفتح المحادثة", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        String number = account.getText().toString().trim().replace("@", "").toLowerCase(java.util.Locale.US);
                        if (!number.matches("[a-z0-9_]{3,24}") || number.equals(currentPhone)) {
                            Toast.makeText(act, "أدخل اسم مستخدم Nexo صحيحاً ومختلفاً عن حسابك", Toast.LENGTH_LONG).show();
                            return;
                        }
                        prefs.edit().putString("store_seller_nexo", number).apply();
                        openStorePrivateChat(number, product);
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }


    private void openStorePrivateChat(final String sellerPhone, final String product) {
        if (sellerPhone == null || !sellerPhone.matches("[a-z0-9_]{3,24}") || sellerPhone.equals(currentPhone)) {
            Toast.makeText(act, "اسم مستخدم البائع غير صالح", Toast.LENGTH_SHORT).show();
            return;
        }
        openUserConversation(sellerPhone, "طلب متجر · " + product);
    }


    private void showMyStoreScreen() {
        final LinearLayout root=pageRoot("متجري","إدارة المنتجات والخدمات · @"+currentPhone);
        TextView link=pageText("رابط متجرك: nexo://store/"+currentPhone);
        link.setTextColor(COLOR_PURPLE_LIGHT); root.addView(link);
        Button share=pageButton("مشاركة رابط المتجر");
        share.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){shareText("متجر @"+currentPhone+" على Nexo","nexo://store/"+currentPhone);}});
        root.addView(share);
        Button add=pageButton("＋ إضافة منتج أو خدمة"); root.addView(add);
        final LinearLayout list=new LinearLayout(act); list.setOrientation(LinearLayout.VERTICAL); root.addView(list);
        add.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){showStoreListingEditor(null,null);}});
        loadMyStoreListings(list);
        addBack(root); act.setContentView(root);
    }

    private void loadMyStoreListings(final LinearLayout list) {
        dbGet("storeListings",new Callback(){@Override public void done(String res){
            list.removeAllViews();
            try {
                if(res!=null&&!"null".equals(res)){
                    JSONObject all=new JSONObject(res); Iterator<String> it=all.keys();
                    while(it.hasNext()){
                        final String key=it.next(); final JSONObject item=all.optJSONObject(key);
                        if(item==null||!currentPhone.equals(item.optString("seller"))) continue;
                        LinearLayout card=new LinearLayout(act); card.setOrientation(LinearLayout.VERTICAL);
                        card.setPadding(16,12,16,12); card.setBackground(roundBg(COLOR_BAR,18));
                        TextView title=pageText(item.optString("title","منتج")); title.setTypeface(null,Typeface.BOLD);
                        TextView price=pageText("السعر: "+item.optString("price","غير محدد")); price.setTextColor(COLOR_PURPLE_LIGHT);
                        TextView desc=pageText(item.optString("description",""));
                        card.addView(title); card.addView(price); card.addView(desc);
                        LinearLayout actions=new LinearLayout(act); actions.setOrientation(LinearLayout.HORIZONTAL);
                        Button edit=pageButton("تعديل"); Button remove=pageButton("حذف");
                        actions.addView(edit,new LinearLayout.LayoutParams(0,-2,1)); actions.addView(remove,new LinearLayout.LayoutParams(0,-2,1));
                        card.addView(actions);
                        edit.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){showStoreListingEditor(key,item);}});
                        remove.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){
                            new AlertDialog.Builder(act).setTitle("حذف المنتج").setMessage("هل تريد حذف هذا المنتج من متجرك؟")
                                .setNegativeButton("إلغاء",null).setPositiveButton("حذف",new DialogInterface.OnClickListener(){@Override public void onClick(DialogInterface d,int w){
                                    dbDelete("storeListings/"+key,new Callback(){@Override public void done(String result){
                                        if(isDbError(result)) Toast.makeText(act,"تعذر حذف المنتج: "+result,Toast.LENGTH_LONG).show();
                                        else {Toast.makeText(act,"تم حذف المنتج",Toast.LENGTH_SHORT).show();loadMyStoreListings(list);}
                                    }});
                                }}).show();
                        }});
                        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.bottomMargin=12;
                        list.addView(card,lp);
                    }
                }
            } catch(Exception e){list.addView(pageText("تعذر تحميل منتجات متجرك: "+e.getMessage()));}
            if(list.getChildCount()==0) list.addView(pageText("متجرك فارغ حاليًا. أضف أول منتج ليظهر للزوار."));
        }});
    }

    private void showStoreListingEditor(final String key,final JSONObject existing) {
        pendingListingImageBase64=existing==null?"":existing.optString("imageBase64","");
        LinearLayout form=new LinearLayout(act);form.setOrientation(LinearLayout.VERTICAL);form.setPadding(dp(18),dp(8),dp(18),dp(8));
        final EditText title=new EditText(act);title.setHint("ماذا تعرض للبيع؟");
        final EditText desc=new EditText(act);desc.setHint("اكتب وصفًا وتفاصيل الإعلان");desc.setMinLines(2);
        final EditText price=new EditText(act);price.setHint("السعر (اختياري)");
        final EditText whatsapp=new EditText(act);whatsapp.setHint("رقم واتساب مع مفتاح الدولة (اختياري)");
        final EditText telegram=new EditText(act);telegram.setHint("يوزر تيليجرام أو رابط t.me (اختياري)");
        if(existing!=null){title.setText(existing.optString("title",""));desc.setText(existing.optString("description",""));price.setText(existing.optString("price",""));whatsapp.setText(existing.optString("whatsapp",""));telegram.setText(existing.optString("telegram",""));}
        form.addView(title);form.addView(desc);form.addView(price);
        Button photo=pageButton("＋ اختيار صورة للإعلان");
        photo.setOnClickListener(new View.OnClickListener(){@Override public void onClick(View v){
            Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT);pick.setType("image/*");pick.addCategory(Intent.CATEGORY_OPENABLE);
            try{act.startActivityForResult(pick,PICK_LISTING_IMAGE);}catch(Exception e){Toast.makeText(act,"تعذر فتح معرض الصور",Toast.LENGTH_SHORT).show();}
        }});
        form.addView(photo);
        TextView imageState=pageText(pendingListingImageBase64.isEmpty()?"لم يتم اختيار صورة":"توجد صورة محفوظة أو مختارة لهذا الإعلان");
        imageState.setTextColor(COLOR_SUB);form.addView(imageState);
        form.addView(whatsapp);form.addView(telegram);
        ScrollView sc=new ScrollView(act);sc.addView(form);
        new AlertDialog.Builder(act).setTitle(existing==null?"نشر إعلان جديد":"تعديل الإعلان").setView(sc)
            .setNegativeButton("إلغاء",null).setPositiveButton(existing==null?"نشر":"حفظ التعديلات",new DialogInterface.OnClickListener(){@Override public void onClick(DialogInterface d,int w){
                final String t=title.getText().toString().trim(),de=desc.getText().toString().trim(),p=price.getText().toString().trim();
                final String wa=whatsapp.getText().toString().trim(),tg=telegram.getText().toString().trim();
                if(t.isEmpty()||de.isEmpty()){Toast.makeText(act,"اكتب عنوان الإعلان ووصفه",Toast.LENGTH_SHORT).show();return;}
                if(wa.isEmpty()&&tg.isEmpty()){Toast.makeText(act,"أضف رقم واتساب أو حساب تيليجرام للتواصل",Toast.LENGTH_LONG).show();return;}
                try{
                    JSONObject item=existing==null?new JSONObject():new JSONObject(existing.toString());
                    item.put("seller",currentPhone);item.put("sellerName",currentName);item.put("title",t);item.put("description",de);item.put("price",p.isEmpty()?"السعر عند التواصل":p);
                    item.put("createdAt",existing==null?System.currentTimeMillis():existing.optLong("createdAt",System.currentTimeMillis()));
                    item.put("updatedAt",System.currentTimeMillis());item.put("whatsapp",wa);item.put("telegram",tg);
                    item.put("imageBase64",pendingListingImageBase64);
                    Callback done=new Callback(){@Override public void done(String result){
                        if(isDbError(result))Toast.makeText(act,"تعذر نشر الإعلان: "+result,Toast.LENGTH_LONG).show();
                        else{pendingListingImageBase64="";Toast.makeText(act,"تم نشر إعلانك",Toast.LENGTH_SHORT).show();showWhatsAppHome();}
                    }};
                    if(key==null)dbPost("storeListings",item.toString(),done);else dbPut("storeListings/"+key,item.toString(),done);
                }catch(Exception e){Toast.makeText(act,"تعذر تجهيز الإعلان",Toast.LENGTH_SHORT).show();}
            }}).show();
    }
    private void showSettingsScreen() {
        LinearLayout root = new LinearLayout(act);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(COLOR_BG);
        root.setPadding(30, 30, 30, 30);

        TextView account = pageText("الحساب: @" + currentPhone);
        account.setTextColor(COLOR_GREEN);
        root.addView(account);
        Button profile = pageButton("تعديل الاسم والنبذة");
        profile.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { showEditProfileDialog(); } });
        root.addView(profile);
        Button password = pageButton("تغيير كلمة المرور");
        password.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { showChangePasswordDialog(); } });
        root.addView(password);
        Button myStore = pageButton("إدارة متجري");
        myStore.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { showMyStoreScreen(); } });
        root.addView(myStore);

        TextView tv = new TextView(act);
        tv.setText("الإعدادات");
        tv.setTextColor(COLOR_TEXT);
        tv.setTextSize(22);
        root.addView(tv);

        final EditText name = new EditText(act);
        name.setHint("اسم التطبيق");
        name.setText(appName);
        name.setTextColor(COLOR_TEXT);
        name.setBackground(roundBg(COLOR_BAR, 40));
        name.setPadding(25, 20, 25, 20);
        root.addView(name);

        Button saveName = new Button(act);
        saveName.setText("حفظ اسم التطبيق");
        saveName.setTextColor(Color.BLACK);
        saveName.setBackground(roundBg(COLOR_GREEN, 40));
        saveName.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                appName = name.getText().toString().trim();
                prefs.edit().putString("appName", appName).apply();
                Toast.makeText(act, "تم حفظ الاسم", Toast.LENGTH_SHORT).show();
            }
        });
        root.addView(saveName);

        Button back = new Button(act);
        back.setText("رجوع");
        back.setTextColor(COLOR_TEXT);
        back.setBackgroundColor(COLOR_BAR);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showWhatsAppHome(); }
        });
        root.addView(back);

        act.setContentView(root);
    }

    private void showOwnerScreen() {
        LinearLayout root = new LinearLayout(act);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(COLOR_BG);
        root.setPadding(30, 30, 30, 30);

        TextView tv = new TextView(act);
        tv.setText("ملكية التطبيق");
        tv.setTextColor(COLOR_TEXT);
        tv.setTextSize(22);
        root.addView(tv);

        Button bUsers = new Button(act);
        bUsers.setText("إدارة المستخدمين (حظر/فك حظر)");
        bUsers.setTextColor(Color.BLACK);
        bUsers.setBackground(roundBg(COLOR_GREEN, 40));
        bUsers.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showOwnerUsersScreen(); }
        });
        root.addView(bUsers);

        Button bTemp = new Button(act);
        bTemp.setText("أرقام وهمية خاصة");
        bTemp.setTextColor(Color.BLACK);
        bTemp.setBackground(roundBg(COLOR_GREEN, 40));
        bTemp.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showOwnerTempNumbersScreen(); }
        });
        root.addView(bTemp);

        Button back = new Button(act);
        back.setText("رجوع");
        back.setTextColor(COLOR_TEXT);
        back.setBackgroundColor(COLOR_BAR);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showWhatsAppHome(); }
        });
        root.addView(back);

        act.setContentView(root);
    }

    private void showOwnerUsersScreen() {
        LinearLayout root = new LinearLayout(act);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(COLOR_BG);

        final ListView lv = new ListView(act);
        lv.setBackgroundColor(COLOR_BG);
        final List<String> rows = new ArrayList<>();
        final List<String> phones = new ArrayList<>();
        final ArrayAdapter<String> ad = new ArrayAdapter<String>(act, android.R.layout.simple_list_item_1, rows) {
            @Override public View getView(int position, View convertView, ViewGroup parent) {
                TextView tv = new TextView(act);
                tv.setText(rows.get(position));
                tv.setTextColor(COLOR_TEXT);
                tv.setPadding(30, 20, 30, 20);
                return tv;
            }
        };
        lv.setAdapter(ad);
        root.addView(lv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        loadUsers(rows, phones, ad);

        lv.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> p, View v, final int pos, long id) {
                final String ph = phones.get(pos);
                dbGet("users/" + enc(ph) + "/banned", new Callback() {
                    @Override public void done(String res) {
                        final boolean isBanned = "true".equals(res);
                        new AlertDialog.Builder(act)
                                .setTitle(ph)
                                .setMessage(isBanned ? "محظور" : "نشط")
                                .setPositiveButton(isBanned ? "فك الحظر" : "حظر", new DialogInterface.OnClickListener() {
                                    @Override public void onClick(DialogInterface d, int w) {
                                        final boolean newVal = !isBanned;
                                        dbPut("users/" + enc(ph) + "/banned", newVal ? "true" : "false", new Callback() {
                                            @Override public void done(String r) {
                                                loadUsers(rows, phones, ad);
                                            }
                                        });
                                    }
                                }).show();
                    }
                });
            }
        });

        Button back = new Button(act);
        back.setText("رجوع");
        back.setTextColor(COLOR_TEXT);
        back.setBackgroundColor(COLOR_BAR);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showOwnerScreen(); }
        });
        root.addView(back);

        act.setContentView(root);
    }

    private void loadUsers(final List<String> rows, final List<String> phones, final ArrayAdapter<String> ad) {
        dbGet("users", new Callback() {
            @Override public void done(String res) {
                rows.clear(); phones.clear();
                try {
                    if (res != null && !res.equals("null")) {
                        JSONObject obj = new JSONObject(res);
                        Iterator<String> it = obj.keys();
                        while (it.hasNext()) {
                            String k = it.next();
                            JSONObject u = obj.getJSONObject(k);
                            String ph = u.optString("phone", k);
                            boolean banned = u.optBoolean("banned", false);
                            phones.add(ph);
                            rows.add(ph + (banned ? " [محظور]" : " [نشط]"));
                        }
                    }
                    ad.notifyDataSetChanged();
                } catch (Exception e) {}
            }
        });
    }

    private void showOwnerTempNumbersScreen() {
        LinearLayout root = new LinearLayout(act);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(COLOR_BG);
        root.setPadding(30, 30, 30, 30);

        Button bGen = new Button(act);
        bGen.setText("توليد رقم وهمي");
        bGen.setTextColor(Color.BLACK);
        bGen.setBackground(roundBg(COLOR_GREEN, 40));
        bGen.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                final EditText e = new EditText(act);
                e.setHint("الرقم (+...)");
                new AlertDialog.Builder(act).setTitle("رقم وهمي جديد")
                        .setView(e)
                        .setPositiveButton("توليد", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) {
                                String num = e.getText().toString().trim();
                                if (num.isEmpty()) return;
                                final String id = "vn_" + System.currentTimeMillis();
                                final String otp = String.valueOf(100000 + (int)(Math.random() * 900000));
                                String json = "{\"number\":\"" + num + "\",\"otp\":\"" + otp + "\",\"createdAt\":" + System.currentTimeMillis() + "}";
                                dbPut("tempNumbers/" + id, json, new Callback() {
                                    @Override public void done(String r) {
                                        Toast.makeText(act, "الرمز: " + otp, Toast.LENGTH_LONG).show();
                                    }
                                });
                            }
                        }).show();
            }
        });
        root.addView(bGen);

        Button back = new Button(act);
        back.setText("رجوع");
        back.setTextColor(COLOR_TEXT);
        back.setBackgroundColor(COLOR_BAR);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showOwnerScreen(); }
        });
        root.addView(back);

        act.setContentView(root);
    }

    public interface Callback { void done(String response); }

    private String enc(String s) {
        try { return URLEncoder.encode(s, "UTF-8"); } catch (Exception e) { return s; }
    }

    private boolean isDbError(String value) {
        if(value==null)return true;
        String v=value.trim();
        return v.startsWith("ERROR:") || v.startsWith("{\"error\"") || v.contains("Permission denied") || v.contains("HTTP 401") || v.contains("HTTP 403");
    }

    private void dbGet(final String path, final Callback cb) {
        new Thread(new Runnable() {
            @Override public void run() {
                final String res = http("GET", path, null);
                ui.post(new Runnable() { @Override public void run() { cb.done(res); } });
            }
        }).start();
    }

    private void dbPut(final String path, final String json, final Callback cb) {
        new Thread(new Runnable() {
            @Override public void run() {
                final String res = http("PUT", path, json);
                ui.post(new Runnable() { @Override public void run() { cb.done(res); } });
            }
        }).start();
    }

    private void dbDelete(final String path,final Callback cb) {
        new Thread(new Runnable(){@Override public void run(){
            final String res=http("DELETE",path,null);
            ui.post(new Runnable(){@Override public void run(){cb.done(res);}});
        }}).start();
    }

    private void dbPost(final String path, final String json, final Callback cb) {
        new Thread(new Runnable() {
            @Override public void run() {
                final String res = http("POST", path, json);
                ui.post(new Runnable() { @Override public void run() { cb.done(res); } });
            }
        }).start();
    }

    private String http(String method, String path, String body) {
        String token=prefs.getString("idToken","");
        String result=performDatabaseRequest(method,path,body,token);
        if (isAuthFailure(result)) {
            if(refreshFirebaseToken()) result=performDatabaseRequest(method,path,body,prefs.getString("idToken",""));
        }
        return result;
    }

    private boolean isAuthFailure(String response) {
        if(response==null)return false;
        String x=response.toLowerCase(java.util.Locale.US);
        return x.contains("unauthorized")||x.contains("permission denied")||x.contains("invalid_token")||x.contains("token expired");
    }

    private synchronized boolean refreshFirebaseToken() {
        String refresh=prefs.getString("refreshToken","");
        if(refresh.isEmpty())return false;
        HttpURLConnection c=null;
        try {
            URL url=new URL("https://securetoken.googleapis.com/v1/token?key="+AUTH_API_KEY);
            c=(HttpURLConnection)url.openConnection();c.setRequestMethod("POST");c.setConnectTimeout(15000);c.setReadTimeout(15000);c.setDoOutput(true);
            c.setRequestProperty("Content-Type","application/x-www-form-urlencoded");
            String form="grant_type=refresh_token&refresh_token="+URLEncoder.encode(refresh,"UTF-8");
            OutputStream os=c.getOutputStream();os.write(form.getBytes("UTF-8"));os.close();
            java.io.InputStream in=c.getResponseCode()<400?c.getInputStream():c.getErrorStream();
            BufferedReader br=new BufferedReader(new InputStreamReader(in));StringBuilder out=new StringBuilder();String line;
            while((line=br.readLine())!=null)out.append(line);br.close();
            JSONObject data=new JSONObject(out.toString());String token=data.optString("id_token","");
            if(token.isEmpty())return false;
            prefs.edit().putString("idToken",token).putString("refreshToken",data.optString("refresh_token",refresh)).apply();
            return true;
        }catch(Exception e){return false;}finally{if(c!=null)c.disconnect();}
    }

    private String performDatabaseRequest(String method,String path,String body,String idToken) {
        HttpURLConnection c=null;
        try {
            String endpoint=DB_URL+path+".json";
            if(idToken!=null&&!idToken.isEmpty())endpoint+="?auth="+URLEncoder.encode(idToken,"UTF-8");
            URL url=new URL(endpoint);c=(HttpURLConnection)url.openConnection();
            c.setRequestMethod(method);c.setConnectTimeout(15000);c.setReadTimeout(15000);
            c.setRequestProperty("Content-Type","application/json");
            if(body!=null){c.setDoOutput(true);OutputStream os=c.getOutputStream();os.write(body.getBytes("UTF-8"));os.close();}
            int code=c.getResponseCode();java.io.InputStream input=code<400?c.getInputStream():c.getErrorStream();
            BufferedReader br=new BufferedReader(new InputStreamReader(input));StringBuilder out=new StringBuilder();String line;
            while((line=br.readLine())!=null)out.append(line);br.close();return out.toString();
        }catch(Exception e){return null;}finally{if(c!=null)c.disconnect();}
    }

    private static final String[][] NUMBERS = {
            {"نيجيريا", "+234", "أفريقيا", "20"}, {"تنزانيا", "+255", "أفريقيا", "22"},
            {"زيمبابوي", "+263", "أفريقيا", "22"}, {"إثيوبيا", "+251", "أفريقيا", "24"},
            {"المغرب", "+212", "أفريقيا", "24"}, {"السنغال", "+221", "أفريقيا", "24"},
            {"السودان", "+249", "أفريقيا", "24"}, {"ليسوتو", "+266", "أفريقيا", "24"},
            {"كينيا", "+254", "أفريقيا", "24"}, {"الجزائر", "+213", "أفريقيا", "24"},
            {"مصر", "+20", "أفريقيا", "26"}, {"أوغندا", "+256", "أفريقيا", "26"},
            {"جنوب أفريقيا", "+27", "أفريقيا", "26"}, {"مدغشقر", "+261", "أفريقيا", "28"},
            {"زامبيا", "+260", "أفريقيا", "28"}, {"أنغولا", "+244", "أفريقيا", "30"},
            {"غانا", "+233", "أفريقيا", "30"}, {"سريلانكا", "+94", "آسيا", "30"},
            {"بوروندي", "+257", "أفريقيا", "30"}, {"سانت فنسنت", "+1 784", "الكاريبي", "30"},
            {"إسواتيني", "+268", "أفريقيا", "30"}, {"تشاد", "+235", "أفريقيا", "32"},
            {"بوتسوانا", "+267", "أفريقيا", "32"}, {"موريشيوس", "+230", "أفريقيا", "34"},
            {"ساحل العاج", "+225", "أفريقيا", "34"}, {"الصومال", "+252", "أفريقيا", "34"},
            {"جزر القمر", "+269", "أفريقيا", "34"}, {"جيبوتي", "+253", "أفريقيا", "36"},
            {"ملاوي", "+265", "أفريقيا", "36"}, {"الغابون", "+241", "أفريقيا", "38"},
            {"سيشيل", "+248", "أفريقيا", "40"}, {"موريتانيا", "+222", "أفريقيا", "40"},
            {"برينسيب", "+239", "أفريقيا", "40"},
            {"إندونيسيا", "+62", "آسيا", "20"}, {"ميانمار", "+95", "آسيا", "20"},
            {"بنغلاديش", "+880", "آسيا", "20"}, {"الهند", "+91", "آسيا", "20"},
            {"نيبال", "+977", "آسيا", "24"}, {"الصين", "+86", "آسيا", "24"},
            {"اليمن", "+967", "آسيا", "24"}, {"سوريا", "+963", "آسيا", "24"},
            {"أفغانستان", "+93", "آسيا", "24"}, {"باكستان", "+92", "آسيا", "24"},
            {"إيران", "+98", "آسيا", "26"}, {"تايلاند", "+66", "آسيا", "30"},
            {"الأردن", "+962", "آسيا", "32"}, {"أوزبكستان", "+998", "آسيا", "32"},
            {"جورجيا", "+995", "آسيا", "34"}, {"كمبوديا", "+855", "آسيا", "34"},
            {"ماليزيا", "+60", "آسيا", "34"}, {"إسرائيل", "+972", "آسيا", "34"},
            {"اليابان", "+81", "آسيا", "36"}, {"الرأس الأخضر", "+238", "أفريقيا", "36"},
            {"فيتنام", "+84", "آسيا", "36"}, {"المالديف", "+960", "آسيا", "38"},
            {"تركيا", "+90", "آسيا", "38"}, {"هونغ كونغ", "+852", "آسيا", "40"},
            {"السعودية", "+966", "آسيا", "41"}, {"كازاخستان", "+7", "آسيا", "43"},
            {"منغوليا", "+976", "آسيا", "43"}, {"لبنان", "+961", "آسيا", "43"},
            {"قيرغيزستان", "+996", "آسيا", "36"}, {"العراق", "+964", "آسيا", "42"},
            {"بوتان", "+975", "آسيا", "42"}, {"تايوان", "+886", "آسيا", "42"},
            {"عُمان", "+968", "آسيا", "42"}, {"فلسطين", "+970", "آسيا", "49"},
            {"الإمارات", "+971", "آسيا", "52"}, {"قطر", "+974", "آسيا", "62"},
            {"الكويت", "+965", "آسيا", "66"}, {"البحرين", "+973", "آسيا", "72"},
            {"سنغافورة", "+65", "آسيا", "85"},
            {"بريطانيا", "+44", "أوروبا", "28"}, {"بولندا", "+48", "أوروبا", "28"},
            {"إيرلندا", "+353", "أوروبا", "32"}, {"النمسا", "+43", "أوروبا", "34"},
            {"فنلندا", "+358", "أوروبا", "34"}, {"التشيك", "+420", "أوروبا", "34"},
            {"كرواتيا", "+385", "أوروبا", "36"}, {"هولندا", "+31", "أوروبا", "40"},
            {"فرنسا", "+33", "أوروبا", "43"}, {"اليونان", "+30", "أوروبا", "43"},
            {"جرينلاند", "+299", "أوروبا", "43"}, {"إيطاليا", "+39", "أوروبا", "43"},
            {"بلغاريا", "+359", "أوروبا", "43"}, {"إسبانيا", "+34", "أوروبا", "39"},
            {"رومانيا", "+40", "أوروبا", "39"}, {"مالطا", "+356", "أوروبا", "39"},
            {"ليتوانيا", "+370", "أوروبا", "42"}, {"سلوفينيا", "+386", "أوروبا", "42"},
            {"ألمانيا", "+49", "أوروبا", "42"}, {"لوكسمبورغ", "+352", "أوروبا", "42"},
            {"مولدوفا", "+373", "أوروبا", "49"}, {"أوكرانيا", "+380", "أوروبا", "56"},
            {"روسيا", "+7", "أوروبا/آسيا", "56"}, {"سويسرا", "+41", "أوروبا", "59"},
            {"النرويج", "+47", "أوروبا", "72"}, {"الدنمارك", "+45", "أوروبا", "82"},
            {"بلجيكا", "+32", "أوروبا", "46"},
            {"كندا", "+1", "أمريكا الشمالية", "20"}, {"الولايات المتحدة", "+1", "أمريكا الشمالية", "20"},
            {"المكسيك", "+52", "أمريكا الشمالية", "24"}, {"جامايكا", "+1 876", "الكاريبي", "26"},
            {"بورتوريكو", "+1 787", "الكاريبي", "28"}, {"كوبا", "+53", "الكاريبي", "30"},
            {"ترينيداد", "+1 868", "الكاريبي", "32"}, {"سانت لوسيا", "+1 758", "الكاريبي", "32"},
            {"كوستاريكا", "+506", "أمريكا الوسطى", "32"}, {"غرينادا", "+1 473", "الكاريبي", "34"},
            {"دومينيكا", "+1 767", "الكاريبي", "34"}, {"الباهاماس", "+1 242", "الكاريبي", "36"},
            {"بنما", "+507", "أمريكا الوسطى", "38"}, {"هندوراس", "+504", "أمريكا الوسطى", "40"},
            {"غواتيمالا", "+502", "أمريكا الوسطى", "41"}, {"هايتي", "+509", "الكاريبي", "43"},
            {"بليز", "+501", "أمريكا الوسطى", "43"}, {"جزر كايمان", "+1 345", "الكاريبي", "43"},
            {"نيكاراغوا", "+505", "أمريكا الوسطى", "43"}, {"أنغويلا", "+1 264", "الكاريبي", "43"},
            {"السلفادور", "+503", "أمريكا الوسطى", "43"},
            {"كولومبيا", "+57", "أمريكا الجنوبية", "20"}, {"تشيلي", "+56", "أمريكا الجنوبية", "22"},
            {"الإكوادور", "+593", "أمريكا الجنوبية", "24"}, {"البرازيل", "+55", "أمريكا الجنوبية", "28"},
            {"الأرجنتين", "+54", "أمريكا الجنوبية", "34"}, {"غيانا", "+592", "أمريكا الجنوبية", "34"},
            {"فنزويلا", "+58", "أمريكا الجنوبية", "38"}, {"باراغواي", "+595", "أمريكا الجنوبية", "38"},
            {"بيرو", "+51", "أمريكا الجنوبية", "38"}, {"بوليفيا", "+591", "أمريكا الجنوبية", "40"},
            {"سورينام", "+597", "أمريكا الجنوبية", "43"},
            {"جزر سليمان", "+677", "أوقيانوسيا", "36"}, {"تونغا", "+676", "أوقيانوسيا", "38"},
            {"فيجي", "+679", "أوقيانوسيا", "40"}, {"أستراليا", "+61", "أوقيانوسيا", "46"},
            {"نيوزيلندا", "+64", "أوقيانوسيا", "46"}
    };

    private static final String[][] ACCOUNTS = {
            {"واتساب 2026-2024", "واتساب", "5"}, {"واتساب 2023-2021", "واتساب", "10"},
            {"واتساب 2020", "واتساب", "15"}, {"واتساب 2019", "واتساب", "20"},
            {"واتساب 2018", "واتساب", "25"}, {"واتساب 2017", "واتساب", "30"},
            {"واتساب 2016", "واتساب", "40"}, {"واتساب 2015", "واتساب", "50"},
            {"واتساب 2014", "واتساب", "60"}, {"واتساب 2013", "واتساب", "80"},
            {"واتساب 2012", "واتساب", "150"}, {"واتساب 2011", "واتساب", "300"},
            {"واتساب 2010", "واتساب", "700"},
            {"تيليجرام 2026-2024", "تيليجرام", "10"}, {"تيليجرام 2023-2021", "تيليجرام", "30"},
            {"تيليجرام 2020", "تيليجرام", "45"}, {"تيليجرام 2019", "تيليجرام", "60"},
            {"تيليجرام 2018", "تيليجرام", "75"}, {"تيليجرام 2017", "تيليجرام", "90"},
            {"تيليجرام 2016", "تيليجرام", "120"}, {"تيليجرام 2015", "تيليجرام", "150"},
            {"تيليجرام 2014", "تيليجرام", "180"}
    };
}