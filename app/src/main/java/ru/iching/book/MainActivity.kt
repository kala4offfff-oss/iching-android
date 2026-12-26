package ru.iching.book

import android.os.Bundle
import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.lifecycleScope
import ru.iching.book.data.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    private lateinit var db: IChingDb
    private lateinit var settings: SettingsRepository
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); db = IChingDb.create(this); settings = SettingsRepository(this); setContent { IChingApp(db, settings) } }
}

private val Ink = Color(0xFF100D0A)
private val Panel = Color(0xFF211912)
private val Gold = Color(0xFFD4AD62)
private val Bronze = Color(0xFF9B7040)
private val Paper = Color(0xFFE7D8B8)

@Composable fun IChingApp(db: IChingDb, settings: SettingsRepository) {
    var tab by remember { mutableStateOf(0) }
    var question by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<CastResult?>(null) }
    var busy by remember { mutableStateOf(false) }
    var history by remember { mutableStateOf(emptyList<CastEntity>()) }
    var favorites by remember { mutableStateOf(emptySet<String>()) }
    var bronze by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { db.castDao().observeAll().collect { history = it } }
    LaunchedEffect(Unit) { settings.favoriteIds.collect { favorites = it } }
    LaunchedEffect(Unit) { settings.bronzeTheme.collect { bronze = it } }
    val accent = if (bronze) Gold else Color(0xFFB7C7C4)
    MaterialTheme(colorScheme = darkColorScheme(primary = accent, background = Ink, surface = Panel, onBackground = Paper, onSurface = Paper)) {
        Scaffold(containerColor = Ink, bottomBar = { NavigationBar(containerColor = Panel) {
            listOf("Гадание", "Библиотека", "История", "О проекте").forEachIndexed { i, label -> NavigationBarItem(selected = tab == i, onClick = { tab = i }, icon = { Icon(when(i){0->Icons.Default.Casino;1->Icons.Default.MenuBook;2->Icons.Default.History;else->Icons.Default.Info}, null) }, label = { Text(label, fontSize = 10.sp) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = accent, selectedTextColor = accent, indicatorColor = Color(0xFF3A2A1B))) }
        } }) { pad ->
            when(tab) {
                0 -> HomeScreen(Modifier.padding(pad), question, { question = it }, result, busy, accent, onCast = {
                    if (!busy) { busy = true; scope.launch { kotlinx.coroutines.delay(750); val r = IChing.cast(); result = r; db.castDao().insert(CastEntity(timestamp = System.currentTimeMillis(), question = question.trim(), throwValues = r.throws.joinToString(","), originalNumber = r.original.number, changingLines = r.changingLines.joinToString(","), changedNumber = r.changed.number)); busy = false } }
                })
                1 -> LibraryScreen(Modifier.padding(pad), favorites, accent, onFavorite = { scope.launch { settings.toggleFavorite(it) } })
                2 -> HistoryScreen(Modifier.padding(pad), history, accent, onDelete = { scope.launch { db.castDao().delete(it) } })
                else -> AboutScreen(Modifier.padding(pad), bronze, { scope.launch { settings.setBronze(it) } }, accent)
            }
        }
    }
}

@Composable private fun HomeScreen(modifier: Modifier, question: String, onQuestion: (String)->Unit, result: CastResult?, busy: Boolean, accent: Color, onCast: ()->Unit) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(24.dp)); Text("易經", color = accent, fontSize = 42.sp, letterSpacing = 12.sp, fontWeight = FontWeight.Light)
        Text("И-ЦЗИН  ·  КНИГА ПЕРЕМЕН", color = Paper, fontSize = 18.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Medium)
        Text("Путь перемен начинается с внимания", color = Bronze, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(28.dp)); Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) { Text("ВАШ ВОПРОС", color = accent, fontSize = 11.sp, letterSpacing = 2.sp); Spacer(Modifier.height(10.dp)); BasicTextField(value = question, onValueChange = onQuestion, textStyle = androidx.compose.ui.text.TextStyle(color = Paper, fontSize = 16.sp), decorationBox = { inner -> if (question.isEmpty()) Text("Сформулируйте вопрос спокойно и ясно…", color = Bronze); inner }, modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp)) }
        }
        Spacer(Modifier.height(30.dp)); Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) { repeat(3) { Coin(accent, busy) } }
        Spacer(Modifier.height(24.dp)); Button(onClick = onCast, enabled = !busy, colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Ink), shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth().height(54.dp)) { if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = Ink, strokeWidth = 2.dp) else Text("БРОСИТЬ МОНЕТЫ", fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp) }
        Text("Шесть бросков · линии снизу вверх", color = Bronze, fontSize = 11.sp, modifier = Modifier.padding(top = 10.dp))
        result?.let { Spacer(Modifier.height(24.dp)); ResultCard(it, accent) }
        Spacer(Modifier.height(30.dp)); Text("靜 · 觀 · 變", color = Bronze, fontSize = 20.sp, letterSpacing = 8.sp); Spacer(Modifier.height(20.dp))
    }
}

@Composable private fun Coin(accent: Color, spinning: Boolean) {
    val rotation by animateFloatAsState(if (spinning) 360f else 0f, tween(650, easing = FastOutSlowInEasing), label = "coin")
    Box(Modifier.size(76.dp).graphicsLayer { rotationY = rotation }.border(2.dp, accent, CircleShape).background(Color(0xFF3A2A1B), CircleShape), contentAlignment = Alignment.Center) {
        Box(Modifier.size(18.dp).background(Ink, RoundedCornerShape(3.dp)))
        Text("通寶", color = accent, fontSize = 10.sp, modifier = Modifier.align(Alignment.TopCenter).padding(top = 9.dp))
        Text("☯", color = accent.copy(alpha = .8f), fontSize = 15.sp, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 7.dp))
    }
}

@Composable private fun ResultCard(r: CastResult, accent: Color) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(18.dp)) {
            Text("РЕЗУЛЬТАТ", color = accent, letterSpacing = 2.sp, fontSize = 11.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                HexView(r.original, r.changingLines, accent); Text("→", color = Bronze, fontSize = 24.sp); HexView(r.changed, emptyList(), accent)
            }
            Text("${r.original.number}. ${r.original.title}", color = Paper, fontWeight = FontWeight.Bold, fontSize = 18.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Text("${r.original.chinese}  ·  ${r.original.pinyin}", color = Bronze, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Text(r.original.note, color = Paper, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
            if (r.changingLines.isNotEmpty()) { Text("Меняющиеся линии: ${r.changingLines.joinToString()}", color = accent, modifier = Modifier.padding(top = 12.dp)); Text("Переход к ${r.changed.number}. ${r.changed.title}: ${r.changed.note}", color = Paper, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp)) } else Text("Меняющихся линий нет — образ устойчив.", color = Bronze, modifier = Modifier.padding(top = 10.dp))
            Text("Броски снизу вверх: ${r.throws.joinToString(" · ")}", color = Bronze, fontSize = 11.sp, modifier = Modifier.padding(top = 12.dp))
        }
    }
}

@Composable private fun HexView(hex: Hexagram, changing: List<Int>, accent: Color) {
    Column(Modifier.width(90.dp).padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        (6 downTo 1).forEach { line ->
            val yang = hex.yangAt(line)
            Row(Modifier.fillMaxWidth().height(12.dp).padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                val c = if (line in changing) Color(0xFFE06B45) else accent
                if (yang) Box(Modifier.fillMaxWidth().height(8.dp).background(c, RoundedCornerShape(2.dp))) else { Box(Modifier.weight(1f).height(8.dp).background(c, RoundedCornerShape(2.dp))); Box(Modifier.weight(1f).height(8.dp).background(c, RoundedCornerShape(2.dp))) }
            }
        }
        Text("№ ${hex.number}", color = Bronze, fontSize = 10.sp)
    }
}

@Composable private fun LibraryScreen(modifier: Modifier, favorites: Set<String>, accent: Color, onFavorite: (Int)->Unit) {
    var query by remember { mutableStateOf("") }; var onlyFav by remember { mutableStateOf(false) }
    val items = remember(query, favorites, onlyFav) { IChing.all.filter { (query.isBlank() || "${it.number} ${it.title} ${it.chinese} ${it.pinyin}".contains(query, true)) && (!onlyFav || it.number.toString() in favorites) } }
    Column(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Text("Библиотека", color = Paper, fontSize = 25.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 16.dp))
        OutlinedTextField(query, { query = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Номер, название или знак") }, singleLine = true, leadingIcon = { Icon(Icons.Default.Search, null) })
        Row(verticalAlignment = Alignment.CenterVertically) { FilterChip(selected = onlyFav, onClick = { onlyFav = !onlyFav }, label = { Text("Избранное") }); Spacer(Modifier.width(8.dp)); Text("${items.size} из 64", color = Bronze, fontSize = 12.sp) }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
            items(items, key = { it.number }) { h ->
                var expanded by remember(h.number) { mutableStateOf(false) }
                Card(colors = CardDefaults.cardColors(containerColor = Panel), modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }, shape = RoundedCornerShape(14.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            HexView(h, emptyList(), accent)
                            Column(Modifier.weight(1f)) { Text("${h.number}. ${h.title}", color = Paper, fontWeight = FontWeight.Bold); Text("${h.chinese} · ${h.pinyin}", color = Bronze, fontSize = 12.sp); Text(h.note, color = Paper.copy(alpha=.85f), fontSize = 11.sp, maxLines = 3) }
                            IconButton(onClick = { onFavorite(h.number) }) { Icon(if (h.number.toString() in favorites) Icons.Default.Star else Icons.Default.StarBorder, null, tint = accent) }
                        }
                        if (expanded) {
                            HorizontalDivider(color = Bronze.copy(alpha=.35f), modifier = Modifier.padding(vertical = 8.dp))
                            Text("ШЕСТЬ ПОЗИЦИЙ ЛИНИЙ · СНИЗУ ВВЕРХ", color = accent, fontSize = 10.sp, letterSpacing = 1.sp)
                            (1..6).forEach { line ->
                                val yang = h.yangAt(line)
                                val kind = if (yang) "Ян — сплошная" else "Инь — прерывистая"
                                val place = when(line) { 1 -> "Начало: первые условия и осторожный старт."; 2 -> "Внутренняя позиция: соразмерность и верный отклик."; 3 -> "Порог: напряжение перехода и проверка устойчивости."; 4 -> "Внешний рубеж: взаимодействие с обстоятельствами."; 5 -> "Центр верхней триграммы: ответственность и зрелое решение."; else -> "Завершение: итог, предел и риск чрезмерности." }
                                Text("$line. $kind. $place", color = Paper.copy(alpha=.88f), fontSize = 11.sp, modifier = Modifier.padding(vertical = 3.dp))
                            }
                            Text("Это редакционные подсказки по позиции линии, а не дословные тексты древнего канона или перевод Виногродского.", color = Bronze, fontSize = 10.sp, modifier = Modifier.padding(top = 5.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable private fun HistoryScreen(modifier: Modifier, history: List<CastEntity>, accent: Color, onDelete: (Long)->Unit) {
    Column(modifier.fillMaxSize().padding(16.dp)) { Text("История", color = Paper, fontSize = 25.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 16.dp))
        if (history.isEmpty()) Text("Здесь появятся ваши расклады.", color = Bronze)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) { items(history, key = { it.id }) { h -> Card(colors = CardDefaults.cardColors(containerColor = Panel), modifier = Modifier.fillMaxWidth()) { Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text(SimpleDateFormat("dd.MM.yyyy · HH:mm", Locale.getDefault()).format(Date(h.timestamp)), color = Bronze, fontSize = 11.sp); Text(h.question.ifBlank { "Без вопроса" }, color = Paper, fontWeight = FontWeight.Medium); Text("${h.originalNumber} → ${h.changedNumber} · броски ${h.throwValues}", color = accent, fontSize = 12.sp); Text("Меняются: ${h.changingLines.ifBlank { "нет" }}", color = Bronze, fontSize = 11.sp) }
            IconButton(onClick = { onDelete(h.id) }) { Icon(Icons.Default.DeleteOutline, null, tint = Bronze) }
        } } } }
    }
}

@Composable private fun AboutScreen(modifier: Modifier, bronze: Boolean, onTheme: (Boolean)->Unit, accent: Color) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Text("О КНИГЕ ПЕРЕМЕН", color = accent, fontSize = 11.sp, letterSpacing = 2.sp); Text("易經", color = Paper, fontSize = 36.sp, modifier = Modifier.padding(top = 8.dp));
        Text("И-Цзин — древний китайский текст о переменах, закономерностях и выборе. Расклад — повод для размышления, а не гарантированное предсказание.", color = Paper, modifier = Modifier.padding(top = 10.dp))
        Spacer(Modifier.height(20.dp)); Text("БРОНИСЛАВ ВИНОГРОДСКИЙ", color = accent, fontWeight = FontWeight.Bold); Text("Российский синолог, переводчик и автор работ о традиционной китайской культуре. По данным издательской биографии, окончил Восточный факультет Дальневосточного государственного университета в 1979 году; среди его переводческих работ — «Книга Перемен», «Дао дэ цзин», «Чжуан-цзы» и «Лунь Юй».", color = Paper, modifier = Modifier.padding(top = 8.dp))
        Text("Материалы и легальные источники", color = accent, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 16.dp))
        SourceLink("Официальный сайт Бронислава Виногродского", "https://dao.bronislav.ru/")
        SourceLink("Биография и книги в издательстве «Эксмо»", "https://eksmo.ru/authors/vinogrodskiy-bronislav-bronislavovich-ID2825/")
        SourceLink("Лекции о Книге Перемен и китайской философии", "https://live.bronislav.ru/mudrost")
        SourceLink("Лекторий «Прямая речь»", "https://www.pryamaya.ru/bronislav_vinogrodskiy")
        Text("Ссылки открываются через браузер при наличии сети. Содержимое библиотеки приложения доступно автономно. Толкования в этой версии — авторские краткие учебные заметки, не цитаты и не перевод конкретного издания.", color = Bronze, fontSize = 12.sp, modifier = Modifier.padding(top = 12.dp))
        HorizontalDivider(Modifier.padding(vertical = 18.dp), color = Bronze.copy(alpha=.4f)); Text("ОФОРМЛЕНИЕ", color = accent, fontWeight = FontWeight.Bold); Row(verticalAlignment = Alignment.CenterVertically) { Text("Золотая бронза", color = Paper, modifier = Modifier.weight(1f)); Switch(checked = bronze, onCheckedChange = onTheme) }
        Text("Метод трёх монет: орёл = 3, решка = 2. Старая Инь (6) меняется в Ян, старый Ян (9) — в Инь. Молодые линии (7 и 8) не меняются. Линии строятся снизу вверх.", color = Bronze, fontSize = 12.sp, modifier = Modifier.padding(top = 14.dp))
    }
}


@Composable private fun SourceLink(label: String, url: String) {
    val context = LocalContext.current
    Text("↗  $label", color = Gold, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().clickable {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }.padding(vertical = 7.dp))
}
