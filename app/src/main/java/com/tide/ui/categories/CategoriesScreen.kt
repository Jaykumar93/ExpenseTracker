package com.tide.ui.categories

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.tide.domain.model.CategoryInfo
import com.tide.domain.model.Categories
import com.tide.domain.model.MerchantRule
import com.tide.domain.model.Money
import com.tide.domain.repo.CategoryRepository
import com.tide.domain.repo.MerchantRepository
import com.tide.ui.common.tideScreen
import com.tide.ui.design.BadgePill
import com.tide.ui.design.CardTone
import com.tide.ui.design.CategoryIcon
import com.tide.ui.design.CtaButton
import com.tide.ui.design.HairlineDivider
import com.tide.ui.design.IconCircleButton
import com.tide.ui.design.Segmented
import com.tide.ui.design.Tide
import com.tide.ui.design.TideCard
import com.tide.ui.design.TideGroup
import com.tide.ui.design.TideIcon
import com.tide.ui.design.TideText
import com.tide.ui.design.TideTopBar
import com.tide.ui.limit.LimitSheet
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class CategoriesViewModel @Inject constructor(
    categories: CategoryRepository,
    private val merchantRepo: MerchantRepository,
) : ViewModel() {
    val infos: StateFlow<List<CategoryInfo>> =
        categories.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val merchants: StateFlow<List<MerchantRule>> =
        merchantRepo.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun merge(from: String, into: String) {
        viewModelScope.launch { merchantRepo.merge(from, into) }
    }
}

/** Categories with their limits, and merchants with the messy names merged into one. */
@Composable
fun CategoriesScreen(onBack: () -> Unit) {
    val vm: CategoriesViewModel = hiltViewModel()
    val c = Tide.colors
    val infos by vm.infos.collectAsStateWithLifecycle()
    val merchants by vm.merchants.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<String?>(null) }
    var adding by remember { mutableStateOf(false) }

    val limitByName = infos.associate { it.name to it.limitPaise }
    val mergeSuggestion = remember(merchants) { findMergeSuggestion(merchants) }

    Column(
        Modifier.tideScreen().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        TideTopBar("Categories", onBack) {
            IconCircleButton("plus", "Add a category limit", onClick = { adding = true })
        }
        Segmented(listOf("Categories", "Merchants"), tab, { tab = it })

        if (tab == 0) {
            TideGroup {
                Categories.ALL.forEachIndexed { i, name ->
                    if (i > 0) HairlineDivider()
                    val count = merchants.count { it.category == name }
                    val limit = limitByName[name] ?: 0L
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 64.dp)
                            .semantics { role = Role.Button }
                            .clickable { editing = name }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CategoryIcon(name)
                        Column(Modifier.weight(1f)) {
                            Text(name, style = TideText.bodyStrong, color = c.ink)
                            Text(
                                "Limit ${Money.format(limit)} · $count ${if (count == 1) "merchant" else "merchants"}",
                                style = TideText.meta, color = c.ink3,
                            )
                        }
                        TideIcon("chev", tint = c.ink2, size = 18.dp)
                    }
                }
            }
        } else {
            mergeSuggestion?.let { (from, into) ->
                TideCard(tone = CardTone.Soft) {
                    Text("These look like the same place", style = TideText.title16, color = c.ink)
                    Text("$from and $into", style = TideText.bodyText, color = c.ink2)
                    CtaButton("Merge into $into", onClick = { vm.merge(from, into) }, icon = "merge")
                }
            }
            if (merchants.isEmpty()) {
                TideCard(tone = CardTone.Soft) {
                    Text("No merchants yet", style = TideText.title16, color = c.ink)
                    Text("Merchants appear here as you tag payments.", style = TideText.bodyText, color = c.ink2)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                merchants.forEach { m ->
                    TideCard {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            CategoryIcon(m.category, size = 32.dp)
                            Column(Modifier.weight(1f)) {
                                Text(m.name, style = TideText.title16, color = c.ink)
                                Text(m.category, style = TideText.meta, color = c.ink3)
                            }
                            val n = m.aliases.size
                            BadgePill("$n ${if (n == 1) "name" else "names"}", muted = true)
                        }
                        if (m.aliases.isNotEmpty()) {
                            Text(m.aliases.joinToString(" · "), style = TideText.meta, color = c.ink3)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.navigationBarsPadding().height(24.dp))
    }

    editing?.let { name -> LimitSheet(category = name, adding = false, onDismiss = { editing = null }) }
    if (adding) LimitSheet(category = Categories.ALL.first(), adding = true, onDismiss = { adding = false })
}

/** Two merchants where one name starts with the other, for example "Swiggy Instamart" and "Swiggy". */
private fun findMergeSuggestion(merchants: List<MerchantRule>): Pair<String, String>? {
    for (a in merchants) {
        for (b in merchants) {
            if (a.name.length > b.name.length && b.name.length >= 3 &&
                a.name.startsWith(b.name, ignoreCase = true)
            ) return a.name to b.name
        }
    }
    return null
}
