package com.playereden.gridmates.crossroads

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.playereden.crossroads.core.Snapshot
import com.playereden.crossroads.core.DecisionLab
import com.playereden.crossroads.core.FairFinishReceipt

private val Evergreen = Color(0xFF48684D)
private val Earth = Color(0xFF80664B)
private val Parchment = Color(0xFFF7F0DE)
private val SeatColors = listOf(
    Color(0xFFC75C49), Color(0xFF3D729F),
    Color(0xFF729B60), Color(0xFFB48A36)
)

/** Winner wording depends on the actual reported traveler, not seat index. */
internal object CrossroadsFinishCopy {
    fun headline(winnerName: String): String =
        if (winnerName == "You") "You reached the finish!" else "$winnerName wins!"

    fun isLocalWinner(winnerName: String): Boolean = winnerName == "You"

    fun perspectiveHeadline(winnerName: String, localWon: Boolean?): String =
        if (localWon == true) "You won the race!" else "$winnerName wins!"

    fun perspectiveMessage(localWon: Boolean?): String = when (localWon) {
        true -> "A trail well traveled. Ready for another adventure?"
        false -> "Every trail is a new chance. Ready for another race?"
        null -> "The race is complete. Ready for another adventure?"
    }

    /** This copy describes the actual finish decision, not a generic rule. */
    fun fairFinishExplanation(receipt: FairFinishReceipt, displayName: (String) -> String = { it }): String {
        if (receipt.finishers == 1) {
            return if (receipt.laterSeatsGotFinalChance)
                "${displayName(receipt.firstFinisherName)} crossed first. Later racers had their last turn, " +
                    "but nobody else reached Finish."
            else
                "${displayName(receipt.firstFinisherName)} crossed from the final seat. " +
                    "Everyone already had their turn this round."
        }
        val steps = receipt.winningUnusedSteps
        val plural = if (steps == 1) "step" else "steps"
        val tie = if (receipt.tiedOnWinningSteps)
            " Tied on unused steps; the earlier of the tied finishers won." else ""
        return "${displayName(receipt.firstFinisherName)} crossed first. ${receipt.finishers} racers " +
            "reached Finish. ${displayName(receipt.winnerName)} won with $steps unused $plural.$tie"
    }
}

/** Original painted finish seal: a tabletop flag medal, not an imported asset. */
@Composable
private fun CrossroadsFinishSeal(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * 0.43f
        drawCircle(color = Color(0xFFB49257), radius = radius * 1.12f, center = center)
        drawCircle(color = Color(0xFFF8ECCF), radius = radius * 0.98f, center = center)
        drawCircle(
            color = Color(0xFF47694C), radius = radius * 0.86f, center = center,
            style = Stroke(width = size.minDimension * 0.035f)
        )
        val poleX = center.x - radius * 0.31f
        drawLine(
            color = Color(0xFF47694C),
            start = Offset(poleX, center.y - radius * 0.66f),
            end = Offset(poleX, center.y + radius * 0.64f),
            strokeWidth = size.minDimension * 0.065f
        )
        val pennant = Path().apply {
            moveTo(poleX, center.y - radius * 0.65f)
            lineTo(center.x + radius * 0.60f, center.y - radius * 0.36f)
            lineTo(poleX, center.y - radius * 0.08f)
            close()
        }
        drawPath(pennant, Color(0xFFAC7E38))
        drawLine(
            color = Color(0xFF47694C),
            start = Offset(poleX - radius * 0.15f, center.y + radius * 0.66f),
            end = Offset(poleX + radius * 0.18f, center.y + radius * 0.66f),
            strokeWidth = size.minDimension * 0.05f
        )
    }
}

@Composable
private fun ResultStat(label: String, value: String, modifier: Modifier = Modifier) {
    TabletopPanel(
        modifier = modifier,
        color = Parchment,
        corner = 12.dp,
        border = BorderStroke(1.dp, TabletopMaterials.brass.copy(alpha = .45f)),
        elevation = 0.dp
    ) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(value, color = Evergreen, fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium)
            Text(label, color = Earth, style = MaterialTheme.typography.labelSmall)
        }
    }
}

/**
 * Compact, scrollable match receipt. The outer dialog owns its header and
 * permanently visible buttons, so the current phone can display every key
 * outcome without the "Last recorded encounter" details disappearing behind
 * a fixed footer. Short or large-font devices can scroll the full receipt.
 *
 * Never invent second/third/fourth placements. Lab v5 may let multiple
 * travelers reach FINISH during the last round; show those finishes honestly.
 */
@Composable
internal fun CrossroadsResultsContent(
    state: Snapshot,
    courseId: String,
    elapsedSeconds: Long,
    modifier: Modifier = Modifier,
    finishReceipt: FairFinishReceipt? = null,
    displayName: (String) -> String = { it },
    displayNarrative: (String) -> String = { it },
    localSeatIndex: Int? = null
) {
    val winnerIndex = state.winnerIndex
    val winnerName = winnerIndex?.let { state.players.getOrNull(it)?.name } ?: "A player"
    val localWon = localSeatIndex?.let { winnerIndex == it }
    val roundCount = (state.turn - 1) / state.players.size + 1
    val equalRound = courseId.endsWith(DecisionLab.V5_SUFFIX)
    val winnerFinishNode = winnerIndex?.let { state.players.getOrNull(it)?.position }
    val lastEncounter = state.encounters.lastOrNull()

    var showTravelerDetails by remember { mutableStateOf(false) }
    val victoryArtwork = rememberOptionalCrossroadsArt(CrossroadsArtSlot.RESULT_VICTORY)
    // A short optional visual reveal makes crossing the finish feel conclusive.
    // Compose honors the device's reduced/disabled animator duration scale.
    // The match is already decided, and no result button waits on this effect.
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }
    val finishScale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.94f,
        animationSpec = tween(durationMillis = 320),
        label = "finish-seal-reveal"
    )
    val finishAlpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.80f,
        animationSpec = tween(durationMillis = 270),
        label = "finish-seal-fade"
    )

    Column(
        modifier = modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TabletopPanel(
            color = if (localWon == true)
                Color(0xFFE4EAD5) else Color(0xFFF0E5CF),
            corner = 15.dp,
            elevation = 2.dp,
            modifier = Modifier.fillMaxWidth().graphicsLayer {
                scaleX = finishScale
                scaleY = finishScale
                alpha = finishAlpha
            }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CrossroadsFinishSeal(Modifier.size(62.dp))
                Column(modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        CrossroadsFinishCopy.perspectiveHeadline(displayName(winnerName), localWon),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Evergreen
                    )
                    Text(CrossroadsFinishCopy.perspectiveMessage(localWon),
                        style = MaterialTheme.typography.bodySmall, color = Earth)
                    Text(CrossroadsCourse.resultLine(courseId),
                        style = MaterialTheme.typography.bodySmall, color = Earth)
                }
            }
        }
        if (victoryArtwork != null && androidx.compose.ui.platform.LocalDensity.current.fontScale < 1.3f) {
            Image(
                bitmap = victoryArtwork,
                contentDescription = null, // Winner and time remain readable text.
                modifier = Modifier.fillMaxWidth().height(104.dp).clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop
            )
        }
        if (equalRound) {
            Text(
                if (finishReceipt != null)
                    CrossroadsFinishCopy.fairFinishExplanation(finishReceipt, displayName)
                else "Fair finish · The finishing round is complete.",
                style = MaterialTheme.typography.bodySmall,
                color = Earth
            )
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
            val time = "${elapsedSeconds / 60}m ${elapsedSeconds % 60}s"
            // Prefer readable labels over a fixed three-column arrangement.
            if (maxWidth.value / fontScale < 300f) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ResultStat("Rounds", "$roundCount", Modifier.fillMaxWidth())
                    ResultStat("Time", time, Modifier.fillMaxWidth())
                    ResultStat("Players", "${state.players.size}", Modifier.fillMaxWidth())
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ResultStat("Rounds", "$roundCount", Modifier.weight(1f))
                    ResultStat("Time", time, Modifier.weight(1f))
                    ResultStat("Players", "${state.players.size}", Modifier.weight(1f))
                }
            }
        }

        // Show the *complete* last outcome before secondary traveler details,
        // rather than a heading with its explanation hidden below the fold.
        if (lastEncounter != null) {
            TabletopPanel(
                color = Parchment,
                corner = 12.dp,
                elevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Last encounter", style = MaterialTheme.typography.labelMedium,
                        color = Evergreen, fontWeight = FontWeight.Bold)
                    Text("${displayName(lastEncounter.actor)} · ${lastEncounter.title}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold, color = Evergreen)
                    Text(displayNarrative(lastEncounter.outcome),
                        style = MaterialTheme.typography.bodySmall, color = Earth)
                }
            }
        }

        TabletopUtilityButton(
            text = if (showTravelerDetails) "Hide traveler details" else "Traveler details",
            onClick = { showTravelerDetails = !showTravelerDetails },
            modifier = Modifier.fillMaxWidth()
        )
        if (showTravelerDetails) {
        Text("Travelers", style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold, color = Evergreen)
        state.players.forEachIndexed { index, player ->
            Row(
                modifier = Modifier.fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Box(
                    Modifier.size(13.dp)
                        .background(SeatColors[index % SeatColors.size],
                            androidx.compose.foundation.shape.CircleShape)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(displayName(player.name), style = MaterialTheme.typography.bodyMedium)
                    val steps = (player.traversed.size - 1).coerceAtLeast(0)
                    Text("$steps ${if (steps == 1) "space" else "spaces"} along final trail",
                        style = MaterialTheme.typography.labelSmall, color = Earth)
                }
                Text(
                    when {
                        index == winnerIndex && equalRound -> "Final-round winner"
                        index == winnerIndex -> "Finished first"
                        equalRound && player.position == winnerFinishNode -> "Reached Finish"
                        else -> "On the trail"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (index == winnerIndex) FontWeight.Bold
                        else FontWeight.Normal,
                    color = if (index == winnerIndex) Evergreen else Earth
                )
            }
        }
        Text("Final trail counts exclude retraced steps. They are not finishing positions.",
            style = MaterialTheme.typography.labelSmall, color = Earth)
        }
        Text("Match time includes pauses and map inspection.",
            style = MaterialTheme.typography.labelSmall, color = Earth)
    }
}
