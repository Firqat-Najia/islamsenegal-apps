package com.islamsenegal.ui.app

import com.islamsenegal.ui.screens.downloads.DownloadsViewModel
import com.islamsenegal.ui.screens.fatawa.FatawaDetailsViewModel
import com.islamsenegal.ui.screens.fatawa.FatawaListViewModel
import com.islamsenegal.ui.screens.favorites.FavoritesViewModel
import com.islamsenegal.ui.screens.history.HistoryViewModel
import com.islamsenegal.ui.screens.playlist.HomePlaylistsViewModel
import com.islamsenegal.ui.screens.playlist.PlaylistDetailViewModel
import com.islamsenegal.ui.screens.playlist.PlaylistLibraryViewModel
import com.islamsenegal.ui.screens.postdetail.PostDetailViewModel
import com.islamsenegal.ui.screens.postlist.PostListViewModel
import com.islamsenegal.ui.screens.quran.QuranListViewModel
import com.islamsenegal.ui.screens.search.SearchViewModel
import com.islamsenegal.ui.screens.writtenfatawa.WrittenFatawaHomeViewModel
import com.islamsenegal.ui.screens.writtenfatawa.WrittenFatwaThemeViewModel
import com.islamsenegal.ui.screens.writtenfatawa.WrittenFatwaViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val viewModelModule =
    module {
        viewModel { PostListViewModel(get(), get()) }
        viewModel { HomePlaylistsViewModel(get()) }
        viewModel { PlaylistLibraryViewModel(get()) }
        viewModel { params -> PlaylistDetailViewModel(params.get(), get(), get(), fromQuran = params.getOrNull<Boolean>() ?: false) }
        viewModel { QuranListViewModel(get()) }
        viewModel { FatawaListViewModel(get()) }
        viewModel { params -> FatawaDetailsViewModel(params.get(), get(), get()) }
        viewModel { params -> PostDetailViewModel(params.get(), get(), get()) }
        viewModel { HistoryViewModel(get(), get()) }
        viewModel { DownloadsViewModel(get(), get()) }
        viewModel { SearchViewModel(get(), get(), get()) }
        viewModel { WrittenFatawaHomeViewModel(get()) }
        viewModel { params -> WrittenFatwaThemeViewModel(params.get(), get()) }
        viewModel { params -> WrittenFatwaViewModel(params.get(), get(), get()) }
        viewModel { FavoritesViewModel(get(), get(), get()) }
    }
