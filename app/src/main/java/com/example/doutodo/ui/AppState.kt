package com.example.doutodo.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.doutodo.data.AppSnapshot
import com.example.doutodo.data.CalBlock
import com.example.doutodo.data.Criterion
import com.example.doutodo.data.Project
import com.example.doutodo.data.StagedRef
import com.example.doutodo.data.TaskItem
import com.example.doutodo.ui.calendar.findPlacementStart
import java.time.LocalDate
import java.util.UUID

enum class Tab { Calendar, Projects }

/**
 * UI 状态持有：领域列表 + 页面瞬态。
 * 领域变更完成后由调用方 commit()，由构造注入的 onCommit 交给 ViewModel 异步落库。
 */
class AppState(
    private val onCommit: (AppSnapshot) -> Unit = {},
) {
    val projects = mutableStateListOf<Project>()
    val tasks = mutableStateListOf<TaskItem>()
    val blocks = mutableStateListOf<CalBlock>()
    val staged = mutableStateListOf<StagedRef>()
    val expandedProjects = mutableStateListOf<String>()
    /** 项目页两列顺序（key: "proj:<id>" / "task:<id>"），拖拽排序写回这里 */
    val leftKeys = mutableStateListOf<String>()
    val rightKeys = mutableStateListOf<String>()
    /** 项目盒内任务顺序（全局 task id 顺序，按项目过滤即项目内顺序） */
    val taskOrder = mutableStateListOf<String>()

    var tab by mutableStateOf(Tab.Projects)
    var selectedDate by mutableStateOf(LocalDate.now())
    var ballExpanded by mutableStateOf(false)
    /** 表单打开时隐藏球（定稿编辑面不画球脸） */
    var hideBall by mutableStateOf(false)
    /** 拖拽悬停在球/暂存框上：球放大 1.15 */
    var ballHover by mutableStateOf(false)
    /** 点选放置中的任务 id（先点选、拖拽后补） */
    var placingTaskId by mutableStateOf<String?>(null)

    /** 导出可持久化领域快照（不含 tab/selectedDate 等页面瞬态）。 */
    fun snapshot(): AppSnapshot = AppSnapshot(
        projects = projects.toList(),
        tasks = tasks.toList(),
        blocks = blocks.toList(),
        staged = staged.toList(),
        expandedProjects = expandedProjects.toList(),
        leftKeys = leftKeys.toList(),
        rightKeys = rightKeys.toList(),
        taskOrder = taskOrder.toList(),
    )

    /** 从持久化快照恢复领域列表；不触发 onCommit。 */
    fun restore(snapshot: AppSnapshot) {
        projects.clear(); projects.addAll(snapshot.projects)
        tasks.clear(); tasks.addAll(snapshot.tasks)
        blocks.clear(); blocks.addAll(snapshot.blocks)
        staged.clear(); staged.addAll(snapshot.staged)
        expandedProjects.clear(); expandedProjects.addAll(snapshot.expandedProjects)
        leftKeys.clear(); leftKeys.addAll(snapshot.leftKeys)
        rightKeys.clear(); rightKeys.addAll(snapshot.rightKeys)
        taskOrder.clear(); taskOrder.addAll(snapshot.taskOrder)
    }

    /** 在一次用户级操作完成后提交快照；拖拽过程中的实时中间态不要调用。 */
    fun commit() {
        onCommit(snapshot())
    }

    fun taskById(id: String): TaskItem? = tasks.firstOrNull { it.id == id }
    fun projectById(id: String): Project? = projects.firstOrNull { it.id == id }

    fun isTaskStaged(taskId: String): Boolean = staged.any {
        it is StagedRef.TaskRef && it.taskId == taskId ||
            it is StagedRef.ProjectRef && taskById(taskId)?.projectId == it.projectId
    }

    fun isProjectStaged(projectId: String): Boolean =
        staged.any { it is StagedRef.ProjectRef && it.projectId == projectId }

    /** 项目页可见任务：属于该项目且未被暂存，按 taskOrder 排序 */
    fun visibleTasksOfProject(projectId: String): List<TaskItem> {
        val list = tasks.filter { it.projectId == projectId && !isTaskStaged(it.id) }
        return list.sortedBy { t ->
            val i = taskOrder.indexOf(t.id)
            if (i < 0) Int.MAX_VALUE else i
        }
    }

    /** 外层散任务（未暂存） */
    fun standaloneTasks(): List<TaskItem> =
        tasks.filter { it.projectId == null && !isTaskStaged(it.id) }

    fun visibleProjects(): List<Project> = projects.filter { !isProjectStaged(it.id) }

    /** 暂存区里可拖出的任务（项目暂存时展开其全部任务） */
    fun stagedTasks(): List<TaskItem> = staged.flatMap { ref ->
        when (ref) {
            is StagedRef.TaskRef -> listOfNotNull(taskById(ref.taskId))
            is StagedRef.ProjectRef -> tasks.filter { it.projectId == ref.projectId }
        }
    }

    fun stageTask(taskId: String) {
        if (staged.none { it is StagedRef.TaskRef && it.taskId == taskId }) {
            staged.add(StagedRef.TaskRef(taskId))
        }
    }

    fun stageProject(projectId: String) {
        if (!isProjectStaged(projectId)) staged.add(StagedRef.ProjectRef(projectId))
    }

    fun unstage(ref: StagedRef) {
        staged.remove(ref)
    }

    /**
     * 从任务生成块（独立副本）；源项留在暂存区，可重复生成。
     * 领域不变量：同一日期上的块不得重叠。这里兜底再校验一次，所有入口（拖拽/点选/未来入口）都受保护。
     */
    fun placeBlock(taskId: String, date: LocalDate, startMin: Int) {
        val t = taskById(taskId) ?: return
        val dur = t.minutes.coerceAtLeast(15)
        val others = blocksOn(date).map { it.startMin to (it.startMin + it.minutes) }
        val start = findPlacementStart(startMin, dur, others) ?: return
        blocks.add(
            CalBlock(
                id = UUID.randomUUID().toString(),
                taskId = t.id,
                title = t.title,
                minutes = dur,
                colorIdx = t.colorIdx,
                date = date,
                startMin = start
            )
        )
    }

    fun blocksOn(date: LocalDate): List<CalBlock> = blocks.filter { it.date == date }

    fun addTask(title: String, minutes: Int, colorIdx: Int, projectId: String?) {
        val id = UUID.randomUUID().toString()
        tasks.add(TaskItem(id, title, minutes.coerceAtLeast(15), colorIdx, projectId))
        taskOrder.add(id)
    }

    fun updateTask(id: String, title: String, minutes: Int, colorIdx: Int, projectId: String?) {
        val i = tasks.indexOfFirst { it.id == id }
        if (i >= 0) tasks[i] = TaskItem(id, title, minutes.coerceAtLeast(15), colorIdx, projectId)
    }

    fun addProject(title: String, colorIdx: Int, criteria: List<Criterion>) {
        projects.add(Project(UUID.randomUUID().toString(), title, colorIdx, criteria))
    }

    fun updateProject(id: String, title: String, colorIdx: Int, criteria: List<Criterion>) {
        val i = projects.indexOfFirst { it.id == id }
        if (i >= 0) projects[i] = projects[i].copy(title = title, colorIdx = colorIdx, criteria = criteria)
    }

    fun toggleCriterion(projectId: String, criterionId: String) {
        val i = projects.indexOfFirst { it.id == projectId }
        if (i < 0) return
        val p = projects[i]
        projects[i] = p.copy(criteria = p.criteria.map {
            if (it.id == criterionId) it.copy(done = !it.done) else it
        })
    }
}

/** 画布示例数据（纯内存） */
fun fakeState(): AppState {
    val s = AppState()
    val today = LocalDate.now()
    // 颜色索引：0红 1橙 2黄 3绿 4蓝 5紫 6粉
    s.projects.addAll(
        listOf(
            Project(
                "p-personal", "个人网站", 4,
                listOf(
                    Criterion("c1", "完成首页设计", done = true),
                    Criterion("c2", "内容全部上线")
                )
            ),
            Project(
                "p-zhou", "周历原型", 0,
                listOf(
                    Criterion("c3", "七列视图跑通", done = true),
                    Criterion("c4", "拖拽放置可用", done = true),
                    Criterion("c5", "移动端适配"),
                    Criterion("c6", "数据持久化")
                )
            ),
            Project(
                "p-move", "搬家", 5,
                listOf(
                    Criterion("c7", "打包完成", done = true),
                    Criterion("c8", "搬运家具"),
                    Criterion("c9", "入住清理"),
                    Criterion("c10", "宽带迁移"),
                    Criterion("c11", "水电过户")
                )
            )
        )
    )
    s.tasks.addAll(
        listOf(
            TaskItem("t-home", "首页设计", 60, 4, "p-personal"),
            TaskItem("t-copy", "文案撰写", 45, 6, "p-personal"),
            TaskItem("t-sync", "同步进展", 30, 0, "p-zhou"),
            TaskItem("t-api", "接口设计", 30, 4, "p-zhou"),
            TaskItem("t-visual", "视觉评审", 60, 5, "p-zhou"),
            TaskItem("t-pack", "打包行李", 45, 1, "p-move"),
            TaskItem("t-mail", "回邮件", 30, 1, null),
            TaskItem("t-fit", "健身", 45, 3, null),
            TaskItem("t-desk", "整理书桌", 60, 6, null),
            TaskItem("t-write", "写周报", 30, 4, null),
            TaskItem("t-review", "设计评审", 90, 5, null),
            TaskItem("t-clean", "大扫除", 60, 3, null),
            TaskItem("t-read", "看书", 60, 6, null),
            TaskItem("t-buy", "买菜", 45, 2, null)
        )
    )
    // 今天的时间轴示例块（对齐 CAL-01 六时长与用色）
    fun b(taskId: String, title: String, min: Int, color: Int, start: Int) {
        s.blocks.add(CalBlock(UUID.randomUUID().toString(), taskId, title, min, color, today, start))
    }
    b("t-fit", "拉伸", 15, 6, 8 * 60)
    b("t-mail", "沟通", 30, 2, 8 * 60 + 30)
    b("t-mail", "回邮件", 45, 1, 9 * 60 + 15)
    b("t-review", "设计评审", 60, 5, 10 * 60 + 15)
    b("t-sync", "周历原型", 90, 0, 11 * 60 + 30)
    b("t-home", "深度工作", 180, 4, 14 * 60)
    // 初始展开个人网站（与 PRJ-01 一致）；暂存区初始为空（PRJ-01 常态）
    s.expandedProjects.add("p-personal")
    s.taskOrder.addAll(s.tasks.map { it.id })
    // 与 PRJ-01 定稿一致的两列顺序
    s.leftKeys.addAll(
        listOf("proj:p-zhou", "task:t-mail", "proj:p-move", "task:t-fit", "task:t-desk")
    )
    s.rightKeys.addAll(
        listOf("task:t-write", "task:t-review", "proj:p-personal", "task:t-clean", "task:t-read", "task:t-buy")
    )
    return s
}
