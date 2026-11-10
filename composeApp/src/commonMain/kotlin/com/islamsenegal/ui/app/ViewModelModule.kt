package com.islamsenegal.ui.app

import com.islamsenegal.ui.screens.author.AuthorListViewModel
import com.islamsenegal.ui.screens.author.AuthorTracksViewModel
import com.islamsenegal.ui.screens.category.CategoryListViewModel
import com.islamsenegal.ui.screens.category.CategoryTracksViewModel
import com.islamsenegal.ui.screens.downloads.DownloadsViewModel
import com.islamsenegal.ui.screens.fatawa.FatawaDetailsViewModel
import com.islamsenegal.ui.screens.fatawa.FatawaListViewModel
import com.islamsenegal.ui.screens.favorites.FavoritesViewModel
import com.islamsenegal.ui.screens.playlist.HomePlaylistsViewModel
import com.islamsenegal.ui.screens.playlist.PlaylistDetailViewModel
import com.islamsenegal.ui.screens.playlist.PlaylistLibraryViewModel
import com.islamsenegal.ui.screens.postdetail.PostDetailViewModel
import com.islamsenegal.ui.screens.postlist.PostListViewModel
import com.islamsenegal.ui.screens.quran.QuranListViewModel
import com.islamsenegal.ui.screens.search.SearchViewModel
import com.islamsenegal.ui.screens.sourate.SourateListViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val viewModelModule =
    module {
        viewModel { PostListViewModel(get(), get()) }
        viewModel { HomePlaylistsViewModel(get()) }
        viewModel { PlaylistLibraryViewModel(get()) }
        viewModel { params -> PlaylistDetailViewModel(params.get(), get(), get()) }
        viewModel { QuranListViewModel(get()) }
        viewModel { FatawaListViewModel(get()) }
        viewModel { params -> FatawaDetailsViewModel(params.get(), get(), get()) }
        viewModel { params -> SourateListViewModel(params.get(), get(), get()) }
        viewModel { params -> PostDetailViewModel(params.get(), get(), get()) }
        viewModel { FavoritesViewModel(get(), get()) }
        viewModel { DownloadsViewModel(get(), get()) }
        viewModel { SearchViewModel(get(), get()) }
        viewModel { AuthorListViewModel(get()) }
        viewModel { params -> AuthorTracksViewModel(params.get(), get(), get()) }
        viewModel { CategoryListViewModel(get()) }
        viewModel { params -> CategoryTracksViewModel(params.get(), get(), get()) }
    }
