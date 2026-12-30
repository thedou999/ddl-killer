package com.example.doutodo

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.doutodo.ui.fakeState
import com.example.doutodo.ui.theme.DouTodoTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ShellUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun bottomNav_switchesBetweenProjectsAndCalendar() {
        val state = fakeState()
        compose.setContent { DouTodoTheme { DouTodoShell(state) } }
        compose.onNodeWithText("个人网站").assertIsDisplayed()

        compose.onNodeWithText("日历").performTouchInput { click() }
        compose.mainClock.advanceTimeBy(600)
        compose.waitForIdle()
        compose.onNodeWithText("8:00").assertIsDisplayed()

        compose.onNodeWithText("项目").performTouchInput { click() }
        compose.mainClock.advanceTimeBy(600)
        compose.waitForIdle()
        compose.onNodeWithText("个人网站").assertIsDisplayed()
    }

    @Test fun projectBox_clickTogglesExpandedState() {
        val state = fakeState()
        assertTrue(state.expandedProjects.contains("p-personal"))
        compose.setContent { DouTodoTheme { DouTodoShell(state) } }

        compose.waitForIdle()
        // 点标题区（不能用合并后的整盒节点，盒子中心落在可单独点击的任务行上）
        compose.onNodeWithText("个人网站", useUnmergedTree = true).performTouchInput { click() }
        compose.mainClock.advanceTimeBy(100)
        compose.waitForIdle()
        assertFalse(state.expandedProjects.contains("p-personal"))

        compose.onNodeWithText("个人网站", useUnmergedTree = true).performTouchInput { click() }
        compose.mainClock.advanceTimeBy(100)
        compose.waitForIdle()
        assertTrue(state.expandedProjects.contains("p-personal"))
    }

    @Test fun pinchZoom_smoothlyZoomsTimelineAndUpgradesBucket() {
        val state = fakeState()
        compose.setContent { DouTodoTheme { DouTodoShell(state) } }
        compose.onNodeWithText("日历").performTouchInput { click() }
        compose.mainClock.advanceTimeBy(600)
        compose.waitForIdle()

        // 15 分钟块「拉伸」在 1x 下是 M15 桶：只显示标题，不显示时间段
        assertTrue(compose.onAllNodesWithText("08:00 – 08:15").fetchSemanticsNodes().isEmpty())

        compose.onRoot().performTouchInput {
            pinch(
                start0 = Offset(500f, 750f),
                end0 = Offset(500f, 450f),
                start1 = Offset(500f, 1050f),
                end1 = Offset(500f, 1350f),
                durationMillis = 300,
            )
        }
        compose.mainClock.advanceTimeBy(800)
        compose.waitForIdle()

        // 放大后 15m 块达到 30m 桶高度 → 升桶显示时间范围
        assertTrue(compose.onAllNodesWithText("08:00 – 08:15").fetchSemanticsNodes().isNotEmpty())
    }
}
