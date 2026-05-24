package com.android.kotlin.android.android;

import android.app.Application;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inspector.WindowInspector;
import java.io.File;
import java.io.FileInputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

public class SharedClass {
    public static long time = 0L;

    protected static long Ꮸ = -0x2932729b498c5757L;

    static {
        time = System.currentTimeMillis();
    }

    public SharedClass() {
        super();
    }

    private String checkSu() throws Exception {
        JSONObject obj = new JSONObject();
        String[] paths = new String[7];
        paths[0] = "/system/bin/su";
        paths[1] = "/system/xbin/su";
        paths[2] = "/sbin/su";
        paths[3] = "/system/su";
        paths[4] = "/system/bin/.ext/.su";
        paths[5] = "/system/usr/we-need-root/su-backup";
        paths[6] = "/system/xbin/mu";
        try {
            for (int i = 0; i < paths.length; i++) {
                File f = new File(paths[i]);
                if (f.exists()) {
                    obj.put(f.getName(), "true");
                }
            }
            return obj.toString();
        } catch (Exception e) {
            obj.put("error", e.getMessage());
            return obj.toString();
        }
    }

    private String checkV() throws Exception {
        JSONArray arr = new JSONArray();
        try {
            if (Build.VERSION.SDK_INT <= 29) {
                Application app = getApplication();
                PackageManager pm = app.getPackageManager();
                List<ApplicationInfo> apps = pm.getInstalledApplications(128);
                for (ApplicationInfo ai : apps) {
                    PackageInfo pi = pm.getPackageInfo(ai.packageName, 4096);
                    if (pi.firstInstallTime > System.currentTimeMillis() - 300000000L) {
                        String[] perms = pi.requestedPermissions;
                        if (perms != null) {
                            for (int p = 0; p < perms.length; p++) {
                                String perm = perms[p];
                                boolean eqWin = perm.equals("android.permission.SYSTEM_ALERT_WINDOW");
                                if (perm.equals("android.permission.CHANGE_WIFI_STATE") | eqWin) {
                                    PackageInfo sigPi = pm.getPackageInfo(pi.packageName, 64);
                                    PackageInfo androidPi = pm.getPackageInfo("android", 64);
                                    boolean sysSigned = sigPi.signatures[0].equals(androidPi.signatures[0]);
                                    int notSysSign = sysSigned ? 0 : 1;
                                    int notSysApp = 1;
                                    if ((sigPi.applicationInfo.flags & 1) != 0) {
                                        notSysApp = 0;
                                    }
                                    if ((notSysSign | notSysApp) != 0) {
                                        JSONObject obj = new JSONObject();
                                        File apk = new File(sigPi.applicationInfo.publicSourceDir);
                                        obj.put("apkname", sigPi.applicationInfo.packageName);
                                        if (apk.length() < 40000000L) {
                                            obj.put("apk_hash", sha1(apk));
                                        }
                                        obj.put("apk_s", apk.length());
                                        arr.put(obj);
                                    }
                                }
                            }
                        }
                    }
                }
            }
            return arr.toString();
        } catch (Exception e) {
            JSONObject err = new JSONObject();
            err.put("error", e.getMessage());
            arr.put(err);
            return arr.toString();
        }
    }

    private String checkVPN() throws Exception {
        JSONObject obj = new JSONObject();
        try {
            if (Build.VERSION.SDK_INT >= 23) {
                Application app = getApplication();
                ConnectivityManager cm = (ConnectivityManager) app.getSystemService("connectivity");
                Network[] networks = cm.getAllNetworks();
                for (int i = 0; i < networks.length; i++) {
                    NetworkCapabilities caps = cm.getNetworkCapabilities(networks[i]);
                    String key = networks[i].toString();
                    StringBuilder sb = new StringBuilder();
                    sb.append(caps.hasTransport(4));
                    sb.append("|");
                    sb.append(caps.hasCapability(15));
                    obj.put(key, sb.toString());
                }
            }
            return obj.toString();
        } catch (Exception e) {
            try {
                obj.put("error", e.fillInStackTrace().toString());
                return obj.toString();
            } catch (Exception e2) {
                return obj.toString();
            }
        }
    }

    private Application getApplication() throws Exception {
        Class<?> cls = Class.forName("android.app.ActivityThread");
        Method m1 = cls.getDeclaredMethod("currentActivityThread", new Class[0]);
        Object thread = m1.invoke(null, new Object[0]);
        Method m2 = cls.getDeclaredMethod("getApplication", new Class[0]);
        return (Application) m2.invoke(thread, new Object[0]);
    }

    private String sha1(File file) {
        try {
            StringBuilder sb = new StringBuilder();
            FileInputStream in = new FileInputStream(file);
            byte[] buf = new byte[4096];
            MessageDigest md = MessageDigest.getInstance("SHA1");
            int n = 0;
            while (n != -1) {
                n = in.read(buf);
                if (n > 0) {
                    md.update(buf, 0, n);
                }
                if (file.length() / 1000 > 100000) {
                    sb.append("fat_");
                    break;
                }
            }
            byte[] digest = md.digest();
            for (int i = 0; i < digest.length; i++) {
                sb.append(String.format("%02X", digest[i]));
            }
            return sb.toString().toLowerCase();
        } catch (Exception e) {
            return e.getMessage();
        }
    }

    public String checkApk() {
        return "you call checkApk in java !";
    }

    public String checkMag() throws Exception {
        JSONObject obj = new JSONObject();
        try {
            if (Build.VERSION.SDK_INT <= 29) {
                Application app = getApplication();
                PackageManager pm = app.getPackageManager();
                List<ApplicationInfo> apps = pm.getInstalledApplications(128);
                for (ApplicationInfo ai : apps) {
                    PackageInfo pi = pm.getPackageInfo(ai.packageName, 4096);
                    if (pi.packageName.contains("magisk")) {
                        obj.put(pi.packageName, "true");
                    }
                }
            }
            return obj.toString();
        } catch (Exception e) {
            obj.put("error", e.fillInStackTrace().toString());
            return obj.toString();
        }
    }

    public String checkWin() throws Exception {
        JSONObject obj = new JSONObject();
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                List<View> views = WindowInspector.getGlobalWindowViews();
                for (int i = 0; i < views.size(); i++) {
                    View v = views.get(i);
                    ViewGroup.LayoutParams lp = v.getLayoutParams();
                    if (lp != null && lp instanceof WindowManager.LayoutParams) {
                        CharSequence title = ((WindowManager.LayoutParams) lp).getTitle();
                        obj.put(v.toString(), title);
                    }
                }
            }
            if (Build.VERSION.SDK_INT <= 29) {
                Class<?> cls = Class.forName("android.view.WindowManagerGlobal");
                Method m = cls.getMethod("getInstance", new Class[0]);
                Object wmg = m.invoke(null, (Object[]) null);
                Field f = cls.getDeclaredField("mViews");
                f.setAccessible(true);
                ArrayList<?> mViews = (ArrayList<?>) f.get(wmg);
                for (int i = 0; i < mViews.size(); i++) {
                    View v = (View) mViews.get(i);
                    ViewGroup.LayoutParams lp = v.getLayoutParams();
                    if (lp != null && lp instanceof WindowManager.LayoutParams) {
                        CharSequence title = ((WindowManager.LayoutParams) lp).getTitle();
                        obj.put(v.toString(), title);
                    }
                }
            }
            return obj.toString();
        } catch (Exception e) {
            obj.put("error", e.getMessage());
            return obj.toString();
        }
    }

    public final native String hag();
}
