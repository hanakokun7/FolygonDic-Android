package com.hanakokun7.folygonic

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.PlayArrow

private val pieColors = listOf(Color(0xFFFFE958), Color(0xFF6EFF74), Color(0xFF3AE8FF),
    Color(0xFFFFA61E), Color(0xFFA773FF), Color(0xFFFF5548)
)
private val TopControlHeight = 56.dp
private val TopControlWidth = 56.dp

private enum class TopIcon { Search, Add, Pie, Settings, Progress }

@Composable
private fun AppIcon(icon: TopIcon, modifier: Modifier = Modifier, tint: Color = Color.Unspecified) {
    Canvas(modifier) {
        val size = size.minDimension
        val color = if (tint == Color.Unspecified) Color.Black else tint
        val stroke = size * 0.09f
        when (icon) {
            TopIcon.Search -> {
                val radius = size * 0.23f
                drawCircle(color, radius, center = center - androidx.compose.ui.geometry.Offset(size * 0.08f, size * 0.08f), style = Stroke(stroke))
                rotate(45f) {
                    drawLine(color, androidx.compose.ui.geometry.Offset(center.x + size * 0.06f, center.y + size * 0.10f),
                        androidx.compose.ui.geometry.Offset(center.x + size * 0.38f, center.y + size * 0.10f), stroke)
                }
            }
            TopIcon.Add -> {
                drawLine(color, androidx.compose.ui.geometry.Offset(center.x - size * 0.28f, center.y),
                    androidx.compose.ui.geometry.Offset(center.x + size * 0.28f, center.y), stroke)
                drawLine(color, androidx.compose.ui.geometry.Offset(center.x, center.y - size * 0.28f),
                    androidx.compose.ui.geometry.Offset(center.x, center.y + size * 0.28f), stroke)
            }
            TopIcon.Pie -> {
                drawCircle(Color.LightGray, size * 0.42f, style = Stroke(stroke))
                drawArc(color, -90f, 115f, true, topLeft = Offset(size * 0.08f, size * 0.08f),
                    size = Size(size * 0.84f, size * 0.84f))
            }
            TopIcon.Progress -> {
                drawCircle(Color.LightGray, size * 0.42f, style = Stroke(stroke))
                drawArc(color, -90f, 230f, true, topLeft = Offset(size * 0.08f, size * 0.08f),
                    size = Size(size * 0.84f, size * 0.84f))
            }
            TopIcon.Settings -> {
                drawCircle(Color.LightGray, size * 0.20f)
                drawCircle(color, size * 0.12f)
                for (i in 0 until 8) {
                    rotate(i * 45f) {
                        drawRoundRect(color, topLeft = Offset(center.x - stroke * 0.55f, size * 0.04f),
                            size = Size(stroke * 1.1f, size * 0.18f))
                    }
                }
            }
        }
    }
}

@Composable
fun App(db: DictionaryDb, onSpeak: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    var words by remember { mutableStateOf(db.search("")) }
    var selected by remember { mutableStateOf<Word?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var showPie by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showStudy by remember { mutableStateOf(false) }
    var showProgress by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var editWord by remember { mutableStateOf<Word?>(null) }

    LaunchedEffect(Unit) {
        if (db.setting() == null) showSettings = true
    }

    fun refresh() {
        words = db.search(query)
        if (selected != null) selected = words.find { it.kotoba == selected?.kotoba }
    }

    val config = LocalConfiguration.current
    val split = config.screenWidthDp >= 700 && config.screenWidthDp > config.screenHeightDp

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        if (split) {
            Row(Modifier.fillMaxSize()) {
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    TopBar(
                        query = query,
                        onQuery = { query = it },
                        onSearch = { refresh() },
                        onAdd = { editWord = null; showAdd = true },
                        onPie = { showPie = true }
                    )
                    WordList(words, onSelect = { selected = it }, Modifier.weight(1f))
                }
                VerticalDivider(Modifier.width(1.dp).fillMaxHeight())
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    val item = selected
                    if (item != null)                     DetailView(db, item, onSpeak, onModify = { editWord = item; showAdd = true },
                        onDelete = { showDelete = true }, onClose = { selected = null })
                    else Box(Modifier.fillMaxSize())
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                TopBar(
                    query = query,
                    onQuery = { query = it },
                    onSearch = { refresh() },
                    onAdd = { editWord = null; showAdd = true },
                    onPie = { showPie = true }
                )
                WordList(words, onSelect = { selected = it }, Modifier.weight(1f))
            }
            selected?.let { item ->
                DetailDialog(db, item, onSpeak,
                    onDelete = { showDelete = true },
                    onModify = { editWord = item; selected = null; showAdd = true },
                    onDismiss = { selected = null })
            }
        }
    }

    if (showAdd) AddDialog(db, existing = editWord, onDismiss = { showAdd = false; editWord = null }) { editWord = null; refresh() }
    if (showPie) PieDialog(
        db = db,
        onDismiss = { showPie = false },
        onStudy = { showPie = false; showStudy = true },
        onProgress = { showPie = false; showProgress = true },
        onSettings = { showPie = false; showSettings = true }
    )
    if (showProgress) StudyProgressDialog(db, onDismiss = { showProgress = false })
    if (showSettings) SettingsDialog(db, onDismiss = { showSettings = false })
    if (showStudy) StudyDialog(db, onSpeak, onDismiss = { showStudy = false; refresh() })
    if (showDelete) {
        val item = selected
        AlertDialog(
            onDismissRequest = { showDelete = false },
            text = { Text(stringResource(R.string.delete_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    item?.let { db.delete(it.kotoba) }
                    selected = null
                    showDelete = false
                    refresh()
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text(stringResource(R.string.no)) } }
        )
    }
}

@Composable
private fun TopBar(
    query: String,
    onQuery: (String) -> Unit,
    onSearch: () -> Unit,
    onAdd: () -> Unit,
    onPie: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = 8.dp, top = 36.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Button(
            onClick = { onSearch() },
            modifier = Modifier.height(TopControlHeight).width(TopControlWidth),
            shape = RectangleShape,
            contentPadding = PaddingValues(0.dp)
        ) { AppIcon(TopIcon.Search, Modifier.fillMaxSize(0.72f)) }
        OutlinedTextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier.weight(1f).height(TopControlHeight),
            singleLine = true,
            label = null,
            placeholder = { Text(stringResource(R.string.search)) },
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { onSearch() })
        )
        Button(
            onClick = { onAdd() },
            modifier = Modifier.height(TopControlHeight).width(TopControlWidth),
            shape = RectangleShape,
            contentPadding = PaddingValues(0.dp)
        ) { AppIcon(TopIcon.Add, Modifier.fillMaxSize(0.72f), tint = Color.Unspecified) }
        Button(
            onClick = { onPie() },
            modifier = Modifier.height(TopControlHeight).width(TopControlWidth),
            shape = RectangleShape,
            contentPadding = PaddingValues(0.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.List,
                contentDescription = stringResource(R.string.study_progress),
                modifier = Modifier.size(40.dp)
            )
        }
    }
}

@Composable
private fun WordList(words: List<Word>, onSelect: (Word) -> Unit, modifier: Modifier) {
    LazyColumn(modifier.background(Color(0xFFF3F7FF))) {
        items(words, key = { it.kotoba }) { word ->
            Row(
                Modifier.fillMaxWidth().clickable { onSelect(word) }.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (word.kanji == word.kotoba) word.kotoba else "${word.kanji} ${word.kotoba}",
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            HorizontalDivider()
        }
    }
}

@Composable
private fun DetailView(
    db: DictionaryDb,
    item: Word,
    onSpeak: (String) -> Unit,
    onModify: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit
) {
    val part = partLabel(db, item.hinsi)
    Column(Modifier.fillMaxSize()) {
        Text("${if (item.kanji == item.kotoba) item.kotoba else "${item.kanji} ${item.kotoba}"}\n$part\n${item.imi}\n${item.bikou}",
            Modifier.weight(1f).fillMaxWidth().padding(24.dp), style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.Center) {
            TextButton(onClick = { onSpeak(item.kotoba) }) { Text("▶", style = MaterialTheme.typography.headlineSmall) }
            TextButton(onClick = onModify) { Text("✎", style = MaterialTheme.typography.headlineSmall) }
            TextButton(onClick = onDelete) { Text("⌫", style = MaterialTheme.typography.headlineSmall) }
        }
    }
}

@Composable
private fun DetailDialog(db: DictionaryDb, item: Word, onSpeak: (String) -> Unit, onDelete: () -> Unit, onModify: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss,
        text = {
            Text("${if (item.kanji == item.kotoba) item.kotoba else "${item.kanji} ${item.kotoba}"}\n${partLabel(db, item.hinsi)}\n${item.imi}\n${item.bikou}")
        },
        confirmButton = {
            Row {
                TextButton(onClick = { onSpeak(item.kotoba) }) { Text("▶") }
                TextButton(onClick = onModify) { Text("✎") }
                TextButton(onClick = onDelete) { Text("⌫") }
            }
        })
}

@Composable
private fun partLabel(db: DictionaryDb, hinsi: Int): String = when (hinsi) {
    0 -> "[${stringResource(if (db.koutyakugo()) R.string.particle else R.string.preposition)}]"
    1 -> "[${stringResource(R.string.noun)}]"
    2 -> "[${stringResource(R.string.verb)}]"
    3 -> "[${stringResource(R.string.adjective)}]"
    4 -> "[${stringResource(R.string.adverb)}]"
    else -> "[${stringResource(R.string.others)}]"
}

@Composable
private fun AddDialog(db: DictionaryDb, existing: Word?, onDismiss: () -> Unit, onSaved: () -> Unit) {
    var kotoba by remember { mutableStateOf(existing?.kotoba.orEmpty()) }
    var kanji by remember { mutableStateOf(existing?.kanji.orEmpty()) }
    var meaning by remember { mutableStateOf(existing?.imi.orEmpty()) }
    var notes by remember { mutableStateOf(existing?.bikou.orEmpty()) }
    var hinsi by remember { mutableIntStateOf(existing?.hinsi ?: 0) }
    var menuExpanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val enterWord = stringResource(R.string.enter_word)
    val duplicateWord = stringResource(R.string.duplicate_word)
    val parts = listOf(
        stringResource(if (db.koutyakugo()) R.string.particle else R.string.preposition),
        stringResource(R.string.noun),
        stringResource(R.string.verb),
        stringResource(R.string.adjective),
        stringResource(R.string.adverb),
        stringResource(R.string.others)
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (existing == null) R.string.add_word else R.string.modify_word)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(kotoba, { kotoba = it }, enabled = existing == null,
                    label = { Text(stringResource(R.string.enter_word)) }, singleLine = true)
                if (existing == null) {
                    Box {
                        OutlinedButton(onClick = { menuExpanded = true }) {
                            Text(parts.getOrElse(hinsi) { stringResource(R.string.others) })
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            parts.forEachIndexed { index, label ->
                                DropdownMenuItem(text = { Text(label) }, onClick = { hinsi = index; menuExpanded = false })
                            }
                        }
                    }
                    if (db.kanji_f())
                        OutlinedTextField(kanji, { kanji = it }, label = { Text(stringResource(R.string.kanji)) }, singleLine = true)
                }
                OutlinedTextField(meaning, { meaning = it }, label = { Text(stringResource(R.string.meaning)) },
                    modifier = Modifier.heightIn(min = 72.dp))
                OutlinedTextField(notes, { notes = it }, label = { Text(stringResource(R.string.notes)) },
                    modifier = Modifier.heightIn(min = 72.dp))
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (kotoba.isBlank()) { error = enterWord; return@TextButton }
                val finalKanji = kanji.ifBlank { kotoba }
                val saved = if (existing == null) db.add(Word(kotoba, meaning, notes, finalKanji, hinsi))
                else { db.modify(Word(kotoba, meaning, notes, finalKanji, existing.hinsi)); true }
                if (saved) { onSaved(); onDismiss() } else error = duplicateWord
            }) { Text(stringResource(if (existing == null) R.string.add else R.string.modify)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } }
    )
}

@Composable
private fun PieDialog(db: DictionaryDb, onDismiss: () -> Unit, onStudy: () -> Unit, onProgress: () -> Unit, onSettings: () -> Unit) {
    val counts = remember { db.counts() }
    val values = counts.drop(1)
    val total = values.sum()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.total_count, counts[0]), fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.widthIn(min = 168.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onStudy,
                        modifier = Modifier.height(34.dp).widthIn(min = 50.dp),
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(horizontal = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(stringResource(R.string.study), style = MaterialTheme.typography.labelSmall)
                    }
                    IconButton(
                        onClick = onProgress,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.List,
                            contentDescription = stringResource(R.string.study_progress),
                            modifier = Modifier.size(40.dp)
                        )
                    }
                    IconButton(
                        onClick = onSettings,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.language),
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
            }
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PieChart(values, 220.dp)
                Spacer(Modifier.height(12.dp))
                val labels = listOf(
                    stringResource(if (db.koutyakugo()) R.string.particle else R.string.preposition),
                    stringResource(R.string.noun),
                    stringResource(R.string.verb),
                    stringResource(R.string.adjective),
                    stringResource(R.string.adverb),
                    stringResource(R.string.others)
                )
                labels.forEachIndexed { i, label ->
                    val percent = if (total == 0) 0 else values[i] * 100 / total
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Canvas(Modifier.size(12.dp)) { drawCircle(pieColors[i]) }
                        Spacer(Modifier.width(8.dp))
                        Text("$label ${values[i]} ($percent%)")
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } }
    )
}

@Composable
private fun PieChart(values: List<Int>, size: androidx.compose.ui.unit.Dp) {
    val total = values.sum().toFloat()
    Canvas(Modifier.size(size)) {
        var start = -90f
        val radius = size.toPx() / 2
        values.forEachIndexed { i, value ->
            val sweep = if (total == 0f) 0f else value / total * 360f
            drawArc(pieColors[i], start, sweep, true,
                topLeft = Offset(0f, 0f), size = Size(radius * 2, radius * 2))
            start += sweep
        }
        if (total == 0f) drawCircle(Color.LightGray, radius, style = Stroke(2.dp.toPx()))
    }
}

@Composable
private fun StudyProgressDialog(db: DictionaryDb, onDismiss: () -> Unit) {
    val values = remember { db.studyCounts() }
    val total = values.sum()
    val labels = listOf(
        stringResource(R.string.not_remember),
        stringResource(R.string.remember),
        stringResource(R.string.remember_perfectly)
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.study_progress)) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PieChart(values, 220.dp)
                Spacer(Modifier.height(12.dp))
                labels.forEachIndexed { i, label ->
                    val percent = if (total == 0) 0 else values[i] * 100 / total
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Canvas(Modifier.size(12.dp)) { drawCircle(pieColors[i]) }
                        Spacer(Modifier.width(8.dp))
                        Text("$label ${values[i]} ($percent%)")
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } }
    )
}

@Composable
private fun SettingsDialog(db: DictionaryDb, onDismiss: () -> Unit) {
    val current = db.setting()
    var languageCode by remember { mutableStateOf(current?.first ?: "en-US") }
    var sessionCount by remember { mutableIntStateOf(current?.second ?: 20) }
    var expanded by remember { mutableStateOf(false) }
    val languages = listOf(
        stringResource(R.string.japanese) to "ja-JP",
        stringResource(R.string.korean) to "ko-KR",
        stringResource(R.string.english) to "en-US",
        stringResource(R.string.russian) to "ru-RU",
        stringResource(R.string.chinese) to "zh-CN",
        stringResource(R.string.spanish) to "es-ES"
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.language)) },
        text = {
            Column {
                Box {
                    OutlinedButton(onClick = { expanded = true }) {
                        Text(languages.firstOrNull { it.second == languageCode }?.first ?: stringResource(R.string.english))
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        languages.forEach { (name, code) ->
                            DropdownMenuItem(text = { Text(name) }, onClick = { languageCode = code; expanded = false })
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.words_per_session))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { if (sessionCount > 10) sessionCount -= 5 }) { Text("−") }
                    Text(sessionCount.toString(), Modifier.width(60.dp), fontWeight = FontWeight.Bold)
                    TextButton(onClick = { if (sessionCount < 100) sessionCount += 5 }) { Text("＋") }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { db.setup(languageCode, sessionCount); onDismiss() }) { Text(stringResource(R.string.apply)) }
        }
    )
}

@Composable
private fun StudyDialog(db: DictionaryDb, onSpeak: (String) -> Unit, onDismiss: () -> Unit) {
    val words = remember { db.studyWords() }
    var index by remember { mutableIntStateOf(0) }
    var showMeaning by remember { mutableStateOf(false) }
    val item = words.getOrNull(index)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.study)) },
        text = {
            if (item == null) Text(stringResource(R.string.no_items))
            else Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(if (item.kotoba == item.kanji) item.kotoba else "${item.kanji} ${item.kotoba}",
                    style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(16.dp))
                Text(if (showMeaning) "${item.imi}\n${item.bikou}" else stringResource(R.string.view_meaning),
                    color = if (showMeaning) Color.Unspecified else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { showMeaning = true })
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    TextButton(onClick = {
                        db.updateCount(item.copy(count = 0))
                        showMeaning = false
                        if (index < words.lastIndex) index++ else onDismiss()
                    }) { Text("×", color = Color.Red, style = MaterialTheme.typography.headlineMedium) }
                    TextButton(onClick = { onSpeak(item.kotoba) }) { Text("▶", style = MaterialTheme.typography.headlineMedium) }
                    TextButton(onClick = {
                        db.updateCount(item.copy(count = item.count + 1))
                        showMeaning = false
                        if (index < words.lastIndex) index++ else onDismiss()
                    }) { Text("✓", color = Color(0xFF4CAF50), style = MaterialTheme.typography.headlineMedium) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } }
    )
}
