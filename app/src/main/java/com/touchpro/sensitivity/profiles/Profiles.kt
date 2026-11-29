package com.touchpro.sensitivity.profiles
import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
private val Context.store by preferencesDataStore("profiles")
data class Profile(val x:Float=1f,val y:Float=1f,val fx:Float=1f,val fy:Float=1f,val size:Float=64f,val alpha:Float=.7f,val px:Float=20f,val py:Float=100f,val bx:Float=200f,val by:Float=200f,val tx:Float=200f,val ty:Float=200f) {
 fun values()=listOf(x,y,fx,fy,size,alpha,px,py,bx,by,tx,ty)
}
class Profiles(private val context:Context) {
 suspend fun load(id:String):Profile { val p=context.store.data.first(); val d=Profile().values(); val v=d.mapIndexed { i,f -> p[floatPreferencesKey("$id.$i")] ?: f }; return Profile(v[0],v[1],v[2],v[3],v[4],v[5],v[6],v[7],v[8],v[9],v[10],v[11]) }
 suspend fun save(id:String,p:Profile){ context.store.edit { s -> p.values().forEachIndexed { i,v -> s[floatPreferencesKey("$id.$i")]=v } } }
}
