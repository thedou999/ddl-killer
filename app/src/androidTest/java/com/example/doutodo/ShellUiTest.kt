package com.example.doutodo

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.doutodo.ui.fakeState
import com.example.doutodo.ui.theme.DouTodoTheme
import org.junit.Assert.assertEquals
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
        val labelBoundsBefore = compose.onNodeWithText("8:00", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val focusY = labelBoundsBefore.center.y

        compose.onRoot().performTouchInput {
            pinch(
                start0 = Offset(500f, focusY - 150f),
                end0 = Offset(500f, focusY - 450f),
                start1 = Offset(500f, focusY + 150f),
                end1 = Offset(500f, focusY + 450f),
                durationMillis = 300,
            )
        }
        compose.mainClock.advanceTimeBy(800)
        compose.waitForIdle()

        // 放大后 15m 块达到 30m 桶高度 → 升桶显示时间范围
        assertTrue(compose.onAllNodesWithText("08:00 – 08:15").fetchSemanticsNodes().isNotEmpty())
        // 轴标签字号不随捏合缩放（bounds 高度不变），仅位置随刻度移动
        val labelBoundsAfter = compose.onNodeWithText("8:00", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        assertEquals(labelBoundsBefore.height, labelBoundsAfter.height, 1f)
    }

    @Test fun bottomNav_keepsStagingExpandedAfterSwitchLikeBallDrag() {
        val state = fakeState()
        state.ballExpanded = true
        compose.setContent { DouTodoTheme { DouTodoShell(state) } }
        compose.waitForIdle()

        compose.onNodeWithText("日历").performTouchInput { click() }
        compose.mainClock.advanceTimeBy(600)
        compose.waitForIdle()
        assertEquals(com.example.doutodo.ui.Tab.Calendar, state.tab)
        assertTrue("底栏切页后展开态应恢复", state.ballExpanded)
        compose.onNodeWithText("暂存区空\n长按拖入").assertExists()

        // 收起后点底栏切页应保持收起
        state.ballExpanded = false
        compose.mainClock.advanceTimeBy(300)
        compose.waitForIdle()
        compose.onNodeWithText("项目").performTouchInput { click() }
        compose.mainClock.advanceTimeBy(600)
        compose.waitForIdle()
        assertEquals(com.example.doutodo.ui.Tab.Projects, state.tab)
        assertFalse("原本收起时切页后仍收起", state.ballExpanded)
    }

    @Test fun accessibility_coreControlsHaveDescriptions() {
        val state = fakeState()
        compose.setContent { DouTodoTheme { DouTodoShell(state) } }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("番茄暂存球").assertExists()
        compose.onNodeWithContentDescription("新建任务或项目").assertExists()
        // 点击语义展开暂存区
        compose.onNodeWithContentDescription("番茄暂存球").performTouchInput { click() }
        compose.mainClock.advanceTimeBy(400)
        compose.waitForIdle()
        assertTrue(state.ballExpanded)
    }
}
