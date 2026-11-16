CREATE TABLE FavoriteTrack (
    id INTEGER NOT NULL PRIMARY KEY,
    title TEXT,
    description TEXT,
    imageUrl TEXT,
    audioUrl TEXT,
    sdAudioUrl TEXT,
    duration INTEGER,
    authorName TEXT,
    authorPhoto TEXT,
    categoryName TEXT,
    createdAt TEXT,
    savedAt TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE DownloadedTrack (
    id INTEGER NOT NULL PRIMARY KEY,
    title TEXT,
    description TEXT,
    imageUrl TEXT,
    audioUrl TEXT,
    localFilePath TEXT NOT NULL,
    duration INTEGER,
    authorName TEXT,
    authorPhoto TEXT,
    categoryName TEXT,
    fileSizeBytes INTEGER NOT NULL DEFAULT 0,
    downloadedAt TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE FavoritePlaylist (
    id INTEGER NOT NULL PRIMARY KEY,
    title TEXT NOT NULL,
    coverUrl TEXT,
    savedAt TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE ListeningHistory (
    trackId INTEGER NOT NULL UNIQUE,
    title TEXT NOT NULL,
    speaker TEXT NOT NULL,
    artworkUrl TEXT,
    listenedAt INTEGER NOT NULL,
    positionMs INTEGER NOT NULL DEFAULT 0,
    durationMs INTEGER NOT NULL DEFAULT 0
);
