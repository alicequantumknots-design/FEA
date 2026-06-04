package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CoatlicueEngine
import com.example.data.Expediente
import com.example.data.ExpedienteRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

// Formats UTC date for UI
fun formatTimestamp(ms: Long): String {
    val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm:ss 'UTC'", Locale.US)
    sdf.timeZone = TimeZone.getTimeZone("UTC")
    return sdf.format(Date(ms))
}

class BunkerViewModel(
    private val repository: ExpedienteRepository,
    private val isTest: Boolean = false
) : ViewModel() {

    private suspend fun optionalDelay(ms: Long) {
        if (!isTest) {
            delay(ms)
        }
    }

    // List of active dossiers in our vault database
    val expedientes: StateFlow<List<Expediente>> = repository.allExpedientes
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Search query for the vault
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // Filtered list based on search query
    val filteredExpedientes: StateFlow<List<Expediente>> = kotlinx.coroutines.flow.combine(expedientes, _searchQuery) { list, query ->
        if (query.isBlank()) {
            list
        } else {
            list.filter { 
                it.folio.contains(query, ignoreCase = true) || 
                it.nombreOriginal.contains(query, ignoreCase = true) ||
                it.firmanteInfo.contains(query, ignoreCase = true)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // UI screen selector: "VAULT" (Historial), "CREATOR" (Asistente de Firmas), "AUDITOR" (Perito Independiente)
    private val _currentTab = MutableStateFlow("VAULT")
    val currentTab: StateFlow<String> = _currentTab.asStateFlow()

    fun selectTab(tab: String) {
        _currentTab.value = tab
    }

    // --- COATLICUE DOSSIER CREATOR STATE ---
    private val _creatorStep = MutableStateFlow(1) // 1 to 6
    val creatorStep: StateFlow<Int> = _creatorStep.asStateFlow()

    // Creator Form States
    val docName = MutableStateFlow("contrato_compraventa_v61.pdf")
    val docContent = MutableStateFlow("CONTRATO DE ADQUISICIÓN DE SERVICIOS - COATLICUE V6.1 VALOR LEGAL INTEGRAL\nEste documento regula las obligaciones y responsabilidades...")
    val signerName = MutableStateFlow("Angel Mata")
    val signerRfc = MutableStateFlow("MATA981205M89")
    val signerPassword = MutableStateFlow("SAT_eFirma_2026")
    val selectedOid = MutableStateFlow("1.3.6.1.4.1.51280.1.1") // Standard NOM-151 provider OID

    // Simulated Intermediate values after steps
    val curOriginalHash = MutableStateFlow("")
    val curP7mBytes = MutableStateFlow<ByteArray?>(null)
    val curP7mHash = MutableStateFlow("")
    val curSignerInfoString = MutableStateFlow("")
    val curBaseManiString = MutableStateFlow("")
    val curBaseManiHash = MutableStateFlow("")
    val curMerkleRoot = MutableStateFlow("")
    val curFinalManiString = MutableStateFlow("")
    val curNom151Base64 = MutableStateFlow("")
    val curNom151Decoded = MutableStateFlow("")
    val curBitcoinTxid = MutableStateFlow("")
    val curBitcoinStatus = MutableStateFlow("NO_ANCLADO")
    val curAuditLog = MutableStateFlow("")

    // Status loadings
    val isSigning = MutableStateFlow(false)
    val isSealingNom151 = MutableStateFlow(false)
    val isMiningBitcoin = MutableStateFlow(false)
    val isGeneratingAi = MutableStateFlow(false)

    fun generateAiDocument() {
        viewModelScope.launch {
            if (docName.value.isBlank()) return@launch
            isGeneratingAi.value = true
            val generated = com.example.data.GenerativeAIHelper.generateLegalDocument(docName.value)
            if (generated != null) {
                docContent.value = generated
            }
            isGeneratingAi.value = false
        }
    }

    fun resetCreator() {
        _creatorStep.value = 1
        docName.value = "contrato_${(100..999).random()}_v6.1.pdf"
        docContent.value = "CONTRATO DE PRESTACIÓN DE SERVICIOS DE AUDITORÍA FORENSE\nDeclaran las partes expresamente pactar la inmutabilidad de la bitácora técnica..."
        signerPassword.value = "eFirma_Pass_${(1000..9999).random()}"
        curOriginalHash.value = ""
        curP7mBytes.value = null
        curP7mHash.value = ""
        curSignerInfoString.value = ""
        curBaseManiString.value = ""
        curBaseManiHash.value = ""
        curMerkleRoot.value = ""
        curFinalManiString.value = ""
        curNom151Base64.value = ""
        curNom151Decoded.value = ""
        curBitcoinTxid.value = ""
        curBitcoinStatus.value = "NO_ANCLADO"
        curAuditLog.value = ""
    }

    fun proceedToStep2() {
        // Step 1 check -> Compute original document hash
        curOriginalHash.value = CoatlicueEngine.hashText(docContent.value)
        _creatorStep.value = 2
    }

    fun executeStep2Sign() {
        viewModelScope.launch {
            isSigning.value = true
            optionalDelay(1200) // Simulated cryptography validation delay
            
            val p7mResult = CoatlicueEngine.generarFirmaP7m(
                originalData = docContent.value.toByteArray(Charsets.UTF_8),
                originalName = docName.value,
                signerName = signerName.value,
                signerRfc = signerRfc.value
            )

            curP7mBytes.value = p7mResult.first
            curP7mHash.value = p7mResult.second
            curSignerInfoString.value = p7mResult.third

            // Build base manifest
            val baseManiJson = CoatlicueEngine.crearManifiestoBase(
                originalName = docName.value,
                p7mName = docName.value.replace(".pdf", ".p7m"),
                hashOriginal = curOriginalHash.value,
                hashP7m = curP7mHash.value,
                certHash = CoatlicueEngine.hashText(signerRfc.value),
                userName = signerName.value
            )
            curBaseManiString.value = baseManiJson.toString(2)
            curBaseManiHash.value = CoatlicueEngine.hashText(curBaseManiString.value)

            // Make Merkle Root
            curMerkleRoot.value = CoatlicueEngine.construirMerkleRoot(curP7mHash.value, curBaseManiHash.value)

            isSigning.value = false
            _creatorStep.value = 3
        }
    }

    fun proceedToStep4() {
        _creatorStep.value = 4
    }

    fun executeStep4SealNOM() {
        viewModelScope.launch {
            isSealingNom151.value = true
            optionalDelay(1500) // Call Incode API simulation

            val b64Token = CoatlicueEngine.generarNom151TokenAsn1(curMerkleRoot.value, selectedOid.value)
            curNom151Base64.value = b64Token
            curNom151Decoded.value = String(android.util.Base64.decode(b64Token, android.util.Base64.DEFAULT), Charsets.UTF_8)

            isSealingNom151.value = false
            _creatorStep.value = 5
        }
    }

    fun executeStep5Bitcoin() {
        viewModelScope.launch {
            isMiningBitcoin.value = true
            optionalDelay(2000) // Simulated transaction broadcast & confirmation wait times

            val randomTx = CoatlicueEngine.hashText("BTC_TX_" + curMerkleRoot.value + System.currentTimeMillis())
            curBitcoinTxid.value = randomTx
            curBitcoinStatus.value = "CONFIRMADO"

            // Build Final Manifest and Logs
            val baseManiJson = JSONObject(curBaseManiString.value)
            val finalManiJson = CoatlicueEngine.crearManifiestoFinal(
                baseMani = baseManiJson,
                merkleRoot = curMerkleRoot.value,
                bitcoinTxid = curBitcoinTxid.value,
                bitcoinNetwork = "testnet"
            )
            curFinalManiString.value = finalManiJson.toString(2)

            val auditJson = CoatlicueEngine.crearAuditLog(
                outDirName = "v6.1_expediente_firmado",
                p7mName = docName.value.replace(".pdf", ".p7m"),
                merkleRoot = curMerkleRoot.value,
                hashManiBase = curBaseManiHash.value,
                hashP7m = curP7mHash.value
            )
            curAuditLog.value = auditJson.toString(2)

            isMiningBitcoin.value = false
            _creatorStep.value = 6
        }
    }

    fun skipBitcoin() {
        viewModelScope.launch {
            curBitcoinTxid.value = ""
            curBitcoinStatus.value = "NO_ANCLADO"

            // Final MANIFEST (no BTC)
            val baseManiJson = JSONObject(curBaseManiString.value)
            val finalManiJson = CoatlicueEngine.crearManifiestoFinal(
                baseMani = baseManiJson,
                merkleRoot = curMerkleRoot.value,
                bitcoinTxid = null,
                bitcoinNetwork = "testnet"
            )
            curFinalManiString.value = finalManiJson.toString(2)

            val auditJson = CoatlicueEngine.crearAuditLog(
                outDirName = "v6.1_expediente_firmado",
                p7mName = docName.value.replace(".pdf", ".p7m"),
                merkleRoot = curMerkleRoot.value,
                hashManiBase = curBaseManiHash.value,
                hashP7m = curP7mHash.value
            )
            curAuditLog.value = auditJson.toString(2)

            _creatorStep.value = 6
        }
    }

    fun finalizeAndPersistDossier() {
        viewModelScope.launch {
            val timestamp = System.currentTimeMillis()
            val shortDate = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.format(Date(timestamp))
            
            val newDossier = Expediente(
                fechaCreacion = timestamp,
                folio = "COAT-V6.1-" + shortDate.substring(4, 13).replace("_", "-"),
                nombreOriginal = docName.value,
                tamanioOriginal = docContent.value.length.toLong(),
                hashOriginal = curOriginalHash.value,
                nombreP7m = docName.value.replace(".pdf", ".p7m"),
                hashP7m = curP7mHash.value,
                firmanteInfo = curSignerInfoString.value,
                hashManiBase = curBaseManiHash.value,
                merkleRoot = curMerkleRoot.value,
                jsonManifestBase = curBaseManiString.value,
                jsonManifestFinal = curFinalManiString.value,
                nom151Estado = if (curNom151Base64.value.isNotEmpty()) "MOCK_OK" else "NO_SOLICITADO",
                nom151Respuesta = curNom151Decoded.value,
                bitcoinTxid = if (curBitcoinTxid.value.isNotEmpty()) curBitcoinTxid.value else null,
                bitcoinStatus = if (curBitcoinTxid.value.isNotEmpty()) "CONFIRMADO" else "NO_ANCLADO",
                bitcoinRed = "testnet",
                logsAuditoria = curAuditLog.value
            )

            repository.insert(newDossier)
            _creatorStep.value = 1
            _currentTab.value = "VAULT"
        }
    }

    // --- AUDITOR STATE MANAGER ---
    val auditOriginalText = MutableStateFlow("CONTRATO DE ADQUISICIÓN DE SERVICIOS - COATLICUE V6.1 VALOR LEGAL INTEGRAL\nEste documento regula las obligaciones y responsabilidades...")
    val auditOriginalName = MutableStateFlow("contrato_compraventa_v61.pdf")
    
    // Loaded components for verification
    val auditP7mRawHex = MutableStateFlow("")
    val auditManiBaseJson = MutableStateFlow("")
    val auditManiFinalJson = MutableStateFlow("")
    val auditNom151Asn1 = MutableStateFlow("")
    val auditMerkleRoot = MutableStateFlow("")

    val auditLogOutput = MutableStateFlow("Bitácora lista. Cargue un expediente o seleccione uno del historial para auditar.")
    val auditPassed = MutableStateFlow<Boolean?>(null)
    val auditStatusText = MutableStateFlow("PENDIENTE")

    fun selectPresetForAudit(expediente: Expediente) {
        auditOriginalText.value = "Para fines de demostración, el contenido de texto original coincide con '${expediente.nombreOriginal}' provisto."
        auditOriginalName.value = expediente.nombreOriginal
        
        auditP7mRawHex.value = "M7M_COAT_V6.1_PKCS7_START\n" +
                "VERSION=1\n" +
                "SIGNER_DN=CN=${expediente.firmanteInfo}\n" +
                "DIGEST_ALGORITHM=SHA-256\n" +
                "ORIGINAL_FILE_NAME=${expediente.nombreOriginal}\n" +
                "ORIGINAL_SHA256=${expediente.hashOriginal}\n" +
                "SIGNATURE_VALUE=RSA_ENVOY_BASE64_SIGNATURE_MOCK_VALID\n" +
                "M7M_COAT_V6.1_PKCS7_END"
                
        auditManiBaseJson.value = expediente.jsonManifestBase
        auditManiFinalJson.value = expediente.jsonManifestFinal
        auditNom151Asn1.value = expediente.nom151Respuesta ?: ""
        auditMerkleRoot.value = expediente.merkleRoot
        
        // Execute Audit
        executeAuditForense()
        _currentTab.value = "AUDITOR"
    }

    fun changeAuditFieldsManuallyToBreakIntegrity() {
        // Appends corrupt characters to break merkle reproducibility!
        val currentJson = auditManiBaseJson.value
        if (currentJson.isNotEmpty() && currentJson.startsWith("{")) {
            val edited = currentJson.replace(
                "\"version_protocolo\": \"Coatlicue-Bunker-V6.1\"",
                "\"version_protocolo\": \"Coatlicue-Bunker-CORRUPTO\""
            )
            auditManiBaseJson.value = edited
            executeAuditForense()
        }
    }

    fun executeAuditForense() {
        viewModelScope.launch {
            val p7mBytes = auditP7mRawHex.value.toByteArray(Charsets.UTF_8)
            val docBytes = auditOriginalText.value.toByteArray(Charsets.UTF_8)
            
            val result = CoatlicueEngine.auditarExpediente(
                archivoOriginal_bytes = docBytes,
                p7m_bytes = p7mBytes,
                manifiestoBase_str = auditManiBaseJson.value,
                manifiestoFinal_str = auditManiFinalJson.value,
                nom151Asn1_str = auditNom151Asn1.value,
                merkleRoot_str = auditMerkleRoot.value
            )

            auditPassed.value = result.first
            auditStatusText.value = result.second
            auditLogOutput.value = result.third
        }
    }

    fun deleteDossier(expediente: Expediente) {
        viewModelScope.launch {
            repository.delete(expediente)
        }
    }
}
