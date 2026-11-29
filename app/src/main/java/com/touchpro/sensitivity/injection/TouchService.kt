package com.touchpro.sensitivity.injection
import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
class TouchService:AccessibilityService(){
 companion object { var instance:TouchService?=null; private set }
 private var busy=false
 override fun onServiceConnected(){ instance=this }
 override fun onDestroy(){ instance=null; super.onDestroy() }
 override fun onAccessibilityEvent(event:AccessibilityEvent?){}
 override fun onInterrupt(){}
 fun send(x:Float,y:Float,ex:Float,ey:Float,duration:Long,done:()->Unit){
 if(busy){done();return}; busy=true
 val path=Path().apply { moveTo(x,y); if(x!=ex || y!=ey) lineTo(ex,ey) }
 val gesture=GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path,0,duration.coerceAtLeast(1))).build()
 val callback=object:GestureResultCallback(){ override fun onCompleted(g:GestureDescription?){busy=false;done()}; override fun onCancelled(g:GestureDescription?){busy=false;done()} }
 if(!dispatchGesture(gesture,callback,null)){busy=false;done()}
 }
}
