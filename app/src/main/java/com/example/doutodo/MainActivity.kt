package com.example.doutodo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.doutodo.ui.AppState
import com.example.doutodo.ui.Tab
import com.example.doutodo.ui.ball.TomatoBall
import com.example.doutodo.ui.calendar.CalendarIx
import com.example.doutodo.ui.calendar.CalendarScreen
import com.example.doutodo.ui.projects.ProjectsScreen
import com.example.doutodo.ui.theme.BorderDefault
import com.example.doutodo.ui.theme.DouTodoTheme
import com.example.doutodo.ui.theme.GreyFaint
import com.example.doutodo.ui.theme.Ink
import com.example.doutodo.ui.theme.Motion
import com.example.doutodo.ui.theme.Tx
import com.example.doutodo.ui.theme.White
import com.example.doutodo.ui.fakeState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DouTodoTheme {
                val state = remember { fakeState() }
                Shell(state)
            }
        }
    }
}

@Composable
private fun Shell(state: AppState) {
    val onCalendar = state.tab == Tab.Calendar
    val navInset = with(LocalDensity.current) { WindowInsets.navigationBars.getBottom(this).toDp() }
    // 页面级状态提升到 Shell：切 tab 保留日历/项目滚动与日历手势态，为 FLOW-01 双页常驻做准备
    val calendarIx = remember { CalendarIx() }
    val calendarScroll = rememberScrollState()
    val projectsScroll = rememberScrollState()
    Box(Modifier.fillMaxSize().background(White)) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth().statusBarsPadding()) {
                when (state.tab) {
                    Tab.Calendar -> CalendarScreen(state, calendarIx, calendarScroll)
                    Tab.Projects -> ProjectsScreen(state, projectsScroll)
                }
            }
            Spacer(Modifier.height(57.dp + navInset))
        }
        // 暂存红球：直径144，圆心在屏幕侧边与底栏上沿交点；底栏白底盖住下半 → 只见 72×72 四分之一圆
        val ballScale by animateFloatAsState(
            targetValue = if (state.ballHover) 1.15f else 1f,
            animationSpec = spring(dampingRatio = Motion.SpringDamping, stiffness = Motion.SpringStiffness),
            label = "ballHoverScale"
        )
        if (!state.hideBall) TomatoBall(
            gazeLeft = onCalendar,
            onClick = { state.ballExpanded = !state.ballExpanded },
            modifier = Modifier
                .align(if (onCalendar) Alignment.BottomEnd else Alignment.BottomStart)
                .offset(
                    x = if (onCalendar) 72.dp else (-72).dp,
                    y = 15.dp - navInset
                )
                .size(144.dp)
                .graphicsLayer {
                    scaleX = ballScale
                    scaleY = ballScale
                }
        )
        // 底栏底板 + 文字（在球上层）
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(White)
                .navigationBarsPadding()
        ) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(BorderDefault))
            Row(Modifier.fillMaxWidth().height(56.dp)) {
                NavItem("日历", state.tab == Tab.Calendar, Modifier.weight(1f)) {
                    state.tab = Tab.Calendar
                    state.ballExpanded = false
                }
                NavItem("项目", state.tab == Tab.Projects, Modifier.weight(1f)) {
                    state.tab = Tab.Projects
                    state.ballExpanded = false
                }
            }
        }
    }
}

@Composable
private fun NavItem(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier.clickable(onClick = onClick).padding(top = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            label, style = Tx.NavLabel,
            color = if (selected) Ink else GreyFaint,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .width(18.dp)
                .height(2.dp)
                .background(if (selected) Ink else Color.Transparent, RoundedCornerShape(1.dp))
        )
    }
}
