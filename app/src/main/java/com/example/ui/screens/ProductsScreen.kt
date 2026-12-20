package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalAppStrings
import com.example.data.model.Category
import com.example.data.model.Product
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ProductCard
import com.example.ui.viewmodel.PriceFilter

@Composable
fun ProductsScreen(
    categories: List<Category>,
    products: List<Product>,
    favorites: List<String>,
    searchQuery: String,
    selectedCategory: String,
    priceFilter: PriceFilter,
    onSearchChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onPriceFilterChange: (PriceFilter) -> Unit,
    onProductClick: (Product) -> Unit,
    onToggleFavorite: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = strings.allProducts,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text(strings.searchPlaceholder) },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("products_search_input")
        )
        Spacer(modifier = Modifier.height(10.dp))

        // فلتر التصنيفات
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = selectedCategory == "all",
                    onClick = { onCategoryChange("all") },
                    label = { Text(strings.priceAll) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("filter_cat_all")
                )
            }
            items(categories, key = { it.id }) { cat ->
                FilterChip(
                    selected = selectedCategory == cat.id,
                    onClick = { onCategoryChange(cat.id) },
                    label = { Text(if (strings.isArabic) cat.name else cat.nameEn) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("filter_cat_${cat.id}")
                )
            }
        }

        // فلتر السعر
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val priceOptions = listOf(
                PriceFilter.ALL to strings.priceAll,
                PriceFilter.UNDER_500 to strings.priceUnder500,
                PriceFilter.MID_500_2000 to strings.price500To2000,
                PriceFilter.ABOVE_2000 to strings.priceAbove2000
            )
            items(priceOptions) { (filter, label) ->
                FilterChip(
                    selected = priceFilter == filter,
                    onClick = { onPriceFilterChange(filter) },
                    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondary,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    modifier = Modifier.testTag("filter_price_${filter.name}")
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        if (products.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.SearchOff,
                message = if (strings.isArabic) "لا توجد منتجات مطابقة للبحث أو الفلتر الحالي." else "No products match your current search or filters."
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 160.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 96.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(products, key = { it.id }) { product ->
                    ProductCard(
                        product = product,
                        isFavorite = product.id in favorites,
                        onProductClick = { onProductClick(product) },
                        onToggleFavorite = { onToggleFavorite(product.id) }
                    )
                }
            }
        }
    }
}
