package com.apptrace.sample

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.apptrace.AppTrace
import com.apptrace.core.config.AppTraceConfig
import com.apptrace.core.ui.R as CoreUiR
import com.apptrace.domain.model.DbStoreType
import com.apptrace.domain.model.DbTable
import com.apptrace.domain.model.MockRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

class MainActivity : ComponentActivity() {
    private val client by lazy {
        OkHttpClient.Builder()
            .addInterceptor(AppTrace.okhttpInterceptor())
            .build()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        AppTrace.init(
            context = this,
            config = AppTraceConfig(appDomain = "dummyjson.com"),
        )
        seedDemoData()
        val statusInitial = getString(CoreUiR.string.apptrace_sample_status_initial)
        val statusCalling = getString(CoreUiR.string.apptrace_sample_status_calling)
        val statusLoggedCrash = getString(CoreUiR.string.apptrace_sample_status_logged_crash)
        val statusLoggedAnr = getString(CoreUiR.string.apptrace_sample_status_logged_anr)
        val statusLoggedEvent = getString(CoreUiR.string.apptrace_sample_status_logged_event)

        setContent {
            val scope = rememberCoroutineScope()
            var mockEnabled by remember { mutableStateOf(value = false) }
            var status by remember {
                mutableStateOf(value = statusInitial)
            }

            AppTrace.Overlay(context = this) {
                MaterialTheme {
                    Scaffold { padding ->
                        Column(
                            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(paddingValues = padding)
                                .padding(all = 16.dp),
                        ) {
                            Text(
                                text = stringResource(id = CoreUiR.string.apptrace_sample_title),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                text = status,
                                style = MaterialTheme.typography.bodyMedium
                            )

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(all = 16.dp),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(weight = 1F)
                                    ) {
                                        Text(
                                            text = stringResource(id = CoreUiR.string.apptrace_sample_mock_title),
                                            fontWeight = FontWeight.SemiBold
                                        )

                                        Text(
                                            text = stringResource(id = CoreUiR.string.apptrace_sample_mock_subtitle),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Switch(
                                        checked = mockEnabled,
                                        onCheckedChange = { enabled ->
                                            mockEnabled = enabled
                                            AppTrace.toggleMockRule(id = "demo-product-mock")
                                        },
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    scope.launch {
                                        status = statusCalling
                                        val body = withContext(context = Dispatchers.IO) {
                                            runCatching {
                                                val req = Request.Builder()
                                                    .url("https://dummyjson.com/products/1")
                                                    .build()
                                                client.newCall(request = req).execute().use { res ->
                                                    getString(
                                                        CoreUiR.string.apptrace_sample_status_http,
                                                        res.code,
                                                        res.body?.string()?.take(n = 100).orEmpty(),
                                                    )
                                                }
                                            }.getOrElse {
                                                getString(
                                                    CoreUiR.string.apptrace_sample_status_error,
                                                    it.message.orEmpty(),
                                                )
                                            }
                                        }
                                        status = body
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                            ) {
                                Text(text = stringResource(id = CoreUiR.string.apptrace_sample_action_call_product))
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        AppTrace.logCrash(
                                            throwable = IllegalStateException("Simulated checkout crash"),
                                            subtitle = "CheckoutScreen"
                                        )
                                        status = statusLoggedCrash
                                    },
                                    modifier = Modifier
                                        .weight(weight = 1F),
                                ) {
                                    Text(text = stringResource(id = CoreUiR.string.apptrace_sample_action_log_crash))
                                }
                                OutlinedButton(
                                    onClick = {
                                        AppTrace.logAnr(
                                            title = "Main thread stalled",
                                            blockedMs = 5400L,
                                            subtitle = "Prefs.commit"
                                        )
                                        status = statusLoggedAnr
                                    },
                                    modifier = Modifier
                                        .weight(weight = 1F),
                                ) {
                                    Text(text = stringResource(id = CoreUiR.string.apptrace_sample_action_log_anr))
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    AppTrace.logEvent(
                                        title = "button_clicked",
                                        subtitle = "home_screen"
                                    )
                                    status = statusLoggedEvent
                                },
                                modifier = Modifier
                                    .fillMaxWidth(),
                            ) {
                                Text(text = stringResource(id = CoreUiR.string.apptrace_sample_action_log_event))
                            }

                            Button(
                                onClick = { AppTrace.openInspector(context = this@MainActivity) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                            ) {
                                Text(text = stringResource(id = CoreUiR.string.apptrace_sample_action_open_inspector))
                            }
                        }
                    }
                }
            }
        }
    }

    private fun seedDemoData() {
        AppTrace.addMockRule(
            MockRule(
                id = "demo-product-mock",
                method = "GET",
                pathPattern = "/products/1",
                statusCode = 200,
                delayMs = 150L,
                responseBody = """{"id":1,"title":"Mocked Espresso Machine","price":199,"mocked":true}""",
                enabled = false,
            ),
        )
        AppTrace.registerDbTable(
            DbTable(
                name = "users",
                type = DbStoreType.ROOM,
                columns = listOf("id", "name", "email"),
                rows = listOf(
                    mapOf("id" to "1", "name" to "Amina", "email" to "amina@example.com"),
                    mapOf("id" to "2", "name" to "Rahim", "email" to "rahim@example.com"),
                ),
                updatedAtMillis = System.currentTimeMillis(),
            ),
        )
        AppTrace.registerDbTable(
            DbTable(
                name = "app_prefs",
                type = DbStoreType.DATA_STORE,
                columns = listOf("key", "value"),
                rows = listOf(
                    mapOf("key" to "theme", "value" to "system"),
                    mapOf("key" to "language", "value" to "en"),
                ),
                updatedAtMillis = System.currentTimeMillis(),
            ),
        )
        AppTrace.registerDbTable(
            DbTable(
                name = "auth_tokens",
                type = DbStoreType.SECURE_STORAGE,
                columns = listOf("key", "value"),
                rows = listOf(
                    mapOf(
                        "key" to "access_token",
                        "value" to "eyJhbGciOiJIUzI1NiJ9.secret"
                    )
                ),
                updatedAtMillis = System.currentTimeMillis(),
                sensitive = true,
            ),
        )
    }
}
