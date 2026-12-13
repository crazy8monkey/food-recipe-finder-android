package com.schmidt.foodrecipefinder.presentation.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.schmidt.foodrecipefinder.R
import com.schmidt.foodrecipefinder.ui.theme.HeaderNavyBlue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Header(
    @DrawableRes headerLogoRes: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = HeaderNavyBlue,
        shadowElevation = 3.dp
    ) {
        CenterAlignedTopAppBar(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 10.dp, bottom = 10.dp),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = headerLogoRes),
                        contentDescription = "FoodRecipeFinder logo",
                        modifier = Modifier
                            .width(260.dp),
                        contentScale = ContentScale.Fit
                    )
                }
            },
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                containerColor = HeaderNavyBlue
            )
        )
    }
}
@Preview(showBackground = true)
@Composable
private fun HeaderPreview() {
    MaterialTheme {
        Header(headerLogoRes = R.drawable.logo)
    }
}