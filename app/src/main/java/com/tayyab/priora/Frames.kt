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

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke

/** Ways of thinking for work and learning. Each line: name | shape | boxes | what it is | in Roman Urdu | when to use it | an example. */
object Frames {
    class One(val id: String, val group: String, val name: String, val shape: String, val boxes: List<String>, val what: String, val ur: String, val whenTo: String, val ex: String)
    val Groups = linkedMapOf("Productivity" to ("timer" to 0xFF22A565), "Strategy" to ("target" to 0xFF3569F0), "Brand" to ("badge-check" to 0xFF8E6BFF), "Pricing" to ("tag" to 0xFFF08A00), "Negotiation" to ("handshake" to 0xFF12A5A0), "Learning" to ("graduation-cap" to 0xFFF0B84B), "Marketing and sales" to ("megaphone" to 0xFFE5352B))
    private const val TEXT = """
#Productivity
Pareto principle, 80/20|pareto|The few that bring most;The many that bring little;What I do more;What I stop|About a fifth of the causes often brings most of the result. Find those few and give them your best hours.|Aksar thore se kaam zyada natija dete hain. Unhein pehchano aur behtareen waqt unhein do.|Too much to do, or many products and customers. The 80 and 20 are a rule of thumb, so check your own numbers.|Of 100 products 18 bring 75% of sales. Keep those always in stock.
Eisenhower matrix|grid|Urgent and important: do now;Important, not urgent: plan;Urgent, not important: hand over;Neither: drop|Sort tasks by two questions: is it urgent, is it important?|Har kaam se do sawal: kya foran karna hai, kya aham hai? Phir char khanon mein rakho.|The list is long and everything feels urgent.|A customer waits at the counter: now. Learning SQL: plan it. A forwarded message: drop.
SMART goals|steps|Specific;Measurable;Achievable;Relevant;Time-bound|A goal is written so clearly that anyone can see whether it was reached.|Goal itna saaf likho ke har koi dekh sake poora hua ya nahi.|Before you write any goal, for yourself or a team.|Not "more reviews" but "40 new Google reviews by 31 March".
Time blocking|list|Morning block;Midday block;Afternoon block;Evening block;Free for surprises|Each kind of work gets its own piece of the day, like a meeting with yourself.|Din ko hisson mein banto, har hisse mein ek qism ka kaam.|The day slips away with small things.|10 to 12 calls only, 3 to 4 reports only.
Pomodoro|cycle|Choose one task;Work 25 minutes;Rest 5 minutes;After four rounds rest longer|Short rounds of full attention with real breaks.|25 minute poora dhyan, 5 minute aaram, phir dobara.|Hard to begin, or the phone keeps pulling you away.|Start it on the Focus page and switch on Focus lock.
Eat the frog|steps|The hardest task;Why I avoid it;Its first small step;At what time tomorrow|Do the most unpleasant important task first. The rest of the day feels light.|Sab se mushkil aham kaam subah sab se pehle.|You keep pushing one thing to the next day.|Call the angry customer at 9:30, before the messages.
Getting things done|steps|Collect everything;What does it mean?;Put it in its place;Look again each week;Do|Empty your head into one trusted list, then decide the next action for each thing.|Dimagh ka bojh ek list mein utaro, phir har cheez ka agla qadam likho.|You wake at night remembering things.|"Shop sign" becomes "Ask Aslam for the price of the sign".
Two-minute rule|grid|Under two minutes: do now;Longer: plan it;Not mine: hand over;Not needed: drop|What takes less than two minutes is done at once. Writing it down would take as long.|Do minute se kam ka kaam foran kar do.|Inbox, messages, desk.|Reply with the address now, plan the quotation for 4 pm.
MoSCoW|grid|Must have;Should have;Could have;Not this time|Agree on what is really needed before you begin.|Pehle tay karo kya lazmi hai aur kya baad mein.|A new project, shop or app with too many wishes.|New branch: must have electricity and staff, could have a coffee corner.
Ivy Lee method|list|1. First tomorrow;2.;3.;4.;5.;6.|In the evening write six tasks for tomorrow in order. Work from the top, one at a time.|Raat ko kal ke 6 kaam tarteeb se likho, subah upar se shuru.|You want one simple habit and nothing else.|What is left moves to the next list.
1-3-5 rule|pyramid|1 big task;3 middle tasks;5 small tasks|A day holds about one big thing, three middle ones and five small ones.|Aik din mein 1 bara, 3 darmiyane, 5 chote kaam.|Your lists are never finished.|Big: monthly report. Middle: three visits. Small: five calls.
Kanban|steps|To do;Doing, three at most;Waiting for others;Done|See all work as cards in columns, and limit how many are open at once.|Kaam ke card kalam mein: karna hai, ho raha hai, ho gaya. Ek waqt mein thore.|Several jobs or people at the same time.|Orders: new, packed, on the way, delivered.
PDCA cycle|cycle|Plan;Do it small;Check the numbers;Act: keep or change|Improve in small rounds instead of one big jump.|Chota tajurba karo, natija dekho, phir pakka karo ya badlo.|You want to improve a process.|One branch asks for reviews with a QR code for two weeks, then compare.
5 Whys|steps|The problem;Why? 1;Why? 2;Why? 3;Why? 4;Why? 5, the root|Ask why again and again until the real cause appears.|Baar baar "kyun" poocho jab tak asal wajah na mile.|The same problem keeps coming back.|Late delivery, no driver, no plan, orders are not written, no form.
Delegation levels|pyramid|Do it exactly like this;Look into it, I decide;Suggest, then do;Do it and tell me;It is yours|Say clearly how much freedom comes with a task.|Kaam dete waqt batao kitna ikhtiyar hai.|You hand work over and it comes back wrong.|New staff begins at the first level, the manager works at the fourth.
#Strategy
SWOT|grid|Strengths;Weaknesses;Opportunities;Threats|Look inside at what is strong and weak, and outside at chances and dangers.|Andar ki taqat aur kamzori, bahar ke mauqe aur khatre.|Before a new branch, product or job.|Strength: own service team. Threat: a new shop opposite.
PESTLE|list|Politics;Economy;Society;Technology;Law;Environment|What happens around a business that it cannot control.|Woh bahar ki cheezein jo aap ke bas mein nahi.|Yearly plan, import, a new market.|Economy: the dollar rises. Technology: solar gets cheaper.
Five forces|list|Rivals of today;New rivals;Other ways to solve it;Power of customers;Power of suppliers|Five pressures decide how much profit a market allows.|Paanch dabao jo batate hain market mein munafa kitna hai.|Should we enter this market at all?|Customers compare prices on the phone, so their power is high.
BCG matrix|grid|Stars: grow fast, sell much;Question marks: grow fast, sell little;Cash cows: grow slowly, sell much;Dogs: neither|Sort products by how fast the market grows and how much of it is yours.|Products ko do cheezon se dekho: market barh rahi hai ya nahi, aur hamara hissa kitna.|Where to put money, and what to end.|Inverter ACs: star. Fans: cash cow.
Ansoff matrix|grid|Same product, same market;New product, same market;Same product, new market;New product, new market|Four ways to grow, from safe to risky.|Barhne ke char raste, asaan se mushkil tak.|You want more sales and have several ideas.|Selling the same fridges online in a new city: same product, new market.
Business model canvas|list|Customers;What they get;How they buy;How we stay in touch;Money in;What we need;What we do;Partners;Costs|A whole business on one page.|Poora karobar aik safhe par.|A new idea, or to explain a business to others.|Property advice: customers are buyers from abroad, money in is commission.
OKR|pyramid|Objective: where to;Result 1;Result 2;Result 3|One inspiring aim and a few numbers that prove it.|Aik bara maqsad aur 3 number jo sabit karen.|Each quarter, for a team or yourself.|Best rated branch in town: rating 4.6, 100 reviews, answers within a day.
Cost and benefit|grid|What it costs once;What it costs each month;What it brings;What it brings without money|Put all costs and gains side by side before you decide.|Faisle se pehle saara kharcha aur faida saamne rakho.|Machine, car, software, new staff.|A van costs much a month and saves rented transport.
#Brand
STP|steps|Segments: which groups are there?;Targeting: whom do we choose?;Positioning: what are we for them?|Divide the market, choose a group, and become the clear answer for it.|Market ko groups mein banto, aik chuno, us ke liye khaas bano.|You try to sell to everybody and reach nobody.|Newly married couples who set up their first home.
Positioning triangle|rings|What customers want;What we do best;What rivals do best|The best place is where customers want it, you do it well, and rivals do not.|Woh jagah dhoondo jahan customer ki zaroorat aur hamari khoobi mile, aur doosre na hon.|Your offer sounds like everybody else.|Fitting on the same day, which others cannot promise.
Points of difference|list|Difference 1;Difference 2;The proof;Why it matters to the customer|What only you offer, and why someone should care.|Woh baat jo sirf hamare paas hai.|Writing an ad or training sales staff.|Own technicians instead of sending people to a service centre.
Points of parity|list|What everybody must offer;Do we have it?;What is missing;By when we fix it|The basics without which customers do not even consider you.|Woh buniyadi cheezein jin ke baghair customer aata hi nahi.|You are good, but people still leave.|Card payment, original warranty, a clean shop.
Perceptual map|grid|High price, low quality;High price, high quality;Low price, low quality;Low price, high quality|Draw how customers see you and your rivals on two scales.|Do paimanon par dekho log hamein aur doosron ko kahan samajhte hain.|To find a gap in the market.|Ask 20 customers, not yourself.
Value proposition canvas|grid|What the customer must get done;What annoys them;What we offer against it;What makes them happy|Match your offer with the jobs, pains and wishes of a customer.|Customer ka kaam, pareshani aur khwahish, aur hamara hal.|A new product or service.|Pain: waiting at home all day. Offer: a delivery time by message.
Blue ocean|grid|Remove;Reduce;Raise;Create|Leave the crowded fight and offer something nobody compares.|Bheer se nikal kar kuch aisa do jis ka muqabla na ho.|Prices fall and all shops look the same.|Remove haggling, create a video call from the shop.
Competitor analysis|grid|Who are they?;What are they strong at?;Where are they weak?;What do we learn?|Know three rivals well instead of ten badly.|Teen muqabil achi tarah jano.|Each quarter, and before a price change.|Visit as a customer, read their bad reviews.
Brand archetypes|list|Our character in one word;How it speaks;How it looks;What it never does|A brand has a character such as the caregiver, the hero, the sage or the joker.|Brand ka aik mizaj hota hai, jaise khayal rakhne wala ya bahadur.|Posts and ads sound different every week.|Caregiver: calm, helpful, never makes fun.
Positioning statement|list|For whom;who need;we are the;that offers;unlike;because|One sentence that says for whom you are, what you give and why it is true.|Aik jumla: kis ke liye, kya, aur kyun.|Before a website, shop sign or profile.|For busy families who need a fridge today, we are the shop that delivers in three hours.
Brand identity prism|list|Look;Character;Values;Relationship;Typical customer;How the customer feels|Six sides of a brand, from its look to how customers see themselves.|Brand ke chhe pehlu, shakal se le kar customer ke ehsas tak.|A brand with several people working on it.|Feels: I made a sensible choice.
Brand key|pyramid|Essence;Reason to believe and difference;Benefits and values;Insight about the customer;Market and target group;Root strengths|Build a brand from its roots up to one idea.|Buniyad se shuru kar ke aik khayal tak.|A complete brand plan.|Root: 30 years of honest repair.
Brand onion|rings|Outside: what people see;Middle: how we act and what we value;Core: what we are|Layers from the visible outside to the core.|Bahar jo nazar aata hai, andar jo asal hai.|The look and the behaviour do not fit.|A modern logo, but rude answers on the phone.
Positioning matrix|grid|Strong now, weak future;Strong now, strong future;Weak now, weak future;Weak now, strong future|Place yourself and rivals by strength today and by where they are heading.|Aaj ki taqat aur kal ki tayyari, dono par dekho.|Yearly plan.|A small online shop: weak now, strong future.
Brand mantra|steps|What we do;In which way;With which feeling|Three to five words that guide every decision inside the company.|Teen se paanch lafz jo har faisle ko raasta den.|Many ideas, no common line.|Honest home comfort.
#Pricing
Cost plus|steps|Full cost of one;Margin we need;Price|Add a fixed margin to the full cost.|Poori lagat par munafa jama karo.|Simple goods and contracts. It ignores what customers would pay.|Cost 20,000 and 15% on it make 23,000.
Value based price|steps|What the customer gains;What the next best choice costs;Our price in between|The price follows what it is worth to the customer.|Qeemat us faide ke mutabiq jo customer ko mile.|Your product saves money or time.|A battery that replaces a generator may cost more than its parts.
Competitive price|grid|Below rivals: why?;Same as rivals;Above rivals: why?;What we never match|Take the prices of rivals as the starting point.|Doosron ki qeemat dekh kar apni rakho.|Same models in every shop.|Same price, but free fitting.
Penetration price|steps|Low price at the start;Win customers and reviews;Raise it in steps|Begin low to enter a market quickly.|Shuru mein kam qeemat, phir ahista barhao.|A new shop or app. Customers may leave when the price rises.|Opening offer for the first 100 buyers, with an end date.
Skimming|steps|High price for the first buyers;Middle price;Price for everybody|Begin high and come down with time.|Pehle zyada qeemat, waqt ke sath kam.|New technology that some want at once.|New phone models.
Bundle|grid|Main product;What goes with it;Price one by one;Price together|Sell things that belong together for one price.|Sath istemal hone wali cheezein aik qeemat mein.|Raise the sum of each bill.|AC, stabilizer and fitting together.
Good, better, best|steps|Good: the basic one;Better: what most take;Best: with everything|Three choices help people decide, and many take the middle.|Teen darje rakho, aksar log darmiyan wala lete hain.|Quotations and service packages.|Basic, plus fitting, plus two years of service.
Psychological price|list|Price now;Price that feels lower;Where it is shown;Test result|Small details change how a price feels.|Qeemat ka likhne ka andaz bhi asar karta hai.|Shelf and online prices. Never with a false "old price".|49,900 instead of 50,000.
Decoy|grid|Small, price;Middle, price;Large, price;Which one do we want to sell?|A third choice makes one of the others look better.|Teesra option doosre ko behtar dikhata hai.|Packages. All choices must be honest and really on sale.|Small 300, middle 480, large 500.
Anchor price|steps|Show the higher one first;Then the one you suggest;Say the difference|The first number becomes the measure for the next.|Pehla number zehan mein baith jata hai.|In a talk or a list. The first price must be real.|First the model for 180,000, then the one for 135,000.
Subscription|list|What comes each month;Price a month;Why people stay;Why people leave|Small regular payments instead of one large one.|Har mahine choti raqam, aik bari ke bajaye.|Service, repair, software.|AC service twice a year for a monthly fee.
Freemium|grid|Free for all;Only for payers;When do people upgrade?;What does free cost us?|The basic part is free, more costs money.|Buniyadi cheez muft, zyada ke paise.|Apps, advice, courses.|Free price list, paid market report.
#Negotiation
BATNA|grid|My best choice if we do not agree;Their best choice;My last price;What makes my choice better?|Know your best alternative before you talk. It is your real strength.|Baat na bane to mera behtareen raasta kya hai? Yehi asal taqat hai.|Before every negotiation.|A second dealer already offers the same stock.
ZOPA|steps|Their lowest;Where both can agree;My highest|The zone in which both sides can say yes. If it does not exist, stop early.|Woh hissa jahan dono raazi ho sakte hain.|Price talks, property, salary.|Seller not below 90 lakh, buyer up to 95 lakh: agree between.
Interests, not positions|grid|What they say;Why they want it;What I say;Why I want it|Behind each demand stands a reason. Reasons can be met in several ways.|Maang ke peeche wajah dhoondo, hal wahin se nikalta hai.|Both sides repeat the same number.|He wants a low rent because he pays six months at once.
Win-win|grid|What is cheap for me, dear for them;What is cheap for them, dear for me;What we both want;What we trade|Trade things that cost one little and give the other much.|Woh cheez do jo mujhe sasti aur unhein qeemti lage.|You will work with them again.|I collect it myself, you give 2% more.
Anchoring|steps|My first number;The reason for it;My aim;My limit|The first reasonable number pulls the talk towards it.|Pehla munasib number baat ko apni taraf kheenchta hai.|You know the market well. If not, let them begin and ask how they came to it.|Ask 125,000 with three comparable offers.
Concession plan|steps|First step;Second, smaller;Third, smaller still;What I ask for each|Give a little, less each time, and always ask for something back.|Har baar thora kam do, aur badle mein kuch lo.|Long price talks.|2%, then 1%, then free delivery against payment today.
Mirroring and labelling|list|Their last words, as a question;It seems that you;A calm open question;Then I am silent|Repeat their words and name their feeling, so that they tell you more.|Un ke lafz dohrao aur ehsas ko naam do, woh khud batayenge.|Someone is angry or closed.|"It seems the delay cost you a customer."
Calm no|steps|Yes to the person;No to the request;Yes to something else|Refuse without breaking the relationship.|Taluq rakhte hue inkaar.|A discount or favour you cannot give.|I would like to help. This price is not possible. I can fit it for free.
If, then|list|If you;then I;If you;then I|Never give alone. Tie every offer to a condition.|Kabhi akela mat do: agar aap yeh, to main woh.|The other side only takes.|If you take five, then I deliver tomorrow.
Preparation sheet|list|My aim;My limit;Their aim;Three questions;My proof;What I give away easily|Ten minutes on paper save an hour in the talk.|Das minute ki tayyari, ghante ki bachat.|Before every important meeting.|Know the market price from three sources.
#Learning
70-20-10|pareto|70 by doing;20 from others;10 from courses;My next real task|Most learning happens at work, some from people, a little in courses. The numbers are a rough guide.|Zyada karne se seekha jata hai, kuch logon se, thora course se.|Plan how to learn a skill.|SQL: use it on your own sales file, ask a colleague, watch the playlist.
Feynman method|cycle|Choose a topic;Explain it in simple words;Where did I get stuck?;Learn that part, explain again|If you can explain it to a child, you understand it.|Aasan lafzon mein samjhao, jahan atko wahan dobara parho.|You read much and remember little.|Explain EMI to your cousin.
Spaced repetition|steps|Today;Tomorrow;After 3 days;After a week;After a month|Look again just before you forget.|Bhoolne se pehle dobara dekho.|Words, formulas, duas, product facts.|Set repeating tasks for the days.
Active recall|list|My question;Answer from memory;What was missing;Next try on|Close the book and ask yourself. It works better than reading again.|Kitab band kar ke khud se sawal poocho.|Exams, interviews, product knowledge.|Name five features before you look.
SQ3R|steps|Survey;Question;Read;Recite;Review|Look over, ask, read, say it, look again.|Pehle nazar, phir sawal, parho, dohrao, dobara dekho.|Long books and reports.|Turn each heading into a question.
Bloom's levels|pyramid|Create;Judge;Take apart;Use;Understand;Remember|Learning climbs from remembering to making something new.|Yaad karne se le kar khud banane tak.|To see how deep you know a topic.|SQL: from knowing SELECT to building your own report.
Cornell notes|grid|Key words and questions;Notes;Summary in two lines;What I do with it|A page in parts: notes, key words, summary.|Safha hisson mein: notes, sawal, khulasa.|Lectures, videos, meetings.|After each video write the two lines.
Learning by projects|steps|A real problem;What I must know;First rough version;Feedback;Better version|Choose a real thing to build and learn what it needs.|Asal kaam chuno aur us ke liye seekho.|Courses are never finished.|A dashboard of your own shop.
Interleaving|cycle|Topic A;Topic B;Topic C;Back to A|Mix related topics instead of one for hours. It feels harder and stays longer.|Topics mila kar parho, mushkil lagega magar yaad rahega.|Maths, languages, question types.|20 minutes each of joins, groups and dates.
SMART study plan|list|What;How many minutes a day;On which days;How I test it;Reward|A small plan that you can really keep.|Chota plan jo waqai nibh sake.|Learning beside a job.|20 minutes after Fajr, five days a week.
#Marketing and sales
AIDA|pyramid|Attention;Interest;Desire;Action|From the first look to the purchase.|Pehli nazar se khareedari tak.|Ads, posts, shop windows.|Hot night without power? Then the solution, the feeling, the phone number.
Four Ps|grid|Product;Price;Place;Promotion|Four levers of marketing that must fit together.|Product, qeemat, jagah aur ishtihar, charon ka mel.|A launch or when sales fall.|A cheap price does not help when nobody finds the shop.
Sales funnel|pyramid|People who saw it;Who asked;Who got an offer;Who bought|See at which step people are lost.|Dekho log kis qadam par chhoot jate hain.|Each month, with numbers.|400 saw, 60 asked, 20 offers, 6 bought: work on the asking.
Flywheel|cycle|Attract;Engage;Delight|Happy customers bring the next ones, so service is part of sales.|Khush customer agla customer lata hai.|Good shop, few returning customers.|Call three days after delivery, then ask for a review.
Customer journey|steps|Notices a need;Looks around;Decides;Buys;Uses;Tells others|Walk the way of the customer and see where it hurts.|Customer ke raste par khud chal kar dekho.|Complaints or many who ask and do not buy.|Nobody answers on Sunday, when people look around.
SPIN selling|steps|Situation questions;Problem questions;What does it lead to?;What would a solution bring?|Ask in this order and the customer names the need.|Sawalon se customer khud zaroorat bata deta hai.|Larger sales and dealer meetings.|How long is the power off? What does it stop? What would eight hours without a gap mean?
BANT|grid|Budget;Who decides?;Need;By when?|Four questions show whether an enquiry is serious.|Char sawal: paisa, faisla kis ka, zaroorat, kab tak.|Many enquiries, little time.|Property: budget, who signs, for living or renting, by which month.
Handling objections|steps|Listen to the end;Show that you understand;Ask what is behind it;Answer with proof;Ask whether it is settled|An objection is a question in disguise.|Aitraz asal mein aik sawal hota hai.|"Too expensive", "I will think about it".|Compared with what? Then show the cost over five years.
"""
    val All: List<One> by lazy { var g = ""; TEXT.trim().lines().mapNotNull { l -> if (l.startsWith("#")) { g = l.drop(1); null } else l.split("|").let { p -> require(p.size == 7) { l.take(40) }; One(id(p[0]), g, p[0], p[1], p[2].split(";"), p[3], p[4], p[5], p[6]) } } }
    fun id(name: String) = name.lowercase().filter { it.isLetterOrDigit() }
    fun find(id: String) = All.firstOrNull { it.id == id }
    fun box(i: Item, n: Int) = i.s("b$n")
    fun text(f: One, i: Item) = "*${i.s("name").ifEmpty { f.name }}*\n${f.name}\n" + f.boxes.mapIndexedNotNull { n, b -> box(i, n).ifEmpty { null }?.let { "\n*$b*\n$it" } }.joinToString("\n")
}

/** The picture of a framework, drawn from its shape. [on] opens a box. */
@Composable fun FrameArt(f: Frames.One, i: Item?, on: ((Int) -> Unit)? = null) { val c = Color(Frames.Groups[f.group]?.second ?: 0xFF3569F0); val shades = listOf(1f, .82f, .66f, .52f, .4f, .32f, .26f, .22f, .18f); val said = { n: Int -> i?.let { Frames.box(it, n) }.orEmpty() }
    @Composable fun cell(n: Int, m: Modifier, bg: Color, ink: Color, size: Int = 14) = Column(m.clip(RoundedCornerShape(12.dp)).background(bg).then(if (on != null) Modifier.clickable { on(n) } else Modifier).padding(horizontal = 12.dp, vertical = 10.dp), Arrangement.Center) { Txt(f.boxes[n], size.sp, FontWeight.SemiBold, ink, lh = (size + 5).sp); if (said(n).isNotEmpty()) Txt(said(n), 14.sp, c = ink.copy(alpha = .9f), m = Modifier.padding(top = 4.dp), lh = 19.sp) else if (on != null) Txt("Tap to write", 13.sp, c = ink.copy(alpha = .6f), m = Modifier.padding(top = 3.dp)) }
    fun ink(a: Float) = if (a > .6f) Color.White else pal.ink
        fun shade(k: Int) = c.copy(alpha = shades[k.coerceAtMost(8)]).let { if (shades[k.coerceAtMost(8)] > .6f) it else it.copy(alpha = shades[k.coerceAtMost(8)] * .7f) }
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(7.dp)) { when (f.shape) {
        "grid" -> f.boxes.indices.chunked(2).forEach { r -> Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(7.dp)) { r.forEach { n -> cell(n, Modifier.weight(1f).fillMaxHeight().heightIn(min = 88.dp), listOf(c.copy(alpha = .28f), c.copy(alpha = .18f), c.copy(alpha = .18f), c.copy(alpha = .10f))[n % 4], pal.ink) }; if (r.size == 1) Spacer(Modifier.weight(1f)) } }
        "pyramid" -> f.boxes.indices.forEach { n -> val k = f.boxes.size; Box(Modifier.fillMaxWidth(), Alignment.Center) { cell(n, Modifier.fillMaxWidth((if (f.name in Down) 1f - n * .1f else .55f + .45f * n / (k - 1).coerceAtLeast(1)).coerceIn(.5f, 1f)), shade(n), ink(shades[n.coerceAtMost(8)])) } }
        "rings", "pareto", "cycle" -> { Canvas(Modifier.align(Alignment.CenterHorizontally).padding(vertical = 6.dp).size(190.dp)) { val w = size.width; val k = f.boxes.size
            when (f.shape) { "rings" -> if (k == 3 && "Core" !in f.boxes[2]) listOf(Offset(w * .36f, w * .38f), Offset(w * .64f, w * .38f), Offset(w * .5f, w * .64f)).forEachIndexed { n, o -> drawCircle(c.copy(alpha = .5f - n * .12f), w * .3f, o) } else (0 until k).forEach { n -> drawCircle(c.copy(alpha = .25f + .3f * n), w * (.48f - .15f * n)) }
                "pareto" -> { drawCircle(c.copy(alpha = .2f), w * .46f); drawArc(c, -90f, 72f, true, Offset(w * .04f, w * .04f), Size(w * .92f, w * .92f)) }
                else -> { val gap = 14f; (0 until k).forEach { n -> val a = -90f + 360f / k * n + gap / 2; val sweep = 360f / k - gap; drawArc(c.copy(alpha = shades[n] * .9f + .1f), a, sweep, false, Offset(w * .12f, w * .12f), Size(w * .76f, w * .76f), style = Stroke(w * .11f)); val e = Math.toRadians((a + sweep).toDouble()); val r = w * .38f; val p = Offset(w / 2 + (r * Math.cos(e)).toFloat(), w / 2 + (r * Math.sin(e)).toFloat()); val t = Offset((-Math.sin(e)).toFloat(), Math.cos(e).toFloat()); val s = Offset(Math.cos(e).toFloat(), Math.sin(e).toFloat()); drawPath(Path().apply { moveTo(p.x + s.x * w * .09f, p.y + s.y * w * .09f); lineTo(p.x - s.x * w * .09f, p.y - s.y * w * .09f); lineTo(p.x + t.x * w * .1f, p.y + t.y * w * .1f); close() }, c.copy(alpha = shades[n] * .9f + .1f)) } } } }
            f.boxes.indices.forEach { n -> cell(n, Modifier.fillMaxWidth(), c.copy(alpha = .14f), pal.ink) } }
        "steps" -> f.boxes.indices.forEach { n -> Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(10.dp)) { Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.size(28.dp).background(c, CircleShape), Alignment.Center) { Txt("${n + 1}", 14.sp, FontWeight.SemiBold, Color.White) }; if (n < f.boxes.lastIndex) Box(Modifier.width(3.dp).weight(1f).background(c.copy(alpha = .35f))) }; cell(n, Modifier.weight(1f), c.copy(alpha = .14f), pal.ink) } }
        else -> f.boxes.indices.forEach { n -> cell(n, Modifier.fillMaxWidth(), c.copy(alpha = if (n % 2 == 0) .18f else .11f), pal.ink) } } } }
/** These run from wide to narrow. */
private val Down = listOf("AIDA", "Sales funnel")

@Composable fun FramesPage(nav: Nav, pad: PaddingValues) { var q by rememberSaveable { mutableStateOf("") }; var g by rememberSaveable { mutableStateOf("All") }; val mine = Items.of("frame").sortedByDescending { it.at }; val l = Frames.All.filter { (g == "All" || it.group == g) && (q.isBlank() || q.trim().lowercase().split(" ").all { w -> w in (it.name + " " + it.group + " " + it.what + " " + it.ur + " " + it.whenTo).lowercase() }) }
    Shell("Frameworks", "${Frames.All.size} ways to think and work", nav, pad, { FavStar("frames") }) {
        item("q") { Row(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).clip(RoundedCornerShape(18.dp)).background(pal.card).padding(start = 14.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Ico("search", 19.dp, pal.mut); Field(q, { q = it }, "Name or problem, such as price", Modifier.weight(1f).padding(vertical = 7.dp), box = false); if (q.isNotEmpty()) IcoBtn("x", "Clear", pal.mut) { q = "" } } }
        item("g") { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 5.dp), Arrangement.spacedBy(8.dp)) { (listOf("All") + Frames.Groups.keys).forEach { x -> Chip(x, x == g, Frames.Groups[x]?.first) { g = x } } } }
        if (q.isBlank() && g == "All" && mine.isNotEmpty()) { item("mh") { Head("Yours", mine.size) }; item("m") { Card { mine.take(20).forEach { i -> Line2(i.s("name"), Frames.find(i.s("f"))?.name ?: "", icon = "pencil") { nav.go("frame", i.id) } } } } }
        if (l.isEmpty()) item("no") { Empty("Nothing found", "Try another word, such as customer, price or time.") }
        l.groupBy { it.group }.forEach { (n, x) -> item("h$n") { Head(n, x.size) }; item("c$n") { Card { x.forEach { f -> Line2(f.name, f.what, icon = Frames.Groups[n]!!.first) { nav.go("frame", f.id) } } } } } } }

/** A framework to read, or one that the user filled in. */
@Composable fun FramePage(id: String, nav: Nav, pad: PaddingValues) { val c = LocalContext.current; val i = Items.find(id)?.takeIf { it.kind == "frame" }; val f = Frames.find(i?.s("f") ?: id); if (f == null) { LaunchedEffect(id) { nav.back() }; return }; var write by remember { mutableIntStateOf(-1) }; var name by remember { mutableStateOf(false) }; val sc = rememberCoroutineScope()
    if (name) AskName(if (i == null) "Make your own" else "Name", "Such as Branch plan for March", { name = false }, i?.s("name") ?: "") { n -> if (n.isNotBlank()) { if (i != null) Items.save(i.put("name", n.trim())) else { val x = Item(Store.id(), "frame", mapOf("name" to n.trim(), "f" to f.id), at = System.currentTimeMillis()); Items.save(x); nav.go("frame", x.id) } } }
    if (i != null && write in f.boxes.indices) { val k = write; var v by remember(k) { mutableStateOf(Frames.box(i, k)) }; fun keep() { Items.change(i.id) { it.put("b$k", v.trim()) } }; Sheet(f.boxes[k], { keep(); write = -1 }) { Field(v, { v = it }, "Write here", Modifier.padding(horizontal = 20.dp).heightIn(min = 110.dp, max = 280.dp), one = false, say = f.boxes[k]); Row(Modifier.padding(20.dp), Arrangement.spacedBy(10.dp)) { if (k < f.boxes.lastIndex) Btn2("Next", Modifier.weight(1f)) { keep(); write = k + 1 }; Btn("Done", Modifier.weight(1f)) { keep(); write = -1 } } } }
    fun pdf() { sc.launch { val s = withContext(Dispatchers.IO) { FramePdf.make(c, f, i) }; if (s == null) Store.toast = Store.Toast("The PDF could not be made") else runCatching { c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM, Att.uri(c, s)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "Send the PDF")) } } }
    Shell(i?.s("name") ?: f.name, if (i == null) f.group else f.name, nav, pad, { if (i != null) { IcoBtn("pencil", "Change the name", pal.onWall) { name = true }; IcoBtn("trash-2", "Delete", pal.onWall) { nav.back(); Items.delete(i) } } }) {
        item("art") { Card { Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) { FrameArt(f, i, if (i == null) null else { n -> write = n }) } } }
        item("do") { Card { Row(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), Arrangement.spacedBy(10.dp)) { if (i == null) { Btn2("PDF", Modifier.weight(1f)) { pdf() }; Btn("Make my own", Modifier.weight(1.4f)) { name = true } } else { Btn2("Send text", Modifier.weight(1f)) { sendCard(c, Frames.text(f, i), emptyList()) }; Btn("PDF", Modifier.weight(1f)) { pdf() } } } } }
        if (i != null) item("back") { Card { Line2("About ${f.name}", f.what, icon = "circle-help") { nav.go("frame", f.id) } } } else listOf("What it is" to f.what, "Roman Urdu mein" to f.ur, "When to use it" to f.whenTo, "Example" to f.ex).forEach { (t, s) -> item(t) { Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) { Txt(t, 14.sp, c = pal.mut); Txt(s, 17.sp, m = Modifier.padding(top = 3.dp), lh = 25.sp) } } } }
        val own = Items.of("frame").filter { it.s("f") == f.id && it.id != id }; if (own.isNotEmpty()) { item("oh") { Head(if (i == null) "Yours" else "Your others") }; item("ow") { Card { own.forEach { x -> Line2(x.s("name"), fmt(dayOf(x.at), "d MMM yyyy"), icon = "pencil") { nav.go("frame", x.id) } } } } } } }

/** One A4 page or more: the boxes with what was written in them. */
object FramePdf { fun make(c: Context, f: Frames.One, i: Item?): java.io.File? = runCatching { val d = android.graphics.pdf.PdfDocument(); var no = 1; var pg = d.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, no).create()); val fr = c.resources.getFont(R.font.geist_regular); val fb = c.resources.getFont(R.font.geist_semibold); val tint = (Frames.Groups[f.group]?.second ?: 0xFF3569F0).toInt(); val fill = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        fun lay(s: String, w: Int, size: Float, bold: Boolean, col: Int) = android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { typeface = if (bold) fb else fr; textSize = size; color = col }.let { android.text.StaticLayout.Builder.obtain(s, 0, s.length, it, w).setLineSpacing(0f, 1.15f).build() }
        fun put(l: android.text.StaticLayout, x: Float, y: Float) { pg.canvas.save(); pg.canvas.translate(x, y); l.draw(pg.canvas); pg.canvas.restore() }
        var y = 52f; fun line(s: String, size: Float, bold: Boolean, col: Int, gap: Float) { val l = lay(s, 495, size, bold, col); if (y + l.height > 800) { d.finishPage(pg); no++; pg = d.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, no).create()); y = 52f }; put(l, 50f, y); y += l.height + gap }
        val ink = 0xFF141416.toInt(); val mut = 0xFF6A6A70.toInt(); line(i?.s("name") ?: f.name, 25f, true, ink, 3f); line(if (i == null) f.group else "${f.name}, ${fmt(LocalDate.now(), "d MMMM yyyy")}", 12f, false, mut, 18f); if (i == null) line(f.what, 13f, false, ink, 16f)
        val cols = if (f.shape == "grid") 2 else 1; val w = if (cols == 2) 241 else 495
        f.boxes.indices.chunked(cols).forEach { r -> val cells = r.map { n -> val said = i?.let { Frames.box(it, n) }.orEmpty(); lay((if (cols == 1) "${n + 1}. " else "") + f.boxes[n], w - 28, 13f, true, ink) to said.ifEmpty { null }?.let { lay(it, w - 28, 12f, false, ink) } }; val h = maxOf(cells.maxOf { (a, b) -> a.height + (b?.height ?: 0) + 34 }, if (cols == 2) 130 else 62).coerceAtMost(740); if (y + h > 805) { d.finishPage(pg); no++; pg = d.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, no).create()); y = 52f }
            cells.forEachIndexed { k, (a, b) -> val x = 50f + k * 254; fill.color = (tint and 0x00FFFFFF) or 0x1C000000; pg.canvas.drawRoundRect(x, y, x + w, y + h, 10f, 10f, fill); fill.color = tint; pg.canvas.drawRoundRect(x, y, x + 5, y + h, 3f, 3f, fill); put(a, x + 16, y + 13); b?.let { put(it, x + 16, y + 20 + a.height) } }; y += h + 11 }
        if (i == null) { y += 6; listOf("In Roman Urdu" to f.ur, "When to use it" to f.whenTo, "Example" to f.ex).forEach { (a, b) -> line(a, 11f, true, mut, 2f); line(b, 12.5f, false, ink, 10f) } }
        d.finishPage(pg); val o = java.io.File(java.io.File(c.cacheDir, "share").apply { mkdirs() }, Scan.clean(i?.s("name") ?: f.name) + ".pdf"); o.outputStream().use { d.writeTo(it) }; d.close(); o }.onFailure { android.util.Log.w("Frames", it) }.getOrNull() }
