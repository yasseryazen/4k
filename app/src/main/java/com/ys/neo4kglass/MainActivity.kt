package com.ys.neo4kglass

import android.os.Bundle
import android.view.WindowManager
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.text.TextStyle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextAlign
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Bg=Color(0xFF070B17)
private val Violet=Color(0xFF9C5CFF)
private val Blue=Color(0xFF48A6FF)
private val Glass=Color(0xFF182238)
private val Muted=Color(0xFFBBC3DA)
private val nav=listOf("⌂" to "الرئيسية","▣" to "القنوات المباشرة","◉" to "الأفلام","▤" to "المسلسلات","♜" to "الرياضة","☺" to "الأطفال","☆" to "المفضلة","◷" to "واصل المشاهدة","↓" to "التحميلات","⚙" to "الإعدادات")
private val accents=listOf(Color(0xFF8B5CFF),Color(0xFFFF8859),Color(0xFFE35780),Color(0xFF49BBA5),Blue)
private val emptyCatalog=Catalog(emptyList(),emptyList(),emptyList(),null)
private data class MediaShelfGroup(val id:String,val title:String,val entries:List<MediaEntry>)

class MainActivity:ComponentActivity(){
    private fun immersive(){WindowCompat.setDecorFitsSystemWindows(window,false);WindowInsetsControllerCompat(window,window.decorView).apply{hide(WindowInsetsCompat.Type.systemBars());systemBarsBehavior=WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE}}
    override fun onWindowFocusChanged(hasFocus:Boolean){super.onWindowFocusChanged(hasFocus);if(hasFocus)immersive()}
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);WindowCompat.setDecorFitsSystemWindows(window,false);WindowInsetsControllerCompat(window,window.decorView).apply{hide(WindowInsetsCompat.Type.systemBars());systemBarsBehavior=WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE};setContent{ MaterialTheme(colorScheme=darkColorScheme(primary=Violet,background=Bg,onBackground=Color.White,surface=Glass,onSurface=Color.White,onSurfaceVariant=Muted)){ CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr, LocalContentColor provides Color.White){ App() } } }}
}
@Composable private fun GlassButton(label:String, modifier:Modifier=Modifier, selected:Boolean=false, accent:Color=Violet, enabled:Boolean=true, action:()->Unit){
    var focus by remember{mutableStateOf(false)}
    val active=enabled&&(focus||selected)
    val shape=RoundedCornerShape(18.dp)
    Box(modifier.onFocusChanged{focus=it.isFocused}.shadow(if(active) 13.dp else 0.dp,shape,ambientColor=accent,spotColor=accent).clip(shape).background(Brush.linearGradient(if(active) listOf(accent.copy(alpha=.64f),Color(0xFF343057),accent.copy(alpha=.52f)) else listOf(Color(0xFF28364C),Color(0xFF111827)))).border(if(active) 2.dp else 1.dp,if(active) Color(0xFFD1C2FF) else accent.copy(alpha=if(enabled).4f else .18f),shape).clickable(enabled=enabled,onClick=action).padding(horizontal=13.dp,vertical=10.dp),contentAlignment=Alignment.Center){Text(label,color=if(enabled)Color.White else Muted,fontSize=14.sp,fontWeight=if(active) FontWeight.Bold else FontWeight.Medium,maxLines=1,overflow=TextOverflow.Ellipsis)}
}
@Composable private fun GlassBackground(modifier:Modifier=Modifier){Canvas(modifier){
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0C1426),Bg,Color(0xFF111427))))
    drawCircle(Brush.radialGradient(listOf(Violet.copy(alpha=.26f),Color.Transparent),center=Offset(size.width*.08f,size.height*.8f),radius=size.width*.55f),radius=size.width*.55f,center=Offset(size.width*.08f,size.height*.8f))
    drawCircle(Brush.radialGradient(listOf(Blue.copy(alpha=.18f),Color.Transparent),center=Offset(size.width*.8f,0f),radius=size.width*.6f),radius=size.width*.6f,center=Offset(size.width*.8f,0f))
}}
@Composable private fun Ribbon(modifier:Modifier=Modifier){Canvas(modifier){
    val w=size.width;val h=size.height
    val p=Path().apply{moveTo(-w*.3f,h*.16f);cubicTo(w*1.2f,-h*.15f,w*1.5f,h*.40f,w*.18f,h*.48f);cubicTo(-w*.4f,h*.64f,w*1.5f,h*.83f,w*.48f,h*1.08f)}
    drawPath(p,Brush.verticalGradient(listOf(Blue.copy(alpha=.22f),Color.Transparent,Violet.copy(alpha=.28f),Blue.copy(alpha=.28f))),style=Stroke(w*.36f))
    drawPath(p,Brush.verticalGradient(listOf(Color.White.copy(alpha=.55f),Color.Transparent,Violet.copy(alpha=.68f),Color(0xFF89C9FF).copy(alpha=.85f))),style=Stroke(w*.018f))
    val p2=Path().apply{moveTo(w*1.1f,h*.21f);cubicTo(-w*.4f,h*.32f,-w*.38f,h*.84f,w*1.12f,h*.95f)}
    drawPath(p2,Brush.linearGradient(listOf(Violet.copy(alpha=.2f),Color.Transparent,Blue.copy(alpha=.35f))),style=Stroke(w*.3f))
    drawPath(p2,Brush.linearGradient(listOf(Violet.copy(alpha=.75f),Color.Transparent,Color.White.copy(alpha=.5f))),style=Stroke(w*.012f))
}}
@Composable private fun App(){
    var screen by remember{mutableStateOf(0)};var catalog by remember{mutableStateOf(emptyCatalog)};var api by remember{mutableStateOf<CatalogApi?>(null)}
    var query by remember{mutableStateOf("")};var busy by remember{mutableStateOf(false)};var message by remember{mutableStateOf("")};var login by remember{mutableStateOf(true)}
    var selected by remember{mutableStateOf<MediaEntry?>(null)};var playing by remember{mutableStateOf<MediaEntry?>(null)};var episodes by remember{mutableStateOf(emptyList<MediaEntry>())};var favorites by remember{mutableStateOf(setOf<String>())};val history=remember{mutableStateMapOf<String,Long>()};val scope=rememberCoroutineScope()
    val context=LocalContext.current
    val store=remember(context){LibraryStore(context.applicationContext)}
    val session=remember(context){SessionStore(context.applicationContext)}
    var savedAccount by remember{mutableStateOf<Credentials?>(null)}
    var storageNotice by remember{mutableStateOf("")}
    var starting by remember{mutableStateOf(true)}
    val all=remember(catalog){catalog.movies+catalog.series+catalog.live}
    val quickArt=remember(catalog){mapOf(
        1 to catalog.live.firstOrNull{it.image.isNotBlank()}?.image.orEmpty(),
        2 to catalog.movies.firstOrNull{it.image.isNotBlank()}?.image.orEmpty(),
        3 to catalog.series.firstOrNull{it.image.isNotBlank()}?.image.orEmpty(),
        4 to all.firstOrNull{it.image.isNotBlank()&&Regex("sport|رياض|football|soccer",RegexOption.IGNORE_CASE).containsMatchIn(it.category)}?.image.orEmpty(),
        5 to all.firstOrNull{it.image.isNotBlank()&&Regex("kids|children|cartoon|jeunesse|أطفال|اطفال",RegexOption.IGNORE_CASE).containsMatchIn(it.category)}?.image.orEmpty())}
    // Keep the live browser state above the playback branch so Back restores it.
    var liveCategory by remember { mutableStateOf("") }
    var liveChannel by remember { mutableStateOf("") }
    var restoreLiveFocus by remember { mutableStateOf(false) }
    val liveCategoryScroll=rememberLazyListState()
    val liveChannelScroll=rememberLazyListState()
    val liveVisible=remember(catalog.live,liveCategory){
        catalog.live.filter{liveCategory.isBlank() || liveCategory in it.categoryIds || it.category==liveCategory}
    }
    fun playLive(e:MediaEntry){
        if(api==null)return
        selected=null;liveChannel=e.key;restoreLiveFocus=screen==1;playing=e
    }
    var connectJob by remember{mutableStateOf<kotlinx.coroutines.Job?>(null)}
    var catalogJob by remember{mutableStateOf<kotlinx.coroutines.Job?>(null)}
    var catalogLoading by remember{mutableStateOf(false)}
    var catalogMessage by remember{mutableStateOf("")}
    var episodeJob by remember{mutableStateOf<kotlinx.coroutines.Job?>(null)}
    fun changeFavorite(e:MediaEntry){favorites=if(e.key in favorites)favorites-e.key else favorites+e.key;api?.let{store.saveFavorites(it.profileId,favorites)}}
    fun savePosition(e:MediaEntry,position:Long){if(e.kind!=Kind.LIVE){history[e.key]=position;if(e.kind==Kind.EPISODE&&selected?.kind==Kind.SERIES)selected?.let{history[it.key]=position};api?.let{store.saveHistory(it.profileId,history.toMap())}}}
    fun startCatalogLoad(a:CatalogApi, expiry:Long?){
        catalogJob?.cancel()
        catalogLoading=true;catalogMessage=""
        catalogJob=scope.launch{
            try{
                val loaded=a.loadCatalog(expiry)
                if(api===a)catalog=loaded
            }catch(ex:kotlinx.coroutines.CancellationException){throw ex}
            catch(_:Exception){
                if(api===a)catalogMessage="تم الاتصال بالحساب، لكن تعذر تحميل المكتبة. تحقق من استجابة الخادم ثم أعد المحاولة."
            }finally{
                if(api===a)catalogLoading=false
            }
        }
    }
    fun disconnect(){
        connectJob?.cancel();catalogJob?.cancel();episodeJob?.cancel();savedAccount=null
        catalogLoading=false;catalogMessage=""
        storageNotice=if(runCatching{session.clear()}.isSuccess) "" else "تعذر حذف الحساب المحفوظ. امسح بيانات التطبيق من إعدادات الجهاز."
        api=null;catalog=emptyCatalog;liveCategory="";liveChannel="";restoreLiveFocus=false;favorites=emptySet();history.clear();screen=0;selected=null;playing=null;query="";busy=false;message="";login=true
    }
    fun connect(c:Credentials, rememberNew:Boolean){
        if(connectJob?.isActive==true)return
        connectJob=scope.launch{
            busy=true;message=""
            try{
                val a=CatalogApi(c)
                // Authenticate the account first. Do not wait for large channel/movie lists.
                val expiry=a.authenticate()
                if(rememberNew){
                    val persisted=runCatching{session.save(c)}.isSuccess
                    savedAccount=c
                    storageNotice=if(persisted) "" else "تم الاتصال، لكن تعذر حفظ الحساب مشفرًا على هذا الجهاز. قد يلزم تسجيل الدخول مجددًا."
                    if(!persisted)runCatching{session.clear()}
                }
                liveCategoryScroll.requestScrollToItem(0);liveChannelScroll.requestScrollToItem(0)
                api=a;catalog=Catalog(emptyList(),emptyList(),emptyList(),expiry)
                liveCategory="";liveChannel="";restoreLiveFocus=false;login=false;screen=0;selected=null;query=""
                favorites=store.favorites(a.profileId);history.clear();history.putAll(store.history(a.profileId))
                // Login is complete here; the catalog continues loading in the background.
                busy=false
                startCatalogLoad(a,expiry)
            }catch(ex:kotlinx.coroutines.CancellationException){throw ex}
            catch(ex:Exception){
                message=when{
                    ex is java.io.InterruptedIOException -> "انتهت مهلة الاتصال بالخادم (20 ثانية). تحقق من الإنترنت أو حالة الخادم ثم أعد المحاولة."
                    ex is java.net.UnknownHostException -> "تعذر العثور على خادم الخدمة. تحقق من الإنترنت وعنوان الخادم."
                    ex is java.net.ConnectException -> "تعذر فتح اتصال بالخادم. قد يكون الخادم متوقفًا أو لا يقبل الاتصال الآن."
                    ex.message=="Account inactive" -> "الحساب غير نشط أو انتهت صلاحيته."
                    ex.message=="Invalid account response" -> "استجابة الخادم غير متوقعة. تحقق من عنوان الخدمة."
                    ex.message?.startsWith("HTTP_REDIRECT")==true -> "الخادم أعاد توجيه طلب الدخول. يلزم التحقق من عنوان HTTP/HTTPS للخدمة."
                    ex.message?.startsWith("HTTP ")==true -> "رفض الخادم الطلب (${ex.message}). تحقق من بيانات الحساب."
                    else -> "تعذر التحقق من الحساب (${ex.javaClass.simpleName}). تحقق من الخادم والإنترنت."
                }
            }finally{busy=false}
        }
    }
    LaunchedEffect(Unit){
        val result=runCatching{session.read()}
        savedAccount=result.getOrNull()
        if(result.isFailure){message="تعذر قراءة الحساب المحفوظ. أدخل بياناتك من جديد.";runCatching{session.clear()}}
        starting=false
        savedAccount?.let{connect(it,false)}
    }

    var time by remember{mutableStateOf("")};LaunchedEffect(Unit){while(true){time=SimpleDateFormat("HH:mm",Locale.getDefault()).format(Date());delay(1000)}}
    fun open(e:MediaEntry){episodeJob?.cancel();busy=false;if(e.kind==Kind.LIVE){playLive(e);return};selected=e;episodes=emptyList();message="";if(e.kind==Kind.SERIES){episodeJob=scope.launch{busy=true;try{episodes=api?.episodes(e).orEmpty()}catch(ex:kotlinx.coroutines.CancellationException){throw ex}catch(_:Exception){message="تعذر تحميل الحلقات"}finally{busy=false}}}}
    fun closeLogin(){connectJob?.cancel();busy=false;message="";if(api==null){(context as? android.app.Activity)?.finish()}else login=false}

    BackHandler(screen!=0||selected!=null||playing!=null||login||query.isNotBlank()){when{playing!=null->playing=null;login->closeLogin();selected!=null->{episodeJob?.cancel();selected=null;busy=false};query.isNotBlank()->query="";else->screen=0}}
    if(playing!=null && api!=null){
        val e=playing!!
        val live=e.kind==Kind.LIVE
        val switchList=if(liveVisible.any{it.key==e.key})liveVisible else catalog.live
        val switchChannel:((Int)->Unit)?=if(live) { delta ->
            val index=switchList.indexOfFirst{it.key==e.key}
            if(index>=0 && switchList.isNotEmpty()){
                val next=(index+delta+switchList.size)%switchList.size
                playLive(switchList[next])
            }
        } else null
        key(e.key){Playback(api!!.stream(e),history[e.key]?:0L,{savePosition(e,it)},{playing=null},switchChannel)}
        return
    }
    if(login){Login(busy||starting,message,storageNotice,savedAccount?.user,
        retry=if(savedAccount!=null){{savedAccount?.let{connect(it,false)};Unit}}else null,
        connect={c->connect(c,true)});return}
    BoxWithConstraints(Modifier.fillMaxSize().background(Bg)){val wide=maxWidth>=700.dp;val firstFocus=remember{FocusRequester()};LaunchedEffect(wide){if(wide&&screen!=1)runCatching{firstFocus.requestFocus()}};val sidebarWidth=(maxWidth*.175f).coerceIn(130.dp,240.dp);val compact=wide&&maxHeight<650.dp;val navHeight=if(wide)((maxHeight-100.dp)/11f).coerceIn(23.dp,43.dp) else 43.dp;val heroHeight=if(wide)(maxHeight*.36f).coerceIn(125.dp,300.dp) else 245.dp;val tileHeight=if(wide)(maxHeight*.105f).coerceIn(42.dp,76.dp) else 76.dp;GlassBackground(Modifier.matchParentSize())
        Row(Modifier.fillMaxSize().padding(if(wide) 7.dp else 8.dp),horizontalArrangement=Arrangement.spacedBy(9.dp)){
            if(wide){val shape=RoundedCornerShape(30.dp);Box(Modifier.width(sidebarWidth).fillMaxHeight().clip(shape).background(Brush.verticalGradient(listOf(Color(0xFF263450),Color(0xFF121A30),Color(0xFF221C48)))).border(1.dp,Color(0xFF7B8BCD).copy(alpha=.65f),shape)){Ribbon(Modifier.matchParentSize());Column(Modifier.fillMaxSize().padding(7.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(if(compact) 2.dp else 4.dp)){Brand(compact);Spacer(Modifier.height(if(compact) 3.dp else 12.dp));nav.forEachIndexed{i,p->NavButton(p.first,p.second,screen==i,if(i==0)Modifier.focusRequester(firstFocus)else Modifier,navHeight){episodeJob?.cancel();busy=false;screen=i;query="";selected=null}}}}}
            Column(Modifier.weight(1f).fillMaxHeight()){
                if(!wide){Brand();LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){items(nav.size){i->GlassButton(nav[i].second,selected=screen==i){episodeJob?.cancel();busy=false;screen=i;query="";selected=null}}};Spacer(Modifier.height(8.dp))}
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp),modifier=Modifier.fillMaxWidth()){
                    SearchBar(query,{query=it;selected=null},Modifier.weight(1f),compact)
                    if(wide){
                        HeaderIcon("mic")
                        HeaderIcon("bell")
                        HeaderIcon("user"){login=true;message=""}
                    }
                    SubscriptionChip(api!=null,catalog.expiry){login=true;message=""}
                    if(wide)Text(time,color=Color.White,fontWeight=FontWeight.SemiBold,fontSize=18.sp)
                }
                if(storageNotice.isNotBlank())Text(storageNotice,color=Color(0xFFFFC080),fontSize=12.sp)
                if(catalogLoading)Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    CircularProgressIndicator(Modifier.size(16.dp),strokeWidth=2.dp,color=Violet)
                    Text("تم الاتصال. جارٍ تحميل القنوات والأفلام والمسلسلات…",color=Muted,fontSize=12.sp)
                }
                if(catalogMessage.isNotBlank())Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    Text(catalogMessage,color=Color(0xFFFFC080),fontSize=12.sp,modifier=Modifier.weight(1f))
                    GlassButton("إعادة التحميل"){api?.let{startCatalogLoad(it,catalog.expiry)}}
                }
                Spacer(Modifier.height(8.dp))
                if(selected!=null){val e=selected!!;Column(Modifier.verticalScroll(rememberScrollState())){GlassButton("‹ رجوع"){selected=null};Hero(e,wide,{if(e.kind!=Kind.SERIES)playing=e},{},0,1,showDetails=false);Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){GlassButton(if(e.key in favorites) "إزالة من المفضلة" else "☆ المفضلة"){changeFavorite(e)};if(e.kind!=Kind.SERIES)GlassButton("▶ تشغيل"){playing=e}};if(busy)CircularProgressIndicator();if(message.isNotBlank())Text(message);episodes.forEach{ep->GlassButton(ep.title,Modifier.fillMaxWidth().padding(vertical=3.dp)){playing=ep}}};return@Column}
                if(query.isNotBlank()){GridContent("نتائج البحث",all.filter{it.title.contains(query,true)},wide,::open);return@Column}
                when(screen){
                    0->LazyColumn(verticalArrangement=Arrangement.spacedBy(if(compact) 7.dp else 11.dp)){
                        item{val featured=remember(catalog){(catalog.movies+catalog.series).filter{it.backdrop.isNotBlank()}.take(5).ifEmpty{(catalog.movies+catalog.series).take(5)}};var slide by remember{mutableIntStateOf(0)};LaunchedEffect(featured){slide=0;while(featured.size>1){delay(8500);slide=(slide+1)%featured.size}};val basic=featured.getOrNull(slide);val currentApi=api;var enriched by remember(basic?.key,currentApi){mutableStateOf(basic)};LaunchedEffect(basic?.key,currentApi){if(basic!=null&&currentApi!=null){try{enriched=currentApi.enrich(basic)}catch(ex:kotlinx.coroutines.CancellationException){throw ex}catch(_:Exception){enriched=basic}}};val e=enriched;Hero(e,wide,{if(e!=null){if(e.kind==Kind.SERIES)open(e)else playing=e}else if(api==null)login=true else screen=2},{if(e!=null)open(e) else if(api==null)login=true else screen=2},slide,maxOf(1,featured.size),heroHeight=heroHeight,connected=api!=null,onNext={if(featured.isNotEmpty())slide=(slide+1)%featured.size})}
                        item{if(wide){Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){listOf(5,4,3,2,1).forEach{i->CategoryTile(i,Modifier.weight(1f),tileHeight,quickArt[i].orEmpty()){screen=i}}}}else{LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){items(listOf(5,4,3,2,1)){i->CategoryTile(i,Modifier.width(145.dp),art=quickArt[i].orEmpty()){screen=i}}}}}
                        item{Shelf("أحدث الأفلام",catalog.movies,wide,{screen=2},::open,largePosters=true)}
                        item{Shelf("أحدث المسلسلات",catalog.series,wide,{screen=3},::open,largePosters=true)}
                        item{Shelf("القنوات المباشرة",catalog.live,wide,{screen=1},::open)}
                    }
                    1->{
                        val currentApi=api
                        val loader:(suspend (MediaCategory)->Unit)?=if(currentApi==null)null else { c ->
                            val fresh=currentApi.loadCategory(Kind.LIVE,c,catalog.info(Kind.LIVE).categories)
                            if(api===currentApi)catalog=catalog.merge(Kind.LIVE,c.id,fresh)
                        }
                        LiveBrowser(catalog.live,catalog.info(Kind.LIVE),liveCategory,liveChannel,
                            liveCategoryScroll,liveChannelScroll,restoreLiveFocus,
                            onCategory={ id ->
                                if(liveCategory!=id){liveCategory=id;liveChannel="";restoreLiveFocus=false;scope.launch{liveChannelScroll.scrollToItem(0)}}
                            },onRestored={restoreLiveFocus=false},onChannel=::playLive,fetch=loader,
                            onRetryCatalog={currentApi?.let{startCatalogLoad(it,catalog.expiry)}})
                    }
                    2,3->{
                        val kind=if(screen==2)Kind.MOVIE else Kind.SERIES
                        val currentApi=api
                        val loader:(suspend (MediaCategory)->Unit)?=if(currentApi==null)null else { c ->
                            val fresh=currentApi.loadCategory(kind,c,catalog.info(kind).categories)
                            if(api===currentApi)catalog=catalog.merge(kind,c.id,fresh)
                        }
                        key(kind){GridContent(nav[screen].second,catalog.entries(kind),wide,::open,kind,catalog.info(kind),loader)}
                    }
                    4->GridContent(nav[screen].second,all.filter{Regex("sport|رياض|football|soccer",RegexOption.IGNORE_CASE).containsMatchIn(it.category)},wide,::open)
                    5->GridContent(nav[screen].second,all.filter{Regex("kids|children|cartoon|jeunesse|أطفال|اطفال",RegexOption.IGNORE_CASE).containsMatchIn(it.category)},wide,::open)
                    6->GridContent(nav[screen].second,all.filter{it.key in favorites},wide,::open)
                    7->GridContent(nav[screen].second,all.filter{it.key in history},wide,::open)
                    8->Text("التحميلات غير مدعومة حاليًا",color=Muted)
                    9->Column(verticalArrangement=Arrangement.spacedBy(12.dp)){Text("الإعدادات",fontSize=24.sp);Text("NEO4K PRO · iOS 27 Liquid Glass Edition",color=Muted);Text(catalog.expiry?.let{"انتهاء الاشتراك: "+SimpleDateFormat("dd/MM/yyyy",Locale.getDefault()).format(Date(it*1000))}?:"لا يوجد تاريخ اشتراك متاح");GlassButton("تغيير الحساب"){login=true;message=""};GlassButton("تسجيل الخروج وحذف الحساب المحفوظ"){disconnect()};if(api!=null)GlassButton("مسح المفضلة وسجل المشاهدة"){api?.let{store.clear(it.profileId)};favorites=emptySet();history.clear()}}
                }
            }
        }
    }
}
@Composable private fun HeaderIcon(symbol:String,onClick:(()->Unit)?=null){
    var focused by remember{mutableStateOf(false)}
    val shape=RoundedCornerShape(50)
    var modifier=Modifier.size(42.dp).onFocusChanged{focused=it.isFocused}
        .shadow(if(focused)8.dp else 1.dp,shape,ambientColor=Violet,spotColor=Violet)
        .clip(shape)
        .background(Brush.linearGradient(listOf(Color(0xFF283651),Color(0xFF121A2C))))
        .border(if(focused)2.dp else 1.dp,if(focused)Color.White else Color(0xFF7887B5).copy(alpha=.72f),shape)
    if(onClick!=null)modifier=modifier.clickable(onClick=onClick)
    Box(modifier,contentAlignment=Alignment.Center){
        Canvas(Modifier.size(21.dp)){
            val c=Color(0xFFEAF0FF);val sw=1.8.dp.toPx();val w=size.width;val h=size.height
            when(symbol){
                "mic"->{
                    drawRoundRect(c,Offset(w*.38f,h*.06f),Size(w*.24f,h*.53f),CornerRadius(w*.12f),style=Stroke(sw))
                    drawArc(c,0f,180f,false,Offset(w*.19f,h*.20f),Size(w*.62f,h*.60f),style=Stroke(sw))
                    drawLine(c,Offset(w*.5f,h*.79f),Offset(w*.5f,h*.94f),sw,cap=StrokeCap.Round)
                    drawLine(c,Offset(w*.34f,h*.94f),Offset(w*.66f,h*.94f),sw,cap=StrokeCap.Round)
                }
                "bell"->{
                    val p=Path().apply{moveTo(w*.22f,h*.72f);quadraticTo(w*.31f,h*.62f,w*.31f,h*.42f);cubicTo(w*.31f,h*.08f,w*.69f,h*.08f,w*.69f,h*.42f);quadraticTo(w*.69f,h*.62f,w*.78f,h*.72f);close()}
                    drawPath(p,c,style=Stroke(sw,cap=StrokeCap.Round,join=StrokeJoin.Round))
                    drawArc(c,0f,180f,false,Offset(w*.39f,h*.67f),Size(w*.22f,h*.19f),style=Stroke(sw))
                    drawCircle(Color(0xFFFF586C),radius=w*.105f,center=Offset(w*.86f,h*.13f))
                }
                else->{
                    drawCircle(c,radius=w*.17f,center=Offset(w*.5f,h*.29f),style=Stroke(sw))
                    drawArc(c,180f,180f,false,Offset(w*.17f,h*.43f),Size(w*.66f,h*.50f),style=Stroke(sw))
                }
            }
        }
    }
}

@Composable private fun Brand(compact:Boolean=false,large:Boolean=false){
    Row(Modifier.padding(if(compact) 2.dp else 5.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(if(large) 12.dp else 6.dp)){
        Canvas(Modifier.size(if(large) 68.dp else if(compact) 32.dp else 40.dp)){
            val p=Path().apply{moveTo(size.width*.23f,size.height*.12f);quadraticTo(size.width*.04f,size.height*.03f,size.width*.04f,size.height*.27f);lineTo(size.width*.04f,size.height*.77f);quadraticTo(size.width*.04f,size.height*.98f,size.width*.24f,size.height*.88f);lineTo(size.width*.85f,size.height*.60f);quadraticTo(size.width*1.04f,size.height*.50f,size.width*.85f,size.height*.40f);close()}
            drawPath(p,Brush.linearGradient(listOf(Color(0xFF96E8FF),Blue,Color(0xFF5D43DC),Color(0xFFE499FF))))
            drawPath(p,Color.White.copy(alpha=.55f),style=Stroke(1.dp.toPx()))
            val center=Path().apply{moveTo(size.width*.27f,size.height*.31f);lineTo(size.width*.65f,size.height*.5f);lineTo(size.width*.27f,size.height*.69f);close()}
            drawPath(center,Brush.linearGradient(listOf(Color(0xFF101A42),Color(0xFF24164D))))
        }
        Column{Row{Text("NEO4K",fontSize=if(large) 27.sp else if(compact) 14.sp else 17.sp,fontWeight=FontWeight.Black,color=Color.White,maxLines=1);Text("PRO",fontSize=if(large) 27.sp else if(compact) 14.sp else 17.sp,fontWeight=FontWeight.Black,color=Color(0xFFB98CFF),maxLines=1)};Text("iOS 27 Liquid Glass Edition",fontSize=if(large) 13.sp else if(compact) 8.sp else 9.sp,color=Color(0xFFC0A5FF),fontWeight=FontWeight.Medium,maxLines=1)}
    }
}
@Composable private fun Hero(e:MediaEntry?,wide:Boolean,play:()->Unit,details:()->Unit,slide:Int,count:Int,showDetails:Boolean=true,heroHeight:Dp=if(wide) 255.dp else 245.dp,connected:Boolean=false,onNext:(()->Unit)?=null){
    val shape=RoundedCornerShape(27.dp);Box(Modifier.fillMaxWidth().height(heroHeight).clip(shape).background(Brush.linearGradient(listOf(Color(0xFF1C345B),Color(0xFF38235B),Color(0xFF0A0F20)))).border(1.dp,Color(0xFF6874B9),shape)){
        if(e!=null && (e.backdrop.isNotBlank() || e.image.isNotBlank()))AsyncImage(e.backdrop.ifBlank{e.image},null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop) else Canvas(Modifier.fillMaxSize()){val center=Offset(size.width*.24f,size.height*.55f);drawCircle(Brush.radialGradient(listOf(Color(0xFFFFB978).copy(alpha=.8f),Color(0xFF7250A9).copy(alpha=.35f),Color.Transparent),center=center,radius=size.height*.85f),size.height*.85f,center);drawCircle(Color(0xFFA9B9FF).copy(alpha=.32f),size.height*.37f,center,style=Stroke(2f));drawCircle(Color(0xFF99A1FF).copy(alpha=.22f),size.height*.44f,center,style=Stroke(1f))}
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(Color.Transparent,Color(0xFF090D19).copy(alpha=.55f),Color(0xFF090D19).copy(alpha=.96f)))))
        if(e!=null&&e.quality.isNotBlank()&&Regex("4K|HDR|UHD",RegexOption.IGNORE_CASE).containsMatchIn(e.quality)){
            Text(e.quality,Modifier.align(Alignment.TopEnd).padding(13.dp).clip(RoundedCornerShape(6.dp))
                .background(Color(0xFFFFC72C)).padding(horizontal=9.dp,vertical=4.dp),
                color=Color(0xFF17120A),fontSize=11.sp,fontWeight=FontWeight.Black)
        }
        Column(Modifier.align(Alignment.CenterEnd).fillMaxWidth(if(wide) .48f else .9f).padding(if(wide) 12.dp else 16.dp),horizontalAlignment=Alignment.End,verticalArrangement=Arrangement.spacedBy(4.dp)){
            Text(if(e==null)"NEO4K PRO" else if(e.kind==Kind.LIVE)"LIVE" else if(e.quality.isNotBlank())e.quality else "CINEMA",color=Color(0xFFDFCBFF),fontSize=11.sp,fontWeight=FontWeight.Bold)
            Text(e?.title?:"عالمك السينمائي",fontSize=if(wide) 34.sp else 26.sp,letterSpacing=1.sp,color=Color.White,fontWeight=FontWeight.Bold,maxLines=2,overflow=TextOverflow.Ellipsis)
            if(e!=null){val meta=listOf(e.quality,e.duration,e.rating.takeIf{it.isNotBlank()}?.let{"IMDb $it"}.orEmpty()).filter{it.isNotBlank()};if(meta.isNotEmpty())Text(meta.joinToString("  ·  "),color=Color(0xFFFFD27B),fontSize=11.sp)}
            Text(e?.description?.takeIf{it.isNotBlank()}?:if(e==null){if(connected)"اختر فئة الأفلام أو المسلسلات لجلب المحتوى المتاح." else "اتصل بخادمك لعرض مكتبة المحتوى المتاحة."} else e.category,color=Muted,fontSize=13.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
            Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){if(showDetails&&e!=null)GlassButton("التفاصيل",action=details);if(showDetails||e?.kind!=Kind.SERIES)GlassButton(if(e==null){if(connected)"استعراض" else "اتصال"} else if(e.kind==Kind.SERIES)"الحلقات" else "▶ شاهد الآن",selected=true,action=play)}
        }
        if(onNext!=null&&count>1){Box(Modifier.align(Alignment.CenterStart).padding(10.dp).size(38.dp).clip(RoundedCornerShape(50)).background(Color(0x66141B2E)).border(1.dp,Color(0xFF8E9BC8).copy(alpha=.6f),RoundedCornerShape(50)).clickable(onClick=onNext),contentAlignment=Alignment.Center){Text("‹",color=Color.White,fontSize=22.sp)};Row(Modifier.align(Alignment.BottomCenter).padding(9.dp),horizontalArrangement=Arrangement.spacedBy(5.dp)){repeat(count){i->Box(Modifier.width(if(i==slide) 22.dp else 7.dp).height(7.dp).clip(RoundedCornerShape(50)).background(if(i==slide)Violet else Muted.copy(alpha=.55f)))}}}
    }
}
@Composable private fun Shelf(title:String,entries:List<MediaEntry>,wide:Boolean,more:()->Unit,open:(MediaEntry)->Unit,largePosters:Boolean=false){
    Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
            GlassButton("‹ عرض الكل",action=more)
            Spacer(Modifier.weight(1f))
            Text(title,color=Color.White,fontWeight=FontWeight.Bold,fontSize=if(wide)19.sp else 17.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
            Spacer(Modifier.width(7.dp))
            Box(Modifier.width(4.dp).height(19.dp).clip(RoundedCornerShape(3.dp)).background(Brush.verticalGradient(listOf(Color(0xFFC49BFF),Violet))))
        }
        if(entries.isEmpty())Text("لا توجد عناصر محمّلة بعد. افتح القسم واختر فئة.",color=Muted,fontSize=12.sp,modifier=Modifier.fillMaxWidth().padding(8.dp),textAlign=TextAlign.End)
        else LazyRow(horizontalArrangement=Arrangement.spacedBy(if(wide)10.dp else 8.dp),contentPadding=PaddingValues(horizontal=3.dp,vertical=4.dp)){
            items(entries.take(24),key={it.key}){Poster(it,wide,largePosters){open(it)}}
        }
    }
}
@Composable private fun Poster(e:MediaEntry?,wide:Boolean,large:Boolean=false,open:()->Unit){
    var focus by remember{mutableStateOf(false)}
    val shape=RoundedCornerShape(13.dp)
    val scale by animateFloatAsState(if(focus)1.045f else 1f,label="poster-focus")
    val live=e?.kind==Kind.LIVE
    val posterWidth=when{live->if(wide)142.dp else 126.dp;large->if(wide)132.dp else 116.dp;else->if(wide)118.dp else 106.dp}
    val posterHeight=when{live->if(wide)100.dp else 90.dp;large->if(wide)192.dp else 170.dp;else->if(wide)172.dp else 156.dp}
    Box(Modifier.width(posterWidth).height(posterHeight).graphicsLayer{scaleX=scale;scaleY=scale}
        .onFocusChanged{focus=it.isFocused}
        .shadow(if(focus)13.dp else 3.dp,shape,ambientColor=Violet,spotColor=Violet)
        .clip(shape)
        .background(Brush.linearGradient(listOf(Color(0xFF263B5A),Color(0xFF211A3A),Bg)))
        .border(if(focus)2.dp else 1.dp,if(focus)Color(0xFFE4D5FF) else Color(0xFF65769A).copy(alpha=.72f),shape)
        .then(if(e!=null)Modifier.clickable(onClick=open) else Modifier)){
        if(!e?.image.isNullOrBlank())AsyncImage(e!!.image,null,
            if(live)Modifier.fillMaxWidth().fillMaxHeight(.70f).padding(9.dp) else Modifier.fillMaxSize(),
            contentScale=if(live)ContentScale.Fit else ContentScale.Crop)
        else Text(if(live)"▣" else "▶",Modifier.align(Alignment.Center),fontSize=25.sp,color=Muted.copy(alpha=.7f))
        if(!e?.quality.isNullOrBlank())Text(e!!.quality,Modifier.align(Alignment.TopEnd).padding(5.dp)
            .clip(RoundedCornerShape(5.dp)).background(Color(0xFFFFC72C))
            
            .padding(horizontal=5.dp,vertical=2.dp),color=Color(0xFF17120A),fontSize=9.sp,fontWeight=FontWeight.Black)
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent,Color.Black.copy(alpha=.97f))))
            .padding(horizontal=6.dp,vertical=8.dp)){
            Text(e?.title?:"غير متصل",fontSize=if(wide)12.sp else 11.sp,color=Color.White,
                fontWeight=if(focus)FontWeight.SemiBold else FontWeight.Medium,maxLines=2,
                overflow=TextOverflow.Ellipsis,textAlign=TextAlign.Center,modifier=Modifier.fillMaxWidth())
        }
    }
}
@Composable private fun CategoryCard(c:MediaCategory,kind:Kind?,selected:Boolean,modifier:Modifier=Modifier,action:()->Unit){
    var focused by remember{mutableStateOf(false)};val active=focused||selected;val shape=RoundedCornerShape(13.dp)
    val accent=when(kind){Kind.LIVE->Violet;Kind.MOVIE->Color(0xFFFF9364);Kind.SERIES->Color(0xFFE35780);else->Blue}
    Row(modifier.height(56.dp).onFocusChanged{focused=it.isFocused}.shadow(if(active)8.dp else 1.dp,shape,ambientColor=accent,spotColor=accent).clip(shape).background(Brush.linearGradient(listOf(accent.copy(alpha=if(active).55f else .17f),Color(0xFF162238),Color(0xFF111729)))).border(if(focused)2.dp else 1.dp,if(active)Color(0xFFE6D3FF) else accent.copy(alpha=.4f),shape).clickable(onClick=action).padding(horizontal=7.dp,vertical=4.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
        if(c.image.isNotBlank())AsyncImage(c.image,null,Modifier.size(33.dp),contentScale=ContentScale.Fit)else Text(if(c.id.isEmpty())"▦" else when(kind){Kind.LIVE->"▣";Kind.MOVIE->"◉";Kind.SERIES->"▤";else->"◇"},color=Color.White,fontSize=20.sp)
        Text(c.title,color=Color.White,fontSize=12.sp,fontWeight=if(active)FontWeight.Bold else FontWeight.Medium,modifier=Modifier.weight(1f),maxLines=3,overflow=TextOverflow.Ellipsis,textAlign=TextAlign.End)
    }
}
@Composable private fun GridContent(title:String,entries:List<MediaEntry>,wide:Boolean,open:(MediaEntry)->Unit,kind:Kind?=null,info:SectionInfo=SectionInfo(),fetch:(suspend (MediaCategory)->Unit)?=null){
    val derived=remember(entries){entries.filter{it.category.isNotBlank()}.groupBy{it.categoryIds.firstOrNull()?:it.category}.map{(id,items)->MediaCategory(id,items.first().category)}}
    val categories=remember(info.categories,derived){if(info.categories.isNotEmpty())info.categories else derived}
    val icons=remember(entries,categories){
        val result=mutableMapOf<String,String>()
        entries.forEach{e->if(e.image.isNotBlank()){e.categoryIds.forEach{id->if(id !in result)result[id]=e.image};if(e.category.isNotBlank()&&e.category !in result)result[e.category]=e.image}}
        categories.map{c->if(c.image.isBlank())c.copy(image=result[c.id].orEmpty())else c}
    }
    var category by remember(title){mutableStateOf("")}
    var loading by remember(title){mutableStateOf(false)}
    var error by remember(title){mutableStateOf("")}
    var retry by remember(title){mutableIntStateOf(0)}
    val filtered=remember(entries,category){if(category.isBlank())entries else entries.filter{category in it.categoryIds||it.category==category}}
    val currentCategory=categories.find{it.id==category}
    val cinematic=kind==Kind.MOVIE||kind==Kind.SERIES
    val shelves=remember(entries,category,categories,filtered,currentCategory){
        if(!cinematic) emptyList() else if(category.isNotBlank()) {
            listOf(MediaShelfGroup(category,currentCategory?.title?:title,filtered))
        } else {
            val grouped=entries.groupBy{e->e.categoryIds.firstOrNull()?.takeIf{it.isNotBlank()}?:e.category.ifBlank{"__recent"}}
            val orderedKeys=categories.map{it.id}.filter{it in grouped}+grouped.keys.filter{it !in categories.map{c->c.id}}
            orderedKeys.distinct().mapNotNull{id->
                val rows=grouped[id]?:return@mapNotNull null
                val label=categories.firstOrNull{it.id==id}?.title?:rows.first().category.ifBlank{if(id=="__recent")"أضيفت مؤخرًا" else title}
                MediaShelfGroup(id,label,rows)
            }
        }
    }
    LaunchedEffect(title,category,retry){
        error="";loading=false
        if(fetch!=null&&currentCategory!=null&&info.categories.any{it.id==category}&&category !in info.loadedIds&&(info.partial||filtered.isEmpty()||retry>0)){
            loading=true
            try{fetch(currentCategory)}catch(e:kotlinx.coroutines.CancellationException){throw e}catch(_:Exception){error="تعذر جلب هذه الفئة من الخادم"}finally{loading=false}
        }
    }
    Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(8.dp)){
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
            Text("${filtered.size} عنصر",color=Muted,fontSize=12.sp)
            Spacer(Modifier.weight(1f))
            Text(title,color=Color.White,fontSize=if(wide)23.sp else 21.sp,fontWeight=FontWeight.Bold)
        }
        if(categories.isNotEmpty()){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                Text("الفئات · ${categories.size}",color=Muted,fontSize=12.sp)
                Spacer(Modifier.weight(1f))
                Text("اختر فئة للتصفح",fontSize=11.sp,color=Muted)
            }
            val cards=listOf(MediaCategory("","الكل"))+icons
            LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp),contentPadding=PaddingValues(horizontal=2.dp,vertical=3.dp)){
                items(cards,key={if(it.id.isBlank())"__all__" else it.id}){c->
                    CategoryCard(c,kind,category==c.id,Modifier.width(if(wide)166.dp else 148.dp)){
                        category=c.id;retry=0
                    }
                }
            }
        }
        if(loading)Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
            CircularProgressIndicator(Modifier.size(20.dp),color=Violet,strokeWidth=2.dp)
            Text("جلب الفئة من الخادم...",color=Muted,fontSize=12.sp)
        }
        if(error.isNotBlank())Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
            Text(error,color=Color(0xFFFFA0A0),fontSize=12.sp)
            GlassButton("إعادة المحاولة"){retry++}
        }
        if(info.note.isNotBlank()&&category.isBlank())Text(info.note,color=Muted,fontSize=11.sp,maxLines=2)
        if(cinematic){
            if(filtered.isEmpty()&&!loading){
                Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center){
                    Text(if(categories.isNotEmpty()&&category.isBlank())"اختر فئة من الأعلى لعرض الأفلام والمسلسلات" else "لا توجد عناصر متاحة في هذه الفئة",
                        color=Muted,fontSize=14.sp,textAlign=TextAlign.Center)
                }
            }else{
                LazyColumn(Modifier.weight(1f).fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(14.dp),contentPadding=PaddingValues(bottom=18.dp)){
                    items(shelves,key={it.id.ifBlank{it.title}}){group->
                        Shelf(group.title,group.entries,wide,{category=group.id;retry=0},open,largePosters=true)
                    }
                }
            }
        }else{
            if(filtered.isEmpty())Text("لا توجد عناصر متاحة",color=Muted,fontSize=13.sp)
            else LazyVerticalGrid(columns=GridCells.Adaptive(if(kind==Kind.LIVE)126.dp else if(wide)118.dp else 106.dp),
                modifier=Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(9.dp),horizontalArrangement=Arrangement.spacedBy(9.dp),
                contentPadding=PaddingValues(bottom=14.dp)){
                items(filtered,key={it.key}){e->Poster(e,wide){open(e)}}
            }
        }
    }
}
@Composable private fun Login(busy:Boolean,message:String,notice:String,savedUser:String?,retry:(()->Unit)?,connect:(Credentials)->Unit){
    var user by remember(savedUser){mutableStateOf(savedUser.orEmpty())}
    var pass by remember{mutableStateOf("")}
    val colors=OutlinedTextFieldDefaults.colors(focusedTextColor=Color.White,unfocusedTextColor=Color.White)
    val reuseSaved=retry!=null&&savedUser!=null&&user.trim()==savedUser&&pass.isBlank()
    val canSubmit=user.isNotBlank()&&(pass.isNotBlank()||reuseSaved)
    Box(Modifier.fillMaxSize()){
        GlassBackground(Modifier.matchParentSize())
        Column(Modifier.align(Alignment.Center).widthIn(max=460.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),verticalArrangement=Arrangement.spacedBy(15.dp),horizontalAlignment=Alignment.CenterHorizontally){
            Brand(large=true)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(user,{user=it},label={Text("اسم المستخدم")},singleLine=true,modifier=Modifier.fillMaxWidth(),colors=colors)
            OutlinedTextField(pass,{pass=it},label={Text("كلمة المرور")},singleLine=true,visualTransformation=PasswordVisualTransformation(),modifier=Modifier.fillMaxWidth(),colors=colors)
            if(message.isNotBlank())Text(message,color=Color(0xFFFFA0A0),modifier=Modifier.fillMaxWidth(),textAlign=TextAlign.Center)
            if(notice.isNotBlank())Text(notice,color=Color(0xFFFFC080),modifier=Modifier.fillMaxWidth(),textAlign=TextAlign.Center)
            if(busy){Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){CircularProgressIndicator(color=Violet,modifier=Modifier.size(20.dp));Text("جارٍ التحقق من الحساب...",color=Muted,fontSize=13.sp)}}
            GlassButton("دخول",Modifier.fillMaxWidth(),selected=canSubmit,enabled=canSubmit&&!busy,action={
                if(reuseSaved)retry?.invoke() else connect(Credentials(DEFAULT_SERVER,user.trim(),pass,true))
            })
        }
    }
}
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable private fun Playback(url:String,position:Long,save:(Long)->Unit,back:()->Unit,switchChannel:((Int)->Unit)?=null){
    val ctx=LocalContext.current;val owner=LocalLifecycleOwner.current
    var failed by remember(url){mutableStateOf(false)}
    val player=remember(url){ExoPlayer.Builder(ctx).build().apply{setMediaItem(MediaItem.fromUri(url));if(position>0)seekTo(position);prepare();playWhenReady=true}}
    val latestSave by rememberUpdatedState(save)
    DisposableEffect(player,owner){
        val listener=object:Player.Listener{override fun onPlayerError(error:androidx.media3.common.PlaybackException){failed=true}}
        val observer=LifecycleEventObserver{_,event->if(event==Lifecycle.Event.ON_STOP){player.pause();latestSave(player.currentPosition)}}
        owner.lifecycle.addObserver(observer);player.addListener(listener)
        onDispose{owner.lifecycle.removeObserver(observer);player.removeListener(listener);latestSave(player.currentPosition);player.release()}
    }
    val live=switchChannel!=null
    val latestSwitch by rememberUpdatedState(switchChannel)
    Box(Modifier.fillMaxSize().background(Color.Black)){
        AndroidView(factory={ context -> PlayerView(context).apply{
            this.player=player;useController=true
            if(live){controllerAutoShow=false;hideController()}
            if(live){
                isFocusable=true;isFocusableInTouchMode=true
                setOnKeyListener{_,code,event->
                    val delta=when(code){KeyEvent.KEYCODE_CHANNEL_UP,KeyEvent.KEYCODE_DPAD_UP->1;KeyEvent.KEYCODE_CHANNEL_DOWN,KeyEvent.KEYCODE_DPAD_DOWN->-1;else->0}
                    if(delta==0)false else {if(event.action==KeyEvent.ACTION_DOWN&&event.repeatCount==0)latestSwitch?.invoke(delta);true}
                }
                post{requestFocus()}
            }
        }},update={it.player=player},modifier=Modifier.fillMaxSize())
        GlassButton("‹ رجوع",Modifier.align(Alignment.TopStart).padding(12.dp),action=back)
        if(failed)Text("تعذر تشغيل المحتوى",color=Color.White,modifier=Modifier.align(Alignment.Center))
    }
}

@Composable private fun NavButton(symbol:String,label:String,selected:Boolean,modifier:Modifier=Modifier,height:Dp=43.dp,action:()->Unit){
    var focus by remember{mutableStateOf(false)}
    val active=selected||focus
    val shape=RoundedCornerShape(18.dp)
    Row(modifier.fillMaxWidth().height(height).onFocusChanged{focus=it.isFocused}
        .shadow(if(active) 12.dp else 0.dp,shape,ambientColor=Violet,spotColor=Violet)
        .clip(shape).background(Brush.horizontalGradient(if(active)listOf(Blue.copy(alpha=.70f),Color(0xFF3A3970),Violet.copy(alpha=.84f))else listOf(Color.White.copy(alpha=.035f),Color.Transparent)))
        .border(if(focus)2.dp else if(selected)1.dp else 0.dp,if(active)Color(0xFFC7B9FF)else Color.Transparent,shape)
        .clickable(onClick=action).padding(horizontal=13.dp),verticalAlignment=Alignment.CenterVertically){
        Text(symbol,fontSize=22.sp,color=Color.White)
        Spacer(Modifier.weight(1f))
        Text(label,color=Color.White,fontSize=13.sp,fontWeight=if(active)FontWeight.Bold else FontWeight.Medium,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}
@Composable private fun CategoryTile(index:Int,modifier:Modifier=Modifier,height:Dp=76.dp,art:String="",action:()->Unit){
    var focus by remember{mutableStateOf(false)}
    val accent=accents[index-1];val shape=RoundedCornerShape(18.dp)
    Box(modifier.height(height).onFocusChanged{focus=it.isFocused}.shadow(if(focus)15.dp else 5.dp,shape,ambientColor=accent,spotColor=accent).clip(shape)
        .background(Brush.horizontalGradient(listOf(accent.copy(alpha=.68f),Color(0xFF121E30),accent.copy(alpha=.22f))))
        .border(if(focus)2.dp else 1.dp,if(focus)Color.White else accent.copy(alpha=.86f),shape).clickable(onClick=action)){
        Canvas(Modifier.matchParentSize()){
            val center=Offset(size.width*.16f,size.height*.78f)
            drawCircle(Brush.radialGradient(listOf(accent.copy(alpha=.92f),Color.Transparent),center=center,radius=size.height*1.1f),size.height*1.1f,center)
            drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha=.18f),Color.Transparent,accent.copy(alpha=.12f))))
            val p=Path().apply{moveTo(-size.width*.05f,size.height*.9f);cubicTo(size.width*.1f,size.height*.2f,size.width*.6f,size.height*1.3f,size.width*.83f,-size.height*.2f)}
            drawPath(p,Brush.linearGradient(listOf(Color.White.copy(alpha=.36f),Color.Transparent,accent.copy(alpha=.4f))),style=Stroke(width=size.height*.12f))
        }
        Row(Modifier.fillMaxSize().padding(5.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)){
            Box(Modifier.weight(.42f).fillMaxHeight(),contentAlignment=Alignment.Center){
                if(art.isNotBlank())AsyncImage(art,null,Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)),contentScale=ContentScale.Fit)
                else Text(nav[index].first,fontSize=26.sp,color=Color.White)
            }
            Text(nav[index].second,Modifier.weight(.58f),color=Color.White,fontSize=13.sp,fontWeight=FontWeight.Bold,textAlign=TextAlign.End,maxLines=2,overflow=TextOverflow.Ellipsis)
        }
    }
}
@Composable private fun SubscriptionChip(connected:Boolean,expiry:Long?,action:()->Unit){
    var focus by remember{mutableStateOf(false)}
    var now by remember{mutableLongStateOf(System.currentTimeMillis()/1000)}
    LaunchedEffect(Unit){while(true){now=System.currentTimeMillis()/1000;delay(60000)}}
    val expired=expiry!=null&&expiry<=now
    val color=if(connected&&!expired)Color(0xFF55DBB1)else Violet
    val days=expiry?.let{((it-now).coerceAtLeast(0L)+86399L)/86400L}
    val shape=RoundedCornerShape(28.dp)
    Row(Modifier.onFocusChanged{focus=it.isFocused}.clip(shape).background(Brush.horizontalGradient(listOf(Color(0xFF283657),Color(0xFF211B38),Violet.copy(alpha=.45f)))).border(if(focus)2.dp else 1.dp,if(focus)Color.White else Violet.copy(alpha=.65f),shape).clickable(onClick=action).padding(horizontal=12.dp,vertical=7.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
        Canvas(Modifier.size(18.dp)){val w=size.width;val h=size.height;val crown=Path().apply{moveTo(w*.04f,h*.80f);lineTo(w*.12f,h*.30f);lineTo(w*.36f,h*.56f);lineTo(w*.50f,h*.12f);lineTo(w*.64f,h*.56f);lineTo(w*.88f,h*.30f);lineTo(w*.96f,h*.80f);close()};drawPath(crown,Color(0xFFFFC72C))}
        Column{Text(if(!connected)"اتصال" else if(expired)"● منتهي" else "● الاشتراك مفعل",color=color,fontSize=12.sp,fontWeight=FontWeight.Bold)
        if(connected&&days!=null)Text("متبقي $days يوم",fontSize=10.sp,color=Muted)}
    }
}

@Composable private fun SearchBar(value:String,change:(String)->Unit,modifier:Modifier=Modifier,compact:Boolean=false){
    var focused by remember{mutableStateOf(false)}
    val shape=RoundedCornerShape(26.dp)
    BasicTextField(value=value,onValueChange=change,singleLine=true,
        textStyle=TextStyle(color=Color.White,fontSize=14.sp),cursorBrush=SolidColor(Violet),
        modifier=modifier.height(if(compact) 37.dp else 48.dp).onFocusChanged{focused=it.isFocused}
            .clip(shape).background(Brush.horizontalGradient(listOf(Color(0xFF26334E),Color(0xFF111A2B))))
            .border(if(focused) 2.dp else 1.dp,if(focused) Violet else Color(0xFF7581AB),shape),
        decorationBox={inner->Row(Modifier.fillMaxSize().padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
            Canvas(Modifier.size(17.dp)){drawCircle(Color.White.copy(alpha=.85f),radius=size.width*.29f,center=Offset(size.width*.42f,size.height*.42f),style=Stroke(1.7.dp.toPx()));drawLine(Color.White.copy(alpha=.85f),Offset(size.width*.64f,size.height*.64f),Offset(size.width*.94f,size.height*.94f),strokeWidth=1.7.dp.toPx(),cap=StrokeCap.Round)}
            Box(Modifier.weight(1f)){if(value.isEmpty())Text("ابحث عن قناة، فيلم، مسلسل…",color=Muted,fontSize=12.sp,maxLines=1);inner()}
        }})
}
