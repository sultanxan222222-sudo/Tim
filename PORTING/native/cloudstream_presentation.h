// CloudStream-inspired presentation model for the native PS4 catalog.
// This is a mapping layer only: provider networking, IDs, persistence and playback stay in V7.
#ifndef TIM_CLOUDSTREAM_PRESENTATION_H
#define TIM_CLOUDSTREAM_PRESENTATION_H

#include <string>
#include <vector>
#include "iptv/models.h"

namespace cloudstream {

enum class MediaKind { Movie, Series, Episode };

struct MediaCard {
    MediaKind kind = MediaKind::Movie;
    std::string sourceId;
    std::string id;
    std::string title;
    std::string subtitle;
    std::string overview;
    std::string poster;
    std::string backdrop;
    std::string categoryId;
    std::string genres;
    std::string cast;
    std::string director;
    std::string releaseDate;
    int year = 0;
    int durationSeconds = 0;
    float rating = 0.0f;
    int season = 0;
    int episode = 0;
};

// Length-prefixing prevents collisions when IDs contain separators.
inline std::string stableKey(const MediaCard &card) {
    const std::string kind = card.kind == MediaKind::Movie ? "movie" :
                             card.kind == MediaKind::Series ? "series" : "episode";
    const auto part = [](const std::string &value) {
        return std::to_string(value.size()) + ":" + value;
    };
    return part(card.sourceId) + part(kind) + part(card.id);
}

// Seven equally weighted fields; callers can use this to rank sparse metadata
// without inventing values or treating a missing rating as zero quality.
inline int metadataCompleteness(const MediaCard &card) {
    int present = 0;
    if (!card.title.empty()) ++present;
    if (!card.poster.empty()) ++present;
    if (!card.overview.empty()) ++present;
    if (card.year > 0) ++present;
    if (!card.genres.empty()) ++present;
    if (card.rating > 0.0f) ++present;
    if (card.durationSeconds > 0) ++present;
    return (present * 100) / 7;
}

inline MediaCard movieCard(const std::string &sourceId, const iptv::Movie &movie,
                           const iptv::MovieInfo *details = nullptr) {
    MediaCard card;
    card.kind = MediaKind::Movie;
    card.sourceId = sourceId;
    card.id = movie.streamId;
    card.title = movie.title.empty() ? movie.name : movie.title;
    card.poster = movie.icon;
    card.categoryId = movie.categoryId;
    card.year = movie.year;
    card.rating = movie.rating;
    if (details) {
        card.overview = details->plot;
        card.poster = details->coverBig.empty() ? card.poster : details->coverBig;
        card.backdrop = details->backdrop;
        card.genres = details->genre;
        card.cast = details->cast;
        card.director = details->director;
        card.releaseDate = details->releaseDate;
        if (details->rating > 0) card.rating = details->rating;
        card.durationSeconds = details->durationSeconds;
    }
    return card;
}

inline MediaCard seriesCard(const std::string &sourceId, const iptv::Series &series,
                            const iptv::SeriesInfo *details = nullptr) {
    MediaCard card;
    card.kind = MediaKind::Series;
    card.sourceId = sourceId;
    card.id = series.seriesId;
    card.title = series.title.empty() ? series.name : series.title;
    card.overview = series.plot;
    card.poster = series.cover;
    card.backdrop = series.backdrop;
    card.categoryId = series.categoryId;
    card.genres = series.genre;
    card.cast = series.cast;
    card.director = series.director;
    card.releaseDate = series.releaseDate;
    card.year = series.year;
    card.rating = series.rating;
    card.durationSeconds = series.runtimeMinutes > 0 ? series.runtimeMinutes * 60 : 0;
    if (details) {
        const auto &full = details->series;
        if (!full.plot.empty()) card.overview = full.plot;
        if (!full.cover.empty()) card.poster = full.cover;
        if (!full.backdrop.empty()) card.backdrop = full.backdrop;
        if (!full.genre.empty()) card.genres = full.genre;
        if (!full.cast.empty()) card.cast = full.cast;
        if (!full.director.empty()) card.director = full.director;
        if (full.year > 0) card.year = full.year;
        if (full.rating > 0) card.rating = full.rating;
    }
    return card;
}

inline MediaCard episodeCard(const std::string &sourceId, const iptv::Series &series,
                             const iptv::Episode &episode) {
    MediaCard card;
    card.kind = MediaKind::Episode;
    card.sourceId = sourceId;
    card.id = episode.id;
    card.title = episode.title.empty() ? "Episode " + std::to_string(episode.number) : episode.title;
    card.subtitle = series.title.empty() ? series.name : series.title;
    card.overview = episode.plot;
    card.poster = episode.image.empty() ? series.cover : episode.image;
    card.backdrop = series.backdrop;
    card.categoryId = series.categoryId;
    card.year = series.year;
    card.rating = episode.rating;
    card.durationSeconds = episode.durationSeconds;
    card.season = episode.season;
    card.episode = episode.number;
    return card;
}

} // namespace cloudstream
#endif
