@file:OptIn(ExperimentalLayoutApi::class)
package com.tayyab.priora

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

import java.time.YearMonth

import androidx.activity.compose.BackHandler

/** Small lessons. Each one that was read lifts the level, from 1 to 99. */
object Levels { const val KIND = "smart"
    class Topic(val name: String, val icon: String, val color: Long, val l: List<Triple<String, String, String>>)
    /** #Topic|icon|colour, then lessons: title|what it is|try it today */
    private const val TEXT = """
#Military strategy|flag|FFE5352B
Pehle dekho, phir lado|Sun Tzu ne likha: jo apne aap ko aur dushman ko jaanta hai, woh sau larai se nahi darta. Jeet aksar maidan se pehle, tayyari mein tay hoti hai.|Kal ki meeting se pehle likhen: saamne wala kya chahta hai, aur kis cheez se darta hai?
Aik jagah par poori taqat|Kamzor fauj bhi jeet jati hai jab woh apni taqat aik jagah lagaye aur doosra bikhra ho. Har jagah thora thora karna haar hai.|Is hafte ke kaamon mein se aik chunen jis par sab se behtareen do ghantay lagenge.
Raasta khula chhoro|Jise nikalne ka raasta na mile woh aakhri dam tak larta hai. Behas mein bhi saamne wale ko izzat ke sath peeche hatne ka raasta den.|Agli behas mein kahen: us waqt ki maloomat se aap ka faisla theek tha.
Supply pehle|Napoleon 1812 mein Russia gaya to fauj bhook, bimari aur sardi se tooti. Bahadri se pehle khana, paisa aur raasta chahiye.|Apne bare kaam ke liye likhen: kitna paisa, kitna waqt, kaun madad karega?
#Persuasion|megaphone|FFF08A00
Pehle sunna|Log us ki baat maante hain jis ne un ki suni ho. Jab aap un ke lafz dohrate hain to deewar gir jati hai.|Aaj aik shakhs se sirf sawal poochen, mashwara na den.
Wajah batao|Chote kaam ke liye bhi wajah ke sath kaha jaye to log zyada maante hain. Kyunke aik taqatwar lafz hai.|Aik darkhwast mein wajah ka jumla add karen.
Teen sutoon|Aristotle ne kaha: log teen cheezon se maante hain. Aap par bharosa, dil ki baat, aur daleel. Aik bhi gayab ho to baat adhoori.|Apni agli pitch mein teeno ka aik aik jumla likhen.
Chota haan|Jo chote kaam par haan keh de woh bare par bhi aasani se haan kehta hai. Seedha bara sawal mat rakho.|Client se pehle poochen: kya aap sirf aik property dekhna chahenge?
#Paisa kaise badhta hai|coins|FF22A565
Munafe par munafa|Rs 100,000 har saal 12 percent se: 6 saal mein taqreeban do guna, 12 saal mein char guna. Is liye jaldi shuru karna zyada rakhne se behtar hai.|72 ko percent se taqseem karen: itne saal mein paisa do guna.
Mehngai chor hai|Agar mehngai 10 percent ho aur paisa ghar mein para ho to woh har saal dasva hissa kho deta hai. Ginti wohi, taqat kam.|Sochen: aap ka kitna paisa aisi jagah hai jahan woh kuch nahi kama raha?
Aasset aur kharcha|Aasset jeb mein daalta hai, kharcha jeb se nikalta hai. Gari aksar kharcha hai, kiraye ki dukan aasset.|Apni teen bari cheezon ke aage likhen: daalti hai ya nikalti hai?
Aik tokri mein nahi|Sab kuch aik jagah ho to aik ghalti sab le jati hai. Jis ka munafa bohot zyada aur pakka bataya jaye, wahan aksar dhoka hota hai.|Koi pakka munafa kahe to poochen: paisa aata kahan se hai?
#Dimagh|lightbulb|FF8E6BFF
Dohrane se raasta|Jo soch ya kaam baar baar hota hai us ka raasta dimagh mein mazboot hota hai. Is liye aadat shuru mein mushkil aur baad mein khud chalti hai.|Aik aadat 2 minute ki banayen aur roz usi waqt karen.
Neend mein safai|Neend mein dimagh din bhar ki baat yaad mein rakhta hai. Kam neend ke baad seekha hua jaldi nikal jata hai.|Aaj raat phone kamre se bahar rakh kar dekhen.
Intezar ka maza|Dopamine sirf maze ka nahi, umeed ka bhi ishara hai. Is liye scroll karte rehte hain: shayad agli cheez achi ho.|Phone uthane se pehle poochen: main kya dhoond raha hoon?
Aik waqt aik kaam|Do dimaghi kaam aik sath nahi hote, dimagh un ke beech koodta hai aur har dafa kuch khota hai.|25 minute sirf aik kaam, phone doosre kamre mein.
#Manipulation se bachao|shield-check|FFD9578B
Jaldi ka dabao|Offer abhi khatam, sirf aaj, foran batao: dabao soch ko band karta hai. Acha sauda kal bhi acha hota hai.|Har bare faisle par kahen: main kal jawab doonga.
Tumhein ghalat yaad hai|Koi baar baar kahe ke jo aap ne dekha woh hua hi nahi, to aap apne aap par shak karne lagte hain. Is ko gaslighting kehte hain.|Aham baat ke baad message mein likh kar bhejen: aaj yeh tay hua.
Pehle tohfa, phir maang|Chota ehsaan kar ke bara kaam maangna purana tareeqa hai. Tohfa le kar bhi na kehna jaiz hai.|Sochen: agar tohfa na hota to kya main haan kehta?
Dar aur sharm|Jo aap ko dara kar ya sharminda kar ke manwaye woh daleel nahi de raha. Ruk kar poochen: daleel kya hai?|Aik jumla yaad kar len: mujhe sochne ka waqt chahiye.
#Bank kaise kaam karta hai|building-2|FF3569F0
Aap ka paisa so nahi raha|Bank aap ki raqam ka aik hissa rakhta hai, baqi aage deta hai. Farq us ki kamai hai: lene aur dene ke rate ke darmiyan.|Apne account ka rate aur loan ka rate aik sath dekhen.
Loan se paisa banta hai|Jab bank qarz deta hai to account mein nayi raqam likh deta hai. Zyada tar paisa notes nahi, sirf likha hua hindsa hai.|Sochen: aap ke paas note kitne hain aur hindsa kitna?
Sab aik sath aayen to|Agar sab log aik din paisa nikalne aa jayen to koi bhi bank foran poora nahi de sakta. Is liye bharosa hi bank ki asal daulat hai.|Parhen: bank run kya hota hai, aur 2008 mein kya hua.
State Bank ka rate|State Bank rate barhaye to qarz mehnga, kharch kam, mehngai dheemi. Rate girega to ulta. Property aur gariyon par asar foran dikhta hai.|Is mahine ka policy rate dekhen.
#Roman Empire|milestone|FFB07B4F
Sheher se saltanat|Rome aik chote shehar se shuru hua. Us ki taqat sirf talwar nahi, haarne walon ko shamil karna bhi thi: dheere dheere woh bhi shehri bane.|Sochen: aap apne muqabil ko sathi kaise bana sakte hain?
Sarkein aur pani|Un ki hazaron kilometre pakki sarkein aur pani ki naliyan fauj, tijarat aur khabar ko tez karti thin. Nizam ne saltanat ko jora.|Aap ke kaam ki sarak kya hai: kaunsi cheez sab tez kar degi?
Caesar aur aik aadmi ki taqat|Julius Caesar ko 44 BC mein qatal kiya gaya taake jamhooriyat bache. Nateeja ulta nikla: us ke baad badshahat aa gayi.|Sochen: kaunsa hal masla aur bara kar dega?
Roti aur tamasha|Hakoomat awam ko anaaj aur khel deti thi taake log naraz na hon. Aaj bhi poochna chahiye: mera dhyan kis taraf le jaya ja raha hai?|Aaj aik ghanta bina tamashe ke guzaren.
#Saltanatein kyun girin|chart-column|FF6B6B72
Aik wajah nahi hoti|Rome, Mughal, Ottoman: har aik ke girne mein kai wajhein theen. Kharcha, jhagray, hamle, aur badalne mein der.|Apne kisi nakaam kaam ki teen wajhein likhen, aik nahi.
Kharcha aamdani se aage|Jangein aur darbar barhte gaye, tax kam para. Rome ne sikkon mein chandi kam ki, mehngai barhi.|Dekhen: kya aap ka kharcha aamdani se tez barh raha hai?
Waris ka jhagra|Jahan yeh tay na ho ke agla kaun, wahan har badlav jang ban jata hai. Mughal shehzadon ki larai is ki misaal hai.|Apne kaam mein likhen: main na hoon to kaun sambhalega?
Duniya badli, woh nahi|Nayi tijarat, naye hathiyar, naya ilm. Jo purani kamyabi par baitha raha woh peeche reh gaya.|Aap ke kaam mein kaunsi nayi cheez hai jise aap taal rahe hain?
#WW2 ke jasoos|search|FF2A9D8F
Enigma ka code|German fauj ka code Poland aur Britain ke hisaab daanon ne tora. Alan Turing ki team Bletchley Park mein thi. Is se jang jaldi khatam hone mein madad mili.|Aik mushkil masle ko chote hisson mein torein.
Garbo, do taraf ka jasoos|Juan Pujol ne German ko jhoot bechay. 1944 mein us ne yaqeen dilaya ke asal hamla Calais par hoga, Normandy par nahi.|Yaad rakhen: log woh jhoot maante hain jo woh pehle se maante hon.
Operation Mincemeat|1943 mein British ne aik laash ke sath jhooti kaghzat samandar mein chhore. German ne yaqeen kar liya aur fauj ghalat jagah bheji.|Kisi khabar par yaqeen se pehle poochen: yeh mujh tak kyun pohanchi?
Noor Inayat Khan|Hindustani nizhad Noor Inayat Khan Paris mein British ki wireless operator thin, aur Tipu Sultan ki nasal se. Pakri gayin magar raaz na diye.|Un ke bare mein das minute parhen.
#Samajhdaar log aur galat faisle|triangle-alert|FFF0B84B
Apni baat ka saboot|Hum wohi khabar dhoondte hain jo hamari raye ko sahi kahe. Samajhdaar log is mein aur maahir hote hain, woh behtar daleel bana lete hain.|Apni kisi pakki raye ke khilaf sab se achi daleel likhen.
Doob chuka paisa|Itna laga diya, ab kaise chhoren? Jo lag gaya woh wapas nahi aayega. Faisla sirf aage ka hona chahiye.|Sochen: agar aaj shuru karta to kya yeh kaam chunta?
Sirf bachne wale|Hum kamyab logon ki kahani sunte hain, jo usi raste par nakaam hue un ki nahi. Is liye mashwara adhoora hota hai.|Kisi kamyabi ki kahani par poochen: kitne logon ne yahi kiya aur haar gaye?
Thakan ka faisla|Bhook, gussa, tanhai aur thakan mein faisla kharab hota hai. Chaar cheezen pehle dekhen.|Aaj ka bara faisla kal subah ke liye rakhen.
#Arabon ki companies|store|FF12A5A0
Kodak|Digital camera 1975 mein Kodak ke aik engineer ne banaya, lekin company film se kamati thi aur der karti rahi. 2012 mein diwalia.|Aap ka kaunsa naya kaam purani kamai ko chherta hai?
Nokia|Aik waqt duniya ka har teesra phone Nokia ka tha. Phone ab software ban gaya aur woh peeche reh gaya.|Sochen: aap ke kaam mein asal cheez kya banti ja rahi hai?
Netflix|DVD ghar bhejne se shuru, phir apna hi kaam chhor kar streaming par gaya. Blockbuster ne 2000 mein use khareedne se mana kar diya tha.|Agar aap apne muqabil hote to apne aap ko kaise haraate?
Chota shuru|Amazon sirf kitabein bechta tha. Pehle aik cheez mein behtareen, phir agli.|Likhen: main kis aik cheez ke liye jaana jaoon?
#Dilemma ke dono rukh|shuffle|FF7A9E1F
Trolley ka sawal|Train paanch logon ki taraf ja rahi hai. Aap lever khinchen to woh aik ko maregi. Ginti kehti hai khincho, doosra usool kehta hai kisi ko khud na maaro.|Apna jawab likhen, phir doosri taraf ka behtareen jawab.
Sach ya rehm|Dost ka kaam kharab hai. Sach kahen to dil tootega, na kahen to nuqsan hoga. Aksar teesra raasta hai: narmi ke sath sach.|Aik mushkil sach ko aise likhen ke sunne wala madad mehsoos kare.
Qaidiyon ka khel|Do log: dono chup rahen to dono ka faida, magar har aik ko dar hai ke doosra bol dega. Baar baar ka sath ho to bharosa jeet jata hai.|Kisi lambe rishte mein pehla acha qadam aap uthayen.
Steel man|Doosre ki baat ko kamzor nahi, sab se mazboot shakal mein pesh karen, phir jawab den. Yehi asal samajh hai.|Agli behas mein pehle un ki baat un se behtar kahen.
#Kitabon ke bare ideas|book-open|FF5B7CFA
Atomic Habits|James Clear: maqsad nahi, nizam aap ko le jata hai. Roz aik percent behtar hona saal mein bohot bara farq banta hai.|Apni aik aadat ko itna chota karen ke na karna mushkil ho.
Deep Work|Cal Newport: bina rukawat ke gehra kaam kam hota ja raha hai, is liye us ki qeemat barh rahi hai.|Kal 90 minute ka waqt calendar mein band karen.
Thinking, Fast and Slow|Daniel Kahneman: dimagh do tarah se chalta hai. Aik tez aur khud ba khud, doosra dheema aur mehnati. Ghalti aksar tez wale se.|Bare faisle par kaghaz par likh kar sochen.
How to Win Friends|Dale Carnegie: log apna naam, apni baat aur sachi tareef pasand karte hain. Tanqeed se koi nahi badalta.|Aaj aik shakhs ki aik sachi, khaas tareef karen.
#Body language|users|FFE85BB4
Aik ishara kuch nahi|Haath bandhna sardi bhi ho sakti hai. Aik ishare se faisla na karen, badlav dekhen: pehle kaise tha, ab kaise hai?|Kisi se baat karte waqt dekhen kis sawal par andaz badla.
Jhoot ki pehchan mushkil|Research kehti hai log jhoot pakarne mein sikka uchhalne se zara hi behtar hain. Aankhen churana pakka saboot nahi.|Shak ho to ishare nahi, tafseel poochen.
Apna jism|Seedhe khare hona, dheere bolna, haath khule rakhna: saamne wala itminan mehsoos karta hai, aur aap bhi.|Interview se pehle do minute seedhe khare ho kar gehri saans len.
Paon aur faasla|Jis taraf dilchaspi hoti hai jism aksar us taraf murta hai. Koi peeche hate to jagah den.|Aaj dekhen log aap se kitne faaslay par khare hote hain.
#Kahani sunana|mic|FFF2503B
Aik shakhs, aik mushkil|Kahani hindson se zyada yaad rehti hai. Aik shakhs, aik mushkil, aik mor, aik nateeja.|Apni CV ki aik line ko aisi kahani banayen.
Beech se shuru|Main aik din daftar gaya... nahi. Seedha us lamhe se: phone baja, aur client chila raha tha.|Apni aik kahani ka pehla jumla dobara likhen.
Aik choti tafseel|Chai ki pyali ka toota kona, baarish ki awaz: aik asli tafseel sun ne wale ko wahan le jati hai.|Aaj ki aik baat aik tafseel ke sath bataen.
Aakhir mein matlab|Kahani khatam ho to aik jumla: is se maine yeh seekha. Warna log poochte hain, phir?|Teen jumlon mein kahani likhen, aakhri mein sabaq.
"""
    val All: List<Topic> by lazy { TEXT.trim().split(Regex("(?m)^#")).filter { it.isNotBlank() }.map { b -> val l = b.trim().lines(); val (n, i, c) = l[0].split("|"); Topic(n, i, c.toLong(16), l.drop(1).map { x -> x.split("|").let { Triple(it[0], it[1], it[2]) } }) } }
    val total by lazy { All.sumOf { it.l.size } }
    fun id(t: Topic, k: Int) = Frames.id(t.name) + k
    fun done(i: Item?) = i?.log?.map { it.t }?.toSet() ?: emptySet()
    fun level(n: Int) = (1 + n * 98.0 / total).toInt().coerceIn(1, 99)
    /** The next lesson, each day from another topic, so that it does not get dull. */
    fun next(d: Set<String>, turn: Int): Pair<Topic, Int>? { val open = All.mapNotNull { t -> t.l.indices.firstOrNull { id(t, it) !in d }?.let { t to it } }; return if (open.isEmpty()) null else open[Math.floorMod(turn, open.size)] }
    fun title(level: Int) = when { level < 15 -> "Shuru"; level < 35 -> "Seekhne wala"; level < 60 -> "Samajhdaar"; level < 85 -> "Gehri nazar"; level < 99 -> "Ustaad"; else -> "Had se zyada samajhdaar" }
    fun row(i: Item?, now: LocalDate): Int { val s = i?.log?.map { it.day }?.toSet() ?: emptySet(); var d = if (now.toString() in s) now else now.minusDays(1); var n = 0; while (d.toString() in s) { n++; d = d.minusDays(1) }; return n } }
@Composable fun SmartPage(nav: Nav, pad: PaddingValues) { val i = Items.find(Levels.KIND); val d = Levels.done(i); val now = LocalDate.now(); val c = LocalContext.current; var turn by remember { mutableIntStateOf(now.dayOfYear) }; var see by remember { mutableStateOf<Pair<Levels.Topic, Int>?>(null) }; var open by rememberSaveable { mutableStateOf("") }; val lv = Levels.level(d.size); val streak = Levels.row(i, now)
    fun mark(t: Levels.Topic, k: Int) { val x = Items.find(Levels.KIND) ?: Item(Levels.KIND, Levels.KIND); val id = Levels.id(t, k); if (x.log.none { it.t == id }) { val a = Levels.level(Levels.done(x).size); val n = x.copy(log = x.log + Entry(now.toString(), 1.0, id)); Items.save(n); val b = Levels.level(Levels.done(n).size); Store.toast = Store.Toast(if (b > a) "Level $b" else "Parh liya") } }
    see?.let { (t, k) -> val (n, s, todo) = t.l[k]; Sheet(t.name, { see = null }) { Box(Modifier.padding(horizontal = 20.dp, vertical = 4.dp).fillMaxWidth().height(96.dp).clip(RoundedCornerShape(18.dp)).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(t.color), Color(0xFF1B1F4B))))) { Ico(t.icon, 150.dp, Color.White.copy(alpha = .13f), Modifier.align(Alignment.CenterEnd).offset(x = 24.dp)); Ico(t.icon, 44.dp, Color.White, Modifier.align(Alignment.CenterStart).padding(start = 20.dp)) }; Txt(n, 26.sp, FontWeight.SemiBold, m = Modifier.padding(horizontal = 20.dp), lh = 33.sp); Txt(s, 18.sp, m = Modifier.padding(horizontal = 20.dp, vertical = 10.dp), lh = 28.sp); Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(t.color).copy(alpha = .14f)).padding(16.dp)) { Txt("Aaj karen", 14.sp, c = pal.mut); Txt(todo, 17.sp, FontWeight.Medium, m = Modifier.padding(top = 3.dp), lh = 25.sp) }
        Row(Modifier.padding(horizontal = 12.dp)) { Lnk("Make it a task") { see = null; nav.add(now, text = todo.take(200)) }; Lnk("Send") { sendCard(c, "*$n*\n$s\n\n$todo", emptyList()) } }; Btn(if (Levels.id(t, k) in d) "Next" else "Samajh gaya", Modifier.fillMaxWidth().padding(20.dp)) { mark(t, k); see = if (k < t.l.lastIndex) t to k + 1 else null } } }
    Shell("Samajhdaar", "Roz aik nayi cheez, level 99 tak", nav, pad) {
        item("lv") { Column(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF1B1F4B), Color(0xFF3A2460)))).padding(18.dp)) { val w = Color.White; Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt("Level", 14.sp, c = w.copy(alpha = .75f)); Txt("$lv", 44.sp, FontWeight.SemiBold, Gold, lh = 50.sp) }; Column(horizontalAlignment = Alignment.End) { Txt(Levels.title(lv), 18.sp, FontWeight.SemiBold, w); Txt("${d.size} of ${Levels.total} lessons" + if (streak > 1) ", $streak days in a row" else "", 14.sp, c = w.copy(alpha = .75f)) } }
            Box(Modifier.padding(top = 12.dp).fillMaxWidth().height(12.dp).clip(CircleShape).background(w.copy(alpha = .16f))) { Box(Modifier.fillMaxWidth((d.size / Levels.total.toFloat()).coerceIn(.02f, 1f)).fillMaxHeight().background(Color(0xFF3DDC84), CircleShape)) } } }
        Levels.next(d, turn).let { n -> if (n == null) item("all") { Empty("Level 99", "You read every lesson. Open any topic again, or put one into practice today.") } else item("today") { val (t, k) = n; Card { Row(Modifier.padding(horizontal = 16.dp, vertical = 6.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Jewel(t.icon, Color(t.color), 48.dp); Column(Modifier.weight(1f)) { Txt("Aaj ki nayi cheez", 14.sp, c = pal.mut); Txt(t.l[k].first, 19.sp, FontWeight.SemiBold, lh = 25.sp); Txt(t.name, 14.sp, c = pal.mut) } }; Row(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), Arrangement.spacedBy(10.dp)) { Btn2("Another", Modifier.weight(1f)) { turn++ }; Btn("Read, 1 minute", Modifier.weight(1.4f)) { see = n } } } } }
        item("h") { Head("Topics", Levels.All.size) }
        items(Levels.All, { it.name }) { t -> val n = t.l.indices.count { Levels.id(t, it) in d }; Drop(t.name, "$n of ${t.l.size}", open == t.name, { open = if (open == t.name) "" else t.name }, { Jewel(t.icon, Color(t.color), 38.dp) }) { t.l.forEachIndexed { k, l -> Row(Modifier.fillMaxWidth().clickable { see = t to k }.heightIn(min = 50.dp).padding(horizontal = 16.dp, vertical = 6.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Ico(if (Levels.id(t, k) in d) "circle-check" else "book-open", 20.dp, if (Levels.id(t, k) in d) pal.ac else pal.mut); Txt(l.first, 16.sp, m = Modifier.weight(1f)); Ico("chevron-right", 17.dp, pal.mut) } } } } } }
