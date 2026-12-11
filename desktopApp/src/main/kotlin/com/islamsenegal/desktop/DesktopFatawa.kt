package com.islamsenegal.desktop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.islamsenegal.data.models.PaginatedResponse
import com.islamsenegal.data.models.WrittenFatwa
import com.islamsenegal.data.models.WrittenFatwaSummary
import com.islamsenegal.data.models.WrittenFatwaThemeCard
import com.islamsenegal.data.remote.IslamSenegalApi
import com.islamsenegal.desktop.player.DesktopAudioPlayerController
import com.islamsenegal.desktop.resources.desktop_audio_fatawa
import com.islamsenegal.desktop.resources.desktop_copy_link
import com.islamsenegal.desktop.resources.desktop_link_copied
import com.islamsenegal.desktop.resources.desktop_load_entries
import com.islamsenegal.fatawa.AnswerBlock
import com.islamsenegal.fatawa.AnswerHtml
import com.islamsenegal.fatawa.InlineStyle
import com.islamsenegal.fatawa.InlineText
import com.islamsenegal.history.LocalListeningHistory
import com.islamsenegal.links.AppLinks
import com.islamsenegal.links.LinkTarget
import com.islamsenegal.player.toPlayerTrack
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.search
import com.islamsenegal.shared.search_no_audio
import com.islamsenegal.shared.search_no_results
import com.islamsenegal.shared.tab_fatawa
import com.islamsenegal.shared.written_answer
import com.islamsenegal.shared.written_empty
import com.islamsenegal.shared.written_favorites
import com.islamsenegal.shared.written_question
import com.islamsenegal.shared.written_questions_count
import com.islamsenegal.shared.written_read_also
import com.islamsenegal.shared.written_recent
import com.islamsenegal.shared.written_reference
import com.islamsenegal.shared.written_themes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import com.islamsenegal.desktop.resources.Res as DesktopRes

internal sealed interface FatawaDestination {
    data class Category(
        val id: Int,
        val title: String,
    ) : FatawaDestination

    data class Theme(
        val slug: String,
    ) : FatawaDestination

    data class Article(
        val id: Int,
    ) : FatawaDestination
}

internal class FatawaNavigation {
    var written by mutableStateOf(false)
    var audioQuery by mutableStateOf("")
    var writtenQuery by mutableStateOf("")
    private val destinations = mutableStateListOf<FatawaDestination>()
    val current get() = destinations.lastOrNull()

    fun open(destination: FatawaDestination) {
        if (current != destination) destinations.add(destination)
    }

    fun goBack() {
        if (destinations.isNotEmpty()) destinations.removeAt(destinations.lastIndex)
    }

    fun reset() = destinations.clear()
}

@Composable
internal fun DesktopFatawa(
    api: IslamSenegalApi,
    player: DesktopAudioPlayerController,
    navigation: FatawaNavigation,
    library: DesktopLibrary,
) {
    val history = LocalListeningHistory.current
    val destination = navigation.current
    key(destination, navigation.written) {
        when (destination) {
            null ->
                Column(Modifier.fillMaxSize()) {
                    val insets = pageInsets()
                    Box(Modifier.fillMaxWidth()) {
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(start = insets.start, end = insets.end, top = 24.dp, bottom = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            DesktopHeading(stringResource(Res.string.tab_fatawa))
                            DesktopSegmentedRow {
                                SectionChoice(stringResource(DesktopRes.string.desktop_audio_fatawa), !navigation.written) {
                                    navigation.written = false
                                }
                                SectionChoice(stringResource(Res.string.written_favorites), navigation.written) {
                                    navigation.written = true
                                }
                            }
                            DesktopSearchField(
                                value = if (navigation.written) navigation.writtenQuery else navigation.audioQuery,
                                onValueChange = { value ->
                                    val trimmed = value.take(160)
                                    if (navigation.written) navigation.writtenQuery = trimmed else navigation.audioQuery = trimmed
                                },
                                placeholder = stringResource(Res.string.search),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    if (navigation.written) {
                        val term = navigation.writtenQuery.trim()
                        if (term.isEmpty()) {
                            WrittenFatawaHome(api, navigation)
                        } else {
                            WrittenFatawaSearchResults(api, term, navigation)
                        }
                    } else {
                        DesktopRequest({ api.fetchFatawaCategories() }) { categories ->
                            val available =
                                categories
                                    .mapNotNull { item ->
                                        val id = item.id ?: return@mapNotNull null
                                        val title =
                                            item.name?.takeIf(String::isNotBlank) ?: item.title?.takeIf(String::isNotBlank)
                                                ?: return@mapNotNull null
                                        FatawaDestination.Category(id, title)
                                    }.distinctBy { it.id }
                            val filtered = available.filter { it.title.matchesFilter(navigation.audioQuery) }
                            DesktopList(topPadding = 10) {
                                if (filtered.isEmpty()) {
                                    item {
                                        DesktopEmpty(
                                            stringResource(
                                                if (navigation.audioQuery.isBlank()) {
                                                    Res.string.search_no_audio
                                                } else {
                                                    Res.string.search_no_results
                                                },
                                            ),
                                        )
                                    }
                                }
                                item("categories") {
                                    TopicGrid(filtered.map { Topic("category-${it.id}", it.title) { navigation.open(it) } })
                                }
                            }
                        }
                    }
                }
            is FatawaDestination.Category -> {
                val scope = rememberCoroutineScope()
                val active by player.currentTrack.collectAsState()
                val playing by player.isPlaying.collectAsState()
                val savedIds by library.favoriteIds.collectAsState(emptySet())
                FatawaPages(
                    destination.title,
                    stringResource(Res.string.search_no_audio),
                    { page ->
                        val result = api.fetchFatawaDetails(destination.id, page)
                        result.copy(items = result.items.filter { it.id != null && !it.audioUrl.isNullOrBlank() })
                    },
                    { it.id },
                    autoLoad = true,
                ) { entry, allEntries ->
                    val track = entry.toPlayerTrack()
                    if (track.id > 0 && track.audioUrl.isNotBlank()) {
                        TrackRow(
                            track = track,
                            artwork = track.artworkUrl,
                            active = active?.id == track.id,
                            playing = playing,
                            favorite = track.id in savedIds,
                            onFavorite = { scope.launch { library.toggleTrack(entry) } },
                            onPlay = {
                                if (active?.id == track.id) {
                                    player.togglePlayPause()
                                } else {
                                    val queue =
                                        allEntries
                                            .map { it.toPlayerTrack() }
                                            .filter { it.id > 0 && it.audioUrl.isNotBlank() }
                                    val index = queue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                                    val position = history.value[track.id.toLong()]?.positionMs ?: 0L
                                    player.loadQueueFromPosition(queue, index, position)
                                }
                            },
                        )
                    }
                }
            }
            is FatawaDestination.Theme ->
                DesktopRequest({ api.fetchWrittenFatwaTheme(destination.slug) }) { detail ->
                    FatawaPages(
                        title = detail.theme.name,
                        emptyMessage = stringResource(Res.string.written_empty),
                        fetch = { api.fetchWrittenFatwaThemeQuestions(destination.slug, it) },
                        identity = { it.id },
                        beforeEntries = {
                            if (detail.childThemes.isNotEmpty()) {
                                item("themes") { ThemeGrid(detail.childThemes, navigation) }
                            }
                        },
                    ) { question, _ -> QuestionRow(question, navigation, showTheme = false) }
                }
            is FatawaDestination.Article ->
                WrittenFatwaReader(
                    api = api,
                    id = destination.id,
                    library = library,
                    onOpenTheme = { slug -> navigation.open(FatawaDestination.Theme(slug)) },
                    onOpenArticle = { id -> navigation.open(FatawaDestination.Article(id)) },
                )
        }
    }
}

@Composable
private fun WrittenFatawaHome(
    api: IslamSenegalApi,
    navigation: FatawaNavigation,
) {
    DesktopRequest({ api.fetchWrittenFatawasHome() }) { home ->
        DesktopList(topPadding = 10) {
            if (home.themes.isNotEmpty()) {
                item {
                    Box(Modifier.padding(top = 4.dp)) {
                        DesktopHeading(stringResource(Res.string.written_themes), small = true)
                    }
                }
                item("themes") { ThemeGrid(home.themes, navigation) }
            }
            if (home.recentQuestions.isNotEmpty()) {
                item {
                    Box(Modifier.padding(top = 12.dp)) {
                        DesktopHeading(stringResource(Res.string.written_recent), small = true)
                    }
                }
                items(home.recentQuestions, key = { "question-${it.id}" }) { QuestionRow(it, navigation) }
            }
            if (home.themes.isEmpty() && home.recentQuestions.isEmpty()) item { DesktopEmpty(stringResource(Res.string.written_empty)) }
        }
    }
}

@Composable
private fun WrittenFatawaSearchResults(
    api: IslamSenegalApi,
    query: String,
    navigation: FatawaNavigation,
) {
    var page by remember(query) { mutableIntStateOf(1) }
    var attempt by remember(query) { mutableIntStateOf(0) }
    var entries by remember(query) { mutableStateOf(emptyList<WrittenFatwaSummary>()) }
    var hasMore by remember(query) { mutableStateOf(false) }
    var error by remember(query) { mutableStateOf<Throwable?>(null) }
    var loading by remember(query) { mutableStateOf(true) }
    LaunchedEffect(query, page, attempt) {
        loading = true
        error = null
        if (page == 1 && attempt == 0) delay(280)
        try {
            val result = catalogueRequest { api.searchWrittenFatawas(query, page) }
            val prior = if (page == 1) emptyList() else entries
            entries = (prior + result.items).distinctBy { it.id }
            hasMore = result.hasNextPage
        } catch (failure: CancellationException) {
            throw failure
        } catch (failure: Exception) {
            error = failure
        } finally {
            loading = false
        }
    }
    DesktopList(topPadding = 10) {
        items(entries, key = { "search-${it.id}" }) { QuestionRow(it, navigation) }
        item {
            when {
                loading -> DesktopLoading()
                error != null ->
                    CatalogueError(requireNotNull(error)) {
                        loading = true
                        attempt++
                    }
                hasMore ->
                    TextButton(onClick = {
                        loading = true
                        page++
                    }) {
                        Text(stringResource(DesktopRes.string.desktop_load_entries))
                    }
                entries.isEmpty() -> DesktopEmpty(stringResource(Res.string.search_no_results))
            }
        }
    }
}

@Composable
private fun QuestionRow(
    question: WrittenFatwaSummary,
    navigation: FatawaNavigation,
    showTheme: Boolean = true,
) {
    TopicRow(question.title, question.theme.name.takeIf { showTheme }) {
        navigation.open(FatawaDestination.Article(question.id))
    }
}

@Composable
internal fun WrittenFatwaReader(
    api: IslamSenegalApi,
    id: Int,
    library: DesktopLibrary,
    onOpenTheme: (String) -> Unit,
    onOpenArticle: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val extended = desktopColors
    val scope = rememberCoroutineScope()
    val isFavorite by remember(id) { library.isWrittenFavorite(id) }.collectAsState(false)
    var attempt by remember(id) { mutableIntStateOf(0) }
    var article by remember(id) { mutableStateOf<WrittenFatwa?>(null) }
    var error by remember(id) { mutableStateOf<Throwable?>(null) }
    var loading by remember(id) { mutableStateOf(true) }
    var copied by remember(id) { mutableStateOf(false) }

    LaunchedEffect(id, attempt) {
        error = null
        if (article == null) {
            library.savedWrittenFatwa(id)?.let { article = it }
        }
        loading = article == null
        try {
            val fresh = catalogueRequest { api.fetchWrittenFatwa(id) }
            article = fresh
            library.refreshWrittenFatwa(fresh)
        } catch (failure: CancellationException) {
            throw failure
        } catch (failure: Exception) {
            if (article == null) error = failure
        } finally {
            loading = false
        }
    }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1_800)
            copied = false
        }
    }

    val current = article
    when {
        current != null -> {
            DesktopList(maxWidth = 740, topPadding = 8) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            var themeFocused by remember { mutableStateOf(false) }
                            Surface(
                                onClick = { onOpenTheme(current.theme.slug) },
                                modifier =
                                    Modifier
                                        .onFocusVisibleChanged { themeFocused = it }
                                        .pointerHoverIcon(PointerIcon.Hand),
                                shape = RoundedCornerShape(8.dp),
                                color = colors.surfaceVariant,
                                border =
                                    BorderStroke(
                                        if (themeFocused) 2.dp else 1.dp,
                                        if (themeFocused) colors.primary else extended.cardBorder,
                                    ),
                            ) {
                                Text(
                                    text = current.theme.name,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.primary,
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                FavoriteButton(isFavorite) {
                                    scope.launch { library.toggleWrittenFatwa(current) }
                                }
                                val copyLabel =
                                    stringResource(
                                        if (copied) DesktopRes.string.desktop_link_copied else DesktopRes.string.desktop_copy_link,
                                    )
                                DesktopTooltip(copyLabel) {
                                    IconButton(
                                        onClick = {
                                            runCatching {
                                                val url = AppLinks.url(LinkTarget.WrittenFatwa(current.id))
                                                Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(url), null)
                                            }
                                            copied = true
                                        },
                                        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                                    ) {
                                        Icon(
                                            imageVector = if (copied) Icons.Default.Check else DesktopIcons.Link,
                                            contentDescription = copyLabel,
                                            tint = if (copied) colors.primary else colors.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                        DesktopHeading(current.title)
                    }
                }
                item {
                    ReaderSection(stringResource(Res.string.written_question)) {
                        ReaderText(InlineText(current.question))
                    }
                }
                item {
                    ReaderSection(stringResource(Res.string.written_answer)) {
                        AnswerContent(current.answer)
                    }
                }
                current.reference?.takeIf(String::isNotBlank)?.let { reference ->
                    item { ReaderSection(stringResource(Res.string.written_reference)) { AnswerContent(reference) } }
                }
                if (current.related.isNotEmpty()) {
                    item {
                        Box(Modifier.padding(top = 8.dp)) {
                            DesktopHeading(stringResource(Res.string.written_read_also), small = true)
                        }
                    }
                    items(current.related, key = { it.id }) { related ->
                        TopicRow(related.title) { onOpenArticle(related.id) }
                    }
                }
            }
        }
        loading -> Box(Modifier.padding(horizontal = 24.dp)) { DesktopLoading() }
        else -> Box(Modifier.padding(horizontal = 24.dp)) { CatalogueError(requireNotNull(error)) { attempt++ } }
    }
}

@Composable
private fun ReaderSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, desktopColors.cardBorder),
    ) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = title,
                modifier = Modifier.fillMaxWidth().semantics { heading() },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            SelectionContainer { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { content() } }
        }
    }
}

@Composable
private fun AnswerContent(html: String) {
    remember(html) { AnswerHtml.blocks(html) }.forEach { block ->
        when (block) {
            is AnswerBlock.Paragraph -> ReaderText(block.text)
            is AnswerBlock.Heading -> ReaderText(block.text, bold = true)
            is AnswerBlock.Quote ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, desktopColors.cardBorder),
                ) {
                    Box(Modifier.fillMaxWidth().padding(14.dp)) { ReaderText(block.text) }
                }
            is AnswerBlock.NumberedList ->
                block.items.forEachIndexed { index, text ->
                    ReaderListItem(localizedDigits("${index + 1}."), text)
                }
            is AnswerBlock.BulletList -> block.items.forEach { ReaderListItem("•", it) }
        }
    }
}

@Composable
private fun ReaderListItem(
    marker: String,
    text: InlineText,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(marker, style = MaterialTheme.typography.bodyLarge)
        Box(Modifier.weight(1f)) { ReaderText(text) }
    }
}

@Composable
private fun ReaderText(
    text: InlineText,
    bold: Boolean = false,
) {
    val primary = MaterialTheme.colorScheme.primary
    val styled =
        remember(text, primary) {
            buildAnnotatedString {
                append(text.text)
                text.spans.forEach { span ->
                    when (val style = span.style) {
                        InlineStyle.Bold -> addStyle(SpanStyle(fontWeight = FontWeight.Bold), span.start, span.end)
                        InlineStyle.Italic -> addStyle(SpanStyle(fontStyle = FontStyle.Italic), span.start, span.end)
                        InlineStyle.Strikethrough -> addStyle(SpanStyle(textDecoration = TextDecoration.LineThrough), span.start, span.end)
                        InlineStyle.Underline -> addStyle(SpanStyle(textDecoration = TextDecoration.Underline), span.start, span.end)
                        is InlineStyle.Link ->
                            if (style.url.startsWith("https://", true) || style.url.startsWith("http://", true)) {
                                addLink(
                                    LinkAnnotation.Url(
                                        style.url,
                                        TextLinkStyles(style = SpanStyle(color = primary, textDecoration = TextDecoration.Underline)),
                                    ),
                                    span.start,
                                    span.end,
                                )
                            }
                    }
                }
            }
        }
    Text(
        styled,
        modifier = Modifier.fillMaxWidth(),
        style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content, textAlign = TextAlign.Start),
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
    )
}

@Composable
private fun <T> FatawaPages(
    title: String,
    emptyMessage: String,
    fetch: suspend (Int) -> PaginatedResponse<T>,
    identity: (T) -> Any?,
    autoLoad: Boolean = false,
    beforeEntries: LazyListScope.() -> Unit = {},
    render: @Composable (T, List<T>) -> Unit,
) {
    var page by remember { mutableIntStateOf(1) }
    var attempt by remember { mutableIntStateOf(0) }
    var entries by remember { mutableStateOf(emptyList<T>()) }
    var hasMore by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<Throwable?>(null) }
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(page, attempt) {
        loading = true
        error = null
        try {
            val result = catalogueRequest { fetch(page) }
            entries = (entries + result.items).distinctBy(identity)
            hasMore = result.hasNextPage
        } catch (failure: CancellationException) {
            throw failure
        } catch (failure: Exception) {
            error = failure
        } finally {
            loading = false
        }
    }
    val listState = rememberLazyListState()

    fun loadMore() {
        loading = true
        page++
    }
    if (autoLoad) {
        PrefetchNextPage(
            enabled = hasMore && !loading && error == null,
            page = page,
            nearEnd = {
                val layout = listState.layoutInfo
                entries.isEmpty() ||
                    (
                        layout.totalItemsCount == entries.size + 2 &&
                            (layout.visibleItemsInfo.lastOrNull()?.index ?: -1) >= entries.size - 3
                    )
            },
            loadMore = ::loadMore,
        )
    }
    DesktopList(topPadding = 8, listState = listState) {
        item {
            Box(Modifier.padding(bottom = 4.dp)) {
                DesktopHeading(title)
            }
        }
        beforeEntries()
        items(entries) { render(it, entries) }
        item {
            when {
                loading -> DesktopLoading()
                error != null ->
                    CatalogueError(requireNotNull(error)) {
                        loading = true
                        attempt++
                    }
                hasMore && !autoLoad ->
                    TextButton(onClick = ::loadMore) {
                        Text(stringResource(DesktopRes.string.desktop_load_entries))
                    }
                entries.isEmpty() && !hasMore -> DesktopEmpty(emptyMessage)
            }
        }
    }
}

@Composable
internal fun <T : Any> DesktopRequest(
    load: suspend () -> T,
    content: @Composable (T) -> Unit,
) {
    var attempt by remember { mutableIntStateOf(0) }
    val result by produceState<Result<T>?>(null, attempt) {
        value = null
        value =
            try {
                Result.success(catalogueRequest(load))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Result.failure(error)
            }
    }
    val data = result?.getOrNull()
    when {
        data != null -> content(data)
        result == null -> Box(Modifier.padding(horizontal = 24.dp)) { DesktopLoading() }
        else -> Box(Modifier.padding(horizontal = 24.dp)) { CatalogueError(requireNotNull(result?.exceptionOrNull())) { attempt++ } }
    }
}

@Composable
internal fun DesktopList(
    maxWidth: Int = 960,
    topPadding: Int = 24,
    listState: LazyListState = rememberLazyListState(),
    content: LazyListScope.() -> Unit,
) {
    val insets = pageInsets(maxWidth)
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = insets.start, top = topPadding.dp, end = insets.end, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
        VerticalScrollbar(
            adapter = rememberScrollbarAdapter(listState),
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(vertical = 8.dp),
        )
    }
}

@Composable
internal fun DesktopHeading(
    text: String,
    small: Boolean = false,
) {
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth().semantics { heading() },
        style = if (small) MaterialTheme.typography.titleSmall else MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
internal fun DesktopEmpty(text: String) {
    Text(
        text,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

internal class Topic(
    val key: String,
    val title: String,
    val description: String? = null,
    val onOpen: () -> Unit,
)

/**
 * Category and theme indexes are short labels: a grid lets the listener scan them at once
 * instead of scrolling a column of full-width rows.
 */
@Composable
internal fun TopicGrid(topics: List<Topic>) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = ((maxWidth + 8.dp) / (240.dp + 8.dp)).toInt().coerceIn(1, 4)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            topics.chunked(columns).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { topic ->
                        key(topic.key) {
                            TopicRow(topic.title, topic.description, Modifier.weight(1f).fillMaxHeight(), topic.onOpen)
                        }
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun ThemeGrid(
    themes: List<WrittenFatwaThemeCard>,
    navigation: FatawaNavigation,
) {
    TopicGrid(
        themes.map { theme ->
            Topic("theme-${theme.slug}", theme.name, questionCount(theme.questionsCount)) {
                navigation.open(FatawaDestination.Theme(theme.slug))
            }
        },
    )
}

@Composable
internal fun TopicRow(
    title: String,
    description: String? = null,
    modifier: Modifier = Modifier,
    onOpen: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val extended = desktopColors
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    val borderColor =
        when {
            focused -> colors.primary
            hovered -> colors.primary.copy(alpha = 0.4f)
            else -> extended.cardBorder
        }
    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .hoverable(interactionSource)
                .pointerHoverIcon(PointerIcon.Hand)
                .onFocusVisibleChanged { focused = it }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onOpen,
                ),
        shape = RoundedCornerShape(12.dp),
        color = if (hovered) extended.hoverSurface else colors.surface,
        border = BorderStroke(if (focused) 2.dp else 1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                description?.let {
                    Text(
                        text = it,
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = if (hovered) colors.primary else colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun questionCount(count: Int): String =
    pluralStringResource(Res.plurals.written_questions_count, count, localizedDigits(count.toString()))
