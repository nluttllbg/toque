package com.touchpro.sensitivity
import android.content.*
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.touchpro.sensitivity.overlay.PanelService
import com.touchpro.sensitivity.injection.ShellBridge
class HomeModel:ViewModel(){ var search by mutableStateOf(""); var choosing by mutableStateOf(false) }
class MainActivity:ComponentActivity(){
 private var refresh by mutableIntStateOf(0)
 override fun onResume(){super.onResume();ShellBridge.connect(applicationContext);refresh++}
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);ShellBridge.connect(applicationContext);setContent { MaterialTheme { val vm:HomeModel=viewModel(); val tick=refresh; val overlay=Settings.canDrawOverlays(this); val shellState by ShellBridge.status.collectAsState(); val access=shellState=="Shell conectado"
 val apps=remember(tick){packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0).distinctBy{it.activityInfo.packageName}.filter{it.activityInfo.packageName!=packageName}.sortedBy{it.loadLabel(packageManager).toString().lowercase()}}
 Column(Modifier.fillMaxSize().padding(20.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
 Text("Touch Pro Shell",style=MaterialTheme.typography.headlineMedium)
 Button(onClick={startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:$packageName")))}){Text("Sobreposição: ${if(overlay) "ativa" else "ativar"}")}
 Button(onClick={ShellBridge.authorize(applicationContext)}){Text("Shizuku: $shellState")}
 Button(onClick={val i=packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api"); if(i!=null) startActivity(i) else startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://shizuku.rikka.app/download/")))}){Text("Abrir Shizuku")}
 Text("Inicie Shizuku via depuração sem fio ou ADB. Não é necessária acessibilidade.")
 Button(onClick={vm.choosing=true},enabled=overlay && access){Text("Escolher jogo")}
 Button(onClick={stopService(Intent(this@MainActivity,PanelService::class.java))}){Text("Encerrar painel")}
 Text("Modo experimental: gestos são enviados após soltar o dedo.")
 if(vm.choosing){ OutlinedTextField(vm.search,{vm.search=it},label={Text("Buscar")}); LazyColumn { items(apps.filter{it.loadLabel(packageManager).toString().contains(vm.search,true)}){ app -> TextButton(onClick={ val id=app.activityInfo.packageName; val launch=packageManager.getLaunchIntentForPackage(id); if(launch!=null){startForegroundService(Intent(this@MainActivity,PanelService::class.java).putExtra("game",id));startActivity(launch)} }){Text(app.loadLabel(packageManager).toString())} } } }
 }
 } } }
}
