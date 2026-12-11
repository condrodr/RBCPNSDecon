
package id.rbdecon.study
import android.app.*
import android.content.*
import android.database.sqlite.*
import android.graphics.*
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.*
import android.view.*
import android.webkit.*
import android.widget.*
import org.json.*
import java.io.File
import kotlin.math.*

private fun JSONArray.rows()=(0 until length()).map{getJSONArray(it)}
private fun JSONArray.objs()=(0 until length()).map{getJSONObject(it)}
private fun JSONArray.strs()=(0 until length()).map{getString(it)}
private fun JSONArray.nums()=(0 until length()).map{getInt(it)}
class Store(c:Context):SQLiteOpenHelper(c,"rbdecon-native.db",null,1){
 override fun onCreate(db:SQLiteDatabase){db.execSQL("CREATE TABLE data (k TEXT PRIMARY KEY,v TEXT NOT NULL)")}
 override fun onUpgrade(db:SQLiteDatabase,o:Int,n:Int){}
 fun get(k:String,default:String)=readableDatabase.rawQuery("SELECT v FROM data WHERE k=?",arrayOf(k)).use{if(it.moveToFirst())it.getString(0)else default}
 fun put(k:String,v:String){writableDatabase.insertWithOnConflict("data",null,ContentValues().apply{put("k",k);put("v",v)},SQLiteDatabase.CONFLICT_REPLACE)}
}
class NativeActivity:Activity(){
 private val ink=0xff17323f.toInt()
 private val slate=0xff5d737e.toInt()
 private val blue=0xff175c92.toInt()
 private val brightBlue=0xff1e96fc.toInt()
 private val teal=0xff64b6ac.toInt()
 private val ice=0xffa2d6f9.toInt()
 private val peach=0xffffd6ba.toInt()
 private val leaf=0xffdaffef.toInt()
 private val surface=0xfffcfffd.toInt()
 private val paper=0xfff1f7f8.toInt()
 private val line=0xffdbe7eb.toInt()
 private lateinit var db:Store
 private lateinit var data:JSONObject
 private lateinit var topics:List<JSONArray>
 private lateinit var qs:Map<String,JSONObject>
 private lateinit var body:LinearLayout
 private var tab="Materi"
 private var lesson=-1
 private var progressGroup="TWK"
 private val subtestMax=linkedMapOf("TWK" to 150,"TIU" to 175,"TKP" to 225)
 private val subtestTints=mapOf("TWK" to 0xffe5f3ff.toInt(),"TIU" to 0xffdcfaed.toInt(),"TKP" to 0xffffecdf.toInt())
 private val subtestAccents=mapOf("TWK" to blue,"TIU" to 0xff1d715e.toInt(),"TKP" to 0xff9a4d24.toInt())
 private var lessonSection=0
 private val personalNotes by lazy {
  JSONObject(assets.open("catatan-belajar.json").bufferedReader().use{it.readText()})
 }
 private var packageMode=true
 private var packageLevel=0
 private var practiceLevel=0
 private var practiceTopic=0
 private var folder=-1
 private var exam:JSONObject?=null
 private var timer:TextView?=null
 private var document:PdfRenderer?=null
 private var page=0
 private var pdfName=""
 private var pdfId=""
 private var pdfReturn="PDF"
 private var photo:File?=null
 private var ocr:WebView?=null
 private val handler=Handler(Looper.getMainLooper())
 private val updater=object:Runnable{override fun run(){tick();handler.postDelayed(this,500)}}
 override fun onCreate(state:Bundle?){
  super.onCreate(state)
  db=Store(this)
  data=JSONObject(assets.open("catalog.json").bufferedReader().use{it.readText()})
  topics=data.getJSONArray("topics").rows()
  qs=data.getJSONArray("questions").objs().associateBy{it.getString("id")}
  exam=runCatching{JSONObject(db.get("exam","null"))}.getOrNull()
  if(exam!=null)tab="Latihan"
  show();handler.post(updater)
 }
 private fun dp(x:Int)=(resources.displayMetrics.density*x+.5f).toInt()
 private fun bg(color:Int,r:Int=14)=android.graphics.drawable.GradientDrawable().apply{setColor(color);cornerRadius=dp(r).toFloat()}
 private fun border(color:Int,r:Int=16)=bg(color,r).apply{setStroke(dp(1),line)}
 private fun ripple(color:Int,r:Int)=android.graphics.drawable.RippleDrawable(
  android.content.res.ColorStateList.valueOf(0x25175c92),bg(color,r),bg(Color.WHITE,r)
 )
 private fun col()=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
 private fun row()=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
 private fun txt(s:String,size:Float=16f,color:Int=ink,bold:Boolean=false)=TextView(this).apply{
  text=s;textSize=size;setTextColor(color);setLineSpacing(dp(2).toFloat(),1.13f);if(bold)setTypeface(typeface,Typeface.BOLD)
 }
 private fun gap(c:LinearLayout,n:Int=8){c.addView(View(this),LinearLayout.LayoutParams(1,dp(n)))}
 private fun btn(s:String,on:Boolean=false,f:()->Unit)=Button(this).apply{
  text=s;textSize=14f;isAllCaps=false;setPadding(dp(7),0,dp(7),0);background=ripple(if(on)blue else 0xffe8f1f5.toInt(),12);stateListAnimator=null
  setTextColor(if(on)Color.WHITE else ink);setOnClickListener{f()}
 }
 private fun act(c:LinearLayout,s:String,on:Boolean=false,f:()->Unit){
  gap(c,6)
  val button=btn(s,on,f).apply{minHeight=dp(48);setPadding(dp(11),dp(8),dp(11),dp(8))}
  c.addView(button,LinearLayout.LayoutParams(-1,-2))
 }
 private fun card(p:LinearLayout,title:String)=col().apply{
  gap(p,14);background=border(surface);setPadding(dp(16),dp(14),dp(16),dp(16));p.addView(this,LinearLayout.LayoutParams(-1,-2))
  addView(txt(title,19f,ink,true));gap(this,5)
 }
 private fun hero(s:String,sub:String=""){
  val c=col().apply{
   background=android.graphics.drawable.GradientDrawable(
    android.graphics.drawable.GradientDrawable.Orientation.TL_BR,intArrayOf(ice,0xffc0fdfb.toInt())
   ).apply{cornerRadius=dp(22).toFloat()}
   setPadding(dp(20),dp(20),dp(20),dp(21))
  }
  c.addView(txt(s,27f,ink,true))
  if(sub.isNotBlank()){gap(c,4);c.addView(txt(sub,14f,ink))}
  body.addView(c)
 }
 private fun hidden(parent:LinearLayout,label:String,build:(LinearLayout)->Unit){
  val child=col();act(parent,label+"  ▾"){if(child.childCount==0)build(child)else child.visibility=if(child.visibility==View.VISIBLE)View.GONE else View.VISIBLE};parent.addView(child)
 }
 private fun select(c:LinearLayout,label:String,items:List<String>,position:Int=0)=Spinner(this).apply{
  c.addView(txt(label,14f,ink,true));adapter=ArrayAdapter(this@NativeActivity,android.R.layout.simple_spinner_dropdown_item,items)
  setSelection(position.coerceIn(items.indices));c.addView(this,LinearLayout.LayoutParams(-1,dp(44)))
 }
 private fun go(target:String){
  if(tab=="Latihan"&&target!="Latihan"&&running()){leave(target);return}
  if(tab=="Baca"){document?.close();document=null}
  tab=target;show()
 }
 private fun show(){
  timer=null
  val root=col();root.setBackgroundColor(paper)
  root.setOnApplyWindowInsetsListener{v,i->
   if(Build.VERSION.SDK_INT>=30){val b=i.getInsets(WindowInsets.Type.systemBars());v.setPadding(b.left,b.top,b.right,b.bottom)}
   else v.setPadding(0,i.systemWindowInsetTop,0,i.systemWindowInsetBottom)
   i
  }
  val header=row().apply{setPadding(dp(16),dp(8),dp(16),dp(12))}
  header.addView(Glyph("Materi",blue).apply{background=bg(leaf,13)},LinearLayout.LayoutParams(dp(42),dp(42)))
  val brand=col().apply{
   setPadding(dp(10),0,0,0)
   addView(txt("RBDecon",21f,ink,true))
   addView(txt("SKD CPNS 2026",12f,slate))
  }
  header.addView(brand,LinearLayout.LayoutParams(0,-2,1f))
  header.addView(txt("Offline",12f,ink,true).apply{
   background=bg(peach,16);setPadding(dp(10),dp(4),dp(10),dp(4))
  })
  root.addView(header)
  val scroll=ScrollView(this).apply{isVerticalScrollBarEnabled=false}
  body=col().apply{setPadding(dp(16),dp(4),dp(16),dp(20))}
  if(tab=="Baca")root.addView(body,LinearLayout.LayoutParams(-1,0,1f))
  else{scroll.addView(body);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))}
  root.addView(View(this).apply{setBackgroundColor(line)},LinearLayout.LayoutParams(-1,dp(1)))
  val activeTab=when(tab){
   "Riwayat"->"Progres"
   "Baca","PDF","Foto","Ceklis"->"Lainnya"
   else->tab
  }
  val nav=row().apply{setBackgroundColor(surface);setPadding(dp(6),dp(4),dp(6),dp(4))}
  for(label in listOf("Materi","Latihan","Progres","Buku","Lainnya")){
   nav.addView(navItem(label,label==activeTab),LinearLayout.LayoutParams(0,-2,1f))
  }
  root.addView(nav);setContentView(root)
  root.post {
   if(Build.VERSION.SDK_INT>=30){
    val bars=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
    root.windowInsetsController?.setSystemBarsAppearance(bars,bars)
   }else{
    @Suppress("DEPRECATION")
    root.systemUiVisibility=View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
   }
  }
  when(tab){
   "Materi"->material()
   "Latihan"->quiz()
   "Buku"->book()
   "PDF"->library()
   "Baca"->pdfView()
   "Foto"->photos()
   "Ceklis"->check()
   "Riwayat"->history()
   "Progres"->progress()
   else->{hero("Perlengkapan belajar");act(body,"Ceklis belajar"){go("Ceklis")};act(body,"Impor foto"){go("Foto")};act(body,"Koleksi PDF dari GDrive"){go("PDF")};act(body,"Cheatsheet SKD"){openPdf("cheatsheet","Cheatsheet SKD","Lainnya")}}
  }
 }
 private fun navItem(label:String,active:Boolean)=col().apply{
  gravity=Gravity.CENTER
  minimumHeight=dp(62)
  setPadding(0,dp(5),0,dp(5))
  isSelected=active
  isFocusable=true
  contentDescription=label
  background=ripple(Color.TRANSPARENT,16)
  setOnClickListener{go(label)}
  addView(Glyph(label,if(active)blue else slate).apply{
   if(active)background=bg(ice,16)
   importantForAccessibility=View.IMPORTANT_FOR_ACCESSIBILITY_NO
  },LinearLayout.LayoutParams(dp(48),dp(30)))
  gap(this,2)
  addView(txt(label,12f,if(active)blue else slate,active).apply{
   gravity=Gravity.CENTER
   importantForAccessibility=View.IMPORTANT_FOR_ACCESSIBILITY_NO
  })
 }

 private inner class Glyph(private val icon:String,tint:Int):View(this@NativeActivity){
  private val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply{
   color=tint;strokeWidth=1.65f;strokeCap=Paint.Cap.ROUND;strokeJoin=Paint.Join.ROUND;style=Paint.Style.STROKE
  }

  override fun onDraw(canvas:Canvas){
   super.onDraw(canvas)
   val size=dp(22).toFloat()
   canvas.save()
   canvas.translate((width-size)/2f,(height-size)/2f)
   canvas.scale(size/24,size/24)
   when(icon){
    "Materi"->{
     val outline=Path().apply{
      moveTo(12f,5f);quadTo(8f,2f,3f,4f);lineTo(3f,19f)
      quadTo(8f,17f,12f,20f);quadTo(16f,17f,21f,19f)
      lineTo(21f,4f);quadTo(16f,2f,12f,5f);lineTo(12f,20f)
     }
     canvas.drawPath(outline,pen)
    }
    "Latihan"->{
     canvas.drawRoundRect(5f,3f,19f,21f,3f,3f,pen)
     canvas.drawLine(8f,8f,16f,8f,pen)
     canvas.drawLine(8f,12f,16f,12f,pen)
     canvas.drawLine(8f,16f,13f,16f,pen)
    }
    "Buku"->{
     val outline=Path().apply{
      moveTo(6f,21f);lineTo(6f,5f);quadTo(6f,3f,8f,3f);lineTo(16f,3f)
      quadTo(18f,3f,18f,5f);lineTo(18f,21f);lineTo(12f,17f);close()
     }
     canvas.drawPath(outline,pen)
    }
    "Progres"->{
     canvas.drawLine(3f,20f,21f,20f,pen)
     canvas.drawRoundRect(4f,12f,7f,17f,1f,1f,pen)
     canvas.drawRoundRect(10.5f,8f,13.5f,17f,1f,1f,pen)
     canvas.drawRoundRect(17f,4f,20f,17f,1f,1f,pen)
    }
    "PDF"->{
     val outline=Path().apply{
      moveTo(7f,3f);lineTo(14f,3f);lineTo(19f,8f);lineTo(19f,19f)
      quadTo(19f,21f,17f,21f);lineTo(7f,21f);quadTo(5f,21f,5f,19f)
      lineTo(5f,5f);quadTo(5f,3f,7f,3f)
      moveTo(14f,3f);lineTo(14f,8f);lineTo(19f,8f)
     }
     canvas.drawPath(outline,pen)
     canvas.drawLine(9f,13f,15f,13f,pen)
     canvas.drawLine(9f,17f,15f,17f,pen)
    }
    else->for(x in listOf(7f,17f))for(y in listOf(7f,17f))canvas.drawCircle(x,y,2.4f,pen)
   }
   canvas.restore()
  }
 }

 private fun picture(p:LinearLayout,b:Bitmap?,label:String){
  if(b==null)return
  p.addView(ImageView(this).apply{setImageBitmap(b);adjustViewBounds=true;contentDescription=label},LinearLayout.LayoutParams(-1,-2))
 }
 private fun material(){
  if(lesson<0){
   hero("Ruang Belajar","Pilih topik TWK, TIU, atau TKP.")
   for(g in listOf("TWK","TIU","TKP")){
    val c=card(body,g)
    val groupName=when(g){
     "TWK"->"Tes Wawasan Kebangsaan"
     "TIU"->"Tes Intelegensia Umum"
     else->"Tes Karakteristik Pribadi"
    }
    c.addView(txt(groupName,14f,slate))
    gap(c,9)
    val accent=subtestAccents.getValue(g)
    c.background=border(subtestTints.getValue(g))
    c.addView(View(this).apply{background=bg(accent,3)},LinearLayout.LayoutParams(dp(32),dp(4)))
    gap(c,6)
    topics.forEachIndexed{i,t->if(t.getString(0)==g){
     val item=row().apply{
      minimumHeight=dp(52)
      setPadding(dp(10),dp(7),dp(10),dp(7))
      background=ripple(Color.TRANSPARENT,10)
      isFocusable=true
      setOnClickListener{lesson=i;lessonSection=0;show()}
     }
     item.addView(txt(t.getString(1),15f,ink,true),LinearLayout.LayoutParams(0,-2,1f))
     item.addView(txt("›",23f,blue).apply{importantForAccessibility=View.IMPORTANT_FOR_ACCESSIBILITY_NO})
     c.addView(item)
    }}
   };return
  }
  val t=topics[lesson];val name=t.getString(1)
  body.addView(btn("‹ Semua materi"){lesson=-1;show()},LinearLayout.LayoutParams(-1,dp(48)))
  gap(body)
  hero(name,listOf(t.getString(0),t.optString(7)).filter{it.isNotBlank()}.joinToString(" · "))
  val sections=row()
  listOf("Inti materi","Cara cepat","Contoh").forEachIndexed{i,label->
   sections.addView(btn(label,lessonSection==i){
    lessonSection=i;show()
   }.apply{isSelected=lessonSection==i},LinearLayout.LayoutParams(0,dp(48),1f).apply{
    setMargins(dp(2),0,dp(2),0)
   })
  }
  gap(body,10)
  body.addView(sections)
  if(lessonSection==1){
   if(name=="Berhitung")fractionTable()
   card(body,"Cheat Key").apply{
    data.getJSONObject("cheatData").optJSONArray(name)?.rows()?.forEach{
     gap(this);addView(txt(it.getString(0),15f,ink,true));addView(txt(it.getString(1)))
    }
    data.getJSONObject("study").getJSONArray("notes").rows().find{it.getString(0)==name}?.let{
     gap(this);addView(txt(it.getString(2),15f,ink,true));addView(txt(it.getString(3)))
    }
    if(childCount==2)addView(txt("Buka Inti materi dan Contoh untuk melihat panduan topik ini."))
   }
  }
  if(lessonSection==2)card(body,"Contoh dan pembahasan").apply{
   addView(txt(t.getString(4)));gap(this);addView(txt(t.getString(6)))
  }
  if(lessonSection==0){
   card(body,"Yang ditekankan").apply{
    background=border(0xffe6f5fc.toInt())
    addView(txt(t.getString(2)))
   }
   card(body,"Inti materi").apply{
    t.getString(3).split('|').forEach{
     val point=row().apply{gravity=Gravity.TOP}
     point.addView(txt("•",17f,blue,true),LinearLayout.LayoutParams(dp(20),-2))
     point.addView(txt(it),LinearLayout.LayoutParams(0,-2,1f))
     addView(point)
     gap(this,8)
    }
   }
   personalNotes.optJSONArray(name)?.rows()?.let{entries->
    card(body,"Catatan belajar").apply{
     entries.forEachIndexed{i,entry->
      if(i>0){
       gap(this,12)
       addView(View(this@NativeActivity).apply{setBackgroundColor(line)},LinearLayout.LayoutParams(-1,dp(1)))
       gap(this,12)
      }
      addView(txt(entry.getString(0),16f,blue,true))
      gap(this,4)
      addView(txt(entry.getString(1)))
     }
    }
   }
  }
  if(lessonSection==0&&name=="Empat Konsensus Kebangsaan")card(body,"Penerapan UUD 1945").apply{
   data.getJSONObject("study").getJSONArray("constitution").rows().groupBy{it.getString(0)}.forEach{(group,items)->
    hidden(this,group){target->items.forEach{r->card(target,r.getString(1)+" · "+r.getString(2)).apply{
     addView(txt(r.getString(3)));addView(txt(r.getString(4),15f,ink,true));addView(txt(r.getString(5),14f))
    }}}
   }
  }
  if(lessonSection==2)card(body,"Referensi visual").apply{
   val images=JSONObject(assets.open("images.json").bufferedReader().use{it.readText()})
   t.getJSONArray(5).rows().forEach{set->hidden(this,set.getString(0)){holder->
    set.getJSONArray(1).strs().forEach{key->images.optString(key).takeIf{it.isNotEmpty()}?.let{file->
     picture(holder,assets.open("images/$file").use{BitmapFactory.decodeStream(it)},key)
    }}
   }}
   val photos=savedPhotos().filter{it.getInt("topic")==lesson}
   if(photos.isNotEmpty())hidden(this,"Foto saya ("+photos.size+")"){holder->photos.forEach{
    picture(holder,BitmapFactory.decodeFile(File(filesDir,it.getString("file")).path),it.getString("name"));holder.addView(txt(it.getString("name"),13f))
   }}
   act(this,"Impor foto"){go("Foto")}
  }
  act(body,"Latihan materi ini",true){packageMode=false;practiceTopic=lesson;go("Latihan")}
 }
 private fun fractionTable(){
  card(body,"Pecahan per sembilan").apply{
   addView(txt("Tanda … berarti angka terus berulang. Kolom persen memakai pembulatan dua angka desimal.",14f,slate))
   gap(this,10)
   val table=TableLayout(this@NativeActivity).apply{isStretchAllColumns=true}
   fun cells(values:List<String>,index:Int){
    val header=index==0
    val strip=TableRow(this@NativeActivity).apply{
     background=bg(if(header)leaf else if(index%2==0)paper else surface,0)
    }
    values.forEach{value->
     strip.addView(txt(value,14f,ink,header).apply{
      gravity=Gravity.CENTER
      setPadding(dp(4),dp(9),dp(4),dp(9))
     })
    }
    table.addView(strip)
   }
   cells(listOf("Pecahan","Desimal","Persen"),0)
   for(n in 1..9){
    val decimal=if(n==9)"1" else "0,"+n.toString().repeat(3)+"…"
    val percent=if(n==9)"100%" else String.format(java.util.Locale.forLanguageTag("id-ID"),"%.2f%%",n*100.0/9)
    cells(listOf("$n/9",decimal,percent),n)
   }
   addView(table)
   gap(this,10)
   addView(txt("9/9 = 1 = 100% secara tepat. Contoh lain: 1/4 = 0,25 = 25% dan 1/8 = 0,125 = 12,5%.",14f,blue,true))
  }
 }
 private fun check(){
  hero("Ceklis belajar","Centang materi yang telah kamu kuasai.")
  val set=JSONArray(db.get("check","[]")).strs().toMutableSet()
  val total=topics.sumOf{it.getString(3).split('|').size}
  val progress=txt(set.size.toString()+" / "+total+" selesai",18f,ink,true);body.addView(progress)
  topics.forEachIndexed{i,t->hidden(body,t.getString(0)+" · "+t.getString(1)){holder->
   t.getString(3).split('|').forEachIndexed{j,item->val key="$i:$j"
    holder.addView(CheckBox(this).apply{text=item;isChecked=key in set
     setOnCheckedChangeListener{_,on->if(on)set.add(key)else set.remove(key);db.put("check",JSONArray(set.toList()).toString());progress.text=set.size.toString()+" / "+total+" selesai"}
    })
   }
  }}
 }
 private fun save(){db.put("exam",exam?.toString()?:"null")}
 private fun practice(s:JSONObject)=s.optBoolean("practice")
 private fun running()=exam?.let{!practice(it)&&!it.optBoolean("done")&&it.optLong("pause")==0L}?:false
 private fun topic(q:JSONObject)=topics[q.getInt("topic")]
 private fun quiz(){
  val s=exam
  if(s==null){setup();return}
  if(s.optBoolean("done")){results(s);return}
  if(s.optLong("pause")>0){
   hero("Pengerjaan tersimpan","Soal "+(s.getInt("pos")+1)+(if(practice(s))"" else " · Sisa "+format(s.getLong("pause"))))
   act(body,"Lanjutkan",true){s.put("deadline",System.currentTimeMillis()+s.getLong("pause")).put("pause",0);save();show()}
   act(body,"Buang pengerjaan"){discard()};return
  }
  val ids=s.getJSONArray("ids");val p=s.getInt("pos");val q=qs.getValue(ids.getString(p))
  hero("Soal "+(p+1)+" dari "+ids.length(),topic(q).getString(0)+" · "+topic(q).getString(1)+" · "+q.getString("level"))
  if(!practice(s)){timer=txt("",21f,ink,true);body.addView(timer);tick();if(s.optBoolean("done"))return
   hidden(body,"Navigasi nomor soal"){holder->ids.strs().chunked(6).forEachIndexed{r,list->val strip=row()
    list.forEachIndexed{c,_->val i=r*6+c
     strip.addView(btn((i+1).toString(),!s.getJSONArray("answers").isNull(i)){s.put("pos",i);save();show()},LinearLayout.LayoutParams(0,dp(42),1f).apply{setMargins(dp(2),dp(2),dp(2),dp(2))})
    };holder.addView(strip)
   }}
  }
  val c=card(body,"Pertanyaan")
  val answers=s.getJSONArray("answers")
  val selected=answers.optInt(p,-1)
  val order=s.getJSONArray("order").getJSONArray(p).nums()
  val figural=q.has("visual")
  question(c,q,order)
  val choices=row()
  if(figural){
   gap(c,8)
   c.addView(choices)
  }
  order.forEachIndexed{i,id->
   val letter=('A'+i).toString()
   val answer={
    if(!practice(s)&&System.currentTimeMillis()>=s.getLong("deadline"))tick()
    else if(!practice(s)||selected<0){answers.put(p,id);save();show()}
   }
   if(figural)choices.addView(btn(letter,id==selected,answer).apply{
    isSelected=id==selected
    contentDescription="Jawaban $letter"
   },LinearLayout.LayoutParams(0,dp(48),1f).apply{setMargins(dp(2),0,dp(2),0)})
   else act(c,"$letter. "+q.getJSONArray("options").getString(id),id==selected,answer)
  }
  if(practice(s)&&selected>=0)review(c,q,selected,order)
  if(p>0)act(body,"← Sebelumnya"){s.put("pos",p-1);save();show()}
  if(!practice(s)||selected>=0)act(body,if(p+1==ids.length())"Lihat hasil" else "Berikutnya →",true){
   if(p+1==ids.length())finishRequest()else{s.put("pos",p+1);save();show()}
  }
  if(!practice(s)){act(body,"Selesaikan paket"){finishRequest()};act(body,"Simpan atau buang pengerjaan"){leave("Latihan")}}
  else{
   act(body,"Simpan latihan per materi"){s.put("pause",1);save();tab="Materi";show()}
   act(body,"Buang pengerjaan"){discard()}
  }
 }
 private fun setup(){
  hero("Latihan Soal")
  act(body,"Lihat progres dan target"){go("Progres")}
  val tabs=row()
  listOf("Paket","Per Materi").forEachIndexed{i,label->
   tabs.addView(btn(label,packageMode==(i==0)){packageMode=i==0;show()},
    LinearLayout.LayoutParams(0,dp(48),1f).apply{setMargins(dp(2),dp(8),dp(2),0)})
  }
  body.addView(tabs)
  val levels=data.getJSONArray("quizLevels").strs()
  val latest=mutableMapOf<List<String>,JSONObject>()
  JSONArray(db.get("history","[]")).objs().forEach{entry->
   val result=entry.getJSONObject("exam")
   latest[result.getJSONArray("ids").strs().sorted()]=result
  }
  val filters=card(body,"Pilihan latihan")
  if(packageMode){
   val duration=select(filters,"Durasi",listOf("100 menit · standar","130 menit · pengecualian sensorik netra"))
   val ruleIds=listOf("umum","cumlaude","khusus","atlet")
   val rules=data.getJSONObject("rules")
   val rule=select(filters,"Kebutuhan",ruleIds.map{rules.getJSONObject(it).getString("label")})
   val tier=select(filters,"Tingkat",levels,packageLevel)
   val cards=col();body.addView(cards)
   onSelection(tier){i->
    packageLevel=i
    cards.removeAllViews()
    data.getJSONObject("packs").getJSONArray(levels[i]).rows().forEachIndexed{n,pack->
     val ids=pack.strs()
     val previous=data.getJSONObject("previousPacks").getJSONArray(levels[i]).getJSONArray(n).strs()
     exerciseCard(cards,"Paket ${n+1} · ${levels[i]}",ids,latest,"Mulai simulasi",previous){
      start(ids,if(duration.selectedItemPosition==0)100 else 130,ruleIds[rule.selectedItemPosition])
     }
    }
   }
  }else{
   val item=select(filters,"Materi",topics.map{it.getString(0)+" · "+it.getString(1)},practiceTopic)
   val tier=select(filters,"Tingkat",listOf("Semua")+levels,practiceLevel)
   val cards=col();body.addView(cards)
   fun render(){
    cards.removeAllViews()
    val level=(listOf("Semua")+levels)[practiceLevel]
    val ids=qs.values.filter{it.getInt("topic")==practiceTopic&&(practiceLevel==0||it.getString("level")==level)}
     .map{it.getString("id")}
    exerciseCard(cards,topics[practiceTopic].getString(1)+" · "+level,ids,latest,"Mulai latihan",ids.filterNot{it.startsWith("figural-v2:")}){
     start(ids.shuffled(),0,"umum")
    }
   }
   onSelection(item){practiceTopic=it;render()}
   onSelection(tier){practiceLevel=it;render()}
  }
 }
 private fun onSelection(spinner:Spinner,change:(Int)->Unit){
  spinner.onItemSelectedListener=object:AdapterView.OnItemSelectedListener{
   override fun onNothingSelected(parent:AdapterView<*>){}
   override fun onItemSelected(parent:AdapterView<*>,view:View?,position:Int,id:Long){change(position)}
  }
 }
 private fun exerciseCard(parent:LinearLayout,title:String,ids:List<String>,latest:Map<List<String>,JSONObject>,action:String,previous:List<String>,open:()->Unit){
  val c=card(parent,title)
  c.addView(txt("${ids.size} soal",14f,slate,true))
  (latest[ids.sorted()]?:latest[previous.sorted()])?.let{s->
   val picks=s.getJSONArray("answers")
   val chosen=s.getJSONArray("ids").strs().mapIndexed{i,id->qs.getValue(id) to picks.optInt(i,-1)}
   val correct=chosen.count{it.second==0}
   val wrong=chosen.count{it.second>0}
   val score=chosen.sumOf{(q,pick)->if(pick<0)0 else q.optJSONArray("weights")?.optInt(pick,0)?:if(pick==0)5 else 0}
   gap(c,10)
   val points=if(practice(s))"${(correct*100.0/chosen.size).roundToInt()} / 100" else "$score / ${chosen.size*5}"
   c.addView(txt("Nilai terakhir · $points",17f,blue,true))
   c.addView(txt("$correct benar · $wrong salah · ${chosen.size-correct-wrong} kosong",14f))
  }?:c.addView(txt("Belum dikerjakan",14f,slate))
  if(ids.isNotEmpty())act(c,action,true,open)
 }
 private fun start(ids:List<String>,minutes:Int,category:String){
  val order=JSONArray()
  ids.forEach{id->order.put(JSONArray((0 until qs.getValue(id).getJSONArray("options").length()).shuffled()))}
  exam=JSONObject().put("practice",minutes==0).put("ids",JSONArray(ids)).put("pos",0)
   .put("answers",JSONArray(List(ids.size){JSONObject.NULL})).put("order",order)
   .put("deadline",System.currentTimeMillis()+minutes*60000L).put("category",category)
  save();show()
 }
 private fun tick(){
  val s=exam?:return
  if(!running())return
  val left=s.getLong("deadline")-System.currentTimeMillis()
  if(left<=0)complete(true)else timer?.text="Sisa waktu "+format(left)
 }
 private fun format(ms:Long):String{val sec=(ms.coerceAtLeast(0)+999)/1000;return "%02d:%02d".format(sec/60,sec%60)}
 private fun leave(target:String){
  AlertDialog.Builder(this).setTitle("Keluar dari simulasi?").setMessage("Simpan posisi soal dan sisa waktu, atau buang jawaban paket ini.")
   .setNeutralButton("Tetap kerjakan",null).setNegativeButton("Buang"){_,_->
    if(exam?.optBoolean("done")!=true){exam=null;save();tab=target;show()}
   }
   .setPositiveButton("Simpan"){_,_->val s=exam?:return@setPositiveButton;if(s.optBoolean("done"))return@setPositiveButton
    val left=s.getLong("deadline")-System.currentTimeMillis()
    if(left<=0)complete(true)else{s.put("pause",left);save();tab=target;show()}
   }.show()
 }
 private fun discard(){
  AlertDialog.Builder(this).setTitle("Buang pengerjaan?").setNegativeButton("Batal",null).setPositiveButton("Buang"){_,_->exam=null;save();show()}.show()
 }
 private fun finishRequest(){
  val s=exam?:return
  if(practice(s)){complete(false);return}
  AlertDialog.Builder(this).setTitle("Akhiri simulasi?").setMessage("Jawaban kosong tetap dihitung 0.")
   .setNegativeButton("Lanjutkan",null).setPositiveButton("Lihat hasil"){_,_->complete(false)}.show()
 }
 private fun complete(expired:Boolean){
  val s=exam?:return
  if(s.optBoolean("done"))return
  s.put("done",true).put("expired",expired)
  val answers=s.getJSONArray("answers")
  db.writableDatabase.beginTransaction()
  try{
   db.put("errors",bookUpdated(s.getJSONArray("ids").strs().mapIndexed{i,id->id to answers.optInt(i,-1)}.filter{it.second!=0}).toString())
   save()
   val history=JSONArray(db.get("history","[]"))
   history.put(JSONObject().put("finished",System.currentTimeMillis()).put("exam",s))
   db.put("history",history.toString())
   db.writableDatabase.setTransactionSuccessful()
  }finally{db.writableDatabase.endTransaction()}
  if(tab=="Latihan")show()
 }
 private fun bookUpdated(errors:List<Pair<String,Int>>):JSONObject{
  val book=JSONObject(db.get("errors","{}"))
  errors.forEach{(id,choice)->val entry=book.optJSONObject(id)?:JSONObject();val key=if(choice<0)"empty" else "wrong"
   entry.put(key,entry.optInt(key)+1).put("choice",choice);book.put(id,entry)}
  return book
 }
 private fun book(){
  hero("Buku Kesalahan","Soal salah atau kosong, dengan pembahasan.")
  val book=JSONObject(db.get("errors","{}"));val c=card(body,book.length().toString()+" soal tercatat")
  if(book.length()==0)c.addView(txt("Selesaikan latihan untuk mulai mengisi buku."))
  book.keys().asSequence().forEach{id->val q=qs[id]?:return@forEach;val d=book.getJSONObject(id)
   hidden(c,topic(q).getString(1)+" · "+d.optInt("wrong")+" salah · "+d.optInt("empty")+" kosong"){
    question(it,q);review(it,q,d.optInt("choice",-1))
   }
  }
 }
 private data class TopicProgress(var earned:Int=0,var total:Int=0,var empty:Int=0)

 private fun recordedSessions()=JSONArray(db.get("history","[]")).objs()

 private fun points(q:JSONObject,pick:Int):Int =
  if(pick<0)0 else q.optJSONArray("weights")?.optInt(pick,0)?:if(pick==0)5 else 0

 private fun progress(){
  val sessions=recordedSessions().map{it.getJSONObject("exam")}.filter{!practice(it)&&it.optBoolean("done")}
  val thresholds=data.getJSONObject("rules").getJSONObject("umum").getJSONObject("min")
  val saved=JSONObject(db.get("score-targets","{}"))
  val targets=subtestMax.mapValues{(group,max)->saved.optInt(group,thresholds.getInt(group)).coerceIn(1,max)}
  val topicsSeen=mutableMapOf<Int,TopicProgress>()
  val scores=sessions.map{session->
   val totals=subtestMax.keys.associateWith{0}.toMutableMap()
   val answers=session.getJSONArray("answers")
   session.getJSONArray("ids").strs().forEachIndexed{i,id->
    val question=qs[id]?:return@forEachIndexed
    val group=topic(question).getString(0)
    val pick=answers.optInt(i,-1)
    val score=points(question,pick)
    totals[group]=totals.getValue(group)+score
    val stat=topicsSeen.getOrPut(question.getInt("topic")){TopicProgress()}
    stat.earned+=score
    stat.total++
    if(pick<0)stat.empty++
   }
   totals
  }
  hero("Progres Saya","${scores.size} paket selesai · Target total ${targets.values.sum()} / 550")
  val overview=card(body,"Target per subtes")
  overview.addView(txt("Target awal memakai ambang kebutuhan umum. Kamu bisa mengatur target belajarmu sendiri.",14f,slate))
  for((group,maximum) in subtestMax){
   val target=targets.getValue(group)
   val tint=subtestTints.getValue(group)
   val accent=subtestAccents.getValue(group)
   gap(overview,10)
   overview.addView(col().apply{
    background=bg(tint,14)
    setPadding(dp(12),dp(10),dp(12),dp(12))
    addView(txt("$group · Target $target / $maximum",17f,accent,true))
    val values=scores.map{it.getValue(group)}
    if(values.isEmpty())addView(txt("Skor tersedia setelah paket selesai.",14f))
    else{
     val latest=values.last()
     addView(txt("Terakhir $latest   ·   Rata-rata ${values.average().roundToInt()}   ·   Terbaik ${values.max()}",14f))
     gap(this,6)
     scoreBar(this,latest.toFloat()/target,accent)
     gap(this,5)
     addView(txt(if(latest>=target)"Target tercapai" else "Kurang ${target-latest} poin dari target",13f,accent,true))
    }
   },LinearLayout.LayoutParams(-1,-2))
  }
  act(overview,"Atur target skor"){editTargets(targets)}
  val map=card(body,"Peta kelemahan")
  if(scores.isEmpty()){
   map.addView(txt("Selesaikan satu paket untuk melihat topik yang perlu diulang.",15f))
   act(map,"Buka latihan paket",true){packageMode=true;go("Latihan")}
  }else{
   map.addView(txt("Urutan dari persentase poin terendah. Soal kosong bernilai 0. TKP mengikuti bobot simulasi RBDecon.",14f,slate))
   gap(map)
   val filters=row()
   for(group in subtestMax.keys){
    filters.addView(btn(group,group==progressGroup){
     progressGroup=group
     showProgressTopics(map,topicsSeen)
     for(i in 0 until filters.childCount){
      val button=filters.getChildAt(i) as Button
      val selected=button.text.toString()==group
      button.isSelected=selected
      button.background=ripple(if(selected)blue else 0xffe8f1f5.toInt(),12)
      button.setTextColor(if(selected)Color.WHITE else ink)
     }
    }.apply{isSelected=group==progressGroup},LinearLayout.LayoutParams(0,dp(46),1f).apply{setMargins(dp(2),0,dp(2),0)})
   }
   map.addView(filters)
   map.addView(col())
   showProgressTopics(map,topicsSeen)
  }
  act(body,"Riwayat lengkap"){go("Riwayat")}
 }

 private fun showProgressTopics(map:LinearLayout,topicsSeen:Map<Int,TopicProgress>){
  val rows=map.getChildAt(map.childCount-1) as LinearLayout
  rows.removeAllViews()
  val ranked=topicsSeen.entries.filter{topics[it.key].getString(0)==progressGroup}
   .sortedWith(compareBy({it.value.earned.toDouble()/it.value.total},{-it.value.total},{it.key}))
  if(ranked.isEmpty()){
   rows.addView(txt("Belum ada soal dari subtes ini.",14f,slate))
   return
  }
  for((id,stat) in ranked){
   val pct=stat.earned/(5f*stat.total)
   val accent=subtestAccents.getValue(progressGroup)
   val item=card(rows,topics[id].getString(1))
   item.addView(txt("${(pct*100).roundToInt()}% poin · ${stat.total} soal · ${stat.empty} kosong",14f,accent,true))
   gap(item,5)
   scoreBar(item,pct,accent)
   act(item,"Pelajari topik"){lesson=id;lessonSection=0;go("Materi")}
  }
 }

 private fun scoreBar(parent:LinearLayout,fraction:Float,accent:Int){
  val value=fraction.coerceIn(0f,1f)
  parent.addView(row().apply{
   background=bg(line,8)
   if(value>0f)addView(View(this@NativeActivity).apply{background=bg(accent,8)},LinearLayout.LayoutParams(0,-1,value))
   if(value<1f)addView(View(this@NativeActivity),LinearLayout.LayoutParams(0,-1,1f-value))
  },LinearLayout.LayoutParams(-1,dp(7)))
 }

 private fun editTargets(current:Map<String,Int>){
  val fields=col().apply{setPadding(dp(20),0,dp(20),0)}
  val inputs=subtestMax.mapValues{(group,max)->
   fields.addView(txt("$group (1–$max)",14f,ink,true))
   EditText(this).apply{
    inputType=android.text.InputType.TYPE_CLASS_NUMBER
    setSingleLine()
    contentDescription="Target $group"
    setText(current.getValue(group).toString())
    fields.addView(this,LinearLayout.LayoutParams(-1,-2))
   }
  }
  val dialog=AlertDialog.Builder(this).setTitle("Atur target skor").setView(fields)
   .setNegativeButton("Batal",null).setPositiveButton("Simpan",null).create()
  dialog.show()
  dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener{
   val target=JSONObject()
   for((group,input) in inputs){
    val limit=subtestMax.getValue(group)
    val value=input.text.toString().toIntOrNull()
    if(value==null||value !in 1..limit){input.error="Masukkan angka 1–$limit";input.requestFocus();return@setOnClickListener}
    target.put(group,value)
   }
   db.put("score-targets",target.toString())
   dialog.dismiss()
   show()
  }
 }

 private fun history(){
  hero("Riwayat latihan","Hasil paket dan latihan tersimpan lokal.")
  recordedSessions().asReversed().forEach{item->
   val s=item.getJSONObject("exam")
   val score=s.getJSONArray("ids").strs().mapIndexed{i,id->points(qs.getValue(id),s.getJSONArray("answers").optInt(i,-1))}.sum()
   val label=if(practice(s))"Latihan per materi" else "Simulasi SKD · $score / 550"
   val date=java.text.DateFormat.getDateTimeInstance().format(java.util.Date(item.getLong("finished")))
   hidden(body,label+" · "+date){holder->results(s,holder,true)}
  }
 }
 private fun results(s:JSONObject,p:LinearLayout=body,history:Boolean=false){
  if(!history)hero("Hasil latihan",if(s.optBoolean("expired"))"Waktu habis · pengerjaan ditutup" else "Pengerjaan selesai")
  val ids=s.getJSONArray("ids").strs();val answers=s.getJSONArray("answers")
  val stats=linkedMapOf("TWK" to IntArray(4),"TIU" to IntArray(4),"TKP" to IntArray(4));val weak=mutableMapOf<Int,Int>()
  ids.forEachIndexed{i,id->val q=qs.getValue(id);val pick=answers.optInt(i,-1);val g=stats.getValue(topic(q).getString(0))
   if(pick==0)g[1]++ else if(pick<0)g[3]++ else g[2]++
   if(pick>=0)g[0]+=q.optJSONArray("weights")?.optInt(pick,0)?:if(pick==0)5 else 0
   if(pick!=0)weak.merge(q.getInt("topic"),1,Int::plus)
  }
  if(!practice(s)){
   val total=stats.values.sumOf{it[0]};val rule=data.getJSONObject("rules").getJSONObject(s.getString("category"));val minimum=rule.optJSONObject("min")
   card(p,"Nilai SKD · $total / 550").apply{
    stats.forEach{(key,a)->addView(txt("$key  "+a[0]+" · "+a[1]+" tepat · "+a[2]+" perlu ulang · "+a[3]+" kosong"))}
    val pass=minimum?.keys()?.asSequence()?.all{k->(if(k=="Total")total else stats.getValue(k)[0])>=minimum.getInt(k)}
    addView(txt(rule.getString("label")+when(pass){true->" · Memenuhi ambang";false->" · Belum memenuhi ambang";null->" · Ambang kompetitif"},15f,ink,true))
    minimum?.keys()?.asSequence()?.forEach{addView(txt("Ambang $it: "+minimum.getInt(it),14f))}
    addView(txt("TKP memakai bobot latihan RBDecon. Hasil ini merupakan simulasi.",13f))
   }
  }
  card(p,"Ringkasan belajar").apply{
   if(practice(s))addView(txt(stats.values.sumOf{it[1]}.toString()+" dari "+ids.size+" tepat"))
   weak.entries.sortedByDescending{it.value}.take(3).forEach{(id,count)->act(this,topics[id].getString(1)+" · $count perlu diulang"){lesson=id;lessonSection=0;go("Materi")}}
   act(this,"Buka Buku Kesalahan"){go("Buku")}
  }
  if(!history){
   act(p,"Lihat progres belajar"){go("Progres")}
   act(p,"Pilih latihan lain",true){exam=null;save();show()}
  }
  val items=card(p,"Kunci dan pembahasan")
  ids.forEachIndexed{i,id->val q=qs.getValue(id);hidden(items,(i+1).toString()+". "+topic(q).getString(1)){holder->
   val order=s.getJSONArray("order").getJSONArray(i).nums()
   question(holder,q,order);review(holder,q,answers.optInt(i,-1),order)}}
 }
 private fun question(c:LinearLayout,q:JSONObject,order:List<Int> = (0 until q.getJSONArray("options").length()).toList()){
  q.optJSONObject("visual")?.let{
   figuralPanel(c,q,order)
   return
  }
  c.addView(txt(q.getString("prompt"),17f,ink,true))
  q.optJSONObject("table")?.let{t->
   val grid=TableLayout(this).apply{isStretchAllColumns=true}
   fun line(values:List<String>){val r=TableRow(this);values.forEach{v->r.addView(txt(v,16f,ink,true).apply{gravity=Gravity.CENTER;setPadding(dp(6),dp(6),dp(6),dp(6));background=bg(leaf,5)})};grid.addView(r)}
   line(t.getJSONArray("headers").strs());val m=t.getJSONArray("missing").nums()
   t.getJSONArray("rows").rows().forEachIndexed{i,row->line(row.nums().mapIndexed{j,x->if(i==m[0]&&j==m[1])"?" else "$x"})};c.addView(grid)
  }
 }
 private fun review(c:LinearLayout,q:JSONObject,choice:Int,order:List<Int> = (0 until q.getJSONArray("options").length()).toList()){
  val options=q.getJSONArray("options")
  if(choice<0)c.addView(txt("Jawaban kosong",14f))
  else if(options.get(choice)!is JSONObject)c.addView(txt("Jawabanmu: "+options.get(choice),14f))
  val right=options.get(0)
  if(right is JSONObject){
   if(choice>=0)c.addView(txt("Jawabanmu: "+('A'+order.indexOf(choice)),14f))
   c.addView(txt("Kunci: "+('A'+order.indexOf(0)),16f,ink,true))
  }
  else c.addView(txt("Kunci: $right",16f,ink,true))
  c.addView(txt(q.getString("explanation")))
 }
 private fun figuralPanel(holder:LinearLayout,q:JSONObject,order:List<Int>){
  val prompt=q.getString("prompt")
  val tiles=draw(q.getJSONObject("visual").getJSONArray("rows"))
  val width=640
  val title=android.text.StaticLayout.Builder.obtain(prompt,0,prompt.length,android.text.TextPaint(Paint.ANTI_ALIAS_FLAG).apply{
   color=ink;textSize=29f;typeface=Typeface.DEFAULT_BOLD
  },width-48).build()
  val gridHeight=tiles.height.toFloat()*minOf(1f,(width-48).toFloat()/tiles.width)
  val gridWidth=tiles.width.toFloat()*gridHeight/tiles.height
  val gridTop=24f+title.height+20f
  val optionsTop=gridTop+gridHeight+24f
  val optionWidth=(width-48f)/order.size
  val sheet=Bitmap.createBitmap(width,(optionsTop+optionWidth+62).roundToInt(),Bitmap.Config.ARGB_8888)
  val canvas=Canvas(sheet)
  canvas.drawColor(surface)
  canvas.save()
  canvas.translate(24f,24f);title.draw(canvas);canvas.restore()
  val paint=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
  val gridLeft=(width-gridWidth)/2
  canvas.drawBitmap(tiles,null,RectF(gridLeft,gridTop,gridLeft+gridWidth,gridTop+gridHeight),paint)
  tiles.recycle()
  paint.color=line
  canvas.drawLine(24f,optionsTop-10,width-24f,optionsTop-10,paint)
  val options=q.getJSONArray("options")
  order.forEachIndexed{i,index->
   val tile=draw(JSONArray().put(JSONArray().put(options.getJSONObject(index))))
   val left=24+i*optionWidth+3
   val size=optionWidth-6
   canvas.drawBitmap(tile,null,RectF(left,optionsTop,left+size,optionsTop+size),paint)
   tile.recycle()
   paint.color=ink;paint.textSize=29f;paint.typeface=Typeface.DEFAULT_BOLD;paint.textAlign=Paint.Align.CENTER
   canvas.drawText(('A'+i).toString(),left+size/2,optionsTop+size+38,paint)
  }
  val preview=ImageView(this).apply{
   setImageBitmap(sheet)
   adjustViewBounds=true
   contentDescription="$prompt. Ketuk untuk memperbesar soal dan pilihan gambar."
   isFocusable=true
   setOnClickListener{
    val content=col().apply{setPadding(dp(12),0,dp(12),0)}
    content.addView(PdfPageView(sheet).apply{contentDescription=prompt},LinearLayout.LayoutParams(-1,dp(360)))
    AlertDialog.Builder(this@NativeActivity).setTitle("Soal figural").setView(content)
     .setPositiveButton("Tutup",null).show()
   }
  }
  holder.addView(preview,LinearLayout.LayoutParams(-1,-2))
 }
 private fun draw(rows:JSONArray):Bitmap{
  val lines=rows.rows();val size=112
  val bitmap=Bitmap.createBitmap(size*lines.maxOf{it.length()},size*lines.size,Bitmap.Config.ARGB_8888)
  val c=Canvas(bitmap);val p=Paint(Paint.ANTI_ALIAS_FLAG)
  lines.forEachIndexed{r,line->for(i in 0 until line.length()){
   val x=i*size.toFloat();val y=r*size.toFloat();p.color=leaf;p.style=Paint.Style.FILL
   c.drawRoundRect(x+3,y+3,x+109,y+109,8f,8f,p);p.color=ink
   val tile=line.optJSONObject(i)
   if(tile==null){p.textSize=37f;c.drawText("?",x+46,y+69,p);continue}
   if(!tile.isNull("dir")){
    val cx=x+56;c.save();c.rotate(tile.getInt("dir")*90f,cx,y+27);p.strokeWidth=4f
    c.drawLine(cx,y+40,cx,y+13,p);c.drawLine(cx,y+13,cx-7,y+20,p);c.drawLine(cx,y+13,cx+7,y+20,p);c.restore()
   }
   if(tile.has("mark")){
    p.style=Paint.Style.FILL
    c.drawCircle(x+(if(tile.getInt("mark")==0)17 else 95),y+27,4f,p)
   }
   val count=tile.getInt("count")
   for(j in 0 until count){
    val yy=y+(if(tile.isNull("dir"))44 else 57)+j/3*21
    val xx=x+56+(j%3-(minOf(3,count-j/3*3)-1)/2f)*23
    p.strokeWidth=2.6f;p.style=if(tile.getBoolean("filled"))Paint.Style.FILL else Paint.Style.STROKE
    val shape=tile.getInt("shape")
    if(shape==0)c.drawCircle(xx,yy,8f,p)
    else{
     val sides=when(shape){2->3;4->5;else->4};val start=if(shape==1)-PI/4 else -PI/2;val path=Path()
     repeat(sides){k->val a=start+k*2*PI/sides;val px=xx+cos(a).toFloat()*9;val py=yy+sin(a).toFloat()*9
      if(k==0)path.moveTo(px,py)else path.lineTo(px,py)}
     path.close();c.drawPath(path,p)
    }
   }
  }}
  return bitmap
 }
 private fun savedPhotos()=JSONArray(db.get("photos","[]")).objs()
 private fun photos(){
  hero("Impor Foto","Foto tersimpan di perangkat bersama topik terkait.")
  act(body,"Pilih foto",true){startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"),41)}
  val file=photo
  if(file!=null){
   val c=card(body,"Foto baru")
   picture(c,BitmapFactory.decodeFile(file.path),"Foto baru")
   val topic=select(c,"Materi",topics.map{it.getString(0)+" · "+it.getString(1)},lesson.coerceAtLeast(0))
   val type=select(c,"Jenis",listOf("Latihan","Materi"))
   val status=txt("Membaca teks foto secara offline…",14f);c.addView(status)
   recognize(file){lower->
    if(photo!=file||tab!="Foto")return@recognize
    val found=topics.indexOfFirst{lower.contains(it.getString(1).lowercase())}
    val hint=if(found>=0)found else when{lower.contains("premis")->5;lower.contains("pecahan")->8;lower.contains("pola tabel")->9;else->-1}
    if(hint>=0){topic.setSelection(hint);status.text="Saran: "+topics[hint].getString(1)+". Periksa sebelum menyimpan."}
    else status.text="Pilih materi dan jenis foto."
    if(lower.contains("rangkuman")&&!lower.contains("soal"))type.setSelection(1)
   }
   act(c,"Simpan foto",true){
    val index=topic.selectedItemPosition;val t=topics[index];val kind=type.selectedItem.toString()
    val prefix=t.getString(0)+"-"+t.getString(1)+"-$kind "
    val records=savedPhotos()
    val hash=java.security.MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString(""){"%02x".format(it)}
    if(records.any{it.optString("hash")==hash}){status.text="Foto ini sudah tersimpan.";return@act}
    val base=t.getJSONArray(5).rows().flatMap{it.getJSONArray(1).strs()}
    val number=(base+records.map{it.getString("name")}).filter{it.startsWith(prefix)}
     .mapNotNull{it.removePrefix(prefix).substringBefore('.').toIntOrNull()}.maxOrNull()?:0
    val path="photos/$hash.jpg";File(filesDir,"photos").mkdirs();file.copyTo(File(filesDir,path),true)
    val name=prefix+(number+1)+".jpg"
    db.put("photos",JSONArray(records).put(JSONObject().put("topic",index).put("name",name).put("file",path).put("hash",hash)).toString())
    file.delete();photo=null;Toast.makeText(this,name,Toast.LENGTH_LONG).show();show()
   }
  }
  val c=card(body,"Foto tersimpan")
  savedPhotos().forEach{p->act(c,p.getString("name")){lesson=p.getInt("topic");go("Materi")}}
 }
 @android.annotation.SuppressLint("SetJavaScriptEnabled")
 private fun recognize(file:File,done:(String)->Unit){
  ocr?.destroy()
  val w=WebView(this);ocr=w;w.settings.javaScriptEnabled=true
  w.addJavascriptInterface(object{
   @JavascriptInterface fun complete(value:String){runOnUiThread{done(value.take(20000).lowercase())}}
  },"NativeOCR")
  w.webViewClient=object:WebViewClient(){
   override fun shouldInterceptRequest(v:WebView,r:WebResourceRequest):WebResourceResponse?{
    val uri=r.url;val name=uri.path?.removePrefix("/")?:return null
    if(uri.host!="ocr.rbdecon.local"||!name.matches(Regex("ocr/[A-Za-z0-9._-]+")))return null
    val type=when{ name.endsWith(".js")->"application/javascript";name.endsWith(".wasm")->"application/wasm";else->"application/octet-stream"}
    return runCatching{WebResourceResponse(type,null,assets.open(name))}.getOrNull()
   }
  }
  val bytes=android.util.Base64.encodeToString(file.readBytes(),android.util.Base64.NO_WRAP)
  w.loadDataWithBaseURL("https://ocr.rbdecon.local/","""<script src="/ocr/tesseract.min.js"></script><script>
(async()=>{try{const w=await Tesseract.createWorker('ind',1,{workerPath:'/ocr/worker.min.js',corePath:'/ocr',langPath:'/ocr',workerBlobURL:false,cacheMethod:'none'});const r=await w.recognize('data:image/jpeg;base64,$bytes');NativeOCR.complete(r.data.text);await w.terminate()}catch(e){NativeOCR.complete('')}})()
</script>""","text/html","UTF-8",null)
 }
 private fun library(){
  val folders=data.getJSONArray("folders")
  if(folder<0){
   hero("Koleksi PDF dari GDrive","Arsip dan cheatsheet tersedia offline.")
   act(body,"Cheatsheet SKD",true){openPdf("cheatsheet","Cheatsheet SKD","PDF")}
   folders.objs().forEachIndexed{i,f->act(card(body,f.getString("name")),"Buka "+f.getJSONArray("files").length()+" PDF"){folder=i;show()}}
  }else{
   val f=folders.getJSONObject(folder);hero(f.getString("name"));act(body,"← Semua folder"){folder=-1;show()}
   val search=EditText(this).apply{hint="Cari materi atau nomor arsip";setSingleLine(true)}
   body.addView(search)
   val list=col()
   body.addView(list)
   fun find(query:String){
    list.removeAllViews()
    val clean=query.trim().lowercase()
    for(p in f.getJSONArray("files").objs()){
     val nums=p.getJSONArray("nums").nums()
     val filename=p.getString("name")
     val title=p.optString("label",when(nums.size){0->filename;1->"Arsip "+nums[0];else->"Arsip "+nums.first()+"–"+nums.last()})
     val match=clean.isEmpty()||clean.toIntOrNull()?.let{it in nums}==true||
      (title+" "+filename.replace('_',' ')).lowercase().contains(clean)
     if(match)act(list,title){openPdf(p.getString("id"),filename,"PDF")}
    }
    if(list.childCount==0)list.addView(txt("PDF tidak ditemukan.",14f))
   }
   search.addTextChangedListener(object:android.text.TextWatcher{
    override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
    override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){find(s?.toString().orEmpty())}
    override fun afterTextChanged(s:android.text.Editable?){}
   })
   find("")
  }
 }
 private fun openPdf(id:String,label:String,back:String){
  runCatching{
   val file=File(cacheDir,"current.pdf")
   assets.open("pdf/$id.pdf").use{i->file.outputStream().use{i.copyTo(it)}}
   document=PdfRenderer(ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY))
   pdfId=id;pdfName=label;pdfReturn=back
   page=db.get("pdf-page:"+id,"0").toIntOrNull()?.coerceIn(0,document!!.pageCount-1)?:0
   tab="Baca";show()
  }.onFailure{Toast.makeText(this,"PDF tidak dapat dibuka.",Toast.LENGTH_SHORT).show()}
 }
 private fun pdfView(){
  val doc=document?:return
  val actions=row()
  actions.addView(btn("Tutup PDF"){closePdf()},LinearLayout.LayoutParams(0,dp(44),1f))
  actions.addView(btn("Simpan PDF"){
   startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
    .setType("application/pdf").putExtra(Intent.EXTRA_TITLE,if(pdfName.endsWith(".pdf"))pdfName else "$pdfName.pdf"),42)
  },LinearLayout.LayoutParams(0,dp(44),1f).apply{marginStart=dp(6)})
  body.addView(actions)
  body.addView(txt(pdfName,15f,ink,true).apply{maxLines=1;ellipsize=android.text.TextUtils.TruncateAt.END})
  body.addView(txt("Halaman ${page+1} dari ${doc.pageCount}",14f,slate,true))
  gap(body,6)
  val bitmap=doc.openPage(page).use{p->
   val scale=min(2000f/p.width,2800f/p.height)
   Bitmap.createBitmap((p.width*scale).roundToInt(),(p.height*scale).roundToInt(),Bitmap.Config.ARGB_8888).apply{
    eraseColor(Color.WHITE);p.render(this,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
   }
  }
  val viewer=PdfPageView(bitmap).apply{contentDescription="Halaman ${page+1}. Gunakan dua jari untuk zoom."}
  body.addView(viewer,LinearLayout.LayoutParams(-1,0,1f))
  val zoomBar=row()
  val reset=btn("Pas ke layar"){viewer.reset()}
  listOf("Perkecil −" to .8f,"Perbesar +" to 1.25f).forEach{(label,factor)->
   zoomBar.addView(btn(label){viewer.zoom(factor,viewer.width/2f,viewer.height/2f)},LinearLayout.LayoutParams(0,dp(44),1f))
  }
  zoomBar.addView(reset,1,LinearLayout.LayoutParams(0,dp(44),1f).apply{setMargins(dp(4),0,dp(4),0)})
  body.addView(zoomBar)
  gap(body,4)
  val strip=row()
  listOf("‹ Hal. sebelumnya" to -1,"Hal. berikutnya ›" to 1).forEach{(label,delta)->
   val target=page+delta
   val button=btn(label,delta>0){page=target;db.put("pdf-page:"+pdfId,page.toString());show()}
   button.isEnabled=target in 0 until doc.pageCount
   if(!button.isEnabled)button.alpha=.45f
   strip.addView(button,LinearLayout.LayoutParams(0,dp(48),1f).apply{setMargins(dp(2),0,dp(2),0)})
  }
  body.addView(strip)
 }
 private inner class PdfPageView(private val bitmap:Bitmap):View(this@NativeActivity){
  private val paint=Paint(Paint.FILTER_BITMAP_FLAG)
  private var factor=1f
  private var fit=1f
  private var left=0f
  private var top=0f
  private val pinch=ScaleGestureDetector(context,object:ScaleGestureDetector.SimpleOnScaleGestureListener(){
   override fun onScale(detector:ScaleGestureDetector):Boolean{
    zoom(detector.scaleFactor,detector.focusX,detector.focusY)
    return true
   }
  })
  private val pan=GestureDetector(context,object:GestureDetector.SimpleOnGestureListener(){
   override fun onDown(e:MotionEvent)=true
   override fun onScroll(first:MotionEvent?,current:MotionEvent,dx:Float,dy:Float):Boolean{
    if(current.pointerCount==1&&!pinch.isInProgress){left-=dx;top-=dy;position()}
    return true
   }
   override fun onDoubleTap(e:MotionEvent):Boolean{
    if(factor>1f)reset()else zoom(2f,e.x,e.y)
    return true
   }
  })
  override fun onSizeChanged(w:Int,h:Int,oldw:Int,oldh:Int){
   if(w>0&&h>0){fit=min(w.toFloat()/bitmap.width,h.toFloat()/bitmap.height);reset()}
  }
  fun reset(){factor=1f;position()}
  fun zoom(amount:Float,x:Float,y:Float){
   val next=(factor*amount).coerceIn(1f,5f)
   val ratio=next/factor
   left=x-(x-left)*ratio
   top=y-(y-top)*ratio
   factor=next
   position()
  }
  private fun position(){
   val horizontal=width-bitmap.width*fit*factor
   val vertical=height-bitmap.height*fit*factor
   left=if(horizontal>=0)horizontal/2 else left.coerceIn(horizontal,0f)
   top=if(vertical>=0)vertical/2 else top.coerceIn(vertical,0f)
   invalidate()
  }
  override fun onDraw(canvas:Canvas){
   canvas.drawColor(0xffe3ecef.toInt())
   val scale=fit*factor
   canvas.drawBitmap(bitmap,null,RectF(left,top,left+bitmap.width*scale,top+bitmap.height*scale),paint)
  }
  override fun onTouchEvent(event:MotionEvent):Boolean{
   pinch.onTouchEvent(event)
   pan.onTouchEvent(event)
   return true
  }
 }
 private fun closePdf(){document?.close();document=null;tab=pdfReturn;show()}
 override fun onActivityResult(code:Int,result:Int,data:Intent?){
  super.onActivityResult(code,result,data)
  val uri=data?.data?:return;if(result!=RESULT_OK)return
  if(code==41)runCatching{
   val file=File(cacheDir,"incoming.jpg")
   val bounds=BitmapFactory.Options().apply{inJustDecodeBounds=true}
   contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,bounds)}
   var sample=1
   while(max(bounds.outWidth,bounds.outHeight)/sample>2000)sample*=2
   val bitmap=contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply{inSampleSize=sample})}?:error("Foto")
   file.outputStream().use{bitmap.compress(Bitmap.CompressFormat.JPEG,88,it)}
   photo=file;tab="Foto";show()
  }.onFailure{Toast.makeText(this,"Foto tidak bisa dibaca.",Toast.LENGTH_SHORT).show()}
  if(code==42)runCatching{assets.open("pdf/$pdfId.pdf").use{i->contentResolver.openOutputStream(uri)?.use{i.copyTo(it)}}}
 }
 @Deprecated("Navigation")
 override fun onBackPressed(){
  if(tab=="Baca"){closePdf();return}
  if(tab=="Latihan"&&running()){leave("Materi");return}
  if(tab=="Materi"&&lesson>=0){lesson=-1;show();return}
  if(tab=="PDF"&&folder>=0){folder=-1;show();return}
  if(tab=="Riwayat"){go("Progres");return}
  if(tab!="Materi"){go("Materi");return}
  super.onBackPressed()
 }
 override fun onDestroy(){handler.removeCallbacks(updater);document?.close();ocr?.destroy();db.close();super.onDestroy()}
}
