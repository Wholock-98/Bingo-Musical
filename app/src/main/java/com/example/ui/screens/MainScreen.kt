package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.database.BingoCardEntity
import com.example.data.database.SongEntity
import com.example.ui.BingoViewModel
import com.example.ui.theme.*
import com.example.ui.utils.PrintHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: BingoViewModel) {
    val songs by viewModel.allSongs.collectAsStateWithLifecycle()
    val cards by viewModel.allCards.collectAsStateWithLifecycle()
    val errorState by viewModel.errorState.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()

    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(1) } // Default to builder tab

    // Dialog states
    var showAddSongDialog by remember { mutableStateOf(false) }
    var showImportCsvDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = CyanNeon,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "BINGO MUSICAL",
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.5.sp,
                            color = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = IndigoDeep
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = SurfaceDark,
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.List, contentDescription = "Canciones") },
                    label = { Text("Canciones", fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = IndigoDeep,
                        selectedTextColor = CyanNeon,
                        unselectedIconColor = TextMuted,
                        unselectedTextColor = TextMuted,
                        indicatorColor = CyanNeon
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Build, contentDescription = "Generar") },
                    label = { Text("Generar", fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = IndigoDeep,
                        selectedTextColor = CyanNeon,
                        unselectedIconColor = TextMuted,
                        unselectedTextColor = TextMuted,
                        indicatorColor = CyanNeon
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.ViewModule, contentDescription = "Cartones") },
                    label = { Text("Cartones", fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = IndigoDeep,
                        selectedTextColor = CyanNeon,
                        unselectedIconColor = TextMuted,
                        unselectedTextColor = TextMuted,
                        indicatorColor = CyanNeon
                    )
                )
            }
        },
        containerColor = IndigoDeep
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> SongsScreen(
                    songs = songs,
                    viewModel = viewModel,
                    onAddSongClick = { showAddSongDialog = true },
                    onImportCsvClick = { showImportCsvDialog = true }
                )
                1 -> GeneratorScreen(
                    songs = songs,
                    cards = cards,
                    errorState = errorState,
                    isGenerating = isGenerating,
                    viewModel = viewModel,
                    onNavigateToCards = { selectedTab = 2 }
                )
                2 -> CardsScreen(
                    cards = cards,
                    viewModel = viewModel
                )
            }
        }
    }

    // Add Song Dialog
    if (showAddSongDialog) {
        AddSongDialog(
            onDismiss = { showAddSongDialog = false },
            onConfirm = { title, artist ->
                viewModel.addSong(title, artist)
                showAddSongDialog = false
                Toast.makeText(context, "Canción añadida", Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Import CSV Dialog
    if (showImportCsvDialog) {
        ImportCsvDialog(
            onDismiss = { showImportCsvDialog = false },
            onImport = { text, overwrite ->
                viewModel.importCsv(text, overwrite)
                showImportCsvDialog = false
                Toast.makeText(context, "Lista importada", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

// ================= SONGS SCREEN =================
@Composable
fun SongsScreen(
    songs: List<SongEntity>,
    viewModel: BingoViewModel,
    onAddSongClick: () -> Unit,
    onImportCsvClick: () -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    
    val filteredSongs = remember(songs, searchQuery) {
        if (searchQuery.isBlank()) songs else {
            songs.filter {
                it.title.contains(searchQuery, ignoreCase = true) ||
                        it.artist.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    val selectedCount = remember(songs) { songs.count { it.isSelected } }

    // CSV File picker launcher
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            try {
                val contentResolver = context.contentResolver
                val text = contentResolver.openInputStream(uri)?.use { inputStream ->
                    inputStream.bufferedReader().use { it.readText() }
                }
                if (text != null) {
                    viewModel.importCsv(text, overwrite = true)
                    Toast.makeText(context, "Archivo CSV cargado correctamente", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Error al leer archivo: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Stats and top buttons
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            border = BorderStroke(1.dp, BorderColor)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Banco de Canciones",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color.White
                        )
                        Text(
                            text = "$selectedCount seleccionadas de ${songs.size} totales",
                            color = TextMuted,
                            fontSize = 13.sp
                        )
                    }
                    
                    Row {
                        IconButton(
                            onClick = { viewModel.setAllSongsSelected(true) },
                            colors = IconButtonDefaults.iconButtonColors(contentColor = CyanNeon)
                        ) {
                            Icon(Icons.Default.SelectAll, contentDescription = "Seleccionar todas")
                        }
                        IconButton(
                            onClick = { viewModel.setAllSongsSelected(false) },
                            colors = IconButtonDefaults.iconButtonColors(contentColor = MagentaNeon)
                        ) {
                            Icon(Icons.Default.Deselect, contentDescription = "Deseleccionar todas")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Actions Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onImportCsvClick,
                        colors = ButtonDefaults.buttonColors(containerColor = CardDark),
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, BorderColor)
                    ) {
                        Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pegar Texto", fontSize = 11.sp, color = Color.White)
                    }

                    Button(
                        onClick = { filePickerLauncher.launch("text/*") },
                        colors = ButtonDefaults.buttonColors(containerColor = CardDark),
                        modifier = Modifier.weight(1.5f),
                        border = BorderStroke(1.dp, BorderColor)
                    ) {
                        Icon(Icons.Default.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Subir CSV", fontSize = 11.sp, color = Color.White)
                    }

                    Button(
                        onClick = {
                            viewModel.loadPresetSongs()
                            Toast.makeText(context, "Éxitos cargados", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CardDark),
                        modifier = Modifier.weight(1.3f),
                        border = BorderStroke(1.dp, BorderColor)
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Predefinidos", fontSize = 11.sp, color = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = {
                        viewModel.selectRandomSongs(100)
                        Toast.makeText(context, "100 canciones seleccionadas al azar", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyanNeon),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = null,
                        tint = IndigoDeep,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Seleccionar 100 canciones al azar",
                        fontSize = 12.sp,
                        color = IndigoDeep,
                        fontWeight = FontWeight.Black
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = {
                        viewModel.clearAllSongs()
                        Toast.makeText(context, "Base de datos vaciada", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6B1D2F)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Vaciar base de datos", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Search Bar and Add
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Buscar canción o artista...", color = TextMuted) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextMuted) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyanNeon,
                    unfocusedBorderColor = BorderColor,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = SurfaceDark,
                    unfocusedContainerColor = SurfaceDark
                ),
                shape = RoundedCornerShape(12.dp)
            )

            FloatingActionButton(
                onClick = onAddSongClick,
                containerColor = MagentaNeon,
                contentColor = Color.White,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Añadir canción")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Songs list
        if (filteredSongs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (searchQuery.isNotEmpty()) "Ninguna canción coincide" else "No hay canciones cargadas",
                        color = TextMuted,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Sube un archivo CSV o recarga los predefinidos",
                            color = TextMuted,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, BorderColor, RoundedCornerShape(12.dp)),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                items(filteredSongs, key = { it.id }) { song ->
                    SongListItem(
                        song = song,
                        onToggleSelected = { viewModel.toggleSongSelection(song) },
                        onDeleteClick = { viewModel.deleteSong(song) }
                    )
                }
            }
        }
    }
}

@Composable
fun SongListItem(
    song: SongEntity,
    onToggleSelected: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardDark)
            .clickable { onToggleSelected() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = song.isSelected,
            onCheckedChange = { onToggleSelected() },
            colors = CheckboxDefaults.colors(
                checkedColor = CyanNeon,
                uncheckedColor = TextMuted,
                checkmarkColor = IndigoDeep
            )
        )
        
        Spacer(modifier = Modifier.width(8.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = if (song.isSelected) Color.White else TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = song.artist,
                fontSize = 12.sp,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        IconButton(
            onClick = onDeleteClick,
            colors = IconButtonDefaults.iconButtonColors(contentColor = Color(0xFFFF4D4D))
        ) {
            Icon(Icons.Default.Delete, contentDescription = "Eliminar", modifier = Modifier.size(20.dp))
        }
    }
}

// ================= GENERATOR SCREEN =================
@Composable
fun GeneratorScreen(
    songs: List<SongEntity>,
    cards: List<BingoCardEntity>,
    errorState: String?,
    isGenerating: Boolean,
    viewModel: BingoViewModel,
    onNavigateToCards: () -> Unit
) {
    var cardCount by remember { mutableFloatStateOf(10f) }
    var gridSize by remember { mutableIntStateOf(5) } // 3, 4, or 5
    var hasFreeSpace by remember { mutableStateOf(true) }

    val activeSongsCount = remember(songs) { songs.count { it.isSelected } }
    val slotsNeeded = if (gridSize == 5 && hasFreeSpace) {
        (gridSize * gridSize) - 1
    } else {
        gridSize * gridSize
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .background(IndigoDeep),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.weight(1f)
        ) {
            // Hero Title
            Text(
                text = "Creador de Tarjetas",
                fontWeight = FontWeight.Black,
                fontSize = 24.sp,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Configura la matriz y genera cartones de bingo listos para imprimir",
                color = TextMuted,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
            )

            // Current Stats Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                border = BorderStroke(1.dp, BorderColor)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (activeSongsCount >= slotsNeeded) CyanNeon else MagentaNeon),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (activeSongsCount >= slotsNeeded) Icons.Default.CheckCircle else Icons.Default.Warning,
                            contentDescription = null,
                            tint = IndigoDeep,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "Canciones Seleccionadas: $activeSongsCount",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Se requieren un mínimo de $slotsNeeded para la matriz de ${gridSize}x$gridSize",
                            color = TextMuted,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // Grid Size Selector
            Text(
                text = "Tamaño de la Matriz",
                fontWeight = FontWeight.Bold,
                color = Color.White,
                fontSize = 15.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                listOf(3 to "3x3\n(9 casillas)", 4 to "4x4\n(16 casillas)", 5 to "5x5\n(25 casillas)").forEach { (size, label) ->
                    val isSelected = gridSize == size
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { gridSize = size },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MagentaNeon else SurfaceDark
                        ),
                        border = BorderStroke(1.dp, if (isSelected) MagentaNeon else BorderColor)
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (isSelected) Color.White else TextMuted
                        )
                    }
                }
            }

            // Free Space Option (only for 5x5)
            if (gridSize == 5) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceDark)
                        .clickable { hasFreeSpace = !hasFreeSpace }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Espacio Libre Central",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Sustituye la casilla del centro por un comodín libre",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = hasFreeSpace,
                        onCheckedChange = { hasFreeSpace = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CyanNeon,
                            checkedTrackColor = CardDark,
                            uncheckedThumbColor = TextMuted,
                            uncheckedTrackColor = SurfaceDark
                        )
                    )
                }
            }

            // Card Count Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Cantidad de Tarjetas",
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 15.sp
                )
                Text(
                    text = "${cardCount.toInt()} unidades",
                    fontWeight = FontWeight.Bold,
                    color = CyanNeon,
                    fontSize = 16.sp
                )
            }
            
            Slider(
                value = cardCount,
                onValueChange = { cardCount = it },
                valueRange = 1f..100f,
                colors = SliderDefaults.colors(
                    thumbColor = CyanNeon,
                    activeTrackColor = CyanNeon,
                    inactiveTrackColor = BorderColor
                ),
                modifier = Modifier.padding(bottom = 24.dp)
            )

            // Previous Generates Banner
            if (cards.isNotEmpty() && !isGenerating) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(1.dp, BorderColor)
                ) {
                    Row(
                        modifier = Modifier
                            .clickable { onNavigateToCards() }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.ViewModule, contentDescription = null, tint = CyanNeon)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Tienes ${cards.size} tarjetas generadas",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                        }
                        Icon(Icons.Default.ArrowForward, contentDescription = null, tint = TextMuted)
                    }
                }
            }

            // Error Display
            if (errorState != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = errorState!!,
                    color = Color(0xFFFF4D4D),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // Generate Action Button
        Button(
            onClick = {
                viewModel.generateCards(cardCount.toInt(), gridSize, hasFreeSpace)
                if (activeSongsCount >= slotsNeeded) {
                    onNavigateToCards()
                }
            },
            enabled = !isGenerating,
            colors = ButtonDefaults.buttonColors(
                containerColor = CyanNeon,
                disabledContainerColor = BorderColor
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(28.dp)
        ) {
            if (isGenerating) {
                CircularProgressIndicator(color = IndigoDeep, modifier = Modifier.size(24.dp))
            } else {
                Icon(Icons.Default.Bolt, contentDescription = null, tint = IndigoDeep)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "GENERAR TARJETAS",
                    fontWeight = FontWeight.Black,
                    color = IndigoDeep,
                    fontSize = 16.sp
                )
            }
        }
    }
}

// ================= CARDS PREVIEW SCREEN =================
@Composable
fun CardsScreen(
    cards: List<BingoCardEntity>,
    viewModel: BingoViewModel
) {
    val context = LocalContext.current
    var currentCardIndex by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (cards.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.ViewModule,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Aún no has generado tarjetas",
                        color = TextMuted,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Configura los parámetros en la pestaña 'Generar' para crearlas.",
                        color = TextMuted,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp).padding(top = 4.dp)
                    )
                }
            }
        } else {
            val selectedCard = cards.getOrNull(currentCardIndex) ?: cards.first()

            // Header controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Tarjetas de Bingo",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = Color.White
                    )
                    Text(
                        text = "Tarjeta ${currentCardIndex + 1} de ${cards.size}",
                        color = TextMuted,
                        fontSize = 13.sp
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = {
                            if (currentCardIndex > 0) currentCardIndex--
                        },
                        enabled = currentCardIndex > 0,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = SurfaceDark,
                            contentColor = CyanNeon,
                            disabledContainerColor = CardDark,
                            disabledContentColor = TextMuted
                        )
                    ) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Anterior")
                    }

                    IconButton(
                        onClick = {
                            if (currentCardIndex < cards.size - 1) currentCardIndex++
                        },
                        enabled = currentCardIndex < cards.size - 1,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = SurfaceDark,
                            contentColor = CyanNeon,
                            disabledContainerColor = CardDark,
                            disabledContentColor = TextMuted
                        )
                    ) {
                        Icon(Icons.Default.ArrowForward, contentDescription = "Siguiente")
                    }
                }
            }

            // Big Card Rendering
            Card(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                border = BorderStroke(2.dp, CyanNeon)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "TARJETA BINGO #${selectedCard.cardNumber}",
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp,
                            color = MagentaNeon,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Presiona una casilla para tacharla en juego digital",
                            fontSize = 11.sp,
                            color = TextMuted,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        // Render Bingo Grid
                        val songs = selectedCard.getSongs()
                        val marked = selectedCard.getMarkedIndices()

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1.5f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(BorderColor)
                                .padding(1.5.dp)
                        ) {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(selectedCard.gridSize),
                                modifier = Modifier.fillMaxSize(),
                                userScrollEnabled = false,
                                verticalArrangement = Arrangement.spacedBy(1.5.dp),
                                horizontalArrangement = Arrangement.spacedBy(1.5.dp)
                            ) {
                                items(songs.size) { index ->
                                    val song = songs[index]
                                    val isMarked = marked.contains(index)
                                    val isFreeSpace = selectedCard.gridSize == 5 && selectedCard.hasFreeSpace && index == 12

                                    BingoGridCell(
                                        title = song.first,
                                        artist = song.second,
                                        isMarked = isMarked,
                                        isFreeSpace = isFreeSpace,
                                        onClick = {
                                            viewModel.toggleCellMarked(selectedCard, index)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "Línea: Completa una fila horizontal o vertical. Bingo: Llena todo el cartón.",
                        fontSize = 11.sp,
                        color = TextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            }

            // Print & reset bottom bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        viewModel.clearAllCards()
                        currentCardIndex = 0
                        Toast.makeText(context, "Tarjetas borradas", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6B1D2F)),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Borrar", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                Button(
                    onClick = {
                        val printHtml = viewModel.generatePrintHtml()
                        PrintHelper.printHtml(context, printHtml)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyanNeon),
                    modifier = Modifier.weight(1.5f),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, tint = IndigoDeep)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("IMPRIMIR / PDF", fontWeight = FontWeight.Black, color = IndigoDeep, fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
fun BingoGridCell(
    title: String,
    artist: String,
    isMarked: Boolean,
    isFreeSpace: Boolean,
    onClick: () -> Unit
) {
    val cellBg = when {
        isFreeSpace -> Color(0xFF163E2C)
        isMarked -> Color(0xFF5E1339)
        else -> CardDark
    }

    val borderAndText = when {
        isFreeSpace -> Color(0xFF22C55E)
        isMarked -> MagentaNeon
        else -> Color.White
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .aspectRatio(1.5f)
            .background(cellBg)
            .border(
                1.dp,
                if (isMarked) MagentaNeon else if (isFreeSpace) Color(0xFF22C55E) else BorderColor
            )
            .clickable { onClick() }
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = borderAndText,
                textAlign = TextAlign.Center,
                lineHeight = 11.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            if (!isFreeSpace) {
                Text(
                    text = artist,
                    fontSize = 8.sp,
                    color = if (isMarked) TextMuted else TextMuted,
                    textAlign = TextAlign.Center,
                    lineHeight = 9.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 1.dp)
                )
            }
        }

        // Visual check overlay
        if (isMarked) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MagentaNeon.copy(alpha = 0.15f))
                    .border(2.dp, MagentaNeon)
            )
        }
    }
}

// ================= DIALOGS =================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSongDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, artist: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            border = BorderStroke(1.dp, BorderColor)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Añadir Canción",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título de la canción") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanNeon,
                        unfocusedBorderColor = BorderColor,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = artist,
                    onValueChange = { artist = it },
                    label = { Text("Artista / Banda") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanNeon,
                        unfocusedBorderColor = BorderColor,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancelar", color = TextMuted)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (title.isNotBlank()) {
                                onConfirm(title.trim(), artist.trim())
                            }
                        },
                        enabled = title.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = CyanNeon)
                    ) {
                        Text("Guardar", color = IndigoDeep, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportCsvDialog(
    onDismiss: () -> Unit,
    onImport: (text: String, overwrite: Boolean) -> Unit
) {
    var csvText by remember { mutableStateOf("") }
    var overwrite by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            border = BorderStroke(1.dp, BorderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Pegar Lista de Canciones",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = Color.White
                )
                Text(
                    text = "Introduce una canción por línea. Formato:\nTítulo;Artista  ó  Título,Artista",
                    color = TextMuted,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 8.dp)
                )

                OutlinedTextField(
                    value = csvText,
                    onValueChange = { csvText = it },
                    placeholder = {
                        Text(
                            "Ejemplo:\nSloMo;Chanel\nNochentera;Vicco\nAPT.;ROSÉ",
                            color = TextMuted,
                            fontSize = 12.sp
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanNeon,
                        unfocusedBorderColor = BorderColor,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { overwrite = !overwrite },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = overwrite,
                        onCheckedChange = { overwrite = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = CyanNeon,
                            uncheckedColor = TextMuted,
                            checkmarkColor = IndigoDeep
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Reemplazar base de datos existente",
                        color = Color.White,
                        fontSize = 12.sp
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancelar", color = TextMuted)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (csvText.isNotBlank()) {
                                onImport(csvText.trim(), overwrite)
                            }
                        },
                        enabled = csvText.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = CyanNeon)
                    ) {
                        Text("Importar", color = IndigoDeep, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
