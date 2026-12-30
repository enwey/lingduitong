package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.RefundCalculation
import com.example.data.RefundPolicy
import com.example.data.Registration
import com.example.data.calculateRefund
import com.example.ui.theme.AlertRose
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueDeep
import com.example.ui.theme.BrandBlueSoft
import com.example.ui.theme.FreshMint
import com.example.ui.theme.FreshMintSoft
import com.example.ui.theme.SunsetCoral
import com.example.ui.theme.SunsetCoralSoft

@Composable
fun SignaturePad(
    hasSignature: Boolean,
    onSignatureChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    val activeStroke = remember { mutableStateListOf<Offset>() }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Draw,
                    contentDescription = null,
                    tint = if (hasSignature) FreshMint else BrandBlue,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (hasSignature) "已手写签署免责声明" else "电子手写免责签名 *",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (hasSignature) FreshMint else MaterialTheme.colorScheme.onSurface,
                )
            }
            if (strokes.isNotEmpty() || activeStroke.isNotEmpty()) {
                TextButton(
                    onClick = {
                        strokes.clear()
                        activeStroke.clear()
                        onSignatureChanged(false)
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("signature_clear_button"),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("重写")
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (hasSignature) FreshMintSoft.copy(alpha = 0.4f) else Color.White,
            border = BorderStroke(
                width = if (hasSignature) 1.5.dp else 1.dp,
                color = if (hasSignature) FreshMint else BrandBlue.copy(alpha = 0.4f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
                .clip(RoundedCornerShape(14.dp))
                .testTag("signature_canvas"),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (strokes.isEmpty() && activeStroke.isEmpty()) {
                    Text(
                        text = "请用手指在此处正楷签写姓名确认风险知晓",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    activeStroke.clear()
                                    activeStroke.add(start)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    activeStroke.add(change.position)
                                },
                                onDragEnd = {
                                    if (activeStroke.size >= 2) {
                                        strokes.add(activeStroke.toList())
                                        onSignatureChanged(true)
                                    }
                                    activeStroke.clear()
                                },
                                onDragCancel = {
                                    activeStroke.clear()
                                },
                            )
                        },
                ) {
                    val strokeStyle = Stroke(
                        width = 6f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    )
                    fun drawPoints(points: List<Offset>) {
                        if (points.size < 2) return
                        val path = Path().apply {
                            moveTo(points.first().x, points.first().y)
                            for (i in 1 until points.size) {
                                lineTo(points[i].x, points[i].y)
                            }
                        }
                        drawPath(path, color = BrandBlueDeep, style = strokeStyle)
                    }
                    strokes.forEach { drawPoints(it) }
                    if (activeStroke.isNotEmpty()) {
                        drawPoints(activeStroke)
                    }
                }
            }
        }
    }
}

@Composable
fun RefundRuleDialog(
    reg: Registration,
    policy: RefundPolicy,
    onDismiss: () -> Unit,
    onConfirm: (RefundCalculation) -> Unit,
) {
    var selectedBracketIndex by remember { mutableIntStateOf(0) }
    val safeIndex = selectedBracketIndex.coerceIn(0, policy.brackets.lastIndex)
    val calculation = calculateRefund(reg.amountYuan, policy.brackets[safeIndex])

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "按退改规则自动算账",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${reg.nickname}（${reg.realName}）· 实付 ¥${reg.amountYuan}\n当前模板：${policy.title}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                policy.brackets.forEachIndexed { idx, bracket ->
                    val selected = idx == safeIndex
                    Surface(
                        color = if (selected) BrandBlueSoft else MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = if (selected) BorderStroke(1.dp, BrandBlue) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedBracketIndex = idx },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = { selectedBracketIndex = idx },
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${bracket.label}（退 ${bracket.percent}%）",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                )
                                Text(
                                    text = bracket.note,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline,
                                )
                            }
                        }
                    }
                }
                Surface(
                    color = SunsetCoralSoft,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("应退给参加者", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "¥${calculation.refundYuan}",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = AlertRose,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("保留车费/物料", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "¥${calculation.retainedYuan}",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = SunsetCoral,
                            )
                        }
                    }
                }
                Text(
                    text = "注：退款完成后名额自动释放，可立即在候补队列中递补。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(calculation) },
                colors = ButtonDefaults.buttonColors(containerColor = AlertRose),
                modifier = Modifier.testTag("confirm_rule_refund_button"),
            ) {
                Text("确认退款 ¥${calculation.refundYuan}")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        },
    )
}

@Composable
fun InsuranceExportPrivacyDialog(
    orderCount: Int,
    onDismiss: () -> Unit,
    onConfirmExport: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("导出标准投保名单模板") },
        text = {
            Text(
                "即将导出 $orderCount 条已付/锁位记录（含真实姓名、手机号、紧急联系人、上车点、票种及免责手写签署状态）。\n\n安全设计：证件号码列已预留为空白待填项，避免在手机端明文留存身份证号。请导入保险平台后妥善销毁临时文件。"
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmExport,
                colors = ButtonDefaults.buttonColors(containerColor = FreshMint),
                modifier = Modifier.testTag("confirm_insurance_export_button"),
            ) {
                Text("确认导出投保表")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        },
    )
}
