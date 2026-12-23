package com.apptrace.core.ui.components

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.MockRule
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(value = AndroidJUnit4::class)
class MockRuleEditorFormContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Composable
    private fun EditorContent(
        existingRule: MockRule,
        palette: AppTracePalette,
        onSave: (MockRule) -> Unit,
    ) {
        val state = rememberMockRuleEditorFormState(existingRule = existingRule)
        Column {
            MockRuleEditorFormContent(existingRule = existingRule, palette = palette, state = state)
            MockRuleEditorActions(
                existingRule = existingRule,
                palette = palette,
                state = state,
                onDismiss = {},
                onSave = onSave,
                modifier = Modifier,
            )
        }
    }

    @Test
    fun applyPayload_normalizesMalformedJson_andSavesNormalizedResponse() {
        var savedRule: MockRule? = null
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val applyPayloadLabel = context.getString(R.string.apptrace_mock_apply_payload_to_response)
        val updateRuleLabel = context.getString(R.string.apptrace_update_rule)

        composeRule.setContent {
            AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
                EditorContent(
                    existingRule = MockRule(
                        id = "rule-1",
                        method = "GET",
                        pathPattern = "/demo",
                        statusCode = 200,
                        delayMs = 0L,
                        responseBody = "{foo:'bar',}",
                    ),
                    palette = LocalAppTracePalette.current,
                    onSave = { rule -> savedRule = rule },
                )
            }
        }

        composeRule.onNodeWithText(text = applyPayloadLabel).performClick()
        composeRule.onNodeWithText(text = updateRuleLabel).performClick()

        assertNotNull(savedRule)
        val parsed = JSONObject(savedRule!!.responseBody)
        assertEquals("bar", parsed.getString("foo"))
    }

    @Test
    fun saveRule_wrapsUnrecoverableBrokenJsonPayload() {
        var savedRule: MockRule? = null
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val updateRuleLabel = context.getString(R.string.apptrace_update_rule)

        composeRule.setContent {
            AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
                EditorContent(
                    existingRule = MockRule(
                        id = "rule-2",
                        method = "POST",
                        pathPattern = "/broken",
                        statusCode = 200,
                        delayMs = 0L,
                        responseBody = "{invalid:",
                    ),
                    palette = LocalAppTracePalette.current,
                    onSave = { rule -> savedRule = rule },
                )
            }
        }

        composeRule.onNodeWithText(text = updateRuleLabel).performClick()

        assertNotNull(savedRule)
        val wrapped = JSONObject(savedRule!!.responseBody)
        assertEquals(false, wrapped.getBoolean("success"))
        assertEquals("{invalid:", wrapped.getString("raw"))
    }
}
