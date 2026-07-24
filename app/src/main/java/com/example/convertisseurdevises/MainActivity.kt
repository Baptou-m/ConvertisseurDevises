/*
 * Copyright (c) 2026 bmchr
 * Licensed under the MIT License. See the LICENSE file in the project root for more information.
 */

package com.example.convertisseurdevises

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.convertisseurdevises.R
import com.example.convertisseurdevises.ui.theme.ConvertisseurDevisesTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader

enum class Country {
    FRANCE, DANEMARK, SUEDE, NORVEGE
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ConvertisseurDevisesTheme {
                Surface(
                    modifier = Modifier
                        .fillMaxSize(),
                    color = Color.White
                ) {
                    MyApp(
                        modifier = Modifier.padding(all = 20.dp))
                }
            }
        }
    }
}

@Composable
fun Title(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        modifier = modifier,
        fontSize = 32.sp
    )
}

@Composable
fun ButtonRefresh(modifier: Modifier = Modifier, onClick: () -> Unit, txt: String) {

    ElevatedButton(
        onClick = onClick,
        modifier = modifier
    ) {
        Text(
            text = txt
        )
    }
}

@Composable
fun ButtonPays(modifier: Modifier = Modifier, isSelected: Boolean, image: Painter, onClick: () -> Unit) {

    ElevatedButton(
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(0.dp),
        shape = RectangleShape,
        colors = ButtonDefaults.elevatedButtonColors(containerColor = Color.White)
    ) {
        val modif = Modifier
            .size(50.dp)
            .border(color = Color.Black, width = if (isSelected) 5.dp else 0.dp)

        Image(
            painter = image,
            contentDescription = null,
            modifier = modif
        )
    }
}

@Composable
fun MyApp(modifier: Modifier = Modifier) {

    val amount = remember { mutableStateOf("") }
    val selectedCountry = remember { mutableStateOf(Country.SUEDE) }
    val selectedCountry2 = remember { mutableStateOf(Country.FRANCE) }
    val errorMessage = remember { mutableStateOf("") }

    // Rates relative to EUR
    val rates = remember {
        mutableStateMapOf(
            Country.FRANCE to 1.0,
            Country.DANEMARK to 7.4595,
            Country.SUEDE to 11.1255,
            Country.NORVEGE to 11.0255
        )
    }

    val coroutineScope = rememberCoroutineScope()

    fun fetchRates() {
        coroutineScope.launch(Dispatchers.IO) {
            try {
                val client = OkHttpClient()
                val request = Request.Builder()
                    .url("https://www.ecb.europa.eu/stats/eurofxref/eurofxref-daily.xml")
                    .build()
                val response = client.newCall(request).execute()
                if (!response.isSuccessful) throw Exception("Error")
                val body = response.body?.string() ?: ""

                val factory = XmlPullParserFactory.newInstance()
                val parser = factory.newPullParser()
                parser.setInput(StringReader(body))

                var eventType = parser.eventType
                while (eventType != XmlPullParser.END_DOCUMENT) {
                    if (eventType == XmlPullParser.START_TAG && parser.name == "Cube") {
                        val currency = parser.getAttributeValue(null, "currency")
                        val rateStr = parser.getAttributeValue(null, "rate")
                        if (currency != null && rateStr != null) {
                            val rate = rateStr.toDoubleOrNull() ?: continue
                            when (currency) {
                                "DKK" -> withContext(Dispatchers.Main) { rates[Country.DANEMARK] = rate }
                                "SEK" -> withContext(Dispatchers.Main) { rates[Country.SUEDE] = rate }
                                "NOK" -> withContext(Dispatchers.Main) { rates[Country.NORVEGE] = rate }
                            }
                        }
                    }
                    eventType = parser.next()
                }
                withContext(Dispatchers.Main) { errorMessage.value = "" }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    errorMessage.value = "error"
                }
            }
        }
    }

    val imageDk = painterResource(R.drawable.dk)
    val imageFr = painterResource(R.drawable.fr)
    val imageNo = painterResource(R.drawable.no)
    val imageSe = painterResource(R.drawable.se)

    val errNetwork = stringResource(R.string.error_network)
    val errServer = stringResource(R.string.error_server)

    LaunchedEffect(errorMessage.value) {
        if (errorMessage.value == "error") {
            errorMessage.value = errNetwork
        } else if (errorMessage.value == "Error") {
            errorMessage.value = errServer
        }
    }

    Column(
        modifier = modifier
    ) {
        Title(
            title = stringResource(R.string.title),
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 16.dp),
        )

        Text(
            text = stringResource(R.string.incoming_currency),
            fontSize = 20.sp,
            modifier = Modifier.padding(12.dp)
        )

        Row()
        {
            Column() {
                ButtonPays(
                    isSelected = selectedCountry.value == Country.FRANCE,
                    image = imageFr,
                    onClick = {
                        val oldVal = selectedCountry.value
                        selectedCountry.value = Country.FRANCE
                        if (selectedCountry2.value == Country.FRANCE) {
                            selectedCountry2.value = oldVal
                        }
                    },
                    modifier = Modifier.width(80.dp)
                )
                Text(
                    text = "FR",
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
            Column() {
                ButtonPays(
                    isSelected = selectedCountry.value == Country.DANEMARK,
                    image = imageDk,
                    onClick = {
                        val oldVal = selectedCountry.value
                        selectedCountry.value = Country.DANEMARK
                        if (selectedCountry2.value == Country.DANEMARK) {
                            selectedCountry2.value = oldVal
                        }
                    },
                    modifier = Modifier.width(80.dp)

                )
                Text(
                    text = "DA",
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
            Column() {
                ButtonPays(
                    isSelected = selectedCountry.value == Country.SUEDE,
                    image = imageSe,
                    onClick = {
                        val oldVal = selectedCountry.value
                        selectedCountry.value = Country.SUEDE
                        if (selectedCountry2.value == Country.SUEDE) {
                            selectedCountry2.value = oldVal
                        }
                    },
                    modifier = Modifier.width(80.dp)
                )
                Text(
                    text = "SU",
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
            Column() {
                ButtonPays(
                    isSelected = selectedCountry.value == Country.NORVEGE,
                    image = imageNo,
                    onClick = {
                        val oldVal = selectedCountry.value
                        selectedCountry.value = Country.NORVEGE
                        if (selectedCountry2.value == Country.NORVEGE) {
                            selectedCountry2.value = oldVal
                        }
                    },
                    modifier = Modifier.width(80.dp)
                )
                Text(
                    text = "NO",
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }

        Row(
            modifier = Modifier.padding(bottom = 20.dp)
        )
        {
            TextField(
                value = amount.value,
                onValueChange = { amount.value = it },
                label = { Text(stringResource(R.string.enter_amount)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.padding(vertical = 16.dp)
            )

            val devise = when (selectedCountry.value) {
                Country.FRANCE -> "€"
                Country.DANEMARK -> "DKK"
                Country.SUEDE -> "SEK"
                Country.NORVEGE -> "NOK"
            }

            Text(
                text = devise,
                fontSize = 30.sp,
                modifier = Modifier
                    .align(Alignment.CenterVertically)
                    .padding(start = 12.dp)
                )
        }

        Text(
            text = stringResource(R.string.outgoing_currency),
            fontSize = 20.sp,
            modifier = Modifier.padding(12.dp)
        )

        Row(

        )
        {
            Column() {
                ButtonPays(
                    isSelected = selectedCountry2.value == Country.FRANCE,
                    image = imageFr,
                    onClick = {
                        val oldVal = selectedCountry2.value
                        selectedCountry2.value = Country.FRANCE
                        if (selectedCountry.value == Country.FRANCE) {
                            selectedCountry.value = oldVal
                        }
                    },
                    modifier = Modifier.width(80.dp)
                )
                Text(
                    text = "FR",
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
            Column() {
                ButtonPays(
                    isSelected = selectedCountry2.value == Country.DANEMARK,
                    image = imageDk,
                    onClick = {
                        val oldVal = selectedCountry2.value
                        selectedCountry2.value = Country.DANEMARK
                        if (selectedCountry.value == Country.DANEMARK) {
                            selectedCountry.value = oldVal
                        }
                    },
                    modifier = Modifier.width(80.dp)

                )
                Text(
                    text = "DA",
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
            Column() {
                ButtonPays(
                    isSelected = selectedCountry2.value == Country.SUEDE,
                    image = imageSe,
                    onClick = {
                        val oldVal = selectedCountry2.value
                        selectedCountry2.value = Country.SUEDE
                        if (selectedCountry.value == Country.SUEDE) {
                            selectedCountry2.value = oldVal
                        }
                    },
                    modifier = Modifier.width(80.dp)
                )
                Text(
                    text = "SU",
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
            Column() {
                ButtonPays(
                    isSelected = selectedCountry2.value == Country.NORVEGE,
                    image = imageNo,
                    onClick = {
                        val oldVal = selectedCountry2.value
                        selectedCountry2.value = Country.NORVEGE
                        if (selectedCountry.value == Country.NORVEGE) {
                            selectedCountry.value = oldVal
                        }
                    },
                    modifier = Modifier.width(80.dp)
                )
                Text(
                    text = "NO",
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }

        val rateFrom = rates[selectedCountry.value] ?: 1.0
        val rateTo = rates[selectedCountry2.value] ?: 1.0
        val ratioValue = rateTo / rateFrom
        val ratioStr = "%.4f".format(ratioValue)

        val amountValue = amount.value.toDoubleOrNull() ?: 0.0
        val result = amountValue * ratioValue

        val devise2 = when (selectedCountry2.value) {
            Country.FRANCE -> "€"
            Country.DANEMARK -> "DKK"
            Country.SUEDE -> "SEK"
            Country.NORVEGE -> "NOK"
        }

        Text(
            text = "%.2f".format(result) + " " + devise2,
            fontSize = 40.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 20.dp, bottom = 20.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.ratio_label, ratioStr)
            )

            ButtonRefresh(
                onClick = { fetchRates() },
                txt = stringResource(R.string.refresh_button)
            )

        }

        Text(
            text = errorMessage.value,
            color = Color.Red,
            modifier = Modifier.padding(top = 8.dp).align(Alignment.CenterHorizontally)
        )

    }
}

@Preview(showBackground = true)
@Composable
fun Preview() {
    ConvertisseurDevisesTheme {
        MyApp(
            modifier = Modifier.padding(all = 20.dp)
        )
    }
}