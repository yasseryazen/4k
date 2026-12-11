package com.ys.neo4kglass

import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.HttpUrl.Companion.toHttpUrl
import okio.Buffer
import java.io.IOException
import java.util.concurrent.TimeUnit
import java.net.URI
import java.net.SocketTimeoutException

enum class Kind { LIVE, MOVIE, SERIES, EPISODE }
data class MediaEntry(val id:String, val title:String, val kind:Kind, val image:String="", val category:String="", val added:Long=0, val extension:String="", val description:String="", val backdrop:String="", val rating:String="", val categoryIds:Set<String> = emptySet(), val quality:String="", val duration:String="", val number:String="") {
    val key get() = "${kind.name}:$id"
}
data class MediaCategory(val id:String,val title:String,val image:String="")
data class SectionInfo(val categories:List<MediaCategory> = emptyList(),val note:String="",val partial:Boolean=false,val loadedIds:Set<String> = emptySet())
data class Catalog(val movies:List<MediaEntry>, val series:List<MediaEntry>, val live:List<MediaEntry>, val expiry:Long?,val sections:Map<Kind,SectionInfo> = emptyMap()) {
    fun entries(kind:Kind)=when(kind){Kind.MOVIE->movies;Kind.SERIES->series;Kind.LIVE->live;else->emptyList()}
    fun info(kind:Kind)=sections[kind]?:SectionInfo()
    fun merge(kind:Kind,id:String,newEntries:List<MediaEntry>):Catalog {
        val merged=(entries(kind)+newEntries).groupBy{it.key}.values.map{group->group.last().copy(categoryIds=group.flatMap{it.categoryIds}.toSet())}
        val ordered=orderEntries(kind,merged)
        val updated=sections+(kind to info(kind).copy(loadedIds=info(kind).loadedIds+id))
        return when(kind){Kind.MOVIE->copy(movies=ordered,sections=updated);Kind.SERIES->copy(series=ordered,sections=updated);Kind.LIVE->copy(live=ordered,sections=updated);else->this}
    }
}
private fun orderEntries(kind:Kind, rows:List<MediaEntry>):List<MediaEntry> =
    if(kind!=Kind.LIVE) rows.sortedByDescending{it.added}
    else if(rows.isNotEmpty() && rows.all{it.number.toLongOrNull()!=null}) rows.sortedBy{it.number.toLong()}
    else rows

data class Credentials(val host:String, val user:String, val password:String, val allowHttp:Boolean=false)

class CatalogApi(private val credentials:Credentials) {
    private val root=credentials.host.trim().trimEnd('/')
    private val origin=URI(root)
    private val knownCategories=java.util.concurrent.ConcurrentHashMap<Kind,List<MediaCategory>>()
    init {
        require((origin.scheme.equals("https",true) || (credentials.allowHttp && origin.scheme.equals("http",true))) && !origin.host.isNullOrBlank() && origin.userInfo==null && origin.query==null && origin.fragment==null) { "Invalid server address" }
        require(credentials.user.isNotBlank() && credentials.password.isNotBlank())
    }
    /**
     * OkHttp callTimeout bounds the entire request, including DNS, connection setup,
     * response headers and response-body reading. HttpURLConnection readTimeout alone
     * does not provide that end-to-end guarantee.
     */
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .retryOnConnectionFailure(false)
        .build()

    private fun request(
        action:String?=null,
        key:String?=null,
        value:String?=null,
        deadlineMs:Long=60_000L,
        readTimeoutMs:Int=8_000,
        maxChars:Int=3_000_000
    ):String {
        val urlBuilder = "$root/player_api.php".toHttpUrl().newBuilder()
            .addQueryParameter("username", credentials.user)
            .addQueryParameter("password", credentials.password)
        if(action!=null)urlBuilder.addQueryParameter("action",action)
        if(key!=null&&value!=null)urlBuilder.addQueryParameter(key,value)

        val request = Request.Builder()
            .url(urlBuilder.build())
            .header("Accept", "application/json")
            .header("Connection", "close")
            .get()
            .build()

        // callTimeout covers the complete exchange, not only individual socket reads.
        val client = httpClient.newBuilder()
            .callTimeout(deadlineMs, TimeUnit.MILLISECONDS)
            .readTimeout(readTimeoutMs.toLong(), TimeUnit.MILLISECONDS)
            .build()

        return client.newCall(request).execute().use { response ->
            val code = response.code
            if(code in 300..399) {
                val location = response.header("Location").orEmpty()
                val redirectHost = runCatching { java.net.URI(location).host }.getOrNull()
                error(if(redirectHost.isNullOrBlank()) "HTTP_REDIRECT $code" else "HTTP_REDIRECT $code $redirectHost")
            }
            if(!response.isSuccessful)error("HTTP $code")
            val body = response.body ?: error("Empty response")
            val maxBytes = maxChars.toLong() * 4L
            val declared = body.contentLength()
            if(declared > maxBytes)error("Catalog response exceeds limit")

            val source = body.source()
            val buffer = Buffer()
            var totalBytes = 0L
            while(true) {
                val count = source.read(buffer, 8192L)
                if(count < 0L)break
                totalBytes += count
                if(totalBytes > maxBytes)error("Catalog response exceeds limit")
            }
            buffer.readString(Charsets.UTF_8).trimStart('\uFEFF').trim()
        }
    }
    private fun text(o:JSONObject,vararg keys:String):String=keys.firstNotNullOfOrNull{k->o.optString(k,"").trim().takeIf{it.isNotEmpty()&&!it.equals("null",true)}}.orEmpty()
    private fun cleanImage(s:String):String {
        if(s.isBlank()||s.equals("null",true))return ""
        val u=runCatching{URI("$root/").resolve(s.trim())}.getOrNull()?:return ""
        return u.takeIf{(it.scheme.equals("https",true)||(credentials.allowHttp&&it.scheme.equals("http",true)&&it.host.equals(origin.host,true)))&&!it.host.isNullOrBlank()&&it.userInfo==null}?.toString().orEmpty()
    }
    private fun image(o:JSONObject,vararg keys:String):String=keys.firstNotNullOfOrNull{k->cleanImage(text(o,k)).takeIf{it.isNotBlank()}}.orEmpty()
    private fun backdrop(o:JSONObject):String {
        val a=o.optJSONArray("backdrop_path")
        if(a!=null)for(i in 0 until a.length()){val url=cleanImage(a.optString(i));if(url.isNotBlank())return url}
        return image(o,"backdrop_path","backdrop","background","fanart")
    }
    val profileId:String get()=java.security.MessageDigest.getInstance("SHA-256").digest((root+"\u0000"+credentials.user).toByteArray(Charsets.UTF_8)).joinToString(""){"%02x".format(it.toInt() and 255)}
    private fun blocked(s:String):Boolean=Regex("adult|xxx|porn|nsfw|erotic|\\+18|18\\+|adulte|إباحي|اباحي|للبالغين",RegexOption.IGNORE_CASE).containsMatchIn(s)
    private fun adult(o:JSONObject)=text(o,"is_adult","adult").lowercase() in setOf("1","true","yes")
    private fun categoryAction(kind:Kind)=when(kind){Kind.LIVE->"get_live_categories";Kind.MOVIE->"get_vod_categories";Kind.SERIES->"get_series_categories";else->error("Unsupported section")}
    private fun entryAction(kind:Kind)=when(kind){Kind.LIVE->"get_live_streams";Kind.MOVIE->"get_vod_streams";Kind.SERIES->"get_series";else->error("Unsupported section")}
    /** Accept usual arrays, wrapped arrays and maps of records; never treat an error object as a list. */
    private fun records(value:Any?,wrappers:List<String>,idKeys:List<String>):List<JSONObject> {
        return when(value){
            is JSONArray -> (0 until value.length()).mapNotNull{value.optJSONObject(it)}
            is JSONObject -> {
                val wrapped=wrappers.firstOrNull{value.has(it)&&!value.isNull(it)}
                when{
                    wrapped!=null->records(value.opt(wrapped),wrappers,idKeys)
                    idKeys.any{value.has(it)}->listOf(value)
                    value.length()==0->emptyList()
                    else->{val objects=value.keys().asSequence().mapNotNull{key->value.optJSONObject(key)}.filter{o->idKeys.any{o.has(it)}}.toList();if(objects.isEmpty())error("Unexpected JSON object");objects}
                }
            }
            else->error("Unexpected catalog response")
        }
    }
    private fun categoryFromObject(o:JSONObject, fallbackId:String?=null):MediaCategory? {
        val id=text(o,"category_id","id","categoryId","cat_id","group_id","key").ifBlank{fallbackId.orEmpty()}
        val title=text(o,"category_name","name","title","group_title","category_title","label","category").ifBlank{id}
        if(id.isBlank()||title.isBlank())return null
        return MediaCategory(id,title,image(o,"category_icon","category_image","category_logo","icon","image","logo","cover","stream_icon"))
    }
    /**
     * IPTV panels do not all return category metadata in the same JSON shape.
     * Accept normal Xtream arrays, wrapped arrays, and objects keyed by category ID.
     */
    private fun categoryRecords(value:Any?, action:String, fallbackId:String?=null, depth:Int=0):List<MediaCategory> {
        if(depth>5)return emptyList()
        return when(value){
            is JSONArray -> (0 until value.length()).flatMap{i->
                val item=value.opt(i)
                when(item){
                    is JSONObject -> categoryFromObject(item)?.let{listOf(it)} ?: categoryRecords(item,action,null,depth+1)
                    is String -> emptyList()
                    else -> emptyList()
                }
            }
            is JSONObject -> {
                val wrappers=listOf("categories","data","results","items",action,"category_list","groups")
                val wrapper=wrappers.firstOrNull{value.has(it)&&!value.isNull(it)}
                if(wrapper!=null)categoryRecords(value.opt(wrapper),action,null,depth+1)
                else {
                    val direct=categoryFromObject(value,fallbackId)
                    if(direct!=null)listOf(direct)
                    else {
                        val result=mutableListOf<MediaCategory>()
                        val keys=value.keys()
                        while(keys.hasNext()){
                            val key=keys.next()
                            when(val child=value.opt(key)){
                                is JSONObject -> {
                                    val item=categoryFromObject(child,key)
                                    if(item!=null)result.add(item) else result.addAll(categoryRecords(child,action,key,depth+1))
                                }
                                is JSONArray -> result.addAll(categoryRecords(child,action,key,depth+1))
                                is String -> if(key.isNotBlank()&&child.isNotBlank())result.add(MediaCategory(key,child))
                            }
                        }
                        result
                    }
                }
            }
            else -> emptyList()
        }
    }
    private fun categories(kind:Kind):List<MediaCategory> {
        val action=categoryAction(kind)
        // Category metadata should fail fast; it is small and should not delay the UI.
        val raw=request(action,deadlineMs=18_000L,readTimeoutMs=8_000,maxChars=1_000_000)
        val value=JSONTokener(raw).nextValue()
        if(value !is JSONArray && value !is JSONObject)error("Unexpected catalog response")
        val parsed=categoryRecords(value,action).distinctBy{it.id}
        if(parsed.isEmpty() && value is JSONObject && value.length()>0)error("Unexpected JSON object")
        return parsed
    }
    private fun categoryIds(o:JSONObject):Set<String> {
        val result=linkedSetOf<String>()
        for(key in listOf("category_id","category_ids")){
            val a=o.optJSONArray(key)
            if(a!=null){for(i in 0 until a.length())a.optString(i).trim().takeIf{it.isNotBlank()&&it!="null"}?.let{result.add(it)}}
            else {val s=text(o,key);if(s.startsWith("[")){runCatching{JSONArray(s)}.getOrNull()?.let{arr->for(i in 0 until arr.length())arr.optString(i).trim().takeIf{it.isNotBlank()&&it!="null"}?.let{result.add(it)}}}else s.split(',').map{it.trim()}.filter{it.isNotBlank()}.forEach{result.add(it)}}
        }
        return result
    }
    private fun entries(kind:Kind,categories:List<MediaCategory>,categoryId:String?=null):List<MediaEntry>{
        val action=entryAction(kind)
        val raw=if(categoryId==null)request(action)else request(action,"category_id",categoryId)
        val rows=records(JSONTokener(raw).nextValue(),listOf("data","results","items","streams","series","movies","vod_streams","live_streams",action),listOf("stream_id","series_id","id"))
        val byId=categories.associateBy{it.id}
        val result=rows.mapNotNull{o->
            val id=if(kind==Kind.SERIES)text(o,"series_id","id","stream_id")else text(o,"stream_id","id")
            val title=text(o,"name","title")
            val originalIds=categoryIds(o)
            if(categoryId!=null&&originalIds.isNotEmpty()&&categoryId !in originalIds)return@mapNotNull null
            val ids=originalIds.ifEmpty{categoryId?.let{setOf(it)}?:emptySet()}
            val label=ids.mapNotNull{byId[it]?.title}.joinToString(" / ").ifBlank{text(o,"category_name","category")}
            if(id.isBlank()||title.isBlank()||adult(o)||blocked("$label $title"))return@mapNotNull null
            // Use portrait artwork first for both movies and series so their poster cards
            // share the same visual treatment. Keep stream_icon as a compatibility fallback.
            val art=when(kind){
                Kind.SERIES->image(o,"cover_big","cover","poster","stream_icon","image")
                Kind.MOVIE->image(o,"cover_big","movie_image","cover","poster","stream_icon","image","logo")
                else->image(o,"stream_icon","cover","cover_big","poster","logo","image")
            }
            val quality=when{Regex("\\b(?:4K|UHD|2160p)\\b",RegexOption.IGNORE_CASE).containsMatchIn("$title ${text(o,"quality","resolution")}")->"4K";Regex("\\b(?:FHD|1080p)\\b",RegexOption.IGNORE_CASE).containsMatchIn("$title ${text(o,"quality","resolution")}")->"FHD";else->""}
            MediaEntry(id,title,kind,art,label,text(o,if(kind==Kind.SERIES)"last_modified" else "added","added","last_modified").toLongOrNull()?:0L,text(o,"container_extension","extension"),text(o,"plot","description","overview"),backdrop(o),text(o,"rating","rating_5based"),ids,quality,text(o,"duration","runtime"),text(o,"num","channel_number","number").takeIf{it.toLongOrNull()?.let{n->n>0}==true}.orEmpty())
        }
        return orderEntries(kind,result.groupBy{it.key}.values.map{g->g.first().copy(categoryIds=g.flatMap{it.categoryIds}.toSet())})
    }
    private data class SectionResult(val entries:List<MediaEntry>,val info:SectionInfo)
    private fun safeNote(e:Exception):String=when{
        e is java.net.SocketTimeoutException || e is java.io.InterruptedIOException -> "انتهت مهلة جلب الفئات من الخادم"
        e.message?.matches(Regex("HTTP [0-9]{3}"))==true -> "رفض الخادم طلب الفئات (${e.message})"
        e.message?.startsWith("HTTP_REDIRECT")==true -> "الخادم أعاد توجيه طلب الفئات"
        e.message=="Catalog response exceeds limit" -> "استجابة الفئات تجاوزت الحد المسموح"
        e.message=="Unexpected JSON object" -> "تنسيق بيانات الفئات غير متوافق مع التطبيق"
        e.message=="Unexpected catalog response" -> "الخادم لم يُرجع بيانات JSON للفئات"
        else -> "تعذر قراءة الفئات من الخادم (${e.javaClass.simpleName})"
    }
    /**
     * Fetch category metadata only during startup.
     * Stream lists can contain tens of thousands of records; loading all three
     * sections together can exhaust the Android app heap on TV/VR devices.
     * Items are fetched later, one selected category at a time.
     */
    private suspend fun section(kind:Kind):SectionResult=withContext(Dispatchers.IO){
        val notes=mutableListOf<String>()
        val cats=try{
            categories(kind)
        }catch(e:CancellationException){
            throw e
        }catch(e:Exception){
            notes.add("الفئات: ${safeNote(e)}")
            emptyList()
        }
        knownCategories[kind]=cats
        val allowed=cats.filterNot{blocked(it.title)}
        if(allowed.isNotEmpty()){
            notes.add("اختر فئة لتحميل محتواها عند الطلب")
        }else if(notes.isEmpty()){
            notes.add("أعاد الخادم قائمة فئات فارغة للقسم: ${categoryAction(kind)}")
        }
        SectionResult(
            emptyList(),
            SectionInfo(
                categories=allowed,
                note=notes.distinct().joinToString(" · "),
                partial=allowed.isNotEmpty(),
                loadedIds=emptySet()
            )
        )
    }
    /** Validate only the account first; this is the short login handshake. */
    suspend fun authenticate():Long?=withContext(Dispatchers.IO){
        // Login is a small JSON handshake: fail fast instead of leaving the spinner active.
        val raw=request(deadlineMs=20_000L,readTimeoutMs=5_000,maxChars=1_000_000)
        val payload=runCatching{JSONTokener(raw).nextValue() as? JSONObject}.getOrNull()
        val info=payload?.optJSONObject("user_info")?:error("Invalid account response")
        require(text(info,"auth")=="1"&&text(info,"status").equals("Active",true)){"Account inactive"}
        text(info,"exp_date").toLongOrNull()?.takeIf{it>0}
    }
    /** Load the potentially large catalogs separately, after login has already succeeded. */
    suspend fun loadCatalog(expiry:Long?):Catalog=withContext(Dispatchers.IO){
        // Sequential metadata requests keep peak memory and network pressure low.
        val movie=section(Kind.MOVIE)
        val series=section(Kind.SERIES)
        val live=section(Kind.LIVE)
        Catalog(
            movie.entries,
            series.entries,
            live.entries,
            expiry,
            mapOf(
                Kind.MOVIE to movie.info,
                Kind.SERIES to series.info,
                Kind.LIVE to live.info
            )
        )
    }
    /** Backward-compatible full load for existing callers. */
    suspend fun load():Catalog {
        val expiry=authenticate()
        return loadCatalog(expiry)
    }
    suspend fun loadCategory(kind:Kind,category:MediaCategory,categories:List<MediaCategory>):List<MediaEntry> = withContext(Dispatchers.IO){
        require(!blocked(category.title));entries(kind,knownCategories[kind]?:categories,category.id)
    }
    suspend fun episodes(series:MediaEntry):List<MediaEntry> = withContext(Dispatchers.IO){
        val obj=JSONObject(request("get_series_info","series_id",series.id))
        val raw=obj.opt("episodes")
        val seasons=when(raw){is JSONObject->raw.keys().asSequence().toList().sortedBy{it.toIntOrNull()?:Int.MAX_VALUE}.map{it to raw.opt(it)};is JSONArray->listOf("1" to raw);else->emptyList()}
        seasons.flatMap{(season,value)->records(value,listOf("episodes","data","items"),listOf("id","stream_id","episode_id")).mapNotNull{o->val id=text(o,"id","stream_id","episode_id");val title=text(o,"title","name");if(id.isBlank()||adult(o)||blocked(title))null else MediaEntry(id,"S$season · E${text(o,"episode_num","episode_number")} · $title",Kind.EPISODE,image(o,"cover","stream_icon").ifBlank{series.image},series.category,extension=text(o,"container_extension","extension"),categoryIds=series.categoryIds)}}
    }
    suspend fun enrich(entry:MediaEntry):MediaEntry = withContext(Dispatchers.IO){
        if(entry.kind!=Kind.MOVIE&&entry.kind!=Kind.SERIES)return@withContext entry
        val movie=entry.kind==Kind.MOVIE
        val response=JSONObject(request(if(movie)"get_vod_info" else "get_series_info",if(movie)"vod_id" else "series_id",entry.id))
        val info=response.optJSONObject("info")?:return@withContext entry
        if(adult(info)||blocked(text(info,"name","title")))return@withContext entry
        entry.copy(backdrop=backdrop(info).ifBlank{entry.backdrop},image=image(info,"cover_big","movie_image","cover","poster","stream_icon","image").ifBlank{entry.image},description=text(info,"plot","description","overview").ifBlank{entry.description},rating=text(info,"rating","rating_5based").ifBlank{entry.rating},duration=text(info,"duration","runtime","episode_run_time").ifBlank{entry.duration})
    }
    fun stream(entry:MediaEntry):String {
        require(entry.kind!=Kind.SERIES)
        val type=when(entry.kind){Kind.LIVE->"live";Kind.MOVIE->"movie";else->"series"}
        val ext=if(entry.kind==Kind.LIVE)"m3u8" else entry.extension.takeIf{it.matches(Regex("[a-zA-Z0-9]{1,8}"))}?:"mp4"
        return Uri.parse(root).buildUpon().appendPath(type).appendPath(credentials.user).appendPath(credentials.password).appendPath("${entry.id}.$ext").build().toString()
    }
}
