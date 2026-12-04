package cn.satinau.bilitanuki.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.DefaultFillType
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * 按需内联的 Material Rounded 矢量图标集，替代体积庞大的 material-icons-extended 依赖以大幅提升编译与 DEX 打包速度。
 */
object BiliIcons {
    val ArrowBack: ImageVector
        get() {
            if (_arrowBack != null) {
                return _arrowBack!!
            }
            _arrowBack = materialIcon(name = "AutoMirrored.Rounded.ArrowBack", autoMirror = true) {
                materialPath {
                    moveTo(19.0f, 11.0f)
                    horizontalLineTo(7.83f)
                    lineToRelative(4.88f, -4.88f)
                    curveToRelative(0.39f, -0.39f, 0.39f, -1.03f, 0.0f, -1.42f)
                    curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0.0f)
                    lineToRelative(-6.59f, 6.59f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0.0f, 1.41f)
                    lineToRelative(6.59f, 6.59f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0.0f)
                    curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0.0f, -1.41f)
                    lineTo(7.83f, 13.0f)
                    horizontalLineTo(19.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
                    close()
                }
            }
            return _arrowBack!!
        }

    private var _arrowBack: ImageVector? = null


    val ExitToApp: ImageVector
        get() {
            if (_exitToApp != null) {
                return _exitToApp!!
            }
            _exitToApp = materialIcon(name = "AutoMirrored.Rounded.ExitToApp", autoMirror = true) {
                materialPath {
                    moveTo(10.79f, 16.29f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0.0f)
                    lineToRelative(3.59f, -3.59f)
                    curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0.0f, -1.41f)
                    lineTo(12.2f, 7.7f)
                    curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0.0f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0.0f, 1.41f)
                    lineTo(12.67f, 11.0f)
                    horizontalLineTo(4.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
                    reflectiveCurveToRelative(0.45f, 1.0f, 1.0f, 1.0f)
                    horizontalLineToRelative(8.67f)
                    lineToRelative(-1.88f, 1.88f)
                    curveToRelative(-0.39f, 0.39f, -0.38f, 1.03f, 0.0f, 1.41f)
                    close()
                    moveTo(19.0f, 3.0f)
                    horizontalLineTo(5.0f)
                    curveToRelative(-1.11f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
                    verticalLineToRelative(3.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    reflectiveCurveToRelative(1.0f, -0.45f, 1.0f, -1.0f)
                    verticalLineTo(6.0f)
                    curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
                    horizontalLineToRelative(12.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
                    verticalLineToRelative(12.0f)
                    curveToRelative(0.0f, 0.55f, -0.45f, 1.0f, -1.0f, 1.0f)
                    horizontalLineTo(6.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
                    verticalLineToRelative(-2.0f)
                    curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1.0f)
                    verticalLineToRelative(3.0f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                    horizontalLineToRelative(14.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    verticalLineTo(5.0f)
                    curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    close()
                }
            }
            return _exitToApp!!
        }

    private var _exitToApp: ImageVector? = null


    val Login: ImageVector
        get() {
            if (_login != null) {
                return _login!!
            }
            _login = materialIcon(name = "AutoMirrored.Rounded.Login", autoMirror = true) {
                materialPath {
                    moveTo(10.3f, 7.7f)
                    lineTo(10.3f, 7.7f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.01f, 0.0f, 1.4f)
                    lineToRelative(1.9f, 1.9f)
                    horizontalLineTo(3.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
                    verticalLineToRelative(0.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    horizontalLineToRelative(9.2f)
                    lineToRelative(-1.9f, 1.9f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.01f, 0.0f, 1.4f)
                    lineToRelative(0.0f, 0.0f)
                    curveToRelative(0.39f, 0.39f, 1.01f, 0.39f, 1.4f, 0.0f)
                    lineToRelative(3.59f, -3.59f)
                    curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0.0f, -1.41f)
                    lineTo(11.7f, 7.7f)
                    curveTo(11.31f, 7.31f, 10.69f, 7.31f, 10.3f, 7.7f)
                    close()
                    moveTo(20.0f, 19.0f)
                    horizontalLineToRelative(-7.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
                    verticalLineToRelative(0.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    horizontalLineToRelative(7.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    verticalLineTo(5.0f)
                    curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    horizontalLineToRelative(-7.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
                    verticalLineToRelative(0.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    horizontalLineToRelative(7.0f)
                    verticalLineTo(19.0f)
                    close()
                }
            }
            return _login!!
        }

    private var _login: ImageVector? = null


    val AutoAwesome: ImageVector
        get() {
            if (_autoAwesome != null) {
                return _autoAwesome!!
            }
            _autoAwesome = materialIcon(name = "Rounded.AutoAwesome") {
                materialPath {
                    moveTo(19.46f, 8.0f)
                    lineToRelative(0.79f, -1.75f)
                    lineTo(22.0f, 5.46f)
                    curveToRelative(0.39f, -0.18f, 0.39f, -0.73f, 0.0f, -0.91f)
                    lineToRelative(-1.75f, -0.79f)
                    lineTo(19.46f, 2.0f)
                    curveToRelative(-0.18f, -0.39f, -0.73f, -0.39f, -0.91f, 0.0f)
                    lineToRelative(-0.79f, 1.75f)
                    lineTo(16.0f, 4.54f)
                    curveToRelative(-0.39f, 0.18f, -0.39f, 0.73f, 0.0f, 0.91f)
                    lineToRelative(1.75f, 0.79f)
                    lineTo(18.54f, 8.0f)
                    curveTo(18.72f, 8.39f, 19.28f, 8.39f, 19.46f, 8.0f)
                    close()
                    moveTo(11.5f, 9.5f)
                    lineTo(9.91f, 6.0f)
                    curveTo(9.56f, 5.22f, 8.44f, 5.22f, 8.09f, 6.0f)
                    lineTo(6.5f, 9.5f)
                    lineTo(3.0f, 11.09f)
                    curveToRelative(-0.78f, 0.36f, -0.78f, 1.47f, 0.0f, 1.82f)
                    lineToRelative(3.5f, 1.59f)
                    lineTo(8.09f, 18.0f)
                    curveToRelative(0.36f, 0.78f, 1.47f, 0.78f, 1.82f, 0.0f)
                    lineToRelative(1.59f, -3.5f)
                    lineToRelative(3.5f, -1.59f)
                    curveToRelative(0.78f, -0.36f, 0.78f, -1.47f, 0.0f, -1.82f)
                    lineTo(11.5f, 9.5f)
                    close()
                    moveTo(18.54f, 16.0f)
                    lineToRelative(-0.79f, 1.75f)
                    lineTo(16.0f, 18.54f)
                    curveToRelative(-0.39f, 0.18f, -0.39f, 0.73f, 0.0f, 0.91f)
                    lineToRelative(1.75f, 0.79f)
                    lineTo(18.54f, 22.0f)
                    curveToRelative(0.18f, 0.39f, 0.73f, 0.39f, 0.91f, 0.0f)
                    lineToRelative(0.79f, -1.75f)
                    lineTo(22.0f, 19.46f)
                    curveToRelative(0.39f, -0.18f, 0.39f, -0.73f, 0.0f, -0.91f)
                    lineToRelative(-1.75f, -0.79f)
                    lineTo(19.46f, 16.0f)
                    curveTo(19.28f, 15.61f, 18.72f, 15.61f, 18.54f, 16.0f)
                    close()
                }
            }
            return _autoAwesome!!
        }

    private var _autoAwesome: ImageVector? = null


    val Bolt: ImageVector
        get() {
            if (_bolt != null) {
                return _bolt!!
            }
            _bolt = materialIcon(name = "Rounded.Bolt") {
                materialPath {
                    moveTo(10.67f, 21.0f)
                    lineTo(10.67f, 21.0f)
                    curveToRelative(-0.35f, 0.0f, -0.62f, -0.31f, -0.57f, -0.66f)
                    lineTo(11.0f, 14.0f)
                    horizontalLineTo(7.5f)
                    curveToRelative(-0.88f, 0.0f, -0.33f, -0.75f, -0.31f, -0.78f)
                    curveToRelative(1.26f, -2.23f, 3.15f, -5.53f, 5.65f, -9.93f)
                    curveToRelative(0.1f, -0.18f, 0.3f, -0.29f, 0.5f, -0.29f)
                    horizontalLineToRelative(0.0f)
                    curveToRelative(0.35f, 0.0f, 0.62f, 0.31f, 0.57f, 0.66f)
                    lineTo(13.01f, 10.0f)
                    horizontalLineToRelative(3.51f)
                    curveToRelative(0.4f, 0.0f, 0.62f, 0.19f, 0.4f, 0.66f)
                    curveToRelative(-3.29f, 5.74f, -5.2f, 9.09f, -5.75f, 10.05f)
                    curveTo(11.07f, 20.89f, 10.88f, 21.0f, 10.67f, 21.0f)
                    close()
                }
            }
            return _bolt!!
        }

    private var _bolt: ImageVector? = null


    val CalendarMonth: ImageVector
        get() {
            if (_calendarMonth != null) {
                return _calendarMonth!!
            }
            _calendarMonth = materialIcon(name = "Rounded.CalendarMonth") {
                materialPath {
                    moveTo(17.0f, 2.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
                    verticalLineToRelative(1.0f)
                    horizontalLineTo(8.0f)
                    verticalLineTo(3.0f)
                    curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    reflectiveCurveTo(6.0f, 2.45f, 6.0f, 3.0f)
                    verticalLineToRelative(1.0f)
                    horizontalLineTo(5.0f)
                    curveTo(3.89f, 4.0f, 3.01f, 4.9f, 3.01f, 6.0f)
                    lineTo(3.0f, 20.0f)
                    curveToRelative(0.0f, 1.1f, 0.89f, 2.0f, 2.0f, 2.0f)
                    horizontalLineToRelative(14.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    verticalLineTo(6.0f)
                    curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    horizontalLineToRelative(-1.0f)
                    verticalLineTo(3.0f)
                    curveTo(18.0f, 2.45f, 17.55f, 2.0f, 17.0f, 2.0f)
                    close()
                    moveTo(19.0f, 20.0f)
                    horizontalLineTo(5.0f)
                    verticalLineTo(10.0f)
                    horizontalLineToRelative(14.0f)
                    verticalLineTo(20.0f)
                    close()
                    moveTo(11.0f, 13.0f)
                    curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
                    reflectiveCurveToRelative(1.0f, 0.45f, 1.0f, 1.0f)
                    reflectiveCurveToRelative(-0.45f, 1.0f, -1.0f, 1.0f)
                    reflectiveCurveTo(11.0f, 13.55f, 11.0f, 13.0f)
                    close()
                    moveTo(7.0f, 13.0f)
                    curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
                    reflectiveCurveToRelative(1.0f, 0.45f, 1.0f, 1.0f)
                    reflectiveCurveToRelative(-0.45f, 1.0f, -1.0f, 1.0f)
                    reflectiveCurveTo(7.0f, 13.55f, 7.0f, 13.0f)
                    close()
                    moveTo(15.0f, 13.0f)
                    curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
                    reflectiveCurveToRelative(1.0f, 0.45f, 1.0f, 1.0f)
                    reflectiveCurveToRelative(-0.45f, 1.0f, -1.0f, 1.0f)
                    reflectiveCurveTo(15.0f, 13.55f, 15.0f, 13.0f)
                    close()
                    moveTo(11.0f, 17.0f)
                    curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
                    reflectiveCurveToRelative(1.0f, 0.45f, 1.0f, 1.0f)
                    reflectiveCurveToRelative(-0.45f, 1.0f, -1.0f, 1.0f)
                    reflectiveCurveTo(11.0f, 17.55f, 11.0f, 17.0f)
                    close()
                    moveTo(7.0f, 17.0f)
                    curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
                    reflectiveCurveToRelative(1.0f, 0.45f, 1.0f, 1.0f)
                    reflectiveCurveToRelative(-0.45f, 1.0f, -1.0f, 1.0f)
                    reflectiveCurveTo(7.0f, 17.55f, 7.0f, 17.0f)
                    close()
                    moveTo(15.0f, 17.0f)
                    curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
                    reflectiveCurveToRelative(1.0f, 0.45f, 1.0f, 1.0f)
                    reflectiveCurveToRelative(-0.45f, 1.0f, -1.0f, 1.0f)
                    reflectiveCurveTo(15.0f, 17.55f, 15.0f, 17.0f)
                    close()
                }
            }
            return _calendarMonth!!
        }

    private var _calendarMonth: ImageVector? = null


    val ChatBubbleOutline: ImageVector
        get() {
            if (_chatBubbleOutline != null) {
                return _chatBubbleOutline!!
            }
            _chatBubbleOutline = materialIcon(name = "Rounded.ChatBubbleOutline") {
                materialPath {
                    moveTo(20.0f, 4.0f)
                    verticalLineToRelative(12.0f)
                    horizontalLineTo(5.17f)
                    lineTo(4.0f, 17.17f)
                    verticalLineTo(4.0f)
                    horizontalLineTo(20.0f)
                    moveTo(20.0f, 2.0f)
                    horizontalLineTo(4.0f)
                    curveTo(2.9f, 2.0f, 2.0f, 2.9f, 2.0f, 4.0f)
                    verticalLineToRelative(15.59f)
                    curveToRelative(0.0f, 0.89f, 1.08f, 1.34f, 1.71f, 0.71f)
                    lineTo(6.0f, 18.0f)
                    horizontalLineToRelative(14.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    verticalLineTo(4.0f)
                    curveTo(22.0f, 2.9f, 21.1f, 2.0f, 20.0f, 2.0f)
                    lineTo(20.0f, 2.0f)
                    close()
                }
            }
            return _chatBubbleOutline!!
        }

    private var _chatBubbleOutline: ImageVector? = null


    val ChevronRight: ImageVector
        get() {
            if (_chevronRight != null) {
                return _chevronRight!!
            }
            _chevronRight = materialIcon(name = "Rounded.ChevronRight") {
                materialPath {
                    moveTo(9.29f, 6.71f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0.0f, 1.41f)
                    lineTo(13.17f, 12.0f)
                    lineToRelative(-3.88f, 3.88f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0.0f, 1.41f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0.0f)
                    lineToRelative(4.59f, -4.59f)
                    curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0.0f, -1.41f)
                    lineTo(10.7f, 6.7f)
                    curveToRelative(-0.38f, -0.38f, -1.02f, -0.38f, -1.41f, 0.01f)
                    close()
                }
            }
            return _chevronRight!!
        }

    private var _chevronRight: ImageVector? = null


    val Comment: ImageVector
        get() {
            if (_comment != null) {
                return _comment!!
            }
            _comment = materialIcon(name = "Rounded.Comment") {
                materialPath {
                    moveTo(21.99f, 4.0f)
                    curveToRelative(0.0f, -1.1f, -0.89f, -2.0f, -1.99f, -2.0f)
                    lineTo(4.0f, 2.0f)
                    curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
                    verticalLineToRelative(12.0f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                    horizontalLineToRelative(14.0f)
                    lineToRelative(4.0f, 4.0f)
                    lineToRelative(-0.01f, -18.0f)
                    close()
                    moveTo(17.0f, 14.0f)
                    lineTo(7.0f, 14.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(0.45f, -1.0f, 1.0f, -1.0f)
                    horizontalLineToRelative(10.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
                    reflectiveCurveToRelative(-0.45f, 1.0f, -1.0f, 1.0f)
                    close()
                    moveTo(17.0f, 11.0f)
                    lineTo(7.0f, 11.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(0.45f, -1.0f, 1.0f, -1.0f)
                    horizontalLineToRelative(10.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
                    reflectiveCurveToRelative(-0.45f, 1.0f, -1.0f, 1.0f)
                    close()
                    moveTo(17.0f, 8.0f)
                    lineTo(7.0f, 8.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(0.45f, -1.0f, 1.0f, -1.0f)
                    horizontalLineToRelative(10.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
                    reflectiveCurveToRelative(-0.45f, 1.0f, -1.0f, 1.0f)
                    close()
                }
            }
            return _comment!!
        }

    private var _comment: ImageVector? = null


    val Download: ImageVector
        get() {
            if (_download != null) {
                return _download!!
            }
            _download = materialIcon(name = "Rounded.Download") {
                materialPath {
                    moveTo(16.59f, 9.0f)
                    horizontalLineTo(15.0f)
                    verticalLineTo(4.0f)
                    curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    horizontalLineToRelative(-4.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
                    verticalLineToRelative(5.0f)
                    horizontalLineTo(7.41f)
                    curveToRelative(-0.89f, 0.0f, -1.34f, 1.08f, -0.71f, 1.71f)
                    lineToRelative(4.59f, 4.59f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0.0f)
                    lineToRelative(4.59f, -4.59f)
                    curveToRelative(0.63f, -0.63f, 0.19f, -1.71f, -0.7f, -1.71f)
                    close()
                    moveTo(5.0f, 19.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    horizontalLineToRelative(12.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
                    horizontalLineTo(6.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
                    close()
                }
            }
            return _download!!
        }

    private var _download: ImageVector? = null


    val DownloadDone: ImageVector
        get() {
            if (_downloadDone != null) {
                return _downloadDone!!
            }
            _downloadDone = materialIcon(name = "Rounded.DownloadDone") {
                materialPath {
                    moveTo(6.0f, 18.0f)
                    horizontalLineToRelative(12.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
                    reflectiveCurveToRelative(-0.45f, 1.0f, -1.0f, 1.0f)
                    lineTo(6.0f, 20.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(0.45f, -1.0f, 1.0f, -1.0f)
                    close()
                    moveTo(11.01f, 13.9f)
                    curveToRelative(-0.78f, 0.77f, -2.04f, 0.77f, -2.82f, -0.01f)
                    lineTo(6.0f, 11.7f)
                    curveToRelative(-0.55f, -0.55f, -0.54f, -1.44f, 0.03f, -1.97f)
                    curveToRelative(0.54f, -0.52f, 1.4f, -0.5f, 1.92f, 0.02f)
                    lineTo(9.6f, 11.4f)
                    lineToRelative(6.43f, -6.43f)
                    curveToRelative(0.54f, -0.54f, 1.41f, -0.54f, 1.95f, 0.0f)
                    lineToRelative(0.04f, 0.04f)
                    curveToRelative(0.54f, 0.54f, 0.54f, 1.42f, -0.01f, 1.96f)
                    lineToRelative(-7.0f, 6.93f)
                    close()
                }
            }
            return _downloadDone!!
        }

    private var _downloadDone: ImageVector? = null


    val DynamicFeed: ImageVector
        get() {
            if (_dynamicFeed != null) {
                return _dynamicFeed!!
            }
            _dynamicFeed = materialIcon(name = "Rounded.DynamicFeed") {
                materialPath {
                    moveTo(7.0f, 8.0f)
                    lineTo(7.0f, 8.0f)
                    curveTo(6.45f, 8.0f, 6.0f, 8.45f, 6.0f, 9.0f)
                    verticalLineToRelative(6.0f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                    horizontalLineToRelative(8.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    lineToRelative(0.0f, 0.0f)
                    curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    horizontalLineTo(8.0f)
                    verticalLineTo(9.0f)
                    curveTo(8.0f, 8.45f, 7.55f, 8.0f, 7.0f, 8.0f)
                    close()
                }
                materialPath {
                    moveTo(20.0f, 3.0f)
                    horizontalLineToRelative(-8.0f)
                    curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
                    verticalLineToRelative(6.0f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                    horizontalLineToRelative(8.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    verticalLineTo(5.0f)
                    curveTo(22.0f, 3.9f, 21.1f, 3.0f, 20.0f, 3.0f)
                    close()
                    moveTo(20.0f, 11.0f)
                    horizontalLineToRelative(-8.0f)
                    verticalLineTo(7.0f)
                    horizontalLineToRelative(8.0f)
                    verticalLineTo(11.0f)
                    close()
                }
                materialPath {
                    moveTo(3.0f, 12.0f)
                    lineTo(3.0f, 12.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
                    verticalLineToRelative(6.0f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                    horizontalLineToRelative(8.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    lineToRelative(0.0f, 0.0f)
                    curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    horizontalLineTo(4.0f)
                    verticalLineToRelative(-6.0f)
                    curveTo(4.0f, 12.45f, 3.55f, 12.0f, 3.0f, 12.0f)
                    close()
                }
            }
            return _dynamicFeed!!
        }

    private var _dynamicFeed: ImageVector? = null


    val Edit: ImageVector
        get() {
            if (_edit != null) {
                return _edit!!
            }
            _edit = materialIcon(name = "Rounded.Edit") {
                materialPath {
                    moveTo(3.0f, 17.46f)
                    verticalLineToRelative(3.04f)
                    curveToRelative(0.0f, 0.28f, 0.22f, 0.5f, 0.5f, 0.5f)
                    horizontalLineToRelative(3.04f)
                    curveToRelative(0.13f, 0.0f, 0.26f, -0.05f, 0.35f, -0.15f)
                    lineTo(17.81f, 9.94f)
                    lineToRelative(-3.75f, -3.75f)
                    lineTo(3.15f, 17.1f)
                    curveToRelative(-0.1f, 0.1f, -0.15f, 0.22f, -0.15f, 0.36f)
                    close()
                    moveTo(20.71f, 7.04f)
                    curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0.0f, -1.41f)
                    lineToRelative(-2.34f, -2.34f)
                    curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0.0f)
                    lineToRelative(-1.83f, 1.83f)
                    lineToRelative(3.75f, 3.75f)
                    lineToRelative(1.83f, -1.83f)
                    close()
                }
            }
            return _edit!!
        }

    private var _edit: ImageVector? = null


    val Forward10: ImageVector
        get() {
            if (_forward10 != null) {
                return _forward10!!
            }
            _forward10 = materialIcon(name = "Rounded.Forward10") {
                materialPath {
                    moveTo(18.92f, 13.0f)
                    curveToRelative(-0.5f, 0.0f, -0.91f, 0.37f, -0.98f, 0.86f)
                    curveToRelative(-0.48f, 3.37f, -3.77f, 5.84f, -7.42f, 4.96f)
                    curveToRelative(-2.25f, -0.54f, -3.91f, -2.27f, -4.39f, -4.53f)
                    curveTo(5.32f, 10.42f, 8.27f, 7.0f, 12.0f, 7.0f)
                    verticalLineToRelative(2.79f)
                    curveToRelative(0.0f, 0.45f, 0.54f, 0.67f, 0.85f, 0.35f)
                    lineToRelative(3.79f, -3.79f)
                    curveToRelative(0.2f, -0.2f, 0.2f, -0.51f, 0.0f, -0.71f)
                    lineToRelative(-3.79f, -3.79f)
                    curveToRelative(-0.31f, -0.31f, -0.85f, -0.09f, -0.85f, 0.36f)
                    lineTo(12.0f, 5.0f)
                    curveToRelative(-4.94f, 0.0f, -8.84f, 4.48f, -7.84f, 9.6f)
                    curveToRelative(0.6f, 3.11f, 2.9f, 5.5f, 5.99f, 6.19f)
                    curveToRelative(4.83f, 1.08f, 9.15f, -2.2f, 9.77f, -6.67f)
                    curveToRelative(0.09f, -0.59f, -0.4f, -1.12f, -1.0f, -1.12f)
                    close()
                    moveTo(10.9f, 16.0f)
                    verticalLineToRelative(-4.27f)
                    horizontalLineToRelative(-0.09f)
                    lineToRelative(-1.77f, 0.63f)
                    verticalLineToRelative(0.69f)
                    lineToRelative(1.01f, -0.31f)
                    lineTo(10.05f, 16.0f)
                    close()
                    moveTo(14.32f, 11.78f)
                    curveToRelative(-0.18f, -0.07f, -0.37f, -0.1f, -0.59f, -0.1f)
                    reflectiveCurveToRelative(-0.41f, 0.03f, -0.59f, 0.1f)
                    reflectiveCurveToRelative(-0.33f, 0.18f, -0.45f, 0.33f)
                    reflectiveCurveToRelative(-0.23f, 0.34f, -0.29f, 0.57f)
                    reflectiveCurveToRelative(-0.1f, 0.5f, -0.1f, 0.82f)
                    verticalLineToRelative(0.74f)
                    curveToRelative(0.0f, 0.32f, 0.04f, 0.6f, 0.11f, 0.82f)
                    reflectiveCurveToRelative(0.17f, 0.42f, 0.3f, 0.57f)
                    reflectiveCurveToRelative(0.28f, 0.26f, 0.46f, 0.33f)
                    reflectiveCurveToRelative(0.37f, 0.1f, 0.59f, 0.1f)
                    reflectiveCurveToRelative(0.41f, -0.03f, 0.59f, -0.1f)
                    reflectiveCurveToRelative(0.33f, -0.18f, 0.45f, -0.33f)
                    reflectiveCurveToRelative(0.22f, -0.34f, 0.29f, -0.57f)
                    reflectiveCurveToRelative(0.1f, -0.5f, 0.1f, -0.82f)
                    verticalLineToRelative(-0.74f)
                    curveToRelative(0.0f, -0.32f, -0.04f, -0.6f, -0.11f, -0.82f)
                    reflectiveCurveToRelative(-0.17f, -0.42f, -0.3f, -0.57f)
                    reflectiveCurveToRelative(-0.29f, -0.26f, -0.46f, -0.33f)
                    close()
                    moveTo(14.33f, 14.35f)
                    curveToRelative(0.0f, 0.19f, -0.01f, 0.35f, -0.04f, 0.48f)
                    reflectiveCurveToRelative(-0.06f, 0.24f, -0.11f, 0.32f)
                    reflectiveCurveToRelative(-0.11f, 0.14f, -0.19f, 0.17f)
                    reflectiveCurveToRelative(-0.16f, 0.05f, -0.25f, 0.05f)
                    reflectiveCurveToRelative(-0.18f, -0.02f, -0.25f, -0.05f)
                    reflectiveCurveToRelative(-0.14f, -0.09f, -0.19f, -0.17f)
                    reflectiveCurveToRelative(-0.09f, -0.19f, -0.12f, -0.32f)
                    reflectiveCurveToRelative(-0.04f, -0.29f, -0.04f, -0.48f)
                    verticalLineToRelative(-0.97f)
                    curveToRelative(0.0f, -0.19f, 0.01f, -0.35f, 0.04f, -0.48f)
                    reflectiveCurveToRelative(0.06f, -0.23f, 0.12f, -0.31f)
                    reflectiveCurveToRelative(0.11f, -0.14f, 0.19f, -0.17f)
                    reflectiveCurveToRelative(0.16f, -0.05f, 0.25f, -0.05f)
                    reflectiveCurveToRelative(0.18f, 0.02f, 0.25f, 0.05f)
                    reflectiveCurveToRelative(0.14f, 0.09f, 0.19f, 0.17f)
                    reflectiveCurveToRelative(0.09f, 0.18f, 0.12f, 0.31f)
                    reflectiveCurveToRelative(0.04f, 0.29f, 0.04f, 0.48f)
                    verticalLineToRelative(0.97f)
                    close()
                }
            }
            return _forward10!!
        }

    private var _forward10: ImageVector? = null


    val Headphones: ImageVector
        get() {
            if (_headphones != null) {
                return _headphones!!
            }
            _headphones = materialIcon(name = "Rounded.Headphones") {
                materialPath {
                    moveTo(3.0f, 12.0f)
                    verticalLineToRelative(7.0f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                    horizontalLineToRelative(2.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    verticalLineToRelative(-4.0f)
                    curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    horizontalLineTo(5.0f)
                    verticalLineToRelative(-1.0f)
                    curveToRelative(0.0f, -3.87f, 3.13f, -7.0f, 7.0f, -7.0f)
                    reflectiveCurveToRelative(7.0f, 3.13f, 7.0f, 7.0f)
                    verticalLineToRelative(1.0f)
                    horizontalLineToRelative(-2.0f)
                    curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
                    verticalLineToRelative(4.0f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                    horizontalLineToRelative(2.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    verticalLineToRelative(-7.0f)
                    curveToRelative(0.0f, -4.97f, -4.03f, -9.0f, -9.0f, -9.0f)
                    reflectiveCurveTo(3.0f, 7.03f, 3.0f, 12.0f)
                    close()
                }
            }
            return _headphones!!
        }

    private var _headphones: ImageVector? = null


    val HighQuality: ImageVector
        get() {
            if (_highQuality != null) {
                return _highQuality!!
            }
            _highQuality = materialIcon(name = "Rounded.HighQuality") {
                materialPath {
                    moveTo(19.0f, 4.0f)
                    lineTo(5.0f, 4.0f)
                    curveToRelative(-1.11f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
                    verticalLineToRelative(12.0f)
                    curveToRelative(0.0f, 1.1f, 0.89f, 2.0f, 2.0f, 2.0f)
                    horizontalLineToRelative(14.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    lineTo(21.0f, 6.0f)
                    curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    close()
                    moveTo(10.25f, 15.0f)
                    curveToRelative(-0.41f, 0.0f, -0.75f, -0.34f, -0.75f, -0.75f)
                    lineTo(9.5f, 13.0f)
                    horizontalLineToRelative(-2.0f)
                    verticalLineToRelative(1.25f)
                    curveToRelative(0.0f, 0.41f, -0.34f, 0.75f, -0.75f, 0.75f)
                    reflectiveCurveTo(6.0f, 14.66f, 6.0f, 14.25f)
                    verticalLineToRelative(-4.5f)
                    curveToRelative(0.0f, -0.41f, 0.34f, -0.75f, 0.75f, -0.75f)
                    reflectiveCurveToRelative(0.75f, 0.34f, 0.75f, 0.75f)
                    verticalLineToRelative(1.75f)
                    horizontalLineToRelative(2.0f)
                    lineTo(9.5f, 9.75f)
                    curveToRelative(0.0f, -0.41f, 0.34f, -0.75f, 0.75f, -0.75f)
                    reflectiveCurveToRelative(0.75f, 0.34f, 0.75f, 0.75f)
                    verticalLineToRelative(4.5f)
                    curveToRelative(0.0f, 0.41f, -0.34f, 0.75f, -0.75f, 0.75f)
                    close()
                    moveTo(18.0f, 14.0f)
                    curveToRelative(0.0f, 0.55f, -0.45f, 1.0f, -1.0f, 1.0f)
                    horizontalLineToRelative(-0.75f)
                    verticalLineToRelative(0.75f)
                    curveToRelative(0.0f, 0.41f, -0.34f, 0.75f, -0.75f, 0.75f)
                    reflectiveCurveToRelative(-0.75f, -0.34f, -0.75f, -0.75f)
                    lineTo(14.75f, 15.0f)
                    lineTo(14.0f, 15.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
                    verticalLineToRelative(-4.0f)
                    curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
                    horizontalLineToRelative(3.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
                    verticalLineToRelative(4.0f)
                    close()
                    moveTo(14.5f, 13.5f)
                    horizontalLineToRelative(2.0f)
                    verticalLineToRelative(-3.0f)
                    horizontalLineToRelative(-2.0f)
                    verticalLineToRelative(3.0f)
                    close()
                }
            }
            return _highQuality!!
        }

    private var _highQuality: ImageVector? = null


    val History: ImageVector
        get() {
            if (_history != null) {
                return _history!!
            }
            _history = materialIcon(name = "Rounded.History") {
                materialPath {
                    moveTo(13.26f, 3.0f)
                    curveTo(8.17f, 2.86f, 4.0f, 6.95f, 4.0f, 12.0f)
                    lineTo(2.21f, 12.0f)
                    curveToRelative(-0.45f, 0.0f, -0.67f, 0.54f, -0.35f, 0.85f)
                    lineToRelative(2.79f, 2.8f)
                    curveToRelative(0.2f, 0.2f, 0.51f, 0.2f, 0.71f, 0.0f)
                    lineToRelative(2.79f, -2.8f)
                    curveToRelative(0.31f, -0.31f, 0.09f, -0.85f, -0.36f, -0.85f)
                    lineTo(6.0f, 12.0f)
                    curveToRelative(0.0f, -3.9f, 3.18f, -7.05f, 7.1f, -7.0f)
                    curveToRelative(3.72f, 0.05f, 6.85f, 3.18f, 6.9f, 6.9f)
                    curveToRelative(0.05f, 3.91f, -3.1f, 7.1f, -7.0f, 7.1f)
                    curveToRelative(-1.61f, 0.0f, -3.1f, -0.55f, -4.28f, -1.48f)
                    curveToRelative(-0.4f, -0.31f, -0.96f, -0.28f, -1.32f, 0.08f)
                    curveToRelative(-0.42f, 0.42f, -0.39f, 1.13f, 0.08f, 1.49f)
                    curveTo(9.0f, 20.29f, 10.91f, 21.0f, 13.0f, 21.0f)
                    curveToRelative(5.05f, 0.0f, 9.14f, -4.17f, 9.0f, -9.26f)
                    curveToRelative(-0.13f, -4.69f, -4.05f, -8.61f, -8.74f, -8.74f)
                    close()
                    moveTo(12.75f, 8.0f)
                    curveToRelative(-0.41f, 0.0f, -0.75f, 0.34f, -0.75f, 0.75f)
                    verticalLineToRelative(3.68f)
                    curveToRelative(0.0f, 0.35f, 0.19f, 0.68f, 0.49f, 0.86f)
                    lineToRelative(3.12f, 1.85f)
                    curveToRelative(0.36f, 0.21f, 0.82f, 0.09f, 1.03f, -0.26f)
                    curveToRelative(0.21f, -0.36f, 0.09f, -0.82f, -0.26f, -1.03f)
                    lineToRelative(-2.88f, -1.71f)
                    verticalLineToRelative(-3.4f)
                    curveToRelative(0.0f, -0.4f, -0.34f, -0.74f, -0.75f, -0.74f)
                    close()
                }
            }
            return _history!!
        }

    private var _history: ImageVector? = null


    val Home: ImageVector
        get() {
            if (_home != null) {
                return _home!!
            }
            _home = materialIcon(name = "Rounded.Home") {
                materialPath {
                    moveTo(10.0f, 19.0f)
                    verticalLineToRelative(-5.0f)
                    horizontalLineToRelative(4.0f)
                    verticalLineToRelative(5.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    horizontalLineToRelative(3.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    verticalLineToRelative(-7.0f)
                    horizontalLineToRelative(1.7f)
                    curveToRelative(0.46f, 0.0f, 0.68f, -0.57f, 0.33f, -0.87f)
                    lineTo(12.67f, 3.6f)
                    curveToRelative(-0.38f, -0.34f, -0.96f, -0.34f, -1.34f, 0.0f)
                    lineToRelative(-8.36f, 7.53f)
                    curveToRelative(-0.34f, 0.3f, -0.13f, 0.87f, 0.33f, 0.87f)
                    horizontalLineTo(5.0f)
                    verticalLineToRelative(7.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    horizontalLineToRelative(3.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    close()
                }
            }
            return _home!!
        }

    private var _home: ImageVector? = null


    val Info: ImageVector
        get() {
            if (_info != null) {
                return _info!!
            }
            _info = materialIcon(name = "Rounded.Info") {
                materialPath {
                    moveTo(12.0f, 2.0f)
                    curveTo(6.48f, 2.0f, 2.0f, 6.48f, 2.0f, 12.0f)
                    reflectiveCurveToRelative(4.48f, 10.0f, 10.0f, 10.0f)
                    reflectiveCurveToRelative(10.0f, -4.48f, 10.0f, -10.0f)
                    reflectiveCurveTo(17.52f, 2.0f, 12.0f, 2.0f)
                    close()
                    moveTo(12.0f, 17.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
                    verticalLineToRelative(-4.0f)
                    curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
                    reflectiveCurveToRelative(1.0f, 0.45f, 1.0f, 1.0f)
                    verticalLineToRelative(4.0f)
                    curveToRelative(0.0f, 0.55f, -0.45f, 1.0f, -1.0f, 1.0f)
                    close()
                    moveTo(13.0f, 9.0f)
                    horizontalLineToRelative(-2.0f)
                    lineTo(11.0f, 7.0f)
                    horizontalLineToRelative(2.0f)
                    verticalLineToRelative(2.0f)
                    close()
                }
            }
            return _info!!
        }

    private var _info: ImageVector? = null


    val Leaderboard: ImageVector
        get() {
            if (_leaderboard != null) {
                return _leaderboard!!
            }
            _leaderboard = materialIcon(name = "Rounded.Leaderboard") {
                materialPath {
                    moveTo(6.5f, 21.0f)
                    horizontalLineTo(3.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
                    verticalLineTo(10.0f)
                    curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
                    horizontalLineToRelative(3.5f)
                    curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
                    verticalLineToRelative(10.0f)
                    curveTo(7.5f, 20.55f, 7.05f, 21.0f, 6.5f, 21.0f)
                    close()
                    moveTo(13.75f, 3.0f)
                    horizontalLineToRelative(-3.5f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
                    verticalLineToRelative(16.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    horizontalLineToRelative(3.5f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    verticalLineTo(4.0f)
                    curveTo(14.75f, 3.45f, 14.3f, 3.0f, 13.75f, 3.0f)
                    close()
                    moveTo(21.0f, 11.0f)
                    horizontalLineToRelative(-3.5f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
                    verticalLineToRelative(8.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    horizontalLineTo(21.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    verticalLineToRelative(-8.0f)
                    curveTo(22.0f, 11.45f, 21.55f, 11.0f, 21.0f, 11.0f)
                    close()
                }
            }
            return _leaderboard!!
        }

    private var _leaderboard: ImageVector? = null


    val LiveTv: ImageVector
        get() {
            if (_liveTv != null) {
                return _liveTv!!
            }
            _liveTv = materialIcon(name = "Rounded.LiveTv") {
                materialPath {
                    moveTo(10.5f, 17.15f)
                    lineToRelative(3.98f, -2.28f)
                    curveToRelative(0.67f, -0.38f, 0.67f, -1.35f, 0.0f, -1.74f)
                    lineToRelative(-3.98f, -2.28f)
                    curveToRelative(-0.67f, -0.38f, -1.5f, 0.11f, -1.5f, 0.87f)
                    verticalLineToRelative(4.55f)
                    curveToRelative(0.0f, 0.77f, 0.83f, 1.26f, 1.5f, 0.88f)
                    close()
                    moveTo(21.0f, 6.0f)
                    horizontalLineToRelative(-7.59f)
                    lineToRelative(2.94f, -2.94f)
                    curveToRelative(0.2f, -0.2f, 0.2f, -0.51f, 0.0f, -0.71f)
                    reflectiveCurveToRelative(-0.51f, -0.2f, -0.71f, 0.0f)
                    lineTo(12.0f, 5.99f)
                    lineTo(8.36f, 2.35f)
                    curveToRelative(-0.2f, -0.2f, -0.51f, -0.2f, -0.71f, 0.0f)
                    reflectiveCurveToRelative(-0.2f, 0.51f, 0.0f, 0.71f)
                    lineTo(10.59f, 6.0f)
                    lineTo(3.0f, 6.0f)
                    curveToRelative(-1.1f, 0.0f, -2.0f, 0.89f, -2.0f, 2.0f)
                    verticalLineToRelative(12.0f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                    horizontalLineToRelative(18.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    lineTo(23.0f, 8.0f)
                    curveToRelative(0.0f, -1.11f, -0.9f, -2.0f, -2.0f, -2.0f)
                    close()
                    moveTo(20.0f, 20.0f)
                    lineTo(4.0f, 20.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
                    lineTo(3.0f, 9.0f)
                    curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
                    horizontalLineToRelative(16.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
                    verticalLineToRelative(10.0f)
                    curveToRelative(0.0f, 0.55f, -0.45f, 1.0f, -1.0f, 1.0f)
                    close()
                }
            }
            return _liveTv!!
        }

    private var _liveTv: ImageVector? = null


    val LocalFireDepartment: ImageVector
        get() {
            if (_localFireDepartment != null) {
                return _localFireDepartment!!
            }
            _localFireDepartment = materialIcon(name = "Rounded.LocalFireDepartment") {
                materialPath {
                    moveTo(12.0f, 12.9f)
                    lineToRelative(-2.03f, 2.0f)
                    curveToRelative(-0.46f, 0.46f, -0.82f, 1.03f, -0.93f, 1.67f)
                    curveTo(8.74f, 18.41f, 10.18f, 20.0f, 12.0f, 20.0f)
                    reflectiveCurveToRelative(3.26f, -1.59f, 2.96f, -3.42f)
                    curveToRelative(-0.11f, -0.64f, -0.46f, -1.22f, -0.93f, -1.67f)
                    lineTo(12.0f, 12.9f)
                    close()
                }
                materialPath {
                    moveTo(15.56f, 6.55f)
                    lineTo(15.56f, 6.55f)
                    curveTo(14.38f, 8.02f, 12.0f, 7.19f, 12.0f, 5.3f)
                    verticalLineTo(3.77f)
                    curveToRelative(0.0f, -0.8f, -0.89f, -1.28f, -1.55f, -0.84f)
                    curveTo(8.12f, 4.49f, 4.0f, 7.97f, 4.0f, 13.0f)
                    curveToRelative(0.0f, 2.92f, 1.56f, 5.47f, 3.89f, 6.86f)
                    curveToRelative(-0.71f, -1.02f, -1.06f, -2.31f, -0.81f, -3.68f)
                    curveToRelative(0.19f, -1.04f, 0.75f, -1.98f, 1.51f, -2.72f)
                    lineToRelative(2.71f, -2.67f)
                    curveToRelative(0.39f, -0.38f, 1.01f, -0.38f, 1.4f, 0.0f)
                    lineToRelative(2.73f, 2.69f)
                    curveToRelative(0.74f, 0.73f, 1.3f, 1.65f, 1.48f, 2.68f)
                    curveToRelative(0.25f, 1.36f, -0.07f, 2.64f, -0.77f, 3.66f)
                    curveToRelative(1.89f, -1.15f, 3.29f, -3.06f, 3.71f, -5.3f)
                    curveToRelative(0.61f, -3.27f, -0.81f, -6.37f, -3.22f, -8.1f)
                    curveTo(16.3f, 6.17f, 15.83f, 6.22f, 15.56f, 6.55f)
                    close()
                }
            }
            return _localFireDepartment!!
        }

    private var _localFireDepartment: ImageVector? = null


    val MonetizationOn: ImageVector
        get() {
            if (_monetizationOn != null) {
                return _monetizationOn!!
            }
            _monetizationOn = materialIcon(name = "Rounded.MonetizationOn") {
                materialPath {
                    moveTo(12.0f, 2.0f)
                    curveTo(6.48f, 2.0f, 2.0f, 6.48f, 2.0f, 12.0f)
                    reflectiveCurveToRelative(4.48f, 10.0f, 10.0f, 10.0f)
                    reflectiveCurveToRelative(10.0f, -4.48f, 10.0f, -10.0f)
                    reflectiveCurveTo(17.52f, 2.0f, 12.0f, 2.0f)
                    close()
                    moveTo(13.41f, 18.09f)
                    verticalLineToRelative(0.58f)
                    curveToRelative(0.0f, 0.73f, -0.6f, 1.33f, -1.33f, 1.33f)
                    horizontalLineToRelative(-0.01f)
                    curveToRelative(-0.73f, 0.0f, -1.33f, -0.6f, -1.33f, -1.33f)
                    verticalLineToRelative(-0.6f)
                    curveToRelative(-1.33f, -0.28f, -2.51f, -1.01f, -3.01f, -2.24f)
                    curveToRelative(-0.23f, -0.55f, 0.2f, -1.16f, 0.8f, -1.16f)
                    horizontalLineToRelative(0.24f)
                    curveToRelative(0.37f, 0.0f, 0.67f, 0.25f, 0.81f, 0.6f)
                    curveToRelative(0.29f, 0.75f, 1.05f, 1.27f, 2.51f, 1.27f)
                    curveToRelative(1.96f, 0.0f, 2.4f, -0.98f, 2.4f, -1.59f)
                    curveToRelative(0.0f, -0.83f, -0.44f, -1.61f, -2.67f, -2.14f)
                    curveToRelative(-2.48f, -0.6f, -4.18f, -1.62f, -4.18f, -3.67f)
                    curveToRelative(0.0f, -1.72f, 1.39f, -2.84f, 3.11f, -3.21f)
                    verticalLineToRelative(-0.6f)
                    curveToRelative(0.0f, -0.73f, 0.6f, -1.33f, 1.33f, -1.33f)
                    horizontalLineToRelative(0.01f)
                    curveToRelative(0.73f, 0.0f, 1.33f, 0.6f, 1.33f, 1.33f)
                    verticalLineToRelative(0.62f)
                    curveToRelative(1.38f, 0.34f, 2.25f, 1.2f, 2.63f, 2.26f)
                    curveToRelative(0.2f, 0.55f, -0.22f, 1.13f, -0.81f, 1.13f)
                    horizontalLineToRelative(-0.26f)
                    curveToRelative(-0.37f, 0.0f, -0.67f, -0.26f, -0.77f, -0.62f)
                    curveToRelative(-0.23f, -0.76f, -0.86f, -1.25f, -2.12f, -1.25f)
                    curveToRelative(-1.5f, 0.0f, -2.4f, 0.68f, -2.4f, 1.64f)
                    curveToRelative(0.0f, 0.84f, 0.65f, 1.39f, 2.67f, 1.91f)
                    reflectiveCurveToRelative(4.18f, 1.39f, 4.18f, 3.91f)
                    curveToRelative(-0.02f, 1.83f, -1.39f, 2.83f, -3.13f, 3.16f)
                    close()
                }
            }
            return _monetizationOn!!
        }

    private var _monetizationOn: ImageVector? = null


    val Notifications: ImageVector
        get() {
            if (_notifications != null) {
                return _notifications!!
            }
            _notifications = materialIcon(name = "Rounded.Notifications") {
                materialPath {
                    moveTo(12.0f, 22.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    horizontalLineToRelative(-4.0f)
                    curveToRelative(0.0f, 1.1f, 0.89f, 2.0f, 2.0f, 2.0f)
                    close()
                    moveTo(18.0f, 16.0f)
                    verticalLineToRelative(-5.0f)
                    curveToRelative(0.0f, -3.07f, -1.64f, -5.64f, -4.5f, -6.32f)
                    lineTo(13.5f, 4.0f)
                    curveToRelative(0.0f, -0.83f, -0.67f, -1.5f, -1.5f, -1.5f)
                    reflectiveCurveToRelative(-1.5f, 0.67f, -1.5f, 1.5f)
                    verticalLineToRelative(0.68f)
                    curveTo(7.63f, 5.36f, 6.0f, 7.92f, 6.0f, 11.0f)
                    verticalLineToRelative(5.0f)
                    lineToRelative(-1.29f, 1.29f)
                    curveToRelative(-0.63f, 0.63f, -0.19f, 1.71f, 0.7f, 1.71f)
                    horizontalLineToRelative(13.17f)
                    curveToRelative(0.89f, 0.0f, 1.34f, -1.08f, 0.71f, -1.71f)
                    lineTo(18.0f, 16.0f)
                    close()
                }
            }
            return _notifications!!
        }

    private var _notifications: ImageVector? = null


    val Palette: ImageVector
        get() {
            if (_palette != null) {
                return _palette!!
            }
            _palette = materialIcon(name = "Rounded.Palette") {
                materialPath {
                    moveTo(12.0f, 2.0f)
                    curveTo(6.49f, 2.0f, 2.0f, 6.49f, 2.0f, 12.0f)
                    reflectiveCurveToRelative(4.49f, 10.0f, 10.0f, 10.0f)
                    curveToRelative(1.38f, 0.0f, 2.5f, -1.12f, 2.5f, -2.5f)
                    curveToRelative(0.0f, -0.61f, -0.23f, -1.2f, -0.64f, -1.67f)
                    curveToRelative(-0.08f, -0.1f, -0.13f, -0.21f, -0.13f, -0.33f)
                    curveToRelative(0.0f, -0.28f, 0.22f, -0.5f, 0.5f, -0.5f)
                    horizontalLineTo(16.0f)
                    curveToRelative(3.31f, 0.0f, 6.0f, -2.69f, 6.0f, -6.0f)
                    curveTo(22.0f, 6.04f, 17.51f, 2.0f, 12.0f, 2.0f)
                    close()
                    moveTo(17.5f, 13.0f)
                    curveToRelative(-0.83f, 0.0f, -1.5f, -0.67f, -1.5f, -1.5f)
                    curveToRelative(0.0f, -0.83f, 0.67f, -1.5f, 1.5f, -1.5f)
                    reflectiveCurveToRelative(1.5f, 0.67f, 1.5f, 1.5f)
                    curveTo(19.0f, 12.33f, 18.33f, 13.0f, 17.5f, 13.0f)
                    close()
                    moveTo(14.5f, 9.0f)
                    curveTo(13.67f, 9.0f, 13.0f, 8.33f, 13.0f, 7.5f)
                    curveTo(13.0f, 6.67f, 13.67f, 6.0f, 14.5f, 6.0f)
                    reflectiveCurveTo(16.0f, 6.67f, 16.0f, 7.5f)
                    curveTo(16.0f, 8.33f, 15.33f, 9.0f, 14.5f, 9.0f)
                    close()
                    moveTo(5.0f, 11.5f)
                    curveTo(5.0f, 10.67f, 5.67f, 10.0f, 6.5f, 10.0f)
                    reflectiveCurveTo(8.0f, 10.67f, 8.0f, 11.5f)
                    curveTo(8.0f, 12.33f, 7.33f, 13.0f, 6.5f, 13.0f)
                    reflectiveCurveTo(5.0f, 12.33f, 5.0f, 11.5f)
                    close()
                    moveTo(11.0f, 7.5f)
                    curveTo(11.0f, 8.33f, 10.33f, 9.0f, 9.5f, 9.0f)
                    reflectiveCurveTo(8.0f, 8.33f, 8.0f, 7.5f)
                    curveTo(8.0f, 6.67f, 8.67f, 6.0f, 9.5f, 6.0f)
                    reflectiveCurveTo(11.0f, 6.67f, 11.0f, 7.5f)
                    close()
                }
            }
            return _palette!!
        }

    private var _palette: ImageVector? = null


    val Pause: ImageVector
        get() {
            if (_pause != null) {
                return _pause!!
            }
            _pause = materialIcon(name = "Rounded.Pause") {
                materialPath {
                    moveTo(8.0f, 19.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    lineTo(10.0f, 7.0f)
                    curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    reflectiveCurveToRelative(-2.0f, 0.9f, -2.0f, 2.0f)
                    verticalLineToRelative(10.0f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                    close()
                    moveTo(14.0f, 7.0f)
                    verticalLineToRelative(10.0f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                    reflectiveCurveToRelative(2.0f, -0.9f, 2.0f, -2.0f)
                    lineTo(18.0f, 7.0f)
                    curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    reflectiveCurveToRelative(-2.0f, 0.9f, -2.0f, 2.0f)
                    close()
                }
            }
            return _pause!!
        }

    private var _pause: ImageVector? = null


    val Person: ImageVector
        get() {
            if (_person != null) {
                return _person!!
            }
            _person = materialIcon(name = "Rounded.Person") {
                materialPath {
                    moveTo(12.0f, 12.0f)
                    curveToRelative(2.21f, 0.0f, 4.0f, -1.79f, 4.0f, -4.0f)
                    reflectiveCurveToRelative(-1.79f, -4.0f, -4.0f, -4.0f)
                    reflectiveCurveToRelative(-4.0f, 1.79f, -4.0f, 4.0f)
                    reflectiveCurveToRelative(1.79f, 4.0f, 4.0f, 4.0f)
                    close()
                    moveTo(12.0f, 14.0f)
                    curveToRelative(-2.67f, 0.0f, -8.0f, 1.34f, -8.0f, 4.0f)
                    verticalLineToRelative(1.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    horizontalLineToRelative(14.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    verticalLineToRelative(-1.0f)
                    curveToRelative(0.0f, -2.66f, -5.33f, -4.0f, -8.0f, -4.0f)
                    close()
                }
            }
            return _person!!
        }

    private var _person: ImageVector? = null


    val PlayArrow: ImageVector
        get() {
            if (_playArrow != null) {
                return _playArrow!!
            }
            _playArrow = materialIcon(name = "Rounded.PlayArrow") {
                materialPath {
                    moveTo(8.0f, 6.82f)
                    verticalLineToRelative(10.36f)
                    curveToRelative(0.0f, 0.79f, 0.87f, 1.27f, 1.54f, 0.84f)
                    lineToRelative(8.14f, -5.18f)
                    curveToRelative(0.62f, -0.39f, 0.62f, -1.29f, 0.0f, -1.69f)
                    lineTo(9.54f, 5.98f)
                    curveTo(8.87f, 5.55f, 8.0f, 6.03f, 8.0f, 6.82f)
                    close()
                }
            }
            return _playArrow!!
        }

    private var _playArrow: ImageVector? = null


    val PlayCircle: ImageVector
        get() {
            if (_playCircle != null) {
                return _playCircle!!
            }
            _playCircle = materialIcon(name = "Rounded.PlayCircle") {
                materialPath {
                    moveTo(12.0f, 2.0f)
                    curveTo(6.48f, 2.0f, 2.0f, 6.48f, 2.0f, 12.0f)
                    reflectiveCurveToRelative(4.48f, 10.0f, 10.0f, 10.0f)
                    reflectiveCurveToRelative(10.0f, -4.48f, 10.0f, -10.0f)
                    reflectiveCurveTo(17.52f, 2.0f, 12.0f, 2.0f)
                    close()
                    moveTo(9.5f, 14.67f)
                    verticalLineTo(9.33f)
                    curveToRelative(0.0f, -0.79f, 0.88f, -1.27f, 1.54f, -0.84f)
                    lineToRelative(4.15f, 2.67f)
                    curveToRelative(0.61f, 0.39f, 0.61f, 1.29f, 0.0f, 1.68f)
                    lineToRelative(-4.15f, 2.67f)
                    curveTo(10.38f, 15.94f, 9.5f, 15.46f, 9.5f, 14.67f)
                    close()
                }
            }
            return _playCircle!!
        }

    private var _playCircle: ImageVector? = null


    val Refresh: ImageVector
        get() {
            if (_refresh != null) {
                return _refresh!!
            }
            _refresh = materialIcon(name = "Rounded.Refresh") {
                materialPath {
                    moveTo(17.65f, 6.35f)
                    curveToRelative(-1.63f, -1.63f, -3.94f, -2.57f, -6.48f, -2.31f)
                    curveToRelative(-3.67f, 0.37f, -6.69f, 3.35f, -7.1f, 7.02f)
                    curveTo(3.52f, 15.91f, 7.27f, 20.0f, 12.0f, 20.0f)
                    curveToRelative(3.19f, 0.0f, 5.93f, -1.87f, 7.21f, -4.56f)
                    curveToRelative(0.32f, -0.67f, -0.16f, -1.44f, -0.9f, -1.44f)
                    curveToRelative(-0.37f, 0.0f, -0.72f, 0.2f, -0.88f, 0.53f)
                    curveToRelative(-1.13f, 2.43f, -3.84f, 3.97f, -6.8f, 3.31f)
                    curveToRelative(-2.22f, -0.49f, -4.01f, -2.3f, -4.48f, -4.52f)
                    curveTo(5.31f, 9.44f, 8.26f, 6.0f, 12.0f, 6.0f)
                    curveToRelative(1.66f, 0.0f, 3.14f, 0.69f, 4.22f, 1.78f)
                    lineToRelative(-1.51f, 1.51f)
                    curveToRelative(-0.63f, 0.63f, -0.19f, 1.71f, 0.7f, 1.71f)
                    horizontalLineTo(19.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    verticalLineTo(6.41f)
                    curveToRelative(0.0f, -0.89f, -1.08f, -1.34f, -1.71f, -0.71f)
                    lineToRelative(-0.64f, 0.65f)
                    close()
                }
            }
            return _refresh!!
        }

    private var _refresh: ImageVector? = null


    val Reorder: ImageVector
        get() {
            if (_reorder != null) {
                return _reorder!!
            }
            _reorder = materialIcon(name = "Rounded.Reorder") {
                materialPath {
                    moveTo(4.0f, 15.0f)
                    horizontalLineToRelative(16.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
                    lineTo(4.0f, 13.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
                    reflectiveCurveToRelative(0.45f, 1.0f, 1.0f, 1.0f)
                    close()
                    moveTo(4.0f, 19.0f)
                    horizontalLineToRelative(16.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
                    lineTo(4.0f, 17.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
                    reflectiveCurveToRelative(0.45f, 1.0f, 1.0f, 1.0f)
                    close()
                    moveTo(4.0f, 11.0f)
                    horizontalLineToRelative(16.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
                    lineTo(4.0f, 9.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
                    reflectiveCurveToRelative(0.45f, 1.0f, 1.0f, 1.0f)
                    close()
                    moveTo(3.0f, 6.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    horizontalLineToRelative(16.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
                    lineTo(4.0f, 5.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
                    close()
                }
            }
            return _reorder!!
        }

    private var _reorder: ImageVector? = null


    val Replay10: ImageVector
        get() {
            if (_replay10 != null) {
                return _replay10!!
            }
            _replay10 = materialIcon(name = "Rounded.Replay10") {
                materialPath {
                    moveTo(11.99f, 5.0f)
                    lineTo(11.99f, 2.21f)
                    curveToRelative(0.0f, -0.45f, -0.54f, -0.67f, -0.85f, -0.35f)
                    lineTo(7.35f, 5.65f)
                    curveToRelative(-0.2f, 0.2f, -0.2f, 0.51f, 0.0f, 0.71f)
                    lineToRelative(3.79f, 3.79f)
                    curveToRelative(0.31f, 0.31f, 0.85f, 0.09f, 0.85f, -0.35f)
                    lineTo(11.99f, 7.0f)
                    curveToRelative(3.73f, 0.0f, 6.68f, 3.42f, 5.86f, 7.29f)
                    curveToRelative(-0.47f, 2.27f, -2.31f, 4.1f, -4.57f, 4.57f)
                    curveToRelative(-3.57f, 0.75f, -6.75f, -1.7f, -7.23f, -5.01f)
                    curveToRelative(-0.06f, -0.48f, -0.48f, -0.85f, -0.98f, -0.85f)
                    curveToRelative(-0.6f, 0.0f, -1.08f, 0.53f, -1.0f, 1.13f)
                    curveToRelative(0.62f, 4.39f, 4.8f, 7.64f, 9.53f, 6.72f)
                    curveToRelative(3.12f, -0.61f, 5.63f, -3.12f, 6.24f, -6.24f)
                    curveToRelative(0.99f, -5.13f, -2.9f, -9.61f, -7.85f, -9.61f)
                    close()
                    moveTo(10.89f, 16.0f)
                    horizontalLineToRelative(-0.85f)
                    verticalLineToRelative(-3.26f)
                    lineToRelative(-1.01f, 0.31f)
                    verticalLineToRelative(-0.69f)
                    lineToRelative(1.77f, -0.63f)
                    horizontalLineToRelative(0.09f)
                    lineTo(10.89f, 16.0f)
                    close()
                    moveTo(15.17f, 14.24f)
                    curveToRelative(0.0f, 0.32f, -0.03f, 0.6f, -0.1f, 0.82f)
                    reflectiveCurveToRelative(-0.17f, 0.42f, -0.29f, 0.57f)
                    reflectiveCurveToRelative(-0.28f, 0.26f, -0.45f, 0.33f)
                    reflectiveCurveToRelative(-0.37f, 0.1f, -0.59f, 0.1f)
                    reflectiveCurveToRelative(-0.41f, -0.03f, -0.59f, -0.1f)
                    reflectiveCurveToRelative(-0.33f, -0.18f, -0.46f, -0.33f)
                    reflectiveCurveToRelative(-0.23f, -0.34f, -0.3f, -0.57f)
                    reflectiveCurveToRelative(-0.11f, -0.5f, -0.11f, -0.82f)
                    verticalLineToRelative(-0.74f)
                    curveToRelative(0.0f, -0.32f, 0.03f, -0.6f, 0.1f, -0.82f)
                    reflectiveCurveToRelative(0.17f, -0.42f, 0.29f, -0.57f)
                    reflectiveCurveToRelative(0.28f, -0.26f, 0.45f, -0.33f)
                    reflectiveCurveToRelative(0.37f, -0.1f, 0.59f, -0.1f)
                    reflectiveCurveToRelative(0.41f, 0.03f, 0.59f, 0.1f)
                    reflectiveCurveToRelative(0.33f, 0.18f, 0.46f, 0.33f)
                    reflectiveCurveToRelative(0.23f, 0.34f, 0.3f, 0.57f)
                    reflectiveCurveToRelative(0.11f, 0.5f, 0.11f, 0.82f)
                    verticalLineToRelative(0.74f)
                    close()
                    moveTo(14.32f, 13.38f)
                    curveToRelative(0.0f, -0.19f, -0.01f, -0.35f, -0.04f, -0.48f)
                    reflectiveCurveToRelative(-0.07f, -0.23f, -0.12f, -0.31f)
                    reflectiveCurveToRelative(-0.11f, -0.14f, -0.19f, -0.17f)
                    reflectiveCurveToRelative(-0.16f, -0.05f, -0.25f, -0.05f)
                    reflectiveCurveToRelative(-0.18f, 0.02f, -0.25f, 0.05f)
                    reflectiveCurveToRelative(-0.14f, 0.09f, -0.19f, 0.17f)
                    reflectiveCurveToRelative(-0.09f, 0.18f, -0.12f, 0.31f)
                    reflectiveCurveToRelative(-0.04f, 0.29f, -0.04f, 0.48f)
                    verticalLineToRelative(0.97f)
                    curveToRelative(0.0f, 0.19f, 0.01f, 0.35f, 0.04f, 0.48f)
                    reflectiveCurveToRelative(0.07f, 0.24f, 0.12f, 0.32f)
                    reflectiveCurveToRelative(0.11f, 0.14f, 0.19f, 0.17f)
                    reflectiveCurveToRelative(0.16f, 0.05f, 0.25f, 0.05f)
                    reflectiveCurveToRelative(0.18f, -0.02f, 0.25f, -0.05f)
                    reflectiveCurveToRelative(0.14f, -0.09f, 0.19f, -0.17f)
                    reflectiveCurveToRelative(0.09f, -0.19f, 0.11f, -0.32f)
                    reflectiveCurveToRelative(0.04f, -0.29f, 0.04f, -0.48f)
                    verticalLineToRelative(-0.97f)
                    close()
                }
            }
            return _replay10!!
        }

    private var _replay10: ImageVector? = null


    val RestartAlt: ImageVector
        get() {
            if (_restartAlt != null) {
                return _restartAlt!!
            }
            _restartAlt = materialIcon(name = "Rounded.RestartAlt") {
                materialPath {
                    moveTo(12.0f, 5.0f)
                    verticalLineTo(3.21f)
                    curveToRelative(0.0f, -0.45f, -0.54f, -0.67f, -0.85f, -0.35f)
                    lineTo(8.35f, 5.65f)
                    curveToRelative(-0.2f, 0.2f, -0.2f, 0.51f, 0.0f, 0.71f)
                    lineToRelative(2.79f, 2.79f)
                    curveTo(11.46f, 9.46f, 12.0f, 9.24f, 12.0f, 8.79f)
                    verticalLineTo(7.0f)
                    curveToRelative(3.31f, 0.0f, 6.0f, 2.69f, 6.0f, 6.0f)
                    curveToRelative(0.0f, 2.72f, -1.83f, 5.02f, -4.31f, 5.75f)
                    curveTo(13.27f, 18.87f, 13.0f, 19.27f, 13.0f, 19.7f)
                    verticalLineToRelative(0.0f)
                    curveToRelative(0.0f, 0.65f, 0.62f, 1.16f, 1.25f, 0.97f)
                    curveTo(17.57f, 19.7f, 20.0f, 16.64f, 20.0f, 13.0f)
                    curveTo(20.0f, 8.58f, 16.42f, 5.0f, 12.0f, 5.0f)
                    close()
                }
                materialPath {
                    moveTo(6.0f, 13.0f)
                    curveToRelative(0.0f, -1.34f, 0.44f, -2.58f, 1.19f, -3.59f)
                    curveToRelative(0.3f, -0.4f, 0.26f, -0.95f, -0.09f, -1.31f)
                    lineToRelative(0.0f, 0.0f)
                    curveTo(6.68f, 7.68f, 5.96f, 7.72f, 5.6f, 8.2f)
                    curveTo(4.6f, 9.54f, 4.0f, 11.2f, 4.0f, 13.0f)
                    curveToRelative(0.0f, 3.64f, 2.43f, 6.7f, 5.75f, 7.67f)
                    curveTo(10.38f, 20.86f, 11.0f, 20.35f, 11.0f, 19.7f)
                    verticalLineToRelative(0.0f)
                    curveToRelative(0.0f, -0.43f, -0.27f, -0.83f, -0.69f, -0.95f)
                    curveTo(7.83f, 18.02f, 6.0f, 15.72f, 6.0f, 13.0f)
                    close()
                }
            }
            return _restartAlt!!
        }

    private var _restartAlt: ImageVector? = null


    val Search: ImageVector
        get() {
            if (_search != null) {
                return _search!!
            }
            _search = materialIcon(name = "Rounded.Search") {
                materialPath {
                    moveTo(15.5f, 14.0f)
                    horizontalLineToRelative(-0.79f)
                    lineToRelative(-0.28f, -0.27f)
                    curveToRelative(1.2f, -1.4f, 1.82f, -3.31f, 1.48f, -5.34f)
                    curveToRelative(-0.47f, -2.78f, -2.79f, -5.0f, -5.59f, -5.34f)
                    curveToRelative(-4.23f, -0.52f, -7.79f, 3.04f, -7.27f, 7.27f)
                    curveToRelative(0.34f, 2.8f, 2.56f, 5.12f, 5.34f, 5.59f)
                    curveToRelative(2.03f, 0.34f, 3.94f, -0.28f, 5.34f, -1.48f)
                    lineToRelative(0.27f, 0.28f)
                    verticalLineToRelative(0.79f)
                    lineToRelative(4.25f, 4.25f)
                    curveToRelative(0.41f, 0.41f, 1.08f, 0.41f, 1.49f, 0.0f)
                    curveToRelative(0.41f, -0.41f, 0.41f, -1.08f, 0.0f, -1.49f)
                    lineTo(15.5f, 14.0f)
                    close()
                    moveTo(9.5f, 14.0f)
                    curveTo(7.01f, 14.0f, 5.0f, 11.99f, 5.0f, 9.5f)
                    reflectiveCurveTo(7.01f, 5.0f, 9.5f, 5.0f)
                    reflectiveCurveTo(14.0f, 7.01f, 14.0f, 9.5f)
                    reflectiveCurveTo(11.99f, 14.0f, 9.5f, 14.0f)
                    close()
                }
            }
            return _search!!
        }

    private var _search: ImageVector? = null


    val Speed: ImageVector
        get() {
            if (_speed != null) {
                return _speed!!
            }
            _speed = materialIcon(name = "Rounded.Speed") {
                materialPath {
                    moveTo(19.46f, 10.0f)
                    arcToRelative(1.0f, 1.0f, 0.0f, false, false, -0.07f, 1.0f)
                    arcToRelative(7.55f, 7.55f, 0.0f, false, true, 0.52f, 1.81f)
                    arcToRelative(8.0f, 8.0f, 0.0f, false, true, -0.69f, 4.73f)
                    arcToRelative(1.0f, 1.0f, 0.0f, false, true, -0.89f, 0.53f)
                    horizontalLineTo(5.68f)
                    arcToRelative(1.0f, 1.0f, 0.0f, false, true, -0.89f, -0.54f)
                    arcTo(8.0f, 8.0f, 0.0f, false, true, 13.0f, 6.06f)
                    arcToRelative(7.69f, 7.69f, 0.0f, false, true, 2.11f, 0.56f)
                    arcToRelative(1.0f, 1.0f, 0.0f, false, false, 1.0f, -0.07f)
                    arcToRelative(1.0f, 1.0f, 0.0f, false, false, -0.17f, -1.76f)
                    arcTo(10.0f, 10.0f, 0.0f, false, false, 3.35f, 19.0f)
                    arcToRelative(2.0f, 2.0f, 0.0f, false, false, 1.72f, 1.0f)
                    horizontalLineToRelative(13.85f)
                    arcToRelative(2.0f, 2.0f, 0.0f, false, false, 1.74f, -1.0f)
                    arcToRelative(10.0f, 10.0f, 0.0f, false, false, 0.55f, -8.89f)
                    arcToRelative(1.0f, 1.0f, 0.0f, false, false, -1.75f, -0.11f)
                    close()
                }
                materialPath {
                    moveTo(10.59f, 12.59f)
                    arcToRelative(2.0f, 2.0f, 0.0f, false, false, 2.83f, 2.83f)
                    lineToRelative(5.66f, -8.49f)
                    close()
                }
            }
            return _speed!!
        }

    private var _speed: ImageVector? = null


    val Star: ImageVector
        get() {
            if (_star != null) {
                return _star!!
            }
            _star = materialIcon(name = "Rounded.Star") {
                materialPath {
                    moveTo(12.0f, 17.27f)
                    lineToRelative(4.15f, 2.51f)
                    curveToRelative(0.76f, 0.46f, 1.69f, -0.22f, 1.49f, -1.08f)
                    lineToRelative(-1.1f, -4.72f)
                    lineToRelative(3.67f, -3.18f)
                    curveToRelative(0.67f, -0.58f, 0.31f, -1.68f, -0.57f, -1.75f)
                    lineToRelative(-4.83f, -0.41f)
                    lineToRelative(-1.89f, -4.46f)
                    curveToRelative(-0.34f, -0.81f, -1.5f, -0.81f, -1.84f, 0.0f)
                    lineTo(9.19f, 8.63f)
                    lineTo(4.36f, 9.04f)
                    curveToRelative(-0.88f, 0.07f, -1.24f, 1.17f, -0.57f, 1.75f)
                    lineToRelative(3.67f, 3.18f)
                    lineToRelative(-1.1f, 4.72f)
                    curveToRelative(-0.2f, 0.86f, 0.73f, 1.54f, 1.49f, 1.08f)
                    lineTo(12.0f, 17.27f)
                    close()
                }
            }
            return _star!!
        }

    private var _star: ImageVector? = null


    val StarBorder: ImageVector
        get() {
            if (_starBorder != null) {
                return _starBorder!!
            }
            _starBorder = materialIcon(name = "Rounded.StarBorder") {
                materialPath {
                    moveTo(19.65f, 9.04f)
                    lineToRelative(-4.84f, -0.42f)
                    lineToRelative(-1.89f, -4.45f)
                    curveToRelative(-0.34f, -0.81f, -1.5f, -0.81f, -1.84f, 0.0f)
                    lineTo(9.19f, 8.63f)
                    lineToRelative(-4.83f, 0.41f)
                    curveToRelative(-0.88f, 0.07f, -1.24f, 1.17f, -0.57f, 1.75f)
                    lineToRelative(3.67f, 3.18f)
                    lineToRelative(-1.1f, 4.72f)
                    curveToRelative(-0.2f, 0.86f, 0.73f, 1.54f, 1.49f, 1.08f)
                    lineToRelative(4.15f, -2.5f)
                    lineToRelative(4.15f, 2.51f)
                    curveToRelative(0.76f, 0.46f, 1.69f, -0.22f, 1.49f, -1.08f)
                    lineToRelative(-1.1f, -4.73f)
                    lineToRelative(3.67f, -3.18f)
                    curveToRelative(0.67f, -0.58f, 0.32f, -1.68f, -0.56f, -1.75f)
                    close()
                    moveTo(12.0f, 15.4f)
                    lineToRelative(-3.76f, 2.27f)
                    lineToRelative(1.0f, -4.28f)
                    lineToRelative(-3.32f, -2.88f)
                    lineToRelative(4.38f, -0.38f)
                    lineTo(12.0f, 6.1f)
                    lineToRelative(1.71f, 4.04f)
                    lineToRelative(4.38f, 0.38f)
                    lineToRelative(-3.32f, 2.88f)
                    lineToRelative(1.0f, 4.28f)
                    lineTo(12.0f, 15.4f)
                    close()
                }
            }
            return _starBorder!!
        }

    private var _starBorder: ImageVector? = null


    val Subtitles: ImageVector
        get() {
            if (_subtitles != null) {
                return _subtitles!!
            }
            _subtitles = materialIcon(name = "Rounded.Subtitles") {
                materialPath {
                    moveTo(20.0f, 4.0f)
                    lineTo(4.0f, 4.0f)
                    curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
                    verticalLineToRelative(12.0f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                    horizontalLineToRelative(16.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    lineTo(22.0f, 6.0f)
                    curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    close()
                    moveTo(5.0f, 12.0f)
                    horizontalLineToRelative(2.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
                    reflectiveCurveToRelative(-0.45f, 1.0f, -1.0f, 1.0f)
                    lineTo(5.0f, 14.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(0.45f, -1.0f, 1.0f, -1.0f)
                    close()
                    moveTo(13.0f, 18.0f)
                    lineTo(5.0f, 18.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(0.45f, -1.0f, 1.0f, -1.0f)
                    horizontalLineToRelative(8.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
                    reflectiveCurveToRelative(-0.45f, 1.0f, -1.0f, 1.0f)
                    close()
                    moveTo(19.0f, 18.0f)
                    horizontalLineToRelative(-2.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(0.45f, -1.0f, 1.0f, -1.0f)
                    horizontalLineToRelative(2.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
                    reflectiveCurveToRelative(-0.45f, 1.0f, -1.0f, 1.0f)
                    close()
                    moveTo(19.0f, 14.0f)
                    horizontalLineToRelative(-8.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(0.45f, -1.0f, 1.0f, -1.0f)
                    horizontalLineToRelative(8.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
                    reflectiveCurveToRelative(-0.45f, 1.0f, -1.0f, 1.0f)
                    close()
                }
            }
            return _subtitles!!
        }

    private var _subtitles: ImageVector? = null


    val SubtitlesOff: ImageVector
        get() {
            if (_subtitlesOff != null) {
                return _subtitlesOff!!
            }
            _subtitlesOff = materialIcon(name = "Rounded.SubtitlesOff") {
                materialPath {
                    moveTo(20.0f, 4.0f)
                    horizontalLineTo(6.83f)
                    lineToRelative(8.0f, 8.0f)
                    horizontalLineTo(19.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
                    curveToRelative(0.0f, 0.55f, -0.45f, 1.0f, -1.0f, 1.0f)
                    horizontalLineToRelative(-2.17f)
                    lineToRelative(4.93f, 4.93f)
                    curveTo(21.91f, 18.65f, 22.0f, 18.34f, 22.0f, 18.0f)
                    verticalLineTo(6.0f)
                    curveTo(22.0f, 4.9f, 21.1f, 4.0f, 20.0f, 4.0f)
                    close()
                }
                materialPath {
                    moveTo(20.0f, 20.0f)
                    lineToRelative(-6.0f, -6.0f)
                    lineToRelative(-1.71f, -1.71f)
                    lineTo(12.0f, 12.0f)
                    lineTo(3.16f, 3.16f)
                    curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0.0f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0.0f, 1.41f)
                    lineToRelative(0.49f, 0.49f)
                    curveTo(2.09f, 5.35f, 2.0f, 5.66f, 2.0f, 6.0f)
                    verticalLineToRelative(12.0f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                    horizontalLineToRelative(13.17f)
                    lineToRelative(2.25f, 2.25f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0.0f)
                    curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0.0f, -1.41f)
                    lineTo(20.0f, 20.0f)
                    close()
                    moveTo(8.0f, 13.0f)
                    curveToRelative(0.0f, 0.55f, -0.45f, 1.0f, -1.0f, 1.0f)
                    horizontalLineTo(5.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
                    curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
                    horizontalLineToRelative(2.0f)
                    curveTo(7.55f, 12.0f, 8.0f, 12.45f, 8.0f, 13.0f)
                    close()
                    moveTo(14.0f, 17.0f)
                    curveToRelative(0.0f, 0.55f, -0.45f, 1.0f, -1.0f, 1.0f)
                    horizontalLineTo(5.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
                    curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
                    horizontalLineToRelative(8.0f)
                    curveToRelative(0.08f, 0.0f, 0.14f, 0.03f, 0.21f, 0.04f)
                    lineToRelative(0.74f, 0.74f)
                    curveTo(13.97f, 16.86f, 14.0f, 16.92f, 14.0f, 17.0f)
                    close()
                }
            }
            return _subtitlesOff!!
        }

    private var _subtitlesOff: ImageVector? = null


    val SwapVert: ImageVector
        get() {
            if (_swapVert != null) {
                return _swapVert!!
            }
            _swapVert = materialIcon(name = "Rounded.SwapVert") {
                materialPath {
                    moveTo(16.0f, 17.01f)
                    verticalLineTo(11.0f)
                    curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1.0f)
                    verticalLineToRelative(6.01f)
                    horizontalLineToRelative(-1.79f)
                    curveToRelative(-0.45f, 0.0f, -0.67f, 0.54f, -0.35f, 0.85f)
                    lineToRelative(2.79f, 2.78f)
                    curveToRelative(0.2f, 0.19f, 0.51f, 0.19f, 0.71f, 0.0f)
                    lineToRelative(2.79f, -2.78f)
                    curveToRelative(0.32f, -0.31f, 0.09f, -0.85f, -0.35f, -0.85f)
                    horizontalLineTo(16.0f)
                    close()
                    moveTo(8.65f, 3.35f)
                    lineTo(5.86f, 6.14f)
                    curveToRelative(-0.32f, 0.31f, -0.1f, 0.85f, 0.35f, 0.85f)
                    horizontalLineTo(8.0f)
                    verticalLineTo(13.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    reflectiveCurveToRelative(1.0f, -0.45f, 1.0f, -1.0f)
                    verticalLineTo(6.99f)
                    horizontalLineToRelative(1.79f)
                    curveToRelative(0.45f, 0.0f, 0.67f, -0.54f, 0.35f, -0.85f)
                    lineTo(9.35f, 3.35f)
                    curveToRelative(-0.19f, -0.19f, -0.51f, -0.19f, -0.7f, 0.0f)
                    close()
                }
            }
            return _swapVert!!
        }

    private var _swapVert: ImageVector? = null


    val ThumbUp: ImageVector
        get() {
            if (_thumbUp != null) {
                return _thumbUp!!
            }
            _thumbUp = materialIcon(name = "Rounded.ThumbUp") {
                materialPath {
                    moveTo(13.12f, 2.06f)
                    lineTo(7.58f, 7.6f)
                    curveToRelative(-0.37f, 0.37f, -0.58f, 0.88f, -0.58f, 1.41f)
                    verticalLineTo(19.0f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                    horizontalLineToRelative(9.0f)
                    curveToRelative(0.8f, 0.0f, 1.52f, -0.48f, 1.84f, -1.21f)
                    lineToRelative(3.26f, -7.61f)
                    curveTo(23.94f, 10.2f, 22.49f, 8.0f, 20.34f, 8.0f)
                    horizontalLineToRelative(-5.65f)
                    lineToRelative(0.95f, -4.58f)
                    curveToRelative(0.1f, -0.5f, -0.05f, -1.01f, -0.41f, -1.37f)
                    curveToRelative(-0.59f, -0.58f, -1.53f, -0.58f, -2.11f, 0.01f)
                    close()
                    moveTo(3.0f, 21.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    verticalLineToRelative(-8.0f)
                    curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    reflectiveCurveToRelative(-2.0f, 0.9f, -2.0f, 2.0f)
                    verticalLineToRelative(8.0f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                    close()
                }
            }
            return _thumbUp!!
        }

    private var _thumbUp: ImageVector? = null


    val ThumbUpOffAlt: ImageVector
        get() {
            if (_thumbUpOffAlt != null) {
                return _thumbUpOffAlt!!
            }
            _thumbUpOffAlt = materialIcon(name = "Rounded.ThumbUpOffAlt") {
                materialPath {
                    moveTo(13.12f, 2.06f)
                    lineTo(7.58f, 7.6f)
                    curveTo(7.21f, 7.97f, 7.0f, 8.48f, 7.0f, 9.01f)
                    verticalLineTo(19.0f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                    horizontalLineToRelative(9.0f)
                    curveToRelative(0.8f, 0.0f, 1.52f, -0.48f, 1.84f, -1.21f)
                    lineToRelative(3.26f, -7.61f)
                    curveTo(23.94f, 10.2f, 22.49f, 8.0f, 20.34f, 8.0f)
                    horizontalLineToRelative(-5.65f)
                    lineToRelative(0.95f, -4.58f)
                    curveToRelative(0.1f, -0.5f, -0.05f, -1.01f, -0.41f, -1.37f)
                    curveTo(14.64f, 1.47f, 13.7f, 1.47f, 13.12f, 2.06f)
                    close()
                    moveTo(3.0f, 21.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    verticalLineToRelative(-8.0f)
                    curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    reflectiveCurveToRelative(-2.0f, 0.9f, -2.0f, 2.0f)
                    verticalLineToRelative(8.0f)
                    curveTo(1.0f, 20.1f, 1.9f, 21.0f, 3.0f, 21.0f)
                    close()
                }
            }
            return _thumbUpOffAlt!!
        }

    private var _thumbUpOffAlt: ImageVector? = null


    val VideoLibrary: ImageVector
        get() {
            if (_videoLibrary != null) {
                return _videoLibrary!!
            }
            _videoLibrary = materialIcon(name = "Rounded.VideoLibrary") {
                materialPath {
                    moveTo(3.0f, 6.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
                    verticalLineToRelative(13.0f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                    horizontalLineToRelative(13.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
                    lineTo(5.0f, 20.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
                    lineTo(4.0f, 7.0f)
                    curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    close()
                    moveTo(20.0f, 2.0f)
                    lineTo(8.0f, 2.0f)
                    curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
                    verticalLineToRelative(12.0f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                    horizontalLineToRelative(12.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    lineTo(22.0f, 4.0f)
                    curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    close()
                    moveTo(12.0f, 14.5f)
                    verticalLineToRelative(-9.0f)
                    lineToRelative(5.47f, 4.1f)
                    curveToRelative(0.27f, 0.2f, 0.27f, 0.6f, 0.0f, 0.8f)
                    lineTo(12.0f, 14.5f)
                    close()
                }
            }
            return _videoLibrary!!
        }

    private var _videoLibrary: ImageVector? = null


    val VolumeDown: ImageVector
        get() {
            if (_volumeDown != null) {
                return _volumeDown!!
            }
            _volumeDown = materialIcon(name = "Rounded.VolumeDown") {
                materialPath {
                    moveTo(18.5f, 12.0f)
                    curveToRelative(0.0f, -1.77f, -1.02f, -3.29f, -2.5f, -4.03f)
                    verticalLineToRelative(8.05f)
                    curveToRelative(1.48f, -0.73f, 2.5f, -2.25f, 2.5f, -4.02f)
                    close()
                    moveTo(5.0f, 10.0f)
                    verticalLineToRelative(4.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    horizontalLineToRelative(3.0f)
                    lineToRelative(3.29f, 3.29f)
                    curveToRelative(0.63f, 0.63f, 1.71f, 0.18f, 1.71f, -0.71f)
                    verticalLineTo(6.41f)
                    curveToRelative(0.0f, -0.89f, -1.08f, -1.34f, -1.71f, -0.71f)
                    lineTo(9.0f, 9.0f)
                    horizontalLineTo(6.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
                    close()
                }
            }
            return _volumeDown!!
        }

    private var _volumeDown: ImageVector? = null


    val VolumeOff: ImageVector
        get() {
            if (_volumeOff != null) {
                return _volumeOff!!
            }
            _volumeOff = materialIcon(name = "Rounded.VolumeOff") {
                materialPath {
                    moveTo(3.63f, 3.63f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0.0f, 1.41f)
                    lineTo(7.29f, 8.7f)
                    lineTo(7.0f, 9.0f)
                    lineTo(4.0f, 9.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
                    verticalLineToRelative(4.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    horizontalLineToRelative(3.0f)
                    lineToRelative(3.29f, 3.29f)
                    curveToRelative(0.63f, 0.63f, 1.71f, 0.18f, 1.71f, -0.71f)
                    verticalLineToRelative(-4.17f)
                    lineToRelative(4.18f, 4.18f)
                    curveToRelative(-0.49f, 0.37f, -1.02f, 0.68f, -1.6f, 0.91f)
                    curveToRelative(-0.36f, 0.15f, -0.58f, 0.53f, -0.58f, 0.92f)
                    curveToRelative(0.0f, 0.72f, 0.73f, 1.18f, 1.39f, 0.91f)
                    curveToRelative(0.8f, -0.33f, 1.55f, -0.77f, 2.22f, -1.31f)
                    lineToRelative(1.34f, 1.34f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0.0f)
                    curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0.0f, -1.41f)
                    lineTo(5.05f, 3.63f)
                    curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.42f, 0.0f)
                    close()
                    moveTo(19.0f, 12.0f)
                    curveToRelative(0.0f, 0.82f, -0.15f, 1.61f, -0.41f, 2.34f)
                    lineToRelative(1.53f, 1.53f)
                    curveToRelative(0.56f, -1.17f, 0.88f, -2.48f, 0.88f, -3.87f)
                    curveToRelative(0.0f, -3.83f, -2.4f, -7.11f, -5.78f, -8.4f)
                    curveToRelative(-0.59f, -0.23f, -1.22f, 0.23f, -1.22f, 0.86f)
                    verticalLineToRelative(0.19f)
                    curveToRelative(0.0f, 0.38f, 0.25f, 0.71f, 0.61f, 0.85f)
                    curveTo(17.18f, 6.54f, 19.0f, 9.06f, 19.0f, 12.0f)
                    close()
                    moveTo(10.29f, 5.71f)
                    lineToRelative(-0.17f, 0.17f)
                    lineTo(12.0f, 7.76f)
                    lineTo(12.0f, 6.41f)
                    curveToRelative(0.0f, -0.89f, -1.08f, -1.33f, -1.71f, -0.7f)
                    close()
                    moveTo(16.5f, 12.0f)
                    curveToRelative(0.0f, -1.77f, -1.02f, -3.29f, -2.5f, -4.03f)
                    verticalLineToRelative(1.79f)
                    lineToRelative(2.48f, 2.48f)
                    curveToRelative(0.01f, -0.08f, 0.02f, -0.16f, 0.02f, -0.24f)
                    close()
                }
            }
            return _volumeOff!!
        }

    private var _volumeOff: ImageVector? = null


    val VolumeUp: ImageVector
        get() {
            if (_volumeUp != null) {
                return _volumeUp!!
            }
            _volumeUp = materialIcon(name = "Rounded.VolumeUp") {
                materialPath {
                    moveTo(3.0f, 10.0f)
                    verticalLineToRelative(4.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    horizontalLineToRelative(3.0f)
                    lineToRelative(3.29f, 3.29f)
                    curveToRelative(0.63f, 0.63f, 1.71f, 0.18f, 1.71f, -0.71f)
                    lineTo(12.0f, 6.41f)
                    curveToRelative(0.0f, -0.89f, -1.08f, -1.34f, -1.71f, -0.71f)
                    lineTo(7.0f, 9.0f)
                    lineTo(4.0f, 9.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
                    close()
                    moveTo(16.5f, 12.0f)
                    curveToRelative(0.0f, -1.77f, -1.02f, -3.29f, -2.5f, -4.03f)
                    verticalLineToRelative(8.05f)
                    curveToRelative(1.48f, -0.73f, 2.5f, -2.25f, 2.5f, -4.02f)
                    close()
                    moveTo(14.0f, 4.45f)
                    verticalLineToRelative(0.2f)
                    curveToRelative(0.0f, 0.38f, 0.25f, 0.71f, 0.6f, 0.85f)
                    curveTo(17.18f, 6.53f, 19.0f, 9.06f, 19.0f, 12.0f)
                    reflectiveCurveToRelative(-1.82f, 5.47f, -4.4f, 6.5f)
                    curveToRelative(-0.36f, 0.14f, -0.6f, 0.47f, -0.6f, 0.85f)
                    verticalLineToRelative(0.2f)
                    curveToRelative(0.0f, 0.63f, 0.63f, 1.07f, 1.21f, 0.85f)
                    curveTo(18.6f, 19.11f, 21.0f, 15.84f, 21.0f, 12.0f)
                    reflectiveCurveToRelative(-2.4f, -7.11f, -5.79f, -8.4f)
                    curveToRelative(-0.58f, -0.23f, -1.21f, 0.22f, -1.21f, 0.85f)
                    close()
                }
            }
            return _volumeUp!!
        }

    private var _volumeUp: ImageVector? = null


    val WatchLater: ImageVector
        get() {
            if (_watchLater != null) {
                return _watchLater!!
            }
            _watchLater = materialIcon(name = "Rounded.WatchLater") {
                materialPath {
                    moveTo(12.0f, 2.0f)
                    curveTo(6.5f, 2.0f, 2.0f, 6.5f, 2.0f, 12.0f)
                    reflectiveCurveToRelative(4.5f, 10.0f, 10.0f, 10.0f)
                    reflectiveCurveToRelative(10.0f, -4.5f, 10.0f, -10.0f)
                    reflectiveCurveTo(17.5f, 2.0f, 12.0f, 2.0f)
                    close()
                    moveTo(15.55f, 15.8f)
                    lineToRelative(-4.08f, -2.51f)
                    curveToRelative(-0.3f, -0.18f, -0.48f, -0.5f, -0.48f, -0.85f)
                    verticalLineTo(7.75f)
                    curveTo(11.0f, 7.34f, 11.34f, 7.0f, 11.75f, 7.0f)
                    reflectiveCurveToRelative(0.75f, 0.34f, 0.75f, 0.75f)
                    verticalLineToRelative(4.45f)
                    lineToRelative(3.84f, 2.31f)
                    curveToRelative(0.36f, 0.22f, 0.48f, 0.69f, 0.26f, 1.05f)
                    curveTo(16.38f, 15.91f, 15.91f, 16.02f, 15.55f, 15.8f)
                    close()
                }
            }
            return _watchLater!!
        }

    private var _watchLater: ImageVector? = null


}

private inline fun materialIcon(
    name: String,
    autoMirror: Boolean = false,
    block: ImageVector.Builder.() -> ImageVector.Builder
): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
    autoMirror = autoMirror
).block().build()

private inline fun ImageVector.Builder.materialPath(
    fillAlpha: Float = 1f,
    strokeAlpha: Float = 1f,
    pathFillType: PathFillType = DefaultFillType,
    pathBuilder: PathBuilder.() -> Unit
) = path(
    fill = SolidColor(Color.Black),
    fillAlpha = fillAlpha,
    stroke = null,
    strokeAlpha = strokeAlpha,
    strokeLineWidth = 1f,
    strokeLineCap = StrokeCap.Butt,
    strokeLineJoin = StrokeJoin.Bevel,
    strokeLineMiter = 1f,
    pathFillType = pathFillType,
    pathBuilder = pathBuilder
)
