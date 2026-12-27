package com.tayyab.priora

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val stacks = listOf(listOf("mint_green", "sky_blue", "red"), listOf("yellow", "red"), listOf("violet", "yellow", "orange"), listOf("red"), listOf("mint_green", "sky_blue"))

/** The app in small, in the colours of [t]. */
@Composable fun Mini(t: Theme, h: Dp, m: Modifier = Modifier) { val p = palOf(t); val on = Store.db.theme == t.name
    Column(m.semantics(true) { contentDescription = "${t.name} theme"; selected = on }.clip(RoundedCornerShape(20.dp)).border(if (on) 3.dp else 1.dp, if (on) pal.ac else pal.line, RoundedCornerShape(20.dp)).background(p.bg).clickable(role = Role.RadioButton) { Store.edit { it.copy(theme = t.name) } }) {
        Column(Modifier.fillMaxWidth().height(h * .52f).background(p.head).padding(12.dp)) {
            Txt(t.name, 16.sp, FontWeight.SemiBold, p.onHead, max = 1); Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp), Alignment.Bottom) { stacks.forEach { s -> Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) { s.forEach { Box(Modifier.fillMaxWidth().height(8.dp).background(colorOf(it), RoundedCornerShape(3.dp))) } } } } }
        Box(Modifier.fillMaxWidth().height(h * .48f).padding(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) { listOf(Prio[0] to .62f, Prio[2] to .8f, Prio[3] to .5f).forEach { (c, w) -> Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(11.dp).border(2.dp, c, CircleShape)); Box(Modifier.padding(start = 8.dp).fillMaxWidth(w).height(6.dp).background(p.ink.copy(alpha = .7f), RoundedCornerShape(3.dp))) } } }
            Box(Modifier.align(Alignment.BottomEnd).size(26.dp).background(p.ac, RoundedCornerShape(9.dp)), Alignment.Center) { Ico(if (on) "check" else "plus", 15.dp, p.onAc) } }
    } }

@Composable fun ThemesView(nav: Nav, pad: PaddingValues) = Column(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding())) {
    Top("Themes", nav)
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Row(Modifier.padding(vertical = 8.dp).fillMaxWidth().background(pal.soft, RoundedCornerShape(12.dp)).padding(3.dp)) { for (m in listOf("Auto", "Light", "Dark")) { val on = Store.db.mode == m
            Box(Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(10.dp)).background(if (on) pal.ac else Color.Transparent).clickable { Store.edit { it.copy(mode = m) } }, Alignment.Center) { Txt(m, 14.sp, FontWeight.Medium, if (on) pal.onAc else pal.ink) } } }
        Txt("Auto follows your phone. Midnight is always dark.", 14.sp, c = pal.mut, m = Modifier.padding(bottom = 14.dp))
        Themes.chunked(2).forEach { r -> Row(Modifier.padding(bottom = 12.dp), Arrangement.spacedBy(12.dp)) { r.forEach { Mini(it, 176.dp, Modifier.weight(1f)) } } }
        Spacer(Modifier.height(pad.calculateBottomPadding()))
    }
}
