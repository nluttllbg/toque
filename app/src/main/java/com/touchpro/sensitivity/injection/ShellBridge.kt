package com.touchpro.sensitivity.injection
import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import rikka.shizuku.Shizuku

object ShellBridge {
 private val state=MutableStateFlow("Aguardando Shizuku")
 val status=state.asStateFlow()
 private val main=Handler(Looper.getMainLooper())
 private val scope=CoroutineScope(SupervisorJob()+Dispatchers.IO)
 private var initialized=false
 private var binding=false
 private var app:Context?=null
 private var remote:IShellTouch?=null
 private val connection=object:ServiceConnection{
   override fun onServiceConnected(name:ComponentName?,binder:IBinder?){
     binding=false
     remote=IShellTouch.Stub.asInterface(binder)
     state.value=if(remote!=null) "Shell conectado" else "Falha na conexão"
   }
   override fun onServiceDisconnected(name:ComponentName?){remote=null;binding=false;state.value="Shell desconectado"}
 }
 private val received=Shizuku.OnBinderReceivedListener { main.post { refresh() } }
 private val dead=Shizuku.OnBinderDeadListener { main.post { remote=null;binding=false;state.value="Inicie Shizuku" } }
 private val permission=Shizuku.OnRequestPermissionResultListener { _,result -> main.post { if(result==PackageManager.PERMISSION_GRANTED) refresh() else state.value="Permissão negada" } }
 fun connect(context:Context){
   app=context.applicationContext
   if(!initialized){initialized=true;Shizuku.addBinderReceivedListenerSticky(received);Shizuku.addBinderDeadListener(dead);Shizuku.addRequestPermissionResultListener(permission)}
   refresh()
 }
 fun authorize(context:Context){
   connect(context)
   try { if(Shizuku.pingBinder() && Shizuku.checkSelfPermission()!=PackageManager.PERMISSION_GRANTED) Shizuku.requestPermission(100) else refresh() } catch(e:Exception){state.value="Inicie Shizuku"}
 }
 private fun refresh(){
   try {
     if(!Shizuku.pingBinder()){remote=null;binding=false;state.value="Inicie Shizuku";return}
     if(Shizuku.checkSelfPermission()!=PackageManager.PERMISSION_GRANTED){state.value="Autorizar Shizuku";return}
     if(Shizuku.getUid()!=2000){remote=null;state.value="Inicie Shizuku via ADB, não root";return}
     if(remote?.asBinder()?.isBinderAlive==true){state.value="Shell conectado";return}
     if(binding)return
     val context=app?:return
     val args=Shizuku.UserServiceArgs(ComponentName(context,ShellTouchService::class.java)).daemon(false).processNameSuffix("touch_shell").debuggable(false).version(2)
     binding=true;state.value="Conectando Shell"
     Shizuku.bindUserService(args,connection)
     main.postDelayed({if(binding){binding=false;state.value="Conexão pendente: tente novamente"}},8000)
   }catch(e:Exception){binding=false;state.value="Erro Shizuku"}
 }
 fun ready()=remote?.asBinder()?.isBinderAlive==true
 fun send(x:Float,y:Float,ex:Float,ey:Float,duration:Long,done:(Boolean)->Unit){
   val service=remote
   scope.launch {
     val ok=try{service?.gesture(x.toInt(),y.toInt(),ex.toInt(),ey.toInt(),duration.toInt())==true}catch(e:Exception){false}
     withContext(Dispatchers.Main){done(ok)}
   }
 }
}
