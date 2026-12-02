package com.enhancedprint.print

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Material 3 bottom sheet with every option from [PrintOptions]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrintOptionsSheet(
    initial: PrintOptions = PrintOptions(),
    onConfirm: (PrintOptions) -> Unit,
    onDismiss: () -> Unit
) {
    var booklet by remember { mutableStateOf(initial.booklet) }
    var signature by remember { mutableStateOf(initial.signatureSize) }
    var nUp by remember { mutableStateOf(initial.pagesPerSheet) }
    var scale by remember { mutableStateOf(initial.scale) }
    var margin by remember { mutableStateOf(initial.marginPt.toFloat()) }
    var color by remember { mutableStateOf(initial.colorMode) }
    var filter by remember { mutableStateOf(initial.pageFilter) }
    var paper by remember { mutableStateOf(initial.paper) }
    var pass by remember { mutableStateOf(initial.duplexPass) }
    var reverseBacks by remember { mutableStateOf(initial.reverseBacks) }
    var rotateBacks by remember { mutableStateOf(initial.rotateBacks180) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Print options", style = MaterialTheme.typography.titleLarge)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Booklet (saddle-stitch)")
                    Text("Print double-sided, fold in the middle", style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = booklet, onCheckedChange = { booklet = it })
            }

            if (booklet) {
                Label("Pages per signature")
                Chips(listOf(0, 8, 12, 16, 20), signature, { if (it == 0) "All" else "$it" }) { signature = it }
            } else {
                Label("Pages per sheet")
                Chips(listOf(1, 2, 4), nUp, { "$it" }) { nUp = it }
            }

            Label("Two-sided printing")
            Chips(DuplexPass.values().toList(), pass, {
                when (it) {
                    DuplexPass.AUTO -> "Automatic"
                    DuplexPass.MANUAL_FRONTS -> "Manual: fronts"
                    DuplexPass.MANUAL_BACKS -> "Manual: backs"
                }
            }) { pass = it }
            if (pass == DuplexPass.MANUAL_BACKS) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Reverse back order", Modifier.weight(1f))
                    Switch(checked = reverseBacks, onCheckedChange = { reverseBacks = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Rotate backs 180", Modifier.weight(1f))
                    Switch(checked = rotateBacks, onCheckedChange = { rotateBacks = it })
                }
            }

            Label("Pages")
            Chips(PageFilter.values().toList(), filter, {
                when (it) { PageFilter.ALL -> "All"; PageFilter.ODD_ONLY -> "Odd"; PageFilter.EVEN_ONLY -> "Even" }
            }) { filter = it }

            Label("Colour")
            Chips(ColorMode.values().toList(), color, {
                when (it) { ColorMode.DEFAULT -> "Default"; ColorMode.COLOR -> "Colour"; ColorMode.MONO -> "Mono" }
            }) { color = it }

            Label("Paper")
            Chips(PaperSize.values().toList(), paper, { it.name }) { paper = it }

            Label("Scale ${(scale * 100).roundToInt()}%")
            Slider(value = scale, onValueChange = { scale = it }, valueRange = 0.5f..1f)

            Label("Margin ${margin.roundToInt()} pt")
            Slider(value = margin, onValueChange = { margin = it }, valueRange = 0f..72f)

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Button(onClick = {
                    onConfirm(
                        PrintOptions(
                            booklet = booklet, signatureSize = signature, pagesPerSheet = nUp,
                            scale = scale, marginPt = margin.roundToInt(), duplex = true,
                            colorMode = color, pageFilter = filter, paper = paper,
                            duplexPass = pass, reverseBacks = reverseBacks, rotateBacks180 = rotateBacks
                        )
                    )
                }) { Text("Print") }
            }
        }
    }
}

@Composable
private fun Label(text: String) = Text(text, style = MaterialTheme.typography.labelLarge)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> Chips(items: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { FilterChip(selected = it == selected, onClick = { onSelect(it) }, label = { Text(label(it)) }) }
    }
}
