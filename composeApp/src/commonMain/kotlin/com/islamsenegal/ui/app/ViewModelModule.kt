package com.islamsenegal.ui.app

import com.islamsenegal.ui.screens.author.AuthorListViewModel
import com.islamsenegal.ui.screens.author.AuthorTracksViewModel
import com.islamsenegal.ui.screens.category.CategoryListViewModel
import com.islamsenegal.ui.screens.category.CategoryTracksViewModel
import com.islamsenegal.ui.screens.collection.CollectionDetailViewModel
import com.islamsenegal.ui.screens.collection.CollectionLibraryViewModel
import com.islamsenegal.ui.screens.collection.HomeCollectionsViewModel
import com.islamsenegal.ui.screens.downloads.DownloadsViewModel
import com.islamsenegal.ui.screens.fatawa.FatawaDetailsViewModel
import com.islamsenegal.ui.screens.fatawa.FatawaListViewModel
import com.islamsenegal.ui.screens.favorites.FavoritesViewModel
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
        viewModel { HomeCollectionsViewModel(get()) }
        viewModel { CollectionLibraryViewModel(get()) }
        viewModel { params -> CollectionDetailViewModel(params.get(), get(), get()) }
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
