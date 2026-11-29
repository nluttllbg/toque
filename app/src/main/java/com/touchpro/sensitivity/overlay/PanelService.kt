package com.touchpro.sensitivity.overlay
import android.app.*
import android.content.Intent
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.*
import android.widget.*
import com.touchpro.sensitivity.profiles.*
import com.touchpro.sensitivity.injection.ShellBridge
import kotlinx.coroutines.*
class PanelService:Service(){
 private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
 private lateinit var wm:WindowManager
 private lateinit var repo:Profiles
 private var profile=Profile(); private var game=""; private var panel:LinearLayout?=null; private var fire:TextView?=null; private var capture:View?=null; private var enabled=false; private var edit=false; private var sending=false; private var collapsed=false
 private fun dp(n:Float)=(n*resources.displayMetrics.density).toInt()
 private fun params(w:Int,h:Int,x:Int=0,y:Int=0)=WindowManager.LayoutParams(w,h,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT).apply{gravity=Gravity.TOP or Gravity.LEFT;this.x=x;this.y=y}
 override fun onBind(i:Intent?):IBinder?=null
 override fun onCreate(){super.onCreate();wm=requireNotNull(getSystemService(WindowManager::class.java));repo=Profiles(this); val nm=requireNotNull(getSystemService(NotificationManager::class.java));nm.createNotificationChannel(NotificationChannel("panel","Painel",NotificationManager.IMPORTANCE_LOW)); val stop=PendingIntent.getService(this,1,Intent(this,PanelService::class.java).setAction("stop"),PendingIntent.FLAG_IMMUTABLE);startForeground(1,Notification.Builder(this,"panel").setSmallIcon(android.R.drawable.ic_menu_manage).setContentTitle("Touch Pro ativo").addAction(Notification.Action.Builder(null,"Encerrar",stop).build()).build())}
 override fun onStartCommand(i:Intent?,flags:Int,startId:Int):Int{if(i?.action=="stop"){stopSelf();return START_NOT_STICKY}; val id=i?.getStringExtra("game")?:return START_NOT_STICKY;scope.launch{removeAll();game=id;enabled=false;profile=repo.load(id);build()};return START_NOT_STICKY}
 private fun save(){val id=game;val p=profile;scope.launch{repo.save(id,p)}}
 private fun remove(v:View?){if(v!=null && v.isAttachedToWindow)wm.removeView(v)}
 private fun removeAll(){remove(panel);remove(fire);remove(capture);panel=null;fire=null;capture=null}
 private fun rebuild(){removeAll();build()}
 private fun build(){
 if(enabled){val c=View(this).apply{setOnTouchListener(gesture(false))};capture=c;wm.addView(c,params(-1,-1))}
 val f=TextView(this).apply{text="TIRO";gravity=Gravity.CENTER;setTextColor(-1);setBackgroundColor(0xffa83232.toInt());alpha=profile.alpha;};fire=f;f.setOnTouchListener(if(edit)drag(f,true) else gesture(true));wm.addView(f,params(dp(profile.size),dp(profile.size),profile.bx.toInt(),profile.by.toInt()))
 val p=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(8f),dp(4f),dp(8f),dp(4f));setBackgroundColor(0xee20252c.toInt())};panel=p
 val header=TextView(this).apply{text="Touch Pro • arraste aqui";setTextColor(-1);setPadding(0,12,0,12)};p.addView(header);header.setOnTouchListener(drag(p,false))
 fun button(label:String,action:()->Unit){p.addView(Button(this).apply{text=label;setOnClickListener{action()}})}
 button(if(collapsed) "Expandir" else "Recolher"){collapsed=!collapsed;rebuild()}
 if(!collapsed){
 val scroll=ScrollView(this);val body=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};scroll.addView(body);p.addView(scroll,LinearLayout.LayoutParams(-1,dp(300f)))
 fun slider(label:String,value:Float,min:Float,max:Float,step:Float,update:(Float)->Unit){val t=TextView(this).apply{setTextColor(-1);text="$label: $value"};body.addView(t);body.addView(SeekBar(this).apply{this.max=((max-min)/step).toInt();progress=((value-min)/step).toInt();setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{override fun onStartTrackingTouch(s:SeekBar?){};override fun onStopTrackingTouch(s:SeekBar?){save();rebuild()};override fun onProgressChanged(s:SeekBar?,v:Int,user:Boolean){if(user){val n=min+v*step;update(n);t.text="$label: %.1f".format(n)}}})})}
 slider("Giro X",profile.x,.1f,10f,.1f){profile=profile.copy(x=it)};slider("Giro Y",profile.y,.1f,10f,.1f){profile=profile.copy(y=it)};slider("Tiro X",profile.fx,.1f,10f,.1f){profile=profile.copy(fx=it)};slider("Tiro Y",profile.fy,.1f,10f,.1f){profile=profile.copy(fy=it)};slider("Tamanho",profile.size,32f,120f,1f){profile=profile.copy(size=it)};slider("Opacidade",profile.alpha,.2f,1f,.1f){profile=profile.copy(alpha=it)}
 button(if(enabled) "Desativar captura" else "Ativar captura Shell"){if(enabled || ShellBridge.ready()){enabled=!enabled;rebuild()}else Toast.makeText(this@PanelService,"Conecte Shizuku primeiro",Toast.LENGTH_SHORT).show()};button(if(edit) "Concluir posição" else "Mover tiro / definir alvo"){edit=!edit;rebuild()};button("Restaurar padrão"){profile=Profile();save();rebuild()};button("Duplicar para backup"){scope.launch{repo.save("$game.backup",profile);Toast.makeText(this@PanelService,"Backup salvo",Toast.LENGTH_SHORT).show()}};button("Restaurar backup"){scope.launch{profile=repo.load("$game.backup");save();rebuild()}};button("Encerrar"){stopSelf()}
 };wm.addView(p,params(dp(250f),-2,profile.px.toInt(),profile.py.toInt()))
 }
 private fun drag(v:View,isFire:Boolean):View.OnTouchListener {var x=0f;var y=0f;var ox=0;var oy=0;return View.OnTouchListener{_,e->val lp=v.layoutParams as WindowManager.LayoutParams;when(e.actionMasked){MotionEvent.ACTION_DOWN->{x=e.rawX;y=e.rawY;ox=lp.x;oy=lp.y};MotionEvent.ACTION_MOVE->{lp.x=(ox+e.rawX-x).toInt().coerceIn(0,(resources.displayMetrics.widthPixels-v.width).coerceAtLeast(0));lp.y=(oy+e.rawY-y).toInt().coerceIn(0,(resources.displayMetrics.heightPixels-v.height).coerceAtLeast(0));wm.updateViewLayout(v,lp)};MotionEvent.ACTION_UP->{profile=if(isFire)profile.copy(bx=lp.x.toFloat(),by=lp.y.toFloat(),tx=lp.x+v.width/2f,ty=lp.y+v.height/2f)else profile.copy(px=lp.x.toFloat(),py=lp.y.toFloat());save()}};true}}
 private fun gesture(isFire:Boolean):View.OnTouchListener{var sx=0f;var sy=0f;var start=0L;return View.OnTouchListener{v,e->if(isFire && edit)return@OnTouchListener false;when(e.actionMasked){MotionEvent.ACTION_DOWN->{sx=e.rawX;sy=e.rawY;start=e.eventTime};MotionEvent.ACTION_UP->{if(!sending){if(ShellBridge.ready()){val x=if(isFire)profile.tx else sx;val y=if(isFire)profile.ty else sy;val ex=(x+(e.rawX-sx)*(if(isFire)profile.fx else profile.x)).coerceIn(0f,(resources.displayMetrics.widthPixels-1).toFloat());val ey=(y+(e.rawY-sy)*(if(isFire)profile.fy else profile.y)).coerceIn(0f,(resources.displayMetrics.heightPixels-1).toFloat());val duration=(e.eventTime-start).coerceIn(16L,500L);sending=true;listOfNotNull(panel,fire,capture).forEach{it.visibility=View.INVISIBLE};v.postDelayed({if(sending)ShellBridge.send(x,y,ex,ey,duration){ok->if(!ok){enabled=false;Toast.makeText(this@PanelService,"Falha no Shell Shizuku",Toast.LENGTH_SHORT).show()};sending=false;if(!ok) rebuild() else listOfNotNull(panel,fire,capture).forEach{it.visibility=View.VISIBLE}}},48)}}}};true}}
 override fun onDestroy(){sending=false;removeAll();scope.cancel();super.onDestroy()}
}
