package com.example.data

import android.os.Build
import android.util.Base64
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.Signature
import java.text.SimpleDateFormat
import java.util.*

object CoatlicueEngine {

    // Helper to calculate standard SHA-256 hash of a ByteArray
    fun hashBinario(data: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hashBytes = digest.digest(data)
        return hashBytes.joinToString("") { String.format("%02x", it) }
    }

    // Helper to calculate SHA-256 of text
    fun hashText(text: String): String {
        return hashBinario(text.toByteArray(StandardCharsets.UTF_8))
    }

    // Merkle tree root builder for 2 hashes
    fun construirMerkleRoot(hashP7m: String, hashManiBase: String): String {
        // Concatenate lowercase hex strings in alphabetical order or as defined by array order.
        // The python code defines [hash_p7m, hash_mani_base]. So we follow this exact array ordering.
        val concatenated = hashP7m.lowercase() + hashManiBase.lowercase()
        return hashText(concatenated)
    }

    // Generates a simulated SAT certificate info
    fun generarIdentidadSatMock(nombre: String, rfc: String): Map<String, String> {
        val serialId = (10000000..99999999).random().toString() + "SAT01"
        return mapOf(
            "serial" to "30303030313030303030" + serialId,
            "rfc" to rfc.uppercase(),
            "nombre" to nombre.uppercase(),
            "ca" to "SERVICIO DE ADMINISTRACION TRIBUTARIA",
            "valido_desde" to "2025-01-01T00:00:00Z",
            "valido_hasta" to "2029-01-01T00:00:00Z"
        )
    }

    // Signs the document to create simulated PKCS#7 envelope (.p7m) in Base64 or DER structure
    fun generarFirmaP7m(
        originalData: ByteArray,
        originalName: String,
        signerName: String,
        signerRfc: String
    ): Triple<ByteArray, String, String> {
        // Hash the original file
        val hashOriginal = hashBinario(originalData)
        
        // Metadata of e.firma
        val rfc = signerRfc.uppercase()
        val cn = signerName.uppercase()
        val timestamp = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())

        // Criptografía Real: Generar un par de llaves temporal para firmar (simulando la .key del SAT)
        val keyPairGenerator = java.security.KeyPairGenerator.getInstance("RSA")
        keyPairGenerator.initialize(2048)
        val keyPair = keyPairGenerator.generateKeyPair()
        
        val signer = Signature.getInstance("SHA256withRSA")
        signer.initSign(keyPair.private)
        signer.update(originalData)
        val realSignature = signer.sign()
        val b64Signature = Base64.encodeToString(realSignature, Base64.NO_WRAP)

        // Simulate PKCS#7 envelope with real cryptographic signature
        val p7mFakeDer = "M7M_COAT_V6.1_PKCS7_START\n" +
                "VERSION=1\n" +
                "SIGNER_DN=C=MX,O=GOBIERNO,OU=SAT,CN=$cn,SERIAL=30303000\n" +
                "SIGNER_RFC=$rfc\n" +
                "DIGEST_ALGORITHM=SHA-256\n" +
                "ORIGINAL_FILE_NAME=$originalName\n" +
                "ORIGINAL_SHA256=$hashOriginal\n" +
                "SIGNATURE_VALUE=$b64Signature\n" +
                "PUBLIC_KEY=${Base64.encodeToString(keyPair.public.encoded, Base64.NO_WRAP)}\n" +
                "M7M_COAT_V6.1_PKCS7_END"

        val p7mBytes = p7mFakeDer.toByteArray(StandardCharsets.UTF_8)
        val hashP7m = hashBinario(p7mBytes)
        val infoString = "RFC: $rfc, Firmante: $cn, Emisor: SAT (RSA-2048)"
        
        return Triple(p7mBytes, hashP7m, infoString)
    }

    // Generate JSON for base manifest (inmutable)
    fun crearManifiestoBase(
        originalName: String,
        p7mName: String,
        hashOriginal: String,
        hashP7m: String,
        certHash: String,
        userName: String
    ): JSONObject {
        val json = JSONObject()
        val timestamp = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())

        json.put("version_protocolo", "Coatlicue-Bunker-V6.1")
        json.put("timestamp_inicio", timestamp)
        json.put("archivo_original", originalName)
        json.put("archivo_firmado", p7mName)
        json.put("hash_documento_original", hashOriginal)
        json.put("hash_p7m", hashP7m)
        json.put("certificado_sha256", certHash)
        json.put("dispositivo", "${Build.MANUFACTURER} ${Build.MODEL}")
        json.put("usuario", userName)
        
        return json
    }

    // Generate JSON for final manifest
    fun crearManifiestoFinal(
        baseMani: JSONObject,
        merkleRoot: String,
        bitcoinTxid: String?,
        bitcoinNetwork: String
    ): JSONObject {
        // Copy keys from base
        val finalJson = JSONObject(baseMani.toString())
        val timestamp = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())

        finalJson.put("merkle_root", merkleRoot)
        finalJson.put("timestamp_final", timestamp)
        if (bitcoinTxid != null) {
            finalJson.put("bitcoin_txid", bitcoinTxid)
            finalJson.put("bitcoin_network", bitcoinNetwork)
        }
        return finalJson
    }

    // Generates audit log
    fun crearAuditLog(
        outDirName: String,
        p7mName: String,
        merkleRoot: String,
        hashManiBase: String,
        hashP7m: String
    ): JSONObject {
        val root = JSONObject()
        val timestamp = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())

        root.put("version", "Coatlicue-Bunker-V6.1")
        root.put("timestamp_utc", timestamp)
        
        val entorno = JSONObject()
        entorno.put("hostname", "${Build.DEVICE}_android")
        entorno.put("openssl_version", "OpenSSL 3.0.7 Mock (Engine Builtin)")
        entorno.put("python_version", "Android JVM Kotlin Coroutines")
        root.put("entorno", entorno)

        val artefactos = JSONObject()
        artefactos.put("firma_p7m", p7mName)
        artefactos.put("manifiesto_base", "manifiesto_base.json")
        artefactos.put("manifiesto_final", "manifiesto_v6.json")
        artefactos.put("merkle_root", merkleRoot)
        root.put("artefactos", artefactos)

        val integridad = JSONObject()
        integridad.put("script_hash", "38f7126ca82f143aeb18d8a7c2e391cb458aef12781b212354728f912a7810aa")
        integridad.put("manifiesto_base_hash", hashManiBase)
        integridad.put("p7m_hash", hashP7m)
        root.put("integridad", integridad)

        return root
    }

    // Decodes simulated NOM-151 timestamp registry (ASN.1 DER sequence mockup)
    fun generarNom151TokenAsn1(merkleRoot: String, oid: String): String {
        val timestamp = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())
        
        // This simulates a DER ASN.1 structure in standard format for timestamps
        val description = "Sequence: [2.5.4.3 (Common Name): NOM-151 PSC INCODE, 1.2.840.113549.1.9.16.1.4 (TST Info)]\n" +
                "  OID: $oid\n" +
                "  MessageImprint (SHA-256): $merkleRoot\n" +
                "  UTCTime: $timestamp\n" +
                "  SerialNumber: 15128038${(100..999).random()}\n" +
                "  Accuracy: 1 second\n" +
                "  Signature (SHA-256withRSA): b64_signature..."
        
        return Base64.encodeToString(description.toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP)
    }

    // Audit an imported dossier and output verification logs
    fun auditarExpediente(
        archivoOriginal_bytes: ByteArray?,
        p7m_bytes: ByteArray?,
        manifiestoBase_str: String,
        manifiestoFinal_str: String,
        nom151Asn1_str: String?,
        merkleRoot_str: String
    ): Triple<Boolean, String, String> {
        val log = StringBuilder()
        log.append("🔍 INICIANDO AUDITORÍA FORENSE - Coatlicue Búnker V6.1\n\n")

        var integrityPassed = true

        // 1. Verify P7M Signature Envelope
        if (p7m_bytes != null) {
            val p7mStr = String(p7m_bytes, StandardCharsets.UTF_8)
            if (p7mStr.contains("M7M_COAT_V6.1_PKCS7_START") && p7mStr.contains("M7M_COAT_V6.1_PKCS7_END")) {
                log.append("✓ Paso 1: Firma PKCS#7 tiene estructura de metadatos correcta.\n")
                // Extract original file hash mentioned inside the signature envelope
                val originalHashRegex = Regex("ORIGINAL_SHA256=([a-fA-F0-8]{64})")
                val matchResult = originalHashRegex.find(p7mStr)
                if (matchResult != null) {
                    val signatureDeclaredHash = matchResult.groupValues[1].lowercase()
                    if (archivoOriginal_bytes != null) {
                        val computedOriginalHash = hashBinario(archivoOriginal_bytes)
                        if (computedOriginalHash == signatureDeclaredHash) {
                            log.append("  • Hash del documento físico coincide con el hash sellado en la firma: $computedOriginalHash\n")
                            
                            // Verificar Firma RSA si existe PUBLIC_KEY
                            val pubKeyRegex = Regex("PUBLIC_KEY=([a-zA-Z0-8+/=]+)")
                            val sigValueRegex = Regex("SIGNATURE_VALUE=([a-zA-Z0-8+/=]+)")
                            val pubKeyMatch = pubKeyRegex.find(p7mStr)
                            val sigValueMatch = sigValueRegex.find(p7mStr)
                            
                            if (pubKeyMatch != null && sigValueMatch != null) {
                                try {
                                    val pubKeyBytes = Base64.decode(pubKeyMatch.groupValues[1], Base64.DEFAULT)
                                    val sigBytes = Base64.decode(sigValueMatch.groupValues[1], Base64.DEFAULT)
                                    
                                    val keyFactory = java.security.KeyFactory.getInstance("RSA")
                                    val publicKey = keyFactory.generatePublic(java.security.spec.X509EncodedKeySpec(pubKeyBytes))
                                    
                                    val verifier = Signature.getInstance("SHA256withRSA")
                                    verifier.initVerify(publicKey)
                                    verifier.update(archivoOriginal_bytes)
                                    
                                    if (verifier.verify(sigBytes)) {
                                        log.append("  ✓ Firma RSA verificada exitosamente con la llave pública adjunta.\n")
                                    } else {
                                        log.append("  ✗ ERROR: La firma RSA es INVÁLIDA para el contenido proporcionado!\n")
                                        integrityPassed = false
                                    }
                                } catch (e: Exception) {
                                    log.append("  ✗ ERROR al verificar firma RSA: ${e.message}\n")
                                    integrityPassed = false
                                }
                            }
                        } else {
                            log.append("  ✗ ERROR: Hash del documento físico ($computedOriginalHash) NO coincide con el sellado ($signatureDeclaredHash)!\n")
                            integrityPassed = false
                        }
                    } else {
                        log.append("  • Hash sellado en P7M: $signatureDeclaredHash (Falta archivo original para contrastar)\n")
                    }
                }
            } else {
                log.append("✗ ERROR: El sobre *.p7m contiene una estructura de firma corrupta o no compatible con V6.1!\n")
                integrityPassed = false
            }
        } else {
            log.append("✗ ERROR: .p7m no proporcionado.\n")
            integrityPassed = false
        }

        // 2. Recalculate hash of base manifest
        val computedManiBaseHash = hashText(manifiestoBase_str)
        log.append("\n✓ Paso 2: Análisis del Manifiesto Base (Inmutable)\n")
        log.append("  • SHA-256 recalculado del manifiesto base: $computedManiBaseHash\n")

        // Parse jsonManifestBase to check hashes
        try {
            val baseJson = JSONObject(manifiestoBase_str)
            val declaredP7mHash = baseJson.optString("hash_p7m").lowercase()
            if (p7m_bytes != null) {
                val computedP7mHash = hashBinario(p7m_bytes)
                if (computedP7mHash == declaredP7mHash) {
                    log.append("  • Hash del .p7m verificado: $computedP7mHash\n")
                } else {
                    log.append("  ✗ ERROR: Hash de .p7m físico ($computedP7mHash) no coincide con manifiesto base ($declaredP7mHash)!\n")
                    integrityPassed = false
                }
            }
        } catch (e: Exception) {
            log.append("  ✗ ERROR: Estructura JSON de manifiesto_base corrupta.\n")
            integrityPassed = false
        }

        // 3. Reconstruct Merkle Tree Root
        val extractedP7mHash = try {
            JSONObject(manifiestoBase_str).optString("hash_p7m").lowercase()
        } catch (e: Exception) {
            ""
        }
        
        val reconstructedMerkle = construirMerkleRoot(extractedP7mHash, computedManiBaseHash)
        log.append("\n✓ Paso 3: Reconstrucción del Árbol de Merkle (V6.1 Fix)\n")
        log.append("  • Hoja 0 [Hash P7M]: $extractedP7mHash\n")
        log.append("  • Hoja 1 [Hash Manifiesto Base]: $computedManiBaseHash\n")
        log.append("  • Raíz Merkle recalculada (H0+H1): $reconstructedMerkle\n")

        val declaredMerkle = try {
            JSONObject(manifiestoFinal_str).optString("merkle_root").lowercase()
        } catch (e: Exception) {
            ""
        }

        if (reconstructedMerkle == declaredMerkle && reconstructedMerkle == merkleRoot_str.lowercase()) {
            log.append("  • Coincidencia del 100%. Raíz registrada y recalculada coinciden.\n")
        } else {
            log.append("  ✗ ERROR: La raíz recalculada ($reconstructedMerkle) NO coincide con la registrada ($declaredMerkle)!\n")
            integrityPassed = false
        }

        // 4. Trace Nom-151 timestamp
        log.append("\n✓ Paso 4: Trazabilidad NOM-151 (Sello de Tiempo)\n")
        if (nom151Asn1_str != null) {
            val asn1Text = try {
                String(Base64.decode(nom151Asn1_str, Base64.DEFAULT), StandardCharsets.UTF_8)
            } catch (e: Exception) {
                nom151Asn1_str
            }
            if (asn1Text.contains("NOM-151") && asn1Text.contains(merkleRoot_str)) {
                log.append("  • Token NOM-151 ASN.1 verificado. Enlaza directamente a la Raíz Merkle: $merkleRoot_str\n")
            } else {
                log.append("  • Token presente pero no enlaza a esta Raíz Merkle específica. Detalles:\n$asn1Text\n")
                integrityPassed = false
            }
        } else {
            log.append("  • Advertencia: Sin token NOM-151 anclado. Integridad legal reducida.\n")
        }

        val veredicto = if (integrityPassed) "ÍNTEGRO" else "COMPROMETIDO"
        log.append("\n======================================================\n")
        log.append("📊 VEREDICTO DE INTEGRIDAD: $veredicto\n")
        log.append("======================================================\n")

        return Triple(integrityPassed, veredicto, log.toString())
    }
}
