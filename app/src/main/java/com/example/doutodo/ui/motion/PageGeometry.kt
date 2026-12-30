package com.example.doutodo.ui.motion

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot

/**
 * 页面自身坐标原点。
 *
 * 双页通过 graphicsLayer 平移，positionInRoot() 会包含跨页平移量。把页面根节点 LayoutCoordinates
 * 存下来，子节点坐标都用「当前子节点 positionInRoot - 当前页面根 positionInRoot」换算成页内坐标：
 * - 纯 FLOW 跳过子节点回调时，已存 bounds 仍是正确的页内坐标；
 * - FLOW 结束后任意时刻重新回调，实时读取页面根坐标，不会因为缓存了旧的跨页平移量而整体偏移。
 */
class PageGeometry {
    var root: LayoutCoordinates? = null

    fun origin(): Offset {
        val r = root
        return if (r != null && r.isAttached) r.positionInRoot() else Offset.Zero
    }

    fun local(coords: LayoutCoordinates): Offset = coords.positionInRoot() - origin()
}
