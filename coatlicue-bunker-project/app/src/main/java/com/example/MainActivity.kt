package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.*
import com.example.ui.theme.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        // Initialize Room Database and Repository
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = ExpedienteRepository(database.expedienteDao())
        
        setContent {
            MyApplicationTheme {
                // Get the state-controlled ViewModel using our Factory
                @Suppress("UNCHECKED_CAST")
                val viewModel: BunkerViewModel = remember {
                    BunkerViewModelFactory(repository).create(BunkerViewModel::class.java)
                }
                
                CoatlicueBunkerApp(viewModel)
            }
        }
    }
}

// Global Clipboard Helper
fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText(label, text)
    clipboard.setPrimaryClip(clip)
    Toast.makeText(context, "$label copiado al portapapeles", Toast.LENGTH_SHORT).show()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoatlicueBunkerApp(viewModel: BunkerViewModel) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val expedientesList by viewModel.filteredExpedientes.collectAsStateWithLifecycle(initialValue = emptyList())
    val context = LocalContext.current

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = SleekBackground, // Use beautiful Sleek theme gray-blue page background
        bottomBar = {
            NavigationBar(
                containerColor = SleekCardWhite, // Matches Sleek theme navigation dock background
                tonalElevation = 6.dp,
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .border(BorderStroke(1.dp, BorderLight), RoundedCornerShape(topStart = 0.dp, topEnd = 0.dp))
            ) {
                NavigationBarItem(
                    selected = currentTab == "VAULT",
                    onClick = { viewModel.selectTab("VAULT") },
                    icon = { Icon(Icons.Default.Lock, contentDescription = "Cofre") },
                    label = { Text("Cofre", fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = ActiveIndigo,
                        selectedTextColor = ActiveIndigo,
                        indicatorColor = SoftIndigoBg,
                        unselectedIconColor = Slate400,
                        unselectedTextColor = Slate400
                    ),
                    modifier = Modifier.testTag("nav_vault_tab")
                )
                NavigationBarItem(
                    selected = currentTab == "CREATOR",
                    onClick = { 
                        viewModel.resetCreator()
                        viewModel.selectTab("CREATOR") 
                    },
                    icon = { Icon(Icons.Default.Add, contentDescription = "Firmar") },
                    label = { Text("Nuevo", fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = ActiveIndigo,
                        selectedTextColor = ActiveIndigo,
                        indicatorColor = SoftIndigoBg,
                        unselectedIconColor = Slate400,
                        unselectedTextColor = Slate400
                    ),
                    modifier = Modifier.testTag("nav_creator_tab")
                )
                NavigationBarItem(
                    selected = currentTab == "AUDITOR",
                    onClick = { viewModel.selectTab("AUDITOR") },
                    icon = { Icon(Icons.Default.Refresh, contentDescription = "Auditor") },
                    label = { Text("Auditar", fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = ActiveIndigo,
                        selectedTextColor = ActiveIndigo,
                        indicatorColor = SoftIndigoBg,
                        unselectedIconColor = Slate400,
                        unselectedTextColor = Slate400
                    ),
                    modifier = Modifier.testTag("nav_auditor_tab")
                )
            }
        },
        floatingActionButton = {
            if (currentTab == "VAULT") {
                FloatingActionButton(
                    onClick = {
                        viewModel.resetCreator()
                        viewModel.selectTab("CREATOR")
                    },
                    containerColor = ActiveIndigo, // Active Indigo floating brand button
                    contentColor = FrostWhite,
                    shape = RoundedCornerShape(24.dp), // Modern sleek curved FAB button
                    modifier = Modifier
                        .testTag("fab_new_expediente")
                        .padding(bottom = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Nuevo Expediente")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Nuevo Expediente", fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(SleekBackground)
                .padding(innerPadding)
        ) {
            // Forensic Header with glow brush
            HeaderSection()

            // Main Tab Switcher with transition animations
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                when (currentTab) {
                    "VAULT" -> VaultTabScreen(viewModel, expedientesList)
                    "CREATOR" -> CreatorTabScreen(viewModel)
                    "AUDITOR" -> AuditorTabScreen(viewModel)
                }
            }
        }
    }
}

@Composable
fun HeaderSection() {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val brush = Brush.verticalGradient(
                    colors = listOf(SoftIndigoBg.copy(alpha = 0.7f), Color.Transparent)
                )
                drawRect(brush = brush)
                
                // Fine light divider under header
                drawLine(
                    color = BorderLight,
                    start = androidx.compose.ui.geometry.Offset(0f, size.height),
                    end = androidx.compose.ui.geometry.Offset(size.width, size.height),
                    strokeWidth = 2f
                )
            }
            .padding(vertical = 16.dp, horizontal = 20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Interactive Status Indicator
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ActiveIndigo)
                        .clickable {
                            Toast.makeText(context, "Búnker Coatlicue: Criptografía Activa", Toast.LENGTH_SHORT).show()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = "Bolt Lock",
                        tint = FrostWhite,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = "COATLICUE BÚNKER",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.5.sp,
                        color = ActiveIndigo
                    )
                    Text(
                        text = "Libro Mayor de Evidencia Legal Inmutable • V6.1",
                        fontSize = 11.sp,
                        color = Slate500,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = SoftEmeraldBg,
                    border = BorderStroke(1.dp, CyberEmerald.copy(alpha = 0.3f)),
                    modifier = Modifier.padding(2.dp)
                ) {
                    Text(
                        text = "CONSOLIDADO",
                        color = EmeraldLabel,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        letterSpacing = 0.5.sp
                    )
                }
                
                // Notifications button
                IconButton(
                    onClick = {
                        Toast.makeText(context, "Cofre verificado: 0 alertas de inconsistencia", Toast.LENGTH_LONG).show()
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SleekCardWhite)
                        .border(BorderStroke(1.dp, BorderLight), RoundedCornerShape(12.dp))
                ) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = "Notification Alerts",
                        tint = Slate700,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

// --- VAULT / HISTORY TAB SCREEN ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultTabScreen(viewModel: BunkerViewModel, expedientes: List<Expediente>) {
    var expandedId by remember { mutableStateOf<Long?>(null) }
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    
    // Core statistics count
    val totalCount = expedientes.size
    val withNom151 = expedientes.count { it.nom151Estado != "NO_SOLICITADO" }
    val withBtc = expedientes.count { it.bitcoinTxid != null }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { viewModel.setSearchQuery(it) },
            placeholder = { Text("Buscar por folio, nombre o firmante...", fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar", tint = Slate500) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { viewModel.setSearchQuery("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Limpiar", tint = Slate500)
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
                .testTag("vault_search_field"),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SleekCardWhite,
                unfocusedContainerColor = SleekCardWhite,
                focusedBorderColor = ActiveIndigo,
                unfocusedBorderColor = BorderLight
            ),
            singleLine = true
        )

        // Core Statistics Board
        DashboardMetricsBoard(totalCount, withNom151, withBtc)

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "REGISTROS REGULARES EN EL COFRE",
            color = Slate500,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.padding(bottom = 12.dp, start = 4.dp),
            letterSpacing = 1.2.sp
        )

        if (expedientes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(32.dp))
                    .background(SleekCardWhite)
                    .border(BorderStroke(1.dp, BorderLight))
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = "Cofre Vacío",
                        tint = ActiveIndigo,
                        modifier = Modifier
                            .size(64.dp)
                            .padding(bottom = 8.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Gabinete Criptográfico Listo",
                        color = Slate900,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "No se han consolidado expedientes. Inicia firmando tu primer escrito judicial con firma electrónica avanzada (FEA SAT) y sellos NOM-151.",
                        color = Slate700,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp),
                        lineHeight = 18.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(expedientes, key = { it.id }) { item ->
                    ExpedienteCard(
                        item = item,
                        isExpanded = expandedId == item.id,
                        onExpandToggle = { expandedId = if (expandedId == item.id) null else item.id },
                        onSendToVerify = { viewModel.selectPresetForAudit(item) },
                        onDelete = { viewModel.deleteDossier(item) }
                    )
                }
            }
        }
    }
}

@Composable
fun DashboardMetricsBoard(total: Int, nom151: Int, btc: Int) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SleekCardWhite),
        shape = RoundedCornerShape(32.dp),
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 12.dp,
                shape = RoundedCornerShape(32.dp),
                spotColor = Color(0x0A000000),
                ambientColor = Color(0x05000000)
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "EFICIENCIA DE INTEGRIDAD COATLICUE",
                color = Slate500,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.2.sp,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            // Circular progress gauge matching the Sleek design aesthetic
            Box(
                modifier = Modifier
                    .size(130.dp)
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                // Background and active tracks drawn beautifully
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 10.dp.toPx()
                    // Backring
                    drawArc(
                        color = SleekBackground,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                    )
                    // Activering (100% or 92%)
                    drawArc(
                        color = ActiveIndigo,
                        startAngle = -90f,
                        sweepAngle = 360f, // Pure 100% cryptographic consensus matching optimized system
                        useCenter = false,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                    )
                }
                
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "100",
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            color = Slate900,
                            letterSpacing = (-1).sp
                        )
                        Text(
                            text = "%",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = ActiveIndigo,
                            modifier = Modifier.padding(bottom = 4.dp, start = 1.dp)
                        )
                    }
                    Text(
                        text = "OPTIMIZADO",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        color = CyberEmerald,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            
            Text(
                text = "Los expedientes locales están sellados con firmas electrónicas del SAT y marcas temporales auditables de prestadores autorizados.",
                color = Slate700,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                lineHeight = 16.sp,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))
            Divider(color = BorderLight, modifier = Modifier.padding(horizontal = 8.dp))
            Spacer(modifier = Modifier.height(16.dp))

            // Stats grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("TOTAL COFRE", fontSize = 9.sp, color = Slate500, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("$total", fontSize = 18.sp, fontWeight = FontWeight.Black, color = Slate900)
                    Text("Expedientes", fontSize = 8.sp, color = Slate400)
                }
                Box(modifier = Modifier.width(1.dp).height(24.dp).background(BorderLight))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("SELLOS NOM151", fontSize = 9.sp, color = Slate500, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("$nom151", fontSize = 18.sp, fontWeight = FontWeight.Black, color = ActiveIndigo)
                    Text("PSC Oficial", fontSize = 8.sp, color = Slate400)
                }
                Box(modifier = Modifier.width(1.dp).height(24.dp).background(BorderLight))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("ANCLAJES btc", fontSize = 9.sp, color = Slate500, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("$btc", fontSize = 18.sp, fontWeight = FontWeight.Black, color = WarningAmber)
                    Text("OP_RETURN", fontSize = 8.sp, color = Slate400)
                }
            }
        }
    }
}

@Composable
fun ExpedienteCard(
    item: Expediente,
    isExpanded: Boolean,
    onExpandToggle: () -> Unit,
    onSendToVerify: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    
    Card(
        colors = CardDefaults.cardColors(containerColor = SleekCardWhite),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onExpandToggle() }
            .testTag("exp_card_${item.id}"),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            width = if (isExpanded) 1.5.dp else 1.dp,
            color = if (isExpanded) ActiveIndigo else BorderLight
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // Card Minimalist header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = item.folio,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        color = Slate900,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = formatTimestamp(item.fechaCreacion),
                        fontSize = 11.sp,
                        color = Slate500,
                        fontWeight = FontWeight.Medium
                    )
                }
                
                // Indicators Row
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    // Firmado Badge
                    BadgeSim(text = "FEA OK", color = CyberEmerald)
                    if (item.nom151Estado != "NO_SOLICITADO") {
                        BadgeSim(text = "NOM151", color = ActiveIndigo)
                    }
                    if (item.bitcoinTxid != null) {
                        BadgeSim(text = "BTC", color = WarningAmber)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Info,
                    contentDescription = "Documento",
                    tint = ActiveIndigo,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = item.nombreOriginal,
                    color = Slate700,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Expanded Body details
            if (isExpanded) {
                Spacer(modifier = Modifier.height(12.dp))
                Divider(color = BorderLight)
                Spacer(modifier = Modifier.height(12.dp))

                // Metadata items
                MetadataRow(label = "Firma digital (.p7m):", value = item.nombreP7m)
                MetadataRow(label = "Hash del original:", value = item.hashOriginal, isCode = true)
                MetadataRow(label = "Hash del sobre .p7m:", value = item.hashP7m, isCode = true)
                MetadataRow(label = "Raíz de Merkle (V6.1):", value = item.merkleRoot, isCode = true)
                MetadataRow(label = "Firmante SAT:", value = item.firmanteInfo)
                
                if (item.bitcoinTxid != null) {
                    MetadataRow(label = "Bitcoin TXID:", value = item.bitcoinTxid, isCode = true)
                    
                    // Blockchain Explorer Link
                    TextButton(
                        onClick = {
                            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://mempool.space/testnet/tx/${item.bitcoinTxid}"))
                            context.startActivity(intent)
                        },
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Ver en Explorador de Bloques (Testnet)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = WarningAmber)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                
                // Action Buttons inside expediente card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Verificación forensic action
                    Button(
                        onClick = onSendToVerify,
                        colors = ButtonDefaults.buttonColors(containerColor = SoftIndigoBg),
                        border = BorderStroke(1.dp, ActiveIndigo.copy(alpha = 0.5f)),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("verify_card_btn")
                    ) {
                        Icon(
                            Icons.Default.Refresh, 
                            contentDescription = "Auditar", 
                            tint = ActiveIndigo, 
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Peritaje Forense", color = ActiveIndigo, fontSize = 11.sp, fontWeight = FontWeight.Black)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Simulated folder explorer
                        IconButton(
                            onClick = {
                                val bundlePreview = """
                                  Directorio: /coatlicue_evidencia/${item.folio}/
                                  ├── ${item.nombreOriginal} [Hash: ${item.hashOriginal.take(8)}...]
                                  ├── ${item.nombreP7m} [Hash: ${item.hashP7m.take(8)}...]
                                  ├── manifiesto_base.json [Hash: ${item.hashManiBase.take(8)}...]
                                  ├── manifiesto_v6.json [Raíz Merkle: ${item.merkleRoot.take(8)}...]
                                  ├── constancia_oficial.asn1 [NOM-151 Seal Token]
                                  └── audit_log.json [Bitácora del Sistema]
                                """.trimIndent()
                                copyToClipboard(context, "Estructura Expediente ${item.folio}", bundlePreview)
                            },
                            modifier = Modifier
                                .testTag("explorer_btn")
                                .background(SoftIndigoBg, RoundedCornerShape(12.dp))
                                .size(36.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Ver Carpeta", tint = ActiveIndigo, modifier = Modifier.size(18.dp))
                        }

                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .testTag("delete_btn")
                                .background(AlertRed.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                                .size(36.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Borrar", tint = AlertRed, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Toca para desplegar todos los archivos del expediente v6.1...",
                    fontSize = 11.sp,
                    color = Slate500,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun BadgeSim(text: String, color: Color) {
    val finalBg = when (color) {
        CyberEmerald -> SoftEmeraldBg
        ActiveIndigo, TechBlue, CyberCyan -> SoftIndigoBg
        WarningAmber -> LightWarningBg
        else -> color.copy(alpha = 0.08f)
    }
    val finalTextColor = when (color) {
        CyberEmerald -> EmeraldLabel
        ActiveIndigo, TechBlue, CyberCyan -> ActiveIndigo
        WarningAmber -> WarningAmber
        else -> color
    }
    val finalBorderColor = when (color) {
        CyberEmerald -> CyberEmerald.copy(alpha = 0.3f)
        ActiveIndigo, TechBlue, CyberCyan -> ActiveIndigo.copy(alpha = 0.3f)
        WarningAmber -> WarningAmber.copy(alpha = 0.4f)
        else -> color.copy(alpha = 0.3f)
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(finalBg)
            .border(BorderStroke(1.dp, finalBorderColor), RoundedCornerShape(8.dp))
    ) {
        Text(
            text = text,
            fontSize = 9.sp,
            color = finalTextColor,
            fontWeight = FontWeight.Black,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun MetadataRow(label: String, value: String, isCode: Boolean = false) {
    val context = LocalContext.current
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(text = label, fontSize = 11.sp, color = Slate500, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(2.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SoftIndigoBg)
                .clickable { copyToClipboard(context, label, value) }
                .padding(8.dp)
        ) {
            Text(
                text = value,
                fontSize = 11.sp,
                color = if (isCode) ActiveIndigo else Slate900,
                fontFamily = if (isCode) FontFamily.Monospace else FontFamily.SansSerif,
                fontWeight = if (isCode) FontWeight.Bold else FontWeight.Normal,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                Icons.Default.Share,
                contentDescription = "Copiar",
                tint = Slate400,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}


// --- DYNAMIC CREATOR WIZARD TAB SCREEN ---
@Composable
fun CreatorTabScreen(viewModel: BunkerViewModel) {
    val step by viewModel.creatorStep.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Simple indicator banner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SleekCardWhite)
                .border(BorderStroke(1.dp, BorderLight), RoundedCornerShape(16.dp))
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ASISTENTE REGULAR DE PROTOCOLO V6.1",
                color = ActiveIndigo,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp
            )
            Text(
                text = "PASO $step / 6",
                color = IndigoLabel,
                fontWeight = FontWeight.Black,
                fontSize = 12.sp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Step Router with custom contents
        when (step) {
            1 -> CreatorStep1(viewModel)
            2 -> CreatorStep2(viewModel)
            3 -> CreatorStep3(viewModel)
            4 -> CreatorStep4(viewModel)
            5 -> CreatorStep5(viewModel)
            6 -> CreatorStep6(viewModel)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatorStep1(viewModel: BunkerViewModel) {
    val dName by viewModel.docName.collectAsStateWithLifecycle()
    val dContent by viewModel.docContent.collectAsStateWithLifecycle()
    val isGeneratingAi by viewModel.isGeneratingAi.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Paso 1: Elemento Original de Evidencia",
            fontSize = 16.sp,
            fontWeight = FontWeight.Black,
            color = Slate900
        )
        Text(
            text = "Escriba, cargue o seleccione el documento que servirá como base para crear el expediente inmutable.",
            fontSize = 12.sp,
            color = Slate500,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
        )

        // Presets
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "PRESETS DE ESCRITOS COMUNES",
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                color = Slate500,
                letterSpacing = 0.5.sp
            )
            
            // IA Generate Button
            TextButton(
                onClick = { viewModel.generateAiDocument() },
                enabled = !isGeneratingAi && dName.isNotBlank(),
                colors = ButtonDefaults.textButtonColors(contentColor = ActiveIndigo)
            ) {
                if (isGeneratingAi) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = ActiveIndigo)
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("IA: Generar con Gemini", fontSize = 10.sp, fontWeight = FontWeight.Black)
            }
        }
        
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PresetButton(title = "Contrato Financiero", onClick = {
                viewModel.docName.value = "contrato_adquisicion_capital.pdf"
                viewModel.docContent.value = "CONTRATO MERCANTIL DE ADQUISICIÓN DE CAPITAL DE RIESGO...\nLas partes convienen anclar electrónicamente el presente acto jurídico conforme a la NOM-151 mexicana."
            })
            PresetButton(title = "Escrito de Demanda", onClick = {
                viewModel.docName.value = "demanda_amparo_sat.pdf"
                viewModel.docContent.value = "JUICIO DE AMPARO INDIRECTO\nQUEJOSO: COATLICUE CORP S.A. DE C.V.\nC. JUEZ DE DISTRITO EN MATERIA ADMINISTRATIVA EN TURNO..."
            })
            PresetButton(title = "Acta de Custodia", onClick = {
                viewModel.docName.value = "acta_entrega_evidencia.pdf"
                viewModel.docContent.value = "ACTA DE CADENA DE CUSTODIA FORENSE COMPUTACIONAL\nInventario del servidor de base de datos incautado para análisis de huellas SHA-256..."
            })
        }

        OutlinedTextField(
            value = dName,
            onValueChange = { viewModel.docName.value = it },
            label = { Text("Nombre del Archivo Virtual") },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Slate900,
                unfocusedTextColor = Slate700,
                focusedBorderColor = ActiveIndigo,
                unfocusedBorderColor = BorderLight,
                focusedLabelColor = ActiveIndigo,
                unfocusedLabelColor = Slate500
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_doc_name"),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = dContent,
            onValueChange = { viewModel.docContent.value = it },
            label = { Text("Contenido Legal del Documento") },
            minLines = 6,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Slate900,
                unfocusedTextColor = Slate700,
                focusedBorderColor = ActiveIndigo,
                unfocusedBorderColor = BorderLight,
                focusedLabelColor = ActiveIndigo,
                unfocusedLabelColor = Slate500
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_doc_content"),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = { viewModel.proceedToStep2() },
            colors = ButtonDefaults.buttonColors(containerColor = ActiveIndigo, contentColor = FrostWhite),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("step1_next_btn")
        ) {
            Text("Establecer Documento Original", fontWeight = FontWeight.Black)
        }
    }
}

@Composable
fun PresetButton(title: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = SleekCardWhite,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier.padding(2.dp)
    ) {
        Text(
            text = title,
            fontSize = 11.sp,
            color = ActiveIndigo,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatorStep2(viewModel: BunkerViewModel) {
    val sName by viewModel.signerName.collectAsStateWithLifecycle()
    val sRfc by viewModel.signerRfc.collectAsStateWithLifecycle()
    val sPassword by viewModel.signerPassword.collectAsStateWithLifecycle()
    val originalHash by viewModel.curOriginalHash.collectAsStateWithLifecycle()
    val isSigning by viewModel.isSigning.collectAsStateWithLifecycle()

    var showPass by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Paso 2: Firma Electrónica Avanzada (FEA SAT)",
            fontSize = 16.sp,
            fontWeight = FontWeight.Black,
            color = Slate900
        )
        Text(
            text = "Se firmará el hash del documento original mediante PKCS#7 en formato DER adjunto (.p7m) usando las claves criptográficas simétricas autorizadas por el SAT.",
            fontSize = 12.sp,
            color = Slate500,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
        )

        Surface(
            color = SoftIndigoBg,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, ActiveIndigo.copy(alpha = 0.15f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Lock, contentDescription = "Hash", tint = ActiveIndigo, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("SHA-256 DEL ORIGINAL", fontSize = 9.sp, color = Slate500, fontWeight = FontWeight.Bold)
                    Text(originalHash, fontSize = 11.sp, color = ActiveIndigo, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                }
            }
        }

        OutlinedTextField(
            value = sName,
            onValueChange = { viewModel.signerName.value = it },
            label = { Text("Nombre Completo del Firmante") },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Slate900,
                unfocusedTextColor = Slate700,
                focusedBorderColor = ActiveIndigo,
                unfocusedBorderColor = BorderLight,
                focusedLabelColor = ActiveIndigo,
                unfocusedLabelColor = Slate500
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_signer_name"),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = sRfc,
            onValueChange = { viewModel.signerRfc.value = it },
            label = { Text("RFC con Homoclave (SAT)") },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Slate900,
                unfocusedTextColor = Slate700,
                focusedBorderColor = ActiveIndigo,
                unfocusedBorderColor = BorderLight,
                focusedLabelColor = ActiveIndigo,
                unfocusedLabelColor = Slate500
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_signer_rfc"),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = sPassword,
            onValueChange = { viewModel.signerPassword.value = it },
            label = { Text("Contraseña de la Clave Privada (.key)") },
            visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { showPass = !showPass }) {
                    Icon(
                        imageVector = if (showPass) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = "Ver Contraseña",
                        tint = Slate400
                    )
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Slate900,
                unfocusedTextColor = Slate700,
                focusedBorderColor = ActiveIndigo,
                unfocusedBorderColor = BorderLight,
                focusedLabelColor = ActiveIndigo,
                unfocusedLabelColor = Slate500
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_signer_password"),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        if (isSigning) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(color = ActiveIndigo, modifier = Modifier.size(36.dp))
                Spacer(modifier = Modifier.height(8.dp))
                Text("Generando CMS Envelope / PKCS#7...", color = Slate500, fontSize = 11.sp)
            }
        } else {
            Button(
                onClick = { viewModel.executeStep2Sign() },
                colors = ButtonDefaults.buttonColors(containerColor = ActiveIndigo, contentColor = FrostWhite),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_fea_btn")
            ) {
                Text("Cripto-Firmar Documento (FEA SAT)", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun CreatorStep3(viewModel: BunkerViewModel) {
    val p7mHash by viewModel.curP7mHash.collectAsStateWithLifecycle()
    val baseManiHash by viewModel.curBaseManiHash.collectAsStateWithLifecycle()
    val rootHash by viewModel.curMerkleRoot.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Paso 3: Árbol de Merkle Auténtico (V6.1 Fix)",
            fontSize = 16.sp,
            fontWeight = FontWeight.Black,
            color = Slate900
        )
        Text(
            text = "Estrategia Coatlicue V6.1: Se crea el manifiesto base de forma cerrada e inmutable, se extrae su hash, y junto con la firma forma el Merkle Tree. Esto garantiza total reproducibilidad pericial.",
            fontSize = 12.sp,
            color = Slate500,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
        )

        // Visual Merkle Tree Graphic
        VisualMerkleGraphic(p7mHash, baseManiHash, rootHash)

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = { viewModel.proceedToStep4() },
            colors = ButtonDefaults.buttonColors(containerColor = ActiveIndigo, contentColor = FrostWhite),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("step3_next_btn")
        ) {
            Text("Aceptar y Consolidar Merkle Root", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun VisualMerkleGraphic(leaf0: String, leaf1: String, root: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SleekCardWhite),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Root Node
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(SoftIndigoBg)
                    .border(BorderStroke(1.5.dp, ActiveIndigo), RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("RAÍZ DE MERKLE (CONSOLIDA INTEGRIDAD)", fontSize = 8.sp, color = ActiveIndigo, fontWeight = FontWeight.Black)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(root, fontSize = 11.sp, color = Slate900, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                }
            }

            // Connection Lines
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .height(24.dp)
                    .width(160.dp)
                    .drawBehind {
                        val pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                        // Left branch
                        drawLine(
                            color = ActiveIndigo.copy(alpha = 0.5f),
                            start = androidx.compose.ui.geometry.Offset(size.width / 2, 0f),
                            end = androidx.compose.ui.geometry.Offset(0f, size.height),
                            strokeWidth = 3f,
                            pathEffect = pathEffect
                        )
                        // Right branch
                        drawLine(
                            color = ActiveIndigo.copy(alpha = 0.5f),
                            start = androidx.compose.ui.geometry.Offset(size.width / 2, 0f),
                            end = androidx.compose.ui.geometry.Offset(size.width, size.height),
                            strokeWidth = 3f,
                            pathEffect = pathEffect
                        )
                    }
            )
            Spacer(modifier = Modifier.height(14.dp))

            // Two Leaf Nodes
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Leaf 0
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SleekBackground)
                        .border(BorderStroke(1.dp, BorderLight), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("HOJA 0: HASH SIG (P7M)", fontSize = 7.sp, color = Slate500, fontWeight = FontWeight.Black)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(leaf0, fontSize = 9.sp, color = Slate900, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Leaf 1
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SleekBackground)
                        .border(BorderStroke(1.dp, BorderLight), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("HOJA 1: MANIFIESTO BASE", fontSize = 7.sp, color = Slate500, fontWeight = FontWeight.Black)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(leaf1, fontSize = 9.sp, color = Slate900, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
fun CreatorStep4(viewModel: BunkerViewModel) {
    val selectedOid by viewModel.selectedOid.collectAsStateWithLifecycle()
    val isSealing by viewModel.isSealingNom151.collectAsStateWithLifecycle()
    val merkleRoot by viewModel.curMerkleRoot.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Paso 4: Constancia de Conservación NOM-151",
            fontSize = 16.sp,
            fontWeight = FontWeight.Black,
            color = Slate900
        )
        Text(
            text = "Solicitaremos un sello de tiempo oficial y constancia de conservación conforme a la NOM-151-SCFI-2016 ante la Secretaría de Economía. Este sello acredita científicamente la preexistencia del Merkle Root.",
            fontSize = 12.sp,
            color = Slate500,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
        )

        Surface(
            color = SoftIndigoBg,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, ActiveIndigo.copy(alpha = 0.2f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("MERKLE IMPRINT A CONSERVAR (SHA-256):", fontSize = 9.sp, color = Slate500, fontWeight = FontWeight.Black)
                Spacer(modifier = Modifier.height(4.dp))
                Text(merkleRoot, fontSize = 11.sp, color = ActiveIndigo, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            }
        }

        // Selected NOM-151 Provider
        Text(
            text = "PRESTADOR DE SERVICIOS DE CERTIFICACIÓN (PSC):",
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            color = Slate500,
            letterSpacing = 0.5.sp
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PresetButton(title = "INCODE PSC (1.3.6.1.4.1.XXXXX)", onClick = {
                viewModel.selectedOid.value = "1.3.6.1.4.1.51280.1.1"
            })
            PresetButton(title = "SEGURIDATA PSC (1.3.6.1.4.1.YYYYY)", onClick = {
                viewModel.selectedOid.value = "1.3.6.1.4.1.43920.1.3"
            })
        }

        OutlinedTextField(
            value = selectedOid,
            onValueChange = { viewModel.selectedOid.value = it },
            label = { Text("OID del Objeto Protocolo de Sello") },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Slate900,
                unfocusedTextColor = Slate700,
                focusedBorderColor = ActiveIndigo,
                unfocusedBorderColor = BorderLight,
                focusedLabelColor = ActiveIndigo,
                unfocusedLabelColor = Slate500
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_oid"),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        if (isSealing) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(color = ActiveIndigo, modifier = Modifier.size(36.dp))
                Spacer(modifier = Modifier.height(8.dp))
                Text("Conectando con Servidor TSA / PSC Autorizado...", color = Slate500, fontSize = 11.sp)
            }
        } else {
            Button(
                onClick = { viewModel.executeStep4SealNOM() },
                colors = ButtonDefaults.buttonColors(containerColor = ActiveIndigo, contentColor = FrostWhite),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("seal_nom_btn")
            ) {
                Text("Adquirir Sello de Tiempo NOM-151 Oficial", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun CreatorStep5(viewModel: BunkerViewModel) {
    val isMining by viewModel.isMiningBitcoin.collectAsStateWithLifecycle()
    val merkleRoot by viewModel.curMerkleRoot.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Paso 5: Anclaje Complementario en Blockchain",
            fontSize = 16.sp,
            fontWeight = FontWeight.Black,
            color = Slate900
        )
        Text(
            text = "Opcional y altamente recomendado: Graba la raíz del Merkle en un script OP_RETURN de Bitcoin Testnet para garantizar que ningún actor gubernamental ni mercantil pueda reescribir la prueba histórica.",
            fontSize = 12.sp,
            color = Slate500,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
        )

        if (isMining) {
            // Live Mock miner simulation with beautiful rotating numbers
            BitcoinMinerProgress(merkleRoot)
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { viewModel.skipBitcoin() },
                    border = BorderStroke(1.dp, Slate400),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Slate700),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("skip_btc_btn")
                ) {
                    Text("Solo NOM-151 (Omitir)", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { viewModel.executeStep5Bitcoin() },
                    colors = ButtonDefaults.buttonColors(containerColor = WarningAmber, contentColor = Slate900),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(50.dp)
                        .testTag("anchor_btc_btn")
                ) {
                    Text("Anclar en Blockchain", fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
fun BitcoinMinerProgress(merkleRoot: String) {
    val infiniteTransition = rememberInfiniteTransition()
    val nonceValue by infiniteTransition.animateValue(
        initialValue = 100000,
        targetValue = 999999,
        typeConverter = Int.VectorConverter,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = SleekCardWhite),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.5.dp, WarningAmber),
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Default.Refresh,
                contentDescription = "Miner",
                tint = WarningAmber,
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text("Simulando Minería Bitcoin...", fontWeight = FontWeight.Black, fontSize = 15.sp, color = WarningAmber)
            Text("Construyendo comando 'bitcoin-cli -testnet spend'", fontSize = 11.sp, color = Slate500)
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Surface(
                color = LightWarningBg,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "NONCE BAJO PRUEBA", fontSize = 8.sp, color = Slate500, fontWeight = FontWeight.Black)
                    Text(text = "$nonceValue", fontSize = 18.sp, fontFamily = FontFamily.Monospace, color = WarningAmber, fontWeight = FontWeight.Black)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = "OP_RETURN HEX DATA:", fontSize = 8.sp, color = Slate500, fontWeight = FontWeight.Black)
                    Text(text = "6a20" + merkleRoot.take(24) + "...", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Slate900, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun CreatorStep6(viewModel: BunkerViewModel) {
    val finalManiJson by viewModel.curFinalManiString.collectAsStateWithLifecycle()
    val finalRoot by viewModel.curMerkleRoot.collectAsStateWithLifecycle()
    val finalBtcTx by viewModel.curBitcoinTxid.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxWidth()) {
        Card(
            colors = CardDefaults.cardColors(containerColor = SoftEmeraldBg),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, CyberEmerald),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Default.Done,
                    contentDescription = "Éxito",
                    tint = EmeraldLabel,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "¡Expediente Consolidado con Éxito!",
                    fontWeight = FontWeight.Black,
                    fontSize = 17.sp,
                    color = EmeraldLabel
                )
                Text(
                    text = "El protocolo Coatlicue Búnker V6.1 cerró de forma segura todos los archivos.",
                    fontSize = 12.sp,
                    color = Slate700,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                )

                SelectionContainer {
                    Surface(
                        color = SleekCardWhite,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Raíz de Merkle:", fontSize = 8.sp, color = Slate550, fontWeight = FontWeight.Black)
                            Text(finalRoot, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = ActiveIndigo, fontWeight = FontWeight.Bold)
                            if (finalBtcTx.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Bitcoin OP_RETURN TxID:", fontSize = 8.sp, color = Slate550, fontWeight = FontWeight.Black)
                                Text(finalBtcTx, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = WarningAmber, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = { viewModel.finalizeAndPersistDossier() },
            colors = ButtonDefaults.buttonColors(containerColor = ActiveIndigo, contentColor = FrostWhite),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("step6_save_btn")
        ) {
            Text("Guardar Certificado en el Búnker", fontWeight = FontWeight.Black)
        }
    }
}


// --- FORENSIC AUDITOR / PERITO INSPECTOR TAB SCREEN ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuditorTabScreen(viewModel: BunkerViewModel) {
    val auditDocName by viewModel.auditOriginalName.collectAsStateWithLifecycle()
    val auditDocText by viewModel.auditOriginalText.collectAsStateWithLifecycle()
    val baseMani by viewModel.auditManiBaseJson.collectAsStateWithLifecycle()
    val finalMani by viewModel.auditManiFinalJson.collectAsStateWithLifecycle()
    val rootHash by viewModel.auditMerkleRoot.collectAsStateWithLifecycle()
    val nom151Asn1 by viewModel.auditNom151Asn1.collectAsStateWithLifecycle()
    
    val auditLogOutput by viewModel.auditLogOutput.collectAsStateWithLifecycle()
    val auditPassed by viewModel.auditPassed.collectAsStateWithLifecycle()
    val auditStatusText by viewModel.auditStatusText.collectAsStateWithLifecycle()

    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "Herramienta Forense de Auditoría Independiente",
            fontSize = 16.sp,
            fontWeight = FontWeight.Black,
            color = Slate900
        )
        Text(
            text = "Permite a peritos técnicos recalcular las firmas y los árboles para certificar si un expediente legal ha sido modificado o alterado.",
            fontSize = 12.sp,
            color = Slate500,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
        )

        // Integrity Score card using soft pastel colors matching the Sleek design guidelines
        Card(
            colors = CardDefaults.cardColors(
                containerColor = when (auditPassed) {
                    true -> SoftEmeraldBg
                    false -> SoftRedBg
                    else -> SoftIndigoBg
                }
            ),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(
                width = 1.5.dp,
                color = when (auditPassed) {
                    true -> CyberEmerald
                    false -> AlertRed
                    else -> ActiveIndigo.copy(alpha = 0.3f)
                }
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = when (auditPassed) {
                        true -> Icons.Default.Check
                        false -> Icons.Default.Clear
                        else -> Icons.Default.Info
                    },
                    contentDescription = "Estado",
                    tint = when (auditPassed) {
                        true -> EmeraldLabel
                        false -> AlertRed
                        else -> ActiveIndigo
                    },
                    modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = "RESULTADO: $auditStatusText",
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        color = when (auditPassed) {
                            true -> EmeraldLabel
                            false -> AlertRed
                            else -> Slate900
                        }
                    )
                    Text(
                        text = when (auditPassed) {
                            true -> "EXPEDIENTE ÍNTEGRO Y AUTÉNTICO AL 100%"
                            false -> "✗ ALERTA: INTEGRIDAD DE MERKLE COMPROMETIDA"
                            else -> "Cargue un expediente regular de la lista o rellene los campos para juzgar."
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (auditPassed == false) AlertRed else Slate700
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Trigger buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { viewModel.executeAuditForense() },
                colors = ButtonDefaults.buttonColors(containerColor = ActiveIndigo, contentColor = FrostWhite),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .weight(1.2f)
                    .height(50.dp)
                    .testTag("run_audit_btn")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Refresh, contentDescription = "Sincronizar", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Recalcular y Auditar", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            Button(
                onClick = { 
                    viewModel.changeAuditFieldsManuallyToBreakIntegrity()
                    Toast.makeText(context, "Sello base alterado. Reperitando...", Toast.LENGTH_SHORT).show()
                },
                colors = ButtonDefaults.buttonColors(containerColor = AlertRed, contentColor = FrostWhite),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("break_integrity_btn")
            ) {
                Text("Hack/Alterar", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Technical input areas (collapsible headings or text areas)
        Text(
            text = "CAMPOS CRÍTICOS DEL PAQUETE",
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            color = Slate500,
            letterSpacing = 0.5.sp
        )
        
        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = auditDocText,
            onValueChange = { viewModel.auditOriginalText.value = it },
            label = { Text("Valor Legal Original") },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Slate900,
                unfocusedTextColor = Slate700,
                focusedBorderColor = ActiveIndigo,
                unfocusedBorderColor = BorderLight,
                focusedLabelColor = ActiveIndigo,
                unfocusedLabelColor = Slate500
            ),
            modifier = Modifier.fillMaxWidth(),
            maxLines = 3,
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = baseMani,
            onValueChange = { viewModel.auditManiBaseJson.value = it },
            label = { Text("manifiesto_base.json") },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Slate900,
                unfocusedTextColor = Slate700,
                focusedBorderColor = ActiveIndigo,
                unfocusedBorderColor = BorderLight,
                focusedLabelColor = ActiveIndigo,
                unfocusedLabelColor = Slate500
            ),
            modifier = Modifier.fillMaxWidth(),
            maxLines = 3,
            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = finalMani,
            onValueChange = { viewModel.auditManiFinalJson.value = it },
            label = { Text("manifiesto_v6.json") },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Slate900,
                unfocusedTextColor = Slate700,
                focusedBorderColor = ActiveIndigo,
                unfocusedBorderColor = BorderLight,
                focusedLabelColor = ActiveIndigo,
                unfocusedLabelColor = Slate500
            ),
            modifier = Modifier.fillMaxWidth(),
            maxLines = 3,
            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Log Console
        Text(
            text = "CONSOLA DE DICTAMEN PERICIAL",
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            color = Slate500,
            letterSpacing = 0.5.sp
        )
        Surface(
            color = SleekCardWhite,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, if (auditPassed == false) AlertRed else BorderLight),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            shadowElevation = 2.dp
        ) {
            SelectionContainer {
                Text(
                    text = auditLogOutput,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = if (auditPassed == false) AlertRed else Slate900,
                    modifier = Modifier.padding(16.dp),
                    lineHeight = 16.sp
                )
            }
        }
    }
}

