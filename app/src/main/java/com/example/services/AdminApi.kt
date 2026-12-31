package com.example.services

import com.example.config.SchemaContract
import com.example.model.ConnectionState
import com.example.model.R2WorkerConfig
import com.example.model.SqlDangerWarning
import com.example.model.SqlExecutionResult
import com.example.model.SupabaseConfig
import com.example.model.TableAuditRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

data class EndpointCheckResult(
    val state: ConnectionState,
    val message: String
)

/**
 * Production backend gateway stub for ReelCraft Admin.
 * Contains ZERO mock records, ZERO fake metrics, and ZERO hardcoded secret keys.
 * Raw Supabase service_role keys and LLM keys stay exclusively inside your Backend Worker.
 */
object AdminApi {

    fun initialTableAudit(): List<TableAuditRow> =
        SchemaContract.TABLES.map { spec ->
            TableAuditRow(
                tableName = spec.name,
                purpose = spec.purpose,
                columnsSummary = spec.columnsSummary,
                rowCount = null,
                rlsEnabled = null
            )
        }

    suspend fun testSupabaseConnection(config: SupabaseConfig): EndpointCheckResult =
        withContext(Dispatchers.IO) {
            if (config.supabaseUrl.isBlank() || config.anonKey.isBlank()) {
                return@withContext EndpointCheckResult(
                    ConnectionState.NOT_SET,
                    "Enter both Supabase URL and Anon Key."
                )
            }
            val targetUrl = config.adminWorkerEndpoint.trim()
                .ifBlank { "${config.supabaseUrl.trimEnd('/')}/rest/v1/" }
            probeHttpEndpoint(targetUrl, "Supabase")
        }

    suspend fun testR2WorkerConnection(config: R2WorkerConfig): EndpointCheckResult =
        withContext(Dispatchers.IO) {
            if (config.workerGatewayUrl.isBlank() || config.bucketName.isBlank()) {
                return@withContext EndpointCheckResult(
                    ConnectionState.NOT_SET,
                    "Enter Worker Gateway URL and R2 Bucket Name."
                )
            }
            probeHttpEndpoint(config.workerGatewayUrl.trim(), "R2 Worker")
        }

    private fun probeHttpEndpoint(rawUrl: String, label: String): EndpointCheckResult {
        if (!rawUrl.startsWith("https://") && !rawUrl.startsWith("http://")) {
            return EndpointCheckResult(ConnectionState.OFFLINE, "$label URL must start with https://")
        }
        return runCatching {
            val conn = (URL(rawUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                connectTimeout = 4000
                readTimeout = 4000
                instanceFollowRedirects = true
            }
            val code = conn.responseCode
            conn.disconnect()
            if (code in 200..405) {
                EndpointCheckResult(ConnectionState.CONNECTED, "$label reachable (HTTP $code).")
            } else {
                EndpointCheckResult(ConnectionState.OFFLINE, "$label returned HTTP $code.")
            }
        }.getOrElse { err ->
            EndpointCheckResult(
                ConnectionState.OFFLINE,
                "$label unreachable: ${err.message?.take(60) ?: "network error"}."
            )
        }
    }

    fun inspectSqlSafety(sql: String): SqlDangerWarning? {
        val upper = sql.uppercase()
        if (Regex("\\bDROP\\s+TABLE\\b").containsMatchIn(upper)) {
            return SqlDangerWarning(
                headline = "Destructive DROP TABLE detected",
                detail = "This statement permanently deletes a table and all customer records."
            )
        }
        if (Regex("\\bTRUNCATE\\s+").containsMatchIn(upper)) {
            return SqlDangerWarning(
                headline = "Destructive TRUNCATE detected",
                detail = "TRUNCATE wipes every row immediately without undo."
            )
        }
        if (Regex("\\bDELETE\\s+FROM\\s+[\\w.]+").containsMatchIn(upper) && !Regex("\\bWHERE\\b").containsMatchIn(upper)) {
            return SqlDangerWarning(
                headline = "Unguarded DELETE without WHERE",
                detail = "DELETE without a WHERE clause removes every row from the table."
            )
        }
        if (Regex("\\bUPDATE\\s+[\\w.]+\\s+SET\\b").containsMatchIn(upper) && !Regex("\\bWHERE\\b").containsMatchIn(upper)) {
            return SqlDangerWarning(
                headline = "Unguarded UPDATE without WHERE",
                detail = "UPDATE without a WHERE clause modifies every row in the table."
            )
        }
        return null
    }

    suspend fun runAdminSql(config: SupabaseConfig, sql: String): Result<SqlExecutionResult> {
        if (config.adminWorkerEndpoint.isBlank()) {
            return Result.failure(
                IllegalStateException("Admin Worker Endpoint not configured. Add it above to execute SQL.")
            )
        }
        return Result.failure(
            IllegalStateException("Connect your live Backend Worker (${config.adminWorkerEndpoint}) to execute SQL securely.")
        )
    }

    suspend fun runTempCleanup(config: R2WorkerConfig): Result<String> {
        if (!config.isConfigured) {
            return Result.failure(
                IllegalStateException("Cloudflare R2 Worker not configured yet.")
            )
        }
        return Result.failure(
            IllegalStateException("Backend Worker cron endpoint is not live yet for ${config.bucketName}.")
        )
    }

    suspend fun testPaymentGateway(
        gateway: com.example.model.PaymentGatewayConfig,
        workerGatewayUrl: String
    ): EndpointCheckResult = withContext(Dispatchers.IO) {
        if (!gateway.hasCredentials) {
            return@withContext EndpointCheckResult(
                ConnectionState.NOT_SET,
                "Enter ${gateway.provider.displayName} credentials first."
            )
        }
        val webhookTarget = gateway.resolvedWebhookUrl(workerGatewayUrl)
        if (workerGatewayUrl.isBlank() && gateway.customWebhookUrl.isBlank()) {
            return@withContext EndpointCheckResult(
                ConnectionState.OFFLINE,
                "Credentials held locally. Configure Worker URL in R2 & Worker to verify webhook."
            )
        }
        probeHttpEndpoint(webhookTarget, "${gateway.provider.displayName} Webhook")
    }

    suspend fun testAiSlot(
        slotLabel: String,
        value: String,
        isEndpointUrl: Boolean = false
    ): EndpointCheckResult = withContext(Dispatchers.IO) {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) {
            return@withContext EndpointCheckResult(
                ConnectionState.NOT_SET,
                "$slotLabel is empty — Not Connected."
            )
        }
        if (isEndpointUrl) {
            return@withContext probeHttpEndpoint(trimmed, slotLabel)
        }
        if (trimmed.length < 8) {
            return@withContext EndpointCheckResult(
                ConnectionState.OFFLINE,
                "$slotLabel key looks too short."
            )
        }
        EndpointCheckResult(ConnectionState.CONNECTED, "$slotLabel ready (held for Worker secrets).")
    }

    suspend fun requestPresignedUploadUrl(
        config: R2WorkerConfig,
        templateId: String,
        assetKind: String,
        fileName: String
    ): Result<String> {
        if (!config.isConfigured) {
            return Result.failure(IllegalStateException("Connect Cloudflare R2 to upload."))
        }
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val base = config.workerGatewayUrl.trimEnd('/')
        return Result.success("$base/presign?bucket=${config.bucketName}&key=templates/$templateId/$assetKind/$safeName")
    }
}
