package net.syncthing.android.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.syncthing.android.R
import net.syncthing.android.ui.models.UiFolder

data class PresetIgnoreRule(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val patterns: List<String>,
    val defaultEnabled: Boolean = true
)

private val PRESET_RULES = listOf(
    PresetIgnoreRule(
        id = "thumbnails",
        titleRes = R.string.folders_ignores_preset_thumbnails_title,
        subtitleRes = R.string.folders_ignores_preset_thumbnails_desc,
        patterns = listOf("(?d).thumbnails", "(?d)*.thumbnails"),
        defaultEnabled = true
    ),
    PresetIgnoreRule(
        id = "temps",
        titleRes = R.string.folders_ignores_preset_temps_title,
        subtitleRes = R.string.folders_ignores_preset_temps_desc,
        patterns = listOf("(?d)*.tmp", "(?d)*.temp"),
        defaultEnabled = true
    ),
    PresetIgnoreRule(
        id = "backups",
        titleRes = R.string.folders_ignores_preset_backups_title,
        subtitleRes = R.string.folders_ignores_preset_backups_desc,
        patterns = listOf("(?d)*.bak", "(?d)*.backup"),
        defaultEnabled = true
    ),
    PresetIgnoreRule(
        id = "trash",
        titleRes = R.string.folders_ignores_preset_trash_title,
        subtitleRes = R.string.folders_ignores_preset_trash_desc,
        patterns = listOf("(?d).trashed-*", "(?d).trash"),
        defaultEnabled = true
    ),
    PresetIgnoreRule(
        id = "os_meta",
        titleRes = R.string.folders_ignores_preset_os_title,
        subtitleRes = R.string.folders_ignores_preset_os_desc,
        patterns = listOf("(?d).DS_Store", "(?d)Thumbs.db", "(?d)desktop.ini"),
        defaultEnabled = true
    ),
    PresetIgnoreRule(
        id = "git",
        titleRes = R.string.folders_ignores_preset_git_title,
        subtitleRes = R.string.folders_ignores_preset_git_desc,
        patterns = listOf("(?d).git"),
        defaultEnabled = false
    ),
    PresetIgnoreRule(
        id = "node_modules",
        titleRes = R.string.folders_ignores_preset_node_title,
        subtitleRes = R.string.folders_ignores_preset_node_desc,
        patterns = listOf("(?d)node_modules"),
        defaultEnabled = false
    )
)

private val COMMON_EXTENSIONS = listOf("mp4", "mkv", "zip", "rar", "apk", "iso", "log", "exe", "tmp")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FolderIgnoresDialog(
    folder: UiFolder,
    onDismissRequest: () -> Unit,
    onGetIgnores: suspend (String) -> List<String>,
    onSaveIgnores: suspend (String, List<String>) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }

    val activePresetIds = remember { mutableStateListOf<String>() }
    val excludedExtensions = remember { mutableStateListOf<String>() }
    val customPatterns = remember { mutableStateListOf<String>() }

    var newExtInput by remember { mutableStateOf("") }
    var newCustomPatternInput by remember { mutableStateOf("") }

    LaunchedEffect(folder.id) {
        isLoading = true
        val existingLines = onGetIgnores(folder.id)
        if (existingLines.isEmpty()) {
            // Reglas por defecto preactivadas
            PRESET_RULES.filter { it.defaultEnabled }.forEach {
                activePresetIds.add(it.id)
            }
        } else {
            val unhandled = existingLines.map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("//") }.toMutableList()

            // Detectar cuáles presets están incluidos
            PRESET_RULES.forEach { preset ->
                val allPatternsPresent = preset.patterns.all { p -> unhandled.contains(p) }
                if (allPatternsPresent) {
                    activePresetIds.add(preset.id)
                    unhandled.removeAll(preset.patterns)
                }
            }

            // Detectar extensiones tipo *.ext o (?d)*.ext
            val extRegex = Regex("""^(?:\(\?d\))?\*\.([a-zA-Z0-9_-]+)$""")
            val matchedExts = mutableListOf<String>()
            unhandled.forEach { line ->
                val match = extRegex.matchEntire(line)
                if (match != null) {
                    val ext = match.groupValues[1].lowercase()
                    if (!excludedExtensions.contains(ext)) {
                        excludedExtensions.add(ext)
                    }
                    matchedExts.add(line)
                }
            }
            unhandled.removeAll(matchedExts)

            // El resto son patrones personalizados
            customPatterns.addAll(unhandled)
        }
        isLoading = false
    }

    AlertDialog(
        onDismissRequest = {
            if (!isSaving) onDismissRequest()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        icon = {
            Icon(
                imageVector = Icons.Default.FilterList,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.folders_ignores_title),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = folder.name.ifEmpty { folder.id },
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            }
        },
        text = {
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 440.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // SECCIÓN 1: Reglas básicas predefinidas
                    Text(
                        text = stringResource(R.string.folders_ignores_section_presets),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                            PRESET_RULES.forEachIndexed { index, preset ->
                                val isChecked = activePresetIds.contains(preset.id)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = { checked ->
                                            if (checked) {
                                                if (!activePresetIds.contains(preset.id)) activePresetIds.add(preset.id)
                                            } else {
                                                activePresetIds.remove(preset.id)
                                            }
                                        }
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(preset.titleRes),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = stringResource(preset.subtitleRes),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (index < PRESET_RULES.size - 1) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 8.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                                    )
                                }
                            }
                        }
                    }

                    // SECCIÓN 2: Excluir por extensión
                    Text(
                        text = stringResource(R.string.folders_ignores_section_extensions),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    // Atajos de extensiones comunes
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        COMMON_EXTENSIONS.forEach { ext ->
                            val isAdded = excludedExtensions.contains(ext)
                            FilterChip(
                                selected = isAdded,
                                onClick = {
                                    if (isAdded) {
                                        excludedExtensions.remove(ext)
                                    } else {
                                        excludedExtensions.add(ext)
                                    }
                                },
                                label = { Text(".$ext", fontSize = 12.sp) }
                            )
                        }
                    }

                    // Input para agregar nueva extensión
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newExtInput,
                            onValueChange = { newExtInput = it },
                            placeholder = { Text(stringResource(R.string.folders_ignores_extension_hint), fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val clean = newExtInput.trim().removePrefix("*.").removePrefix(".").lowercase()
                                if (clean.isNotEmpty() && !excludedExtensions.contains(clean)) {
                                    excludedExtensions.add(clean)
                                    newExtInput = ""
                                }
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = stringResource(R.string.folders_ignores_add_extension))
                        }
                    }

                    // Chips de extensiones excluidas
                    if (excludedExtensions.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            excludedExtensions.forEach { ext ->
                                InputChip(
                                    selected = true,
                                    onClick = { excludedExtensions.remove(ext) },
                                    label = { Text("*.$ext", fontSize = 12.sp) },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = stringResource(R.string.action_delete),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }

                    // SECCIÓN 3: Patrones personalizados adicionales
                    Text(
                        text = stringResource(R.string.folders_ignores_section_custom),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newCustomPatternInput,
                            onValueChange = { newCustomPatternInput = it },
                            placeholder = { Text(stringResource(R.string.folders_ignores_pattern_hint), fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val pattern = newCustomPatternInput.trim()
                                if (pattern.isNotEmpty() && !customPatterns.contains(pattern)) {
                                    customPatterns.add(pattern)
                                    newCustomPatternInput = ""
                                }
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = stringResource(R.string.folders_ignores_add_pattern))
                        }
                    }

                    if (customPatterns.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            customPatterns.forEach { pattern ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = pattern,
                                        fontSize = 12.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    IconButton(
                                        onClick = { customPatterns.remove(pattern) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = stringResource(R.string.action_delete),
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isSaving) return@Button
                    isSaving = true

                    // Construir lista final de reglas .stignore
                    val finalRules = mutableListOf<String>()

                    // 1. Reglas preestablecidas
                    PRESET_RULES.filter { activePresetIds.contains(it.id) }.forEach { preset ->
                        finalRules.addAll(preset.patterns)
                    }

                    // 2. Extensiones excluidas (?d)*.ext para permitir borrado seguro
                    excludedExtensions.forEach { ext ->
                        finalRules.add("(?d)*.$ext")
                    }

                    // 3. Patrones personalizados
                    customPatterns.forEach { p ->
                        if (!finalRules.contains(p)) {
                            finalRules.add(p)
                        }
                    }

                    coroutineScope.launch {
                        try {
                            onSaveIgnores(folder.id, finalRules)
                        } finally {
                            isSaving = false
                            onDismissRequest()
                        }
                    }
                },
                enabled = !isLoading && !isSaving,
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(stringResource(R.string.folders_ignores_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismissRequest,
                enabled = !isSaving
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
