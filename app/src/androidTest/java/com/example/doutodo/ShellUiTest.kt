package com.example.doutodo

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performTouchInput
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
}
