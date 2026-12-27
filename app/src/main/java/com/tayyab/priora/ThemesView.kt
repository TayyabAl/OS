package com.tayyab.priora

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The app in small, on the wallpaper of [t]. */
@Composable fun Mini(t: Theme, h: Dp, m: Modifier = Modifier) { val p = palOf(t); val on = Store.db.theme == t.name
    Column(m.semantics(true) { contentDescription = "${t.name} theme"; selected = on }.height(h).clip(RoundedCornerShape(20.dp)).border(if (on) 3.dp else 1.dp, if (on) Gold else pal.line, RoundedCornerShape(20.dp)).wall(t, p.dark).clickable(role = Role.RadioButton) { Store.edit { it.copy(theme = t.name) } }.padding(10.dp)) {
        Txt(t.name, 15.sp, FontWeight.SemiBold, p.onWall, Modifier.padding(start = 3.dp, bottom = 8.dp), max = 1)
        listOf(Prio[0] to .7f, p.ac to .5f).forEach { (c, w) -> Row(Modifier.padding(bottom = 5.dp).fillMaxWidth().background(p.card, RoundedCornerShape(7.dp)).padding(7.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(10.dp).border(2.dp, c, CircleShape)); Box(Modifier.padding(start = 7.dp).fillMaxWidth(w).height(5.dp).background(p.ink.copy(alpha = .55f), RoundedCornerShape(3.dp))) } }
        Spacer(Modifier.weight(1f)); if (on) Box(Modifier.align(Alignment.End).size(28.dp).background(Gold, CircleShape), Alignment.Center) { Ico("check", 17.dp, Color(0xFF141416)) }
    } }

@Composable fun ThemesView(nav: Nav, pad: PaddingValues) { val c = LocalContext.current; val sc = rememberCoroutineScope()
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u -> if (u != null) sc.launch { if (!withContext(Dispatchers.IO) { usePhoto(c, u) }) Store.toast = Store.Toast("This picture could not be used") } }
    Column(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding())) { Top("Themes and wallpapers", nav)
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
        Row(Modifier.padding(vertical = 6.dp).fillMaxWidth().background(pal.soft, RoundedCornerShape(12.dp)).padding(3.dp)) { for (m in listOf("Auto", "Light", "Dark")) { val on = Store.db.mode == m
            Box(Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(10.dp)).background(if (on) pal.ac else Color.Transparent).clickable { Store.edit { it.copy(mode = m) } }, Alignment.Center) { Txt(m, 14.sp, FontWeight.Medium, if (on) pal.onAc else pal.ink) } } }
        Row(Modifier.padding(vertical = 8.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(pal.soft).clickable { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }.padding(14.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Box(Modifier.size(42.dp).background(pal.ac, RoundedCornerShape(12.dp)), Alignment.Center) { Ico("image", 22.dp, pal.onAc) }; Column(Modifier.weight(1f)) { Txt("Use your own photo", 16.sp, FontWeight.SemiBold); Txt("Colours are matched to it", 14.sp, c = pal.mut) }; if (Store.db.theme == "Photo") Ico("check", 20.dp, pal.ac) }
        Themes.chunked(3).forEach { r -> Row(Modifier.padding(bottom = 10.dp), Arrangement.spacedBy(10.dp)) { r.forEach { Mini(it, 206.dp, Modifier.weight(1f)) }; repeat(3 - r.size) { Spacer(Modifier.weight(1f)) } } }
        Spacer(Modifier.height(pad.calculateBottomPadding()))
    } } }
