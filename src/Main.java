package in.novacraft.novagps;
import android.app.*;
import android.os.*;
import android.provider.Settings;
import android.location.*;
import android.content.*;
import android.webkit.*;
import android.view.*;
import android.net.Uri;
import java.io.*;
import java.util.*;
import org.json.*;
import static android.Manifest.permission.*;

public class Main extends Activity {
    WebView web;
    boolean visible;
    protected void onStart(){super.onStart();visible=true;}
    protected void onStop(){visible=false;super.onStop();}
    String output;
    final String home="https://appassets.androidplatform.net/";
    protected void onCreate(Bundle b){
        super.onCreate(b);
        Controls.manager(this);
        web=new WebView(this);
        setContentView(web);
        web.setOnApplyWindowInsetsListener((v,w)->{
            v.setPadding(w.getSystemWindowInsetLeft(),w.getSystemWindowInsetTop(),w.getSystemWindowInsetRight(),w.getSystemWindowInsetBottom());
            return w;
        });
        WebSettings s=web.getSettings();
        s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);s.setAllowContentAccess(false);
        s.setUserAgentString(s.getUserAgentString()+" NovaGPS/1.5 (github.com/shivam100-coder/NovaGPS-)");
        web.addJavascriptInterface(new Bridge(),"Phone");
        web.setWebViewClient(new WebViewClient(){
            public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){
                String url=r.getUrl().toString();
                if(url.startsWith("https://www.openstreetmap.org/")||url.startsWith("https://leafletjs.com/"))
                    try{startActivity(new Intent(Intent.ACTION_VIEW,r.getUrl()));}catch(Exception ignored){}
                return true;
            }
            public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){
                String u=r.getUrl().toString();
                if(u.startsWith("https://tile.openstreetmap.org/"))return null;
                if(u.startsWith(home))try{
                    String file=u.substring(home.length());
                    String type=file.endsWith(".js")?"application/javascript":file.endsWith(".css")?"text/css":"text/html";
                    return new WebResourceResponse(type,"utf-8",getAssets().open(file));
                }catch(Exception ignored){}
                return new WebResourceResponse("text/plain","utf-8",null);
            }
        });
        web.loadUrl(home+"index.html");
    }
    void send(String fn,String arg){runOnUiThread(()->{if(!isDestroyed())web.evaluateJavascript(fn+"("+JSONObject.quote(arg)+")",null);});}
    void msg(String s){send("notice",s);}
    boolean granted(String p){return checkSelfPermission(p)==0;}
    boolean mock(){return getSystemService(AppOpsManager.class).checkOpNoThrow("android:mock_location",android.os.Process.myUid(),getPackageName())==AppOpsManager.MODE_ALLOWED;}
    boolean gps(){return getSystemService(LocationManager.class).isProviderEnabled("gps");}
    boolean notif(){return Build.VERSION.SDK_INT<33||granted(POST_NOTIFICATIONS);}
    void share(String cmd,String raw) throws JSONException {
        JSONArray coordinates=new JSONArray(raw);
        String url=Pin.link(coordinates.getDouble(0),coordinates.getDouble(1));
        if(cmd.equals("preview")){
            startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));
            return;
        }
        Intent intent=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,url);
        if(!cmd.equals("other")){
            intent.setPackage(cmd.equals("business")?"com.whatsapp.w4b":"com.whatsapp");
            try{startActivity(intent);return;}
            catch(ActivityNotFoundException ex){intent.setPackage(null);}
        }
        startActivity(Intent.createChooser(intent,"Share selected map pin"));
    }

    void testPoint(Engine engine){
        if(engine==null || engine.track.points.length!=1){send("testResult","Start a single pin first.");return;}
        if(!granted(ACCESS_FINE_LOCATION)){send("testResult","Allow precise location in App settings and retry.");return;}
        final Track target=engine.track;
        try{
            com.google.android.gms.location.CurrentLocationRequest request=
                new com.google.android.gms.location.CurrentLocationRequest.Builder()
                    .setMaxUpdateAgeMillis(0).setDurationMillis(10000)
                    .setPriority(com.google.android.gms.location.Priority.PRIORITY_HIGH_ACCURACY).build();
            com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(this)
                .getCurrentLocation(request,null).addOnCompleteListener(task->{
                    if(engine!=Engine.active || target!=engine.track){send("testResult","Pin changed. Test again.");return;}
                    Location fix=task.isSuccessful()?task.getResult():null;
                    if(fix==null){send("testResult","No fresh reading. Check Google Play services and retry.");return;}
                    if(!fix.isFromMockProvider()){send("testResult","Non-mock location received. Your real location could be shared.");return;}
                    float[] distance=new float[1];
                    Location.distanceBetween(target.lat,target.lon,fix.getLatitude(),fix.getLongitude(),distance);
                    send("testResult",String.format(Locale.US,"%s • %.1f m from pin. This checks Google Play services only.",
                        distance[0]<=5?"Fresh mock match":"Different mock position",distance[0]));
                });
        }catch(RuntimeException | LinkageError ex){send("testResult","Test unavailable. Check Google Play services.");}
    }
    public class Bridge{
        @JavascriptInterface public void poll(){runOnUiThread(()->{
            try{
                JSONObject o=new JSONObject().put("mock",mock()).put("gps",gps()).put("loc",granted(ACCESS_FINE_LOCATION)||granted(ACCESS_COARSE_LOCATION)).put("notify",notif());
                Engine e=Engine.active;
                PowerManager pm=getSystemService(PowerManager.class);
                SharedPreferences prefs=getSharedPreferences("state",0);
                NotificationManager nm=getSystemService(NotificationManager.class);
                o.put("optimized",!pm.isIgnoringBatteryOptimizations(getPackageName())).put("saver",pm.isPowerSaveMode())
                 .put("alerts",nm.areNotificationsEnabled()&&nm.getNotificationChannel("session").getImportance()!=0)
                 .put("shortcut",prefs.getString("description",""))
                 .put("summary",prefs.getBoolean("running",false)&&e==null?"Previous service interrupted":prefs.getString("summary","No sessions yet"));
                o.put("restoring",Restore.busy).put("restored",Restore.status);
                if(e!=null)e.report(o);
                if(e!=null)o.put("providers",e.providers.report()).put("fused",e.fused.label()).put("pos",new JSONArray().put(e.track.lat).put(e.track.lon)).put("paused",e.paused).put("done",e.track.done);
                send("statusUpdate",o.toString());
                if(!Engine.error.isEmpty()){msg(Engine.error);Engine.error="";}
            }catch(Exception ex){msg("Check Android settings");}
        });}
        @JavascriptInterface public String session(){return getSharedPreferences("state",0).getString("session","");}
        @JavascriptInterface public void action(String cmd,String value){runOnUiThread(()->{
            try{
                Intent service=new Intent(Main.this,Engine.class);
                Engine e=Engine.active;
                switch(cmd){
                    case "whatsapp":case "business":case "other":case "preview":share(cmd,value);break;
                    case "real":Restore.start(Main.this);break;
                    case "testPoint":testPoint(e);break;
                    case "loc":requestPermissions(new String[]{ACCESS_FINE_LOCATION,ACCESS_COARSE_LOCATION},1);break;
                    case "notify":if(!notif())requestPermissions(new String[]{POST_NOTIFICATIONS},2);break;
                    case "gps":startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));break;
                    case "mock":startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS));break;
                    case "settings":startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));break;
                    case "start":
                        if(Restore.busy){msg("Wait for the location check to finish");return;}
                        if(!mock()||!gps()||!(granted(ACCESS_FINE_LOCATION)||granted(ACCESS_COARSE_LOCATION))){msg("Complete setup first");return;}
                        if(e!=null)return;
                        getSharedPreferences("state",0).edit().putString("session",value).apply();
                        startForegroundService(service);break;
                    case "stop":stopService(service);break;
                    case "pause":if(e!=null)e.pause(!e.paused);break;
                    case "timer":
                        if(e!=null){e.stats.timer(SystemClock.elapsedRealtime(),Integer.parseInt(value));e.schedule();e.refresh();}
                        break;
                    case "battery":
                        try{startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));}
                        catch(ActivityNotFoundException ex){startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));}
                        break;
                    case "alerts":
                        if(!notif())requestPermissions(new String[]{POST_NOTIFICATIONS},2);
                        else startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));
                        break;
                    case "shortcut":
                        if(e!=null)return;
                        if(!Controls.enabled(Main.this)){msg("Allow session notifications first");return;}
                        JSONObject saved=new JSONObject(value);
                        int count=saved.getJSONArray("points").length();
                        String desc=(count>1?"Route • "+count+" points":"Saved pin")+" • "+(saved.getInt("timer")==0?"No timer":saved.getInt("timer")+" min");
                        getSharedPreferences("state",0).edit().putString("shortcut",value).putString("description",desc).apply();
                        Controls.ready(Main.this,desc);
                        msg("Start is ready in your notifications");
                        break;
                    case "unpin":
                        getSharedPreferences("state",0).edit().remove("shortcut").remove("description").apply();
                        getSystemService(NotificationManager.class).cancel(8);
                        msg("Start shortcut removed");break;
                    case "move":if(e!=null && !e.paused && e.track.points.length==1){
                        JSONArray a=new JSONArray(value);
                        e.track=new Track(new double[][]{{a.getDouble(0),a.getDouble(1)}},false);
                    }break;
                    case "export":output=value;startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/gpx+xml").putExtra(Intent.EXTRA_TITLE,"NovaGPS.gpx"),4);break;
                    case "import":startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),3);break;
                }
            }catch(Exception ex){msg("Open Android settings manually or check permissions");}
        });}
        @JavascriptInterface public void search(String name){
            new Thread(()->{
                try{
                    List<Address> results=new Geocoder(Main.this).getFromLocationName(name,6);
                    JSONArray a=new JSONArray();
                    for(Address r:results)if(r.hasLatitude()&&r.hasLongitude())a.put(new JSONArray().put(r.getLatitude()).put(r.getLongitude()).put(r.getAddressLine(0)));
                    send("results",a.toString());
                }catch(Exception ex){msg("Search unavailable. Enter latitude, longitude instead.");}
            }).start();
        }
    }
    protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        if(result!=RESULT_OK||data==null)return;
        Uri uri=data.getData();
        if(uri==null||!"content".equals(uri.getScheme()))return;
        new Thread(()->{
            try{
                if(code==3)try(InputStream stream=getContentResolver().openInputStream(uri)){
                    ByteArrayOutputStream out=new ByteArrayOutputStream();
                    byte[] buf=new byte[8192];int n;
                    while((n=stream.read(buf))!=-1){out.write(buf,0,n);if(out.size()>3000000)throw new IOException();}
                    send("loadGpx",out.toString("UTF-8"));
                }else if(code==4)try(OutputStream os=getContentResolver().openOutputStream(uri,"wt")){
                    os.write(output.getBytes("UTF-8"));msg("GPX saved");
                }
            }catch(Exception ex){msg("File error • Choose a GPX under 3 MB");}
        }).start();
    }
    public void onBackPressed(){web.evaluateJavascript("dismiss()",r->{if(!"true".equals(r))moveTaskToBack(true);});}
}
