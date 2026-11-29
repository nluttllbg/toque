package com.touchpro.sensitivity.injection
import android.os.Process
import java.util.concurrent.TimeUnit

class ShellTouchService : IShellTouch.Stub() {
 override fun uid(): Int = Process.myUid()
 override fun destroy() { kotlin.system.exitProcess(0) }
 @Synchronized override fun gesture(x:Int,y:Int,endX:Int,endY:Int,duration:Int):Boolean {
   if (Process.myUid()!=2000 || listOf(x,y,endX,endY).any { it !in 0..16384 }) return false
   val command=if(x==endX && y==endY) listOf("/system/bin/input","touchscreen","tap",x.toString(),y.toString()) else listOf("/system/bin/input","touchscreen","swipe",x.toString(),y.toString(),endX.toString(),endY.toString(),duration.coerceIn(16,500).toString())
   return try {
     val process=ProcessBuilder(command).redirectErrorStream(true).start()
     if(!process.waitFor(3,TimeUnit.SECONDS)){process.destroyForcibly();false} else process.exitValue()==0
   } catch(e:Exception){false}
 }
}
