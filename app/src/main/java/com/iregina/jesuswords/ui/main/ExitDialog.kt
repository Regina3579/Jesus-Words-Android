package com.iregina.jesuswords.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.iregina.jesuswords.data.AppLanguage
import com.iregina.jesuswords.ui.components.CapsuleShape
import com.iregina.jesuswords.ui.components.LatinCrossIcon
import com.iregina.jesuswords.ui.components.plainClickable
import com.iregina.jesuswords.ui.theme.Nunito
import com.iregina.jesuswords.ui.theme.serifFontFamily

private val DialogShape = RoundedCornerShape(24.dp)
private val DialogGradient = listOf(Color(0xFF4A2A63), Color(0xFF2A1638))

/** "Do you want to exit?" with No / Yes, shown when Back is pressed on Today. */
@Composable
fun ExitDialog(language: AppLanguage, onStay: () -> Unit, onExit: () -> Unit) {
    Dialog(onDismissRequest = onStay) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .widthIn(max = 340.dp)
                .fillMaxWidth()
                .background(Brush.verticalGradient(DialogGradient), DialogShape)
                .border(1.dp, Color.White.copy(alpha = 0.25f), DialogShape)
                .padding(24.dp),
        ) {
            LatinCrossIcon(28.dp)
            Text(
                language.pick("Leave Jesus Words?", "வெளியேற வேண்டுமா?"),
                textAlign = TextAlign.Center,
                style = TextStyle(
                    fontFamily = serifFontFamily(language), fontWeight = FontWeight.Bold,
                    fontSize = 20.sp, color = Color.White,
                ),
            )
            Text(
                language.pick("Do you want to exit the app?", "செயலியிலிருந்து வெளியேற விரும்புகிறீர்களா?"),
                textAlign = TextAlign.Center,
                style = TextStyle(fontFamily = Nunito, fontSize = 15.sp, color = Color.White.copy(alpha = 0.85f)),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 8.dp)) {
                DialogButton(language.pick("No", "இல்லை"), filled = true, onClick = onStay, modifier = Modifier.weight(1f))
                DialogButton(language.pick("Yes", "ஆம்"), filled = false, onClick = onExit, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DialogButton(label: String, filled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(48.dp)
            .background(if (filled) Color.White else Color.White.copy(alpha = 0.12f), CapsuleShape)
            .border(1.dp, Color.White.copy(alpha = if (filled) 0f else 0.5f), CapsuleShape)
            .semantics { role = Role.Button }
            .plainClickable(onClick = onClick),
    ) {
        Text(
            label,
            style = TextStyle(
                fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                color = if (filled) Color(0xFF3B2050) else Color.White,
            ),
        )
    }
}
