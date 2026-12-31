package com.schmidt.foodrecipefinder.presentation.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.schmidt.foodrecipefinder.R
import com.schmidt.foodrecipefinder.ui.theme.HeaderNavyBlue

/** Navy app bar with the centered logo; extends behind the status bar. */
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
                .padding(vertical = 10.dp),
            title = {
                Image(
                    painter = painterResource(id = headerLogoRes),
                    contentDescription = "FoodRecipeFinder logo",
                    modifier = Modifier.width(260.dp),
                    contentScale = ContentScale.Fit
                )
            },
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = HeaderNavyBlue)
        )
    }
}

@Preview(showBackground = true)
@Composable
internal fun HeaderPreview() {
    MaterialTheme {
        Header(headerLogoRes = R.drawable.logo)
    }
}
