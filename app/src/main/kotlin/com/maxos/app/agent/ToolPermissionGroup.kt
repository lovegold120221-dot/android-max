package com.maxos.app.agent

/** Risk classification displayed in the Tool Execution Permissions UI. */
enum class ToolRisk(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High")
}

/**
 * User-configurable tool permission groups mapped directly to [ToolRouter.ALL].
 * Core safety/session tools (`end_session`, `confirm_action`, `whats_happening`,
 * `forget_conversation`, `remember_note`, `forget`) remain always allowed.
 */
enum class ToolPermissionGroup(
    val id: String,
    val title: String,
    val description: String,
    val risk: ToolRisk,
    val tools: Set<String>
) {
    SCREEN_CONTROL(
        id = "screen_control",
        title = "Screen Touch & Typing",
        description = "Tap, swipe, scroll, drag, type text, fill forms, and highlight elements.",
        risk = ToolRisk.HIGH,
        tools = setOf(
            "tap", "tap_xy", "type_text", "press_key", "fill_form",
            "scroll", "scroll_until", "swipe", "drag", "double_tap",
            "long_press", "pinch", "draw_path", "do_steps", "navigate_app", "annotate"
        )
    ),
    APPS_NAVIGATION(
        id = "apps_navigation",
        title = "Apps & Screen Reading",
        description = "Read screen layout, open apps, navigate system bars, maps, and alarms.",
        risk = ToolRisk.MEDIUM,
        tools = setOf(
            "read_screen",
            "extract_screen",
            "wait_for",
            "list_apps",
            "open_app",
            "go",
            "navigate",
            "set_alarm"
        )
    ),
    COMMUNICATION(
        id = "communication",
        title = "Calls, SMS & Email",
        description = "Look up contacts, place calls, send texts, read notifications, and manage mail.",
        risk = ToolRisk.HIGH,
        tools = setOf(
            "find_contact", "phone_call", "send_sms", "notifications",
            "email_search", "email_read", "email_draft", "email_send", "email_save_attachment"
        )
    ),
    WEB_BROWSER(
        id = "web_browser",
        title = "Web Browser",
        description = "Open websites, read pages, manage tabs, fill forms, and interact in Max Browser.",
        risk = ToolRisk.MEDIUM,
        tools = setOf(
            "web_open", "web_read", "web_click", "web_type", "web_fill",
            "web_scroll", "web_back", "web_tabs", "web_look", "web_tap", "web_drag", "web_keys"
        )
    ),
    VISION_CAPTURE(
        id = "vision_capture",
        title = "Screenshots & Live View",
        description = "Capture on-demand screenshots or watch the camera/screen while active.",
        risk = ToolRisk.HIGH,
        tools = setOf("look_at_screen", "watch")
    ),
    VAULT_PASSWORDS(
        id = "vault_passwords",
        title = "Password Vault",
        description = "Save, list, reveal, delete, and autofill credentials behind biometric unlock.",
        risk = ToolRisk.HIGH,
        tools = setOf("vault_save", "vault_fill", "vault_list", "vault_show", "vault_delete")
    ),
    BACKGROUND_TASKS(
        id = "background_tasks",
        title = "Tasks, Routines & Calendar",
        description = "Run multi-step background tasks, saved routines, reminders, games, and calendar.",
        risk = ToolRisk.MEDIUM,
        tools = setOf(
            "run_task",
            "task_status",
            "stop_task",
            "routine",
            "reminder",
            "calendar",
            "play_game",
            "stop_game"
        )
    ),
    STUDIO_CREATE(
        id = "studio_create",
        title = "Studio & Documents",
        description = "Create drawings, 3D scenes, generated images, docs, spreadsheets, and slides.",
        risk = ToolRisk.LOW,
        tools = setOf(
            "studio_draw", "studio_edit", "studio_look", "studio_clear", "studio_undo",
            "studio_scene3d", "studio_image", "studio_save", "studio_share",
            "doc_create", "doc_edit", "doc_export", "doc_open"
        )
    ),
    CODE_SANDBOX(
        id = "code_sandbox",
        title = "Code Sandbox",
        description = "Write, run, test, view, and export scripts and projects inside the sandbox.",
        risk = ToolRisk.HIGH,
        tools = setOf(
            "code_task",
            "code_run",
            "code_test",
            "code_status",
            "code_stop",
            "code_show",
            "code_export"
        )
    );

    companion object {
        /** Essential tools that can never be disabled so sessions stay controllable. */
        val ALWAYS_ALLOWED: Set<String> = setOf(
            "end_session",
            "confirm_action",
            "whats_happening",
            "forget_conversation",
            "remember_note",
            "forget"
        )

        /** Default safer profile: disables highest-impact external/code/vault tools. */
        val SAFE_DEFAULT_DISABLED: Set<String> = setOf(
            COMMUNICATION.id,
            VAULT_PASSWORDS.id,
            CODE_SANDBOX.id
        )

        private val byTool: Map<String, ToolPermissionGroup> = buildMap {
            ToolPermissionGroup.entries.forEach { group ->
                group.tools.forEach { tool -> put(tool, group) }
            }
        }

        fun groupFor(tool: String): ToolPermissionGroup? = byTool[tool]

        fun isAllowed(tool: String, disabledGroupIds: Set<String>): Boolean {
            if (tool in ALWAYS_ALLOWED) return true
            val group = byTool[tool] ?: return true
            return group.id !in disabledGroupIds
        }
    }
}
