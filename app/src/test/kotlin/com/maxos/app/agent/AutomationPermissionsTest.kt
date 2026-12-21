package com.maxos.app.agent

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomationPermissionsTest {
    @Test
    fun everyRouterToolIsCategorizedExactlyOnceOrAlwaysAllowed() {
        val seen = mutableMapOf<String, ToolPermissionGroup>()
        ToolPermissionGroup.entries.forEach { group ->
            group.tools.forEach { tool ->
                assertFalse("Tool $tool appears in multiple groups", tool in seen)
                assertFalse("Tool $tool cannot be both grouped and always-allowed", tool in ToolPermissionGroup.ALWAYS_ALLOWED)
                assertTrue("Tool $tool is not in ToolRouter.ALL", tool in ToolRouter.ALL)
                seen[tool] = group
            }
        }
        val unmapped = ToolRouter.ALL - seen.keys - ToolPermissionGroup.ALWAYS_ALLOWED
        assertEquals("Every tool must be mapped or always-allowed", emptySet<String>(), unmapped)
    }

    @Test
    fun alwaysAllowedToolsBypassDisabledGroups() {
        val allDisabled = ToolPermissionGroup.entries.map { it.id }.toSet()
        ToolPermissionGroup.ALWAYS_ALLOWED.forEach { tool ->
            assertTrue("$tool must remain allowed", ToolPermissionGroup.isAllowed(tool, allDisabled))
        }
        assertFalse(ToolPermissionGroup.isAllowed("tap", allDisabled))
        assertFalse(ToolPermissionGroup.isAllowed("send_sms", allDisabled))
    }

    @Test
    fun safeDefaultsDisableHighImpactExternalGroups() {
        val disabled = ToolPermissionGroup.SAFE_DEFAULT_DISABLED
        assertFalse(ToolPermissionGroup.isAllowed("send_sms", disabled))
        assertFalse(ToolPermissionGroup.isAllowed("vault_fill", disabled))
        assertFalse(ToolPermissionGroup.isAllowed("code_run", disabled))
        assertTrue(ToolPermissionGroup.isAllowed("read_screen", disabled))
        assertTrue(ToolPermissionGroup.isAllowed("routine", disabled))
        assertTrue(ToolPermissionGroup.isAllowed("studio_draw", disabled))
    }

    @Test
    fun routerBlocksDisabledToolsForDirectAndOperatorCalls() = runTest {
        val phone = FakePhone()
        val clock = { testScheduler.currentTime }
        val disabled = setOf(ToolPermissionGroup.SCREEN_CONTROL.id)
        val router = ToolRouter(
            phone = phone,
            guard = realGuard(),
            broker = ConfirmationBroker(clock),
            ledger = Ledger(clock),
            scope = backgroundScope,
            isToolAllowed = { ToolPermissionGroup.isAllowed(it, disabled) }
        )

        val direct = router.execute(ToolCall("c1", "tap", Json.parseToJsonElement("""{"target":"n1"}""") as JsonObject))
        assertEquals(ToolStatus.BLOCKED, direct.status)
        assertTrue(direct.summary.contains("Tool Permissions"))

        val op = router.operatorAct("tap", Json.parseToJsonElement("""{"target":"n1"}""") as JsonObject)
        assertEquals(ToolStatus.BLOCKED, op.status)

        val status = router.execute(ToolCall("c2", "whats_happening", JsonObject(emptyMap())))
        assertEquals(ToolStatus.DONE, status.status)
        assertTrue(phone.log.isEmpty())
    }
}
